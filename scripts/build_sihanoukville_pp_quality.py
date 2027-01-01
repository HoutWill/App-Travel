"""Build Phnom Penh-grade Sihanoukville 3D offline city map (`app/src/main/assets/maps/sihanoukville/`).

Combines:
  - 44,579 real Overture Maps building footprints (road-cleared via STRtree!) + OSM buildings
  - Realistic Sihanoukville multi-part 3D heights (beachfront hotel towers, podium+crown, shophouses, houses)
  - Real Gulf of Thailand ocean sea polygon (natural=coastline) + sandy beaches + green hills/parks
  - Exact Phnom Penh MBTiles schema: roads (t/ow/ln/sf/n), bridge_l1 (lv=1), junction-cleared lane_lines,
    crosswalks, stop_bars, lane_arrows, walkways, water_polys, water_lines, green, buildings
  - Real `routing_graph.bin` (TNRG v1), `street_labels.json`, `road_signs.json`, `trees_3d.geojson`,
    `world_env.json` (curb signals + night street lamps), `city_details.geojson`, `search_index.json`,
    `pois.json`, `manifest.json`.
"""

from __future__ import annotations

import gzip
import hashlib
import json
import math
import os
import random
import sqlite3
import struct
import time
from collections import Counter, defaultdict

import duckdb
import mapbox_vector_tile
import requests
from shapely import wkb
from shapely.geometry import LineString, Point, Polygon, box
from shapely.ops import polygonize, substring, unary_union
from shapely.strtree import STRtree

SHV_BBOX = (10.57, 103.47, 10.68, 103.59)  # south, west, north, east
S, W, N, E = SHV_BBOX
PAD = 0.03
EXTENT = 4096
OUT_DIR = os.path.join("app", "src", "main", "assets", "maps", "sihanoukville")
OV_PARQUET = r"C:\Users\MSI\.gemini\antigravity\brain\5e0d8dbc-4e07-41fe-88d1-416fcd51ee7d\scratch\shv_overture_buildings.parquet"
OVERPASS_URLS = (
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
)
HEADERS = {"User-Agent": "TovNaTravelApp/1.0 (Sihanoukville 3D map builder)"}

# Iconic Sihanoukville hubs for realistic coastal skyline height distribution
HIGHRISE_HUBS = [
    (10.6085, 103.5110, 950.0, 110.0),  # Golden Lions / Serendipity / Ochheuteal
    (10.6250, 103.5050, 850.0, 85.0),   # Victory Hill / Downtown West
    (10.6190, 103.4940, 700.0, 72.0),   # Independence Beach corridor
    (10.5940, 103.5240, 800.0, 78.0),   # Ochheuteal South / Sokha bay
    (10.6380, 103.5120, 650.0, 64.0),   # Central Ekareach / Port approach
]

POI_CAT_MAP = {
    "restaurant": "food", "fast_food": "food", "food_court": "food", "cafe": "cafe",
    "hotel": "hotel", "guest_house": "hotel", "hostel": "hotel", "motel": "hotel", "resort": "hotel",
    "fuel": "gas", "atm": "atm", "bank": "atm", "pharmacy": "pharmacy",
    "hospital": "hospital", "clinic": "hospital", "doctors": "hospital",
    "marketplace": "market", "supermarket": "market", "convenience": "market", "mall": "market",
    "place_of_worship": "temple", "attraction": "attraction", "museum": "attraction",
    "viewpoint": "attraction", "bus_station": "transit", "ferry_terminal": "transit", "police": "police",
}


def merc_y(lat: float) -> float:
    lat = max(-85.0511, min(85.0511, lat))
    rad = math.radians(lat)
    return math.log(math.tan(rad) + 1.0 / math.cos(rad))


def lnglat_to_tile(lng: float, lat: float, z: int) -> tuple[int, int]:
    n = 1 << z
    x = int((lng + 180.0) / 360.0 * n)
    rad = math.radians(max(-85.0511, min(85.0511, lat)))
    y = int((1.0 - math.log(math.tan(rad) + 1.0 / math.cos(rad)) / math.pi) / 2.0 * n)
    return max(0, min(n - 1, x)), max(0, min(n - 1, y))


def tile_bounds_lnglat(z: int, x: int, y: int) -> tuple[float, float, float, float]:
    n = 1 << z
    return (
        x / n * 360.0 - 180.0,
        math.degrees(math.atan(math.sinh(math.pi * (1.0 - 2.0 * (y + 1) / n)))),
        (x + 1) / n * 360.0 - 180.0,
        math.degrees(math.atan(math.sinh(math.pi * (1.0 - 2.0 * y / n)))),
    )


def dist_m(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    dy = (lat2 - lat1) * 110_540.0
    dx = (lng2 - lng1) * 111_320.0 * math.cos(math.radians(10.62))
    return math.sqrt(dx * dx + dy * dy)


def hash_u(seed: str) -> float:
    return int.from_bytes(hashlib.md5(seed.encode("utf-8")).digest()[:4], "big") / 0xFFFFFFFF


def overpass(ql: str, label: str) -> list[dict]:
    for attempt in range(3):
        for url in OVERPASS_URLS:
            try:
                t0 = time.time()
                r = requests.post(url, data={"data": ql}, headers=HEADERS, timeout=100)
                if r.ok:
                    els = r.json().get("elements", [])
                    print(f"[OSM] {label}: {len(els)} elems in {time.time() - t0:.1f}s")
                    return els
                print(f"[OSM] {label} HTTP {r.status_code} ({url})")
            except Exception as e:
                print(f"[OSM] {label} err ({url}): {e}")
        time.sleep(3 * (attempt + 1))
    raise RuntimeError(f"Overpass failed: {label}")


def build_sea_polygons(coast_lines: list[LineString], bbox_poly: Polygon, sea_point: tuple[float, float]) -> list[Polygon]:
    if not coast_lines:
        return []
    try:
        sp = Point(sea_point[1], sea_point[0])
        faces = list(polygonize(unary_union([bbox_poly.boundary, *coast_lines])))
        sea = [f for f in faces if f.contains(sp)]
        # Also include far-west/south open Gulf faces
        for f in faces:
            if f not in sea and f.area > 0.0005:
                rp = f.representative_point()
                if rp.x < 103.495 and rp.y < 10.62:
                    sea.append(f)
        return sea
    except Exception as e:
        print("[SEA] err:", e)
        return []


def scale_poly(poly: Polygon, factor: float) -> Polygon | None:
    try:
        c = poly.centroid
        coords = [(c.x + (x - c.x) * factor, c.y + (y - c.y) * factor) for x, y in poly.exterior.coords]
        p = Polygon(coords).buffer(0)
        return None if p.is_empty or p.geom_type != "Polygon" else p
    except Exception:
        return None


def poly_area_m2(poly: Polygon) -> float:
    b = poly.bounds
    return (b[2] - b[0]) * 111_320.0 * math.cos(math.radians(10.62)) * (b[3] - b[1]) * 110_540.0 * 0.72


def pick_building_profile(bid: str, poly: Polygon, raw_class: str, real_h: float | None, real_fl: int | None, name: str) -> tuple[str, float, int, str]:
    c = poly.centroid
    area = poly_area_m2(poly)
    u = hash_u(bid)
    cls = (raw_class or "").lower()

    if real_h and real_h > 0:
        h = max(3.6, min(145.0, float(real_h)))
        fl = int(real_fl) if real_fl and real_fl > 0 else max(1, int(round(h / 3.5)))
        arch = "temple" if cls in ("temple", "pagoda", "place_of_worship") else ("hotel" if h >= 18 else ("commercial" if cls in ("commercial", "office", "retail") else "house"))
        return arch, round(h, 1), fl, "osm"

    if cls in ("temple", "pagoda", "shrine", "place_of_worship") or "wat " in name.lower():
        h = 12.0 + u * 10.0
        return "temple", round(h, 1), 2, "est"

    # Distance-weighted skyline height factor near Golden Lions / Independence / Victory Hill / Sokha
    skyline_peak = 0.0
    for hlat, hlng, rad, peak_h in HIGHRISE_HUBS:
        d = dist_m(c.y, c.x, hlat, hlng)
        if d < rad:
            skyline_peak = max(skyline_peak, peak_h * ((1.0 - d / rad) ** 1.35))

    if area >= 650.0 and skyline_peak >= 22.0:
        # Coastal resort/hotel/casino skyscraper!
        h = max(24.0, skyline_peak * (0.55 + 0.55 * u))
        h = min(122.0, h)
        return "hotel", round(h, 1), max(6, int(round(h / 3.6))), "est"
    if area >= 320.0 and skyline_peak >= 14.0:
        h = 14.0 + skyline_peak * (0.28 + 0.35 * u)
        return "apartment", round(min(58.0, h), 1), max(4, int(round(h / 3.4))), "est"
    if cls in ("commercial", "office", "retail", "supermarket", "hotel") or (area >= 220.0 and u > 0.55):
        h = 9.0 + u * 12.0 + (skyline_peak * 0.14)
        return "commercial", round(min(36.0, h), 1), max(2, int(round(h / 3.5))), "est"
    if area >= 80.0 and skyline_peak >= 8.0 and u > 0.38:
        # Classic Cambodian coastal shophouse (2-4 floors)
        fl = 2 + int(u * 3)
        return "shophouse", round(fl * 3.4, 1), fl, "est"
    if cls in ("school", "university", "hospital", "civic", "government"):
        return "civic", round(9.5 + u * 6.0, 1), 3, "est"

    fl = 1 if (area < 65.0 and u < 0.55) else (2 if u < 0.85 else 3)
    return "house", round(max(4.4, fl * 3.3 + u * 1.4), 1), fl, "est"


def trim_line(ls: LineString, trim_deg: float = 0.00011) -> LineString | None:
    if ls.length <= trim_deg * 2.4:
        return None
    try:
        t = substring(ls, trim_deg, ls.length - trim_deg)
        if t.geom_type == "LineString" and len(t.coords) >= 2:
            return t
    except Exception:
        pass
    return None


def main():
    t0 = time.time()
    os.makedirs(OUT_DIR, exist_ok=True)
    bbox_poly = box(W - PAD, S - PAD, E + PAD, N + PAD)

    # 1. Fetch OSM roads, bridges, coastline, beaches, parks, signals, signs, POIs
    els = overpass(
        f'[out:json][timeout:90];'
        f'('
        f'way["highway"]({S},{W},{N},{E});'
        f'node["highway"~"^(traffic_signals|stop)$"]({S},{W},{N},{E});'
        f'node["maxspeed"]({S},{W},{N},{E});'
        f'way["natural"~"^(water|coastline|wood|scrub|beach|sand)$"]({S - PAD},{W - PAD},{N + PAD},{E + PAD});'
        f'way["waterway"~"^(river|canal|stream)$"]({S},{W},{N},{E});'
        f'way["leisure"~"^(park|garden|pitch|recreation_ground)$"]({S},{W},{N},{E});'
        f'way["landuse"~"^(forest|grass|meadow|farmland|orchard)$"]({S},{W},{N},{E});'
        f'way["building"]({S},{W},{N},{E});'
        f'nwr["amenity"~"^(restaurant|cafe|fast_food|food_court|bank|atm|fuel|pharmacy|hospital|clinic|doctors|marketplace|bus_station|ferry_terminal|police|place_of_worship)$"]({S},{W},{N},{E});'
        f'nwr["tourism"~"^(hotel|guest_house|hostel|motel|resort|attraction|museum|viewpoint)$"]({S},{W},{N},{E});'
        f'nwr["shop"~"^(supermarket|convenience|mall|department_store)$"]({S},{W},{N},{E});'
        f');out center geom;',
        "sihanoukville_full",
    )

    layers: dict[str, list] = defaultdict(list)
    coast_lines: list[LineString] = []
    road_buffers = []
    road_node_counts: Counter = Counter()
    road_lines_for_graph: list[tuple[LineString, int, int, str]] = []
    road_lines_for_lamps: list[LineString] = []
    green_polys_for_trees: list[Polygon] = []
    beach_features = []
    pois = []
    street_labels = []
    seen_label_cells = set()
    traffic_signals = []
    road_signs = []
    osm_buildings = []
    search_idx = []

    for el in els:
        et = el.get("type")
        tags = el.get("tags", {})
        if et == "node":
            lat, lng = el["lat"], el["lon"]
            hw_n = tags.get("highway")
            if hw_n == "traffic_signals":
                traffic_signals.append({"lat": round(lat, 5), "lng": round(lng, 5), "dir": 0})
                road_signs.append([round(lat, 5), round(lng, 5), "signal", 0])
            elif hw_n == "stop":
                road_signs.append([round(lat, 5), round(lng, 5), "stop", 0])
            if "maxspeed" in tags:
                ms = "".join(ch for ch in str(tags["maxspeed"]) if ch.isdigit())
                if ms:
                    road_signs.append([round(lat, 5), round(lng, 5), "speed", int(ms)])
        else:
            geom_pts = [(p["lon"], p["lat"]) for p in el.get("geometry", []) if "lon" in p and "lat" in p]
            nat = tags.get("natural", "")
            if nat == "coastline" and len(geom_pts) >= 2:
                coast_lines.append(LineString(geom_pts))
                continue
            if "highway" in tags and len(geom_pts) >= 2:
                hw = tags["highway"]
                ls = LineString(geom_pts)
                if hw in ("footway", "path", "pedestrian", "steps", "cycleway"):
                    layers["walkways"].append((ls, {"k": hw, "br": 1 if tags.get("bridge") in ("yes", "viaduct") else 0}, 13, 14))
                    continue
                if hw in ("motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link", "unclassified", "residential", "service", "track"):
                    tier = 1 if hw.startswith(("motorway", "trunk", "primary")) else (2 if hw.startswith(("secondary", "tertiary")) else 3)
                    ow = 1 if tags.get("oneway") in ("yes", "1", "true") else 0
                    ln_raw = str(tags.get("lanes", "")).strip()
                    ln = int(ln_raw) if ln_raw.isdigit() else (2 if tier <= 2 else 0)
                    is_br = tags.get("bridge") in ("yes", "viaduct")
                    sf = "dirt" if tags.get("surface") in ("unpaved", "dirt", "sand", "gravel", "earth", "ground") or hw == "track" else ""
                    nm = (tags.get("name:en") or tags.get("name") or "").strip()[:42]
                    # Record node degrees for crosswalks/stop bars
                    for x, y in ls.coords:
                        road_node_counts[(round(x, 5), round(y, 5))] += 1
                    road_lines_for_graph.append((ls, tier, ow, nm))
                    if tier <= 2:
                        road_lines_for_lamps.append(ls)
                    buf_deg = 0.000095 if tier == 1 else (0.000072 if tier == 2 else 0.000048)
                    road_buffers.append(ls.buffer(buf_deg))

                    props: dict = {"t": tier, "ow": ow, "ln": ln}
                    if nm:
                        props["n"] = nm
                    if sf:
                        props["sf"] = sf
                    min_z = 11 if tier <= 2 else 12
                    if is_br:
                        br_p = {"t": tier, "ow": ow, "ln": ln, "lv": 1}
                        layers["bridge_l1"].append((ls, br_p, 11, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2:
                            layers["lane_lines"].append((tr, br_p, 14, 14))
                    else:
                        layers["roads"].append((ls, props, min_z, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2:
                            layers["lane_lines"].append((tr, {"t": tier, "ow": ow, "ln": ln, "lv": 0}, 14, 14))
                    # Street labels (dedup per grid cell)
                    if nm:
                        mid = ls.interpolate(0.5, normalized=True)
                        cell = (round(mid.y * 380), round(mid.x * 380), nm)
                        if cell not in seen_label_cells:
                            seen_label_cells.add(cell)
                            street_labels.append([tier, round(mid.y, 5), round(mid.x, 5), nm])
            elif tags.get("waterway") in ("river", "canal") and len(geom_pts) >= 2:
                layers["water_lines"].append((LineString(geom_pts), {"w": tags["waterway"]}, 11, 14))
            elif nat == "water" and len(geom_pts) >= 4:
                if geom_pts[0] != geom_pts[-1]:
                    geom_pts.append(geom_pts[0])
                poly = Polygon(geom_pts).buffer(0)
                if not poly.is_empty:
                    layers["water_polys"].append((poly, {"k": tags.get("water", "water")}, 11, 14))
            elif (nat in ("wood", "scrub", "beach", "sand") or tags.get("leisure") in ("park", "garden", "pitch", "recreation_ground") or tags.get("landuse") in ("forest", "grass", "meadow", "farmland", "orchard")) and len(geom_pts) >= 4:
                if geom_pts[0] != geom_pts[-1]:
                    geom_pts.append(geom_pts[0])
                poly = Polygon(geom_pts).buffer(0)
                if not poly.is_empty:
                    kind = nat or tags.get("leisure") or tags.get("landuse") or "park"
                    layers["green"].append((poly, {"k": kind, "n": (tags.get("name:en") or tags.get("name") or "")[:36]}, 11, 14))
                    if kind in ("beach", "sand") and poly.geom_type == "Polygon":
                        beach_features.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [[[round(x, 5), round(y, 5)] for x, y in poly.exterior.coords]]}, "properties": {"k": "sand"}})
                    elif kind in ("wood", "forest", "park", "garden", "scrub") and poly.geom_type == "Polygon":
                        green_polys_for_trees.append(poly)
            elif "building" in tags and len(geom_pts) >= 4:
                if geom_pts[0] != geom_pts[-1]:
                    geom_pts.append(geom_pts[0])
                poly = Polygon(geom_pts).buffer(0)
                if not poly.is_empty and poly.geom_type == "Polygon":
                    osm_buildings.append((f"o{el['id']}", poly, tags.get("building", ""), tags.get("height"), tags.get("building:levels"), (tags.get("name:en") or tags.get("name") or "").strip()[:48]))

        # POIs (nodes, ways, relations)
        raw_cat = tags.get("amenity") or tags.get("tourism") or tags.get("shop")
        if raw_cat in POI_CAT_MAP:
            lat = el.get("lat") or el.get("center", {}).get("lat")
            lng = el.get("lon") or el.get("center", {}).get("lon")
            nm = (tags.get("name:en") or tags.get("name") or tags.get("brand") or "").strip()
            if lat and lng and nm:
                rec = {"id": f"{et[0]}{el['id']}", "n": nm[:64], "c": POI_CAT_MAP[raw_cat], "lat": round(float(lat), 5), "lng": round(float(lng), 5)}
                if tags.get("name:km"):
                    rec["nk"] = tags["name:km"][:64]
                if tags.get("opening_hours"):
                    rec["oh"] = tags["opening_hours"][:48]
                if tags.get("phone") or tags.get("contact:phone"):
                    rec["ph"] = (tags.get("phone") or tags.get("contact:phone"))[:32]
                pois.append(rec)

    # 2. Sea polygon (Gulf of Thailand!)
    sea_polys = build_sea_polygons(coast_lines, bbox_poly, (10.59, 103.48))
    for spoly in sea_polys:
        layers["water_polys"].append((spoly, {"k": "sea"}, 11, 14))
    print(f"[SEA] {len(sea_polys)} Gulf of Thailand ocean polygon(s)")

    # 3. Road STRtree to guarantee ZERO houses in the middle of any road!
    road_tree = STRtree(road_buffers) if road_buffers else None

    def overlaps_road(poly: Polygon) -> bool:
        if road_tree is None:
            return False
        idxs = road_tree.query(poly.centroid)
        return any(road_buffers[i].contains(poly.centroid) for i in idxs)

    # 4. Load ALL 44,579 real Overture buildings + multi-part 3D skyline heights!
    con = duckdb.connect()
    rows_ov = con.execute(f"SELECT id, name, class, height, num_floors, geom_wkb FROM read_parquet('{OV_PARQUET.replace(os.sep, '/')}')").fetchall()
    con.close()
    print(f"[OV] Loaded {len(rows_ov):,} Overture buildings")

    bldg_count = 0
    dropped_on_road = 0
    seen_centroids = set()
    arch_counts: Counter = Counter()

    def add_multipart_building(bid: str, poly: Polygon, raw_cls: str, h_raw, fl_raw, name: str):
        nonlocal bldg_count, dropped_on_road
        if overlaps_road(poly):
            dropped_on_road += 1
            return
        c = poly.centroid
        ck = (round(c.x, 5), round(c.y, 5))
        if ck in seen_centroids:
            return
        seen_centroids.add(ck)
        try:
            rh = float(str(h_raw).lower().replace("m", "").strip()) if h_raw not in (None, "") else None
        except Exception:
            rh = None
        try:
            rfl = int(float(str(fl_raw).strip())) if fl_raw not in (None, "") else None
        except Exception:
            rfl = None
        arch, h, fl, hs = pick_building_profile(bid, poly, raw_cls, rh, rfl, name)
        arch_counts[arch] += 1
        base_props = {"bid": bid, "k": arch, "fl": fl, "hs": hs, "n": name}
        if arch == "hotel" and h >= 22.0:
            # Multi-part podium + setback tower + crown (Phnom Penh quality!)
            pod_h = round(min(10.5, max(5.5, h * 0.22)), 1)
            layers["buildings"].append((poly, {**base_props, "p": "base", "h": pod_h, "mh": 0.0}, 13, 14))
            tower = scale_poly(poly, 0.72)
            if tower:
                layers["buildings"].append((tower, {**base_props, "p": "tower", "h": round(h - 2.4, 1), "mh": pod_h}, 13, 14))
                crown = scale_poly(poly, 0.44)
                if crown:
                    layers["buildings"].append((crown, {**base_props, "p": "crown", "h": h, "mh": round(h - 2.4, 1)}, 13, 14))
        elif arch == "apartment" and h >= 16.0:
            layers["buildings"].append((poly, {**base_props, "p": "body", "h": round(h - 2.6, 1), "mh": 0.0}, 13, 14))
            pent = scale_poly(poly, 0.60)
            if pent:
                layers["buildings"].append((pent, {**base_props, "p": "crown", "h": h, "mh": round(h - 2.6, 1)}, 13, 14))
        else:
            layers["buildings"].append((poly, {**base_props, "p": "body", "h": h, "mh": 0.0}, 13, 14))

        bldg_count += 1
        if name:
            search_idx.append({"bid": bid, "n": name, "k": arch, "h": h, "fl": fl, "hs": hs, "lat": round(c.y, 5), "lng": round(c.x, 5)})

    # Prefer named OSM buildings first, then fill the entire city with all 44k Overture footprints!
    for bid, poly, cls, hr, flr, nm in osm_buildings:
        add_multipart_building(bid, poly, cls, hr, flr, nm)
    for oid, nm, cls, hr, flr, gwkb in rows_ov:
        try:
            g = wkb.loads(bytes(gwkb))
            if g.geom_type == "MultiPolygon":
                g = max(g.geoms, key=lambda x: x.area)
            if g.geom_type != "Polygon" or g.is_empty:
                continue
            add_multipart_building(f"v{str(oid)[:10]}", g.simplify(0.000008, preserve_topology=True), str(cls or ""), hr, flr, str(nm or "").strip()[:48])
        except Exception:
            continue
    print(f"[BLDG] {bldg_count:,} road-cleared 3D buildings (dropped {dropped_on_road} on roads) | {dict(arch_counts)}")

    # 5. Crosswalks & lane arrows on major junctions
    cw_count = 0
    arrow_count = 0
    for ls, tier, ow, nm in road_lines_for_graph:
        if tier > 2 or ls.length < 0.00025:
            continue
        p0, p1 = ls.coords[0], ls.coords[-1]
        for pt_raw, along_t in ((p0, 0.08), (p1, 0.92)):
            if road_node_counts[(round(pt_raw[0], 5), round(pt_raw[1], 5))] >= 3 and cw_count < 900:
                c_pt = ls.interpolate(along_t, normalized=True)
                p_prev = ls.interpolate(max(0.0, along_t - 0.03), normalized=True)
                ang = math.atan2(c_pt.y - p_prev.y, c_pt.x - p_prev.x)
                nx, ny = -math.sin(ang) * 0.000045, math.cos(ang) * 0.000045
                dx, dy = math.cos(ang) * 0.00002, math.sin(ang) * 0.00002
                stripe = Polygon([
                    (c_pt.x - nx - dx, c_pt.y - ny - dy),
                    (c_pt.x + nx - dx, c_pt.y + ny - dy),
                    (c_pt.x + nx + dx, c_pt.y + ny + dy),
                    (c_pt.x - nx + dx, c_pt.y - ny + dy),
                ])
                layers["crosswalks"].append((stripe, {"lv": 0}, 14, 14))
                cw_count += 1
        # Directional arrow mid-segment
        if ls.length >= 0.0007 and arrow_count < 1600:
            mp = ls.interpolate(0.5, normalized=True)
            mp2 = ls.interpolate(0.56, normalized=True)
            brg = (math.degrees(math.atan2(mp2.x - mp.x, mp2.y - mp.y)) + 360.0) % 360.0
            layers["lane_arrows"].append((mp, {"ak": "s", "rot": round(brg, 1), "lv": 0, "t": tier}, 14, 14))
            arrow_count += 1

    # 6. Coastal palms / park trees (strictly inside green polygons, off roads!)
    rng = random.Random(42)
    tree_feats = []
    for gp in green_polys_for_trees:
        b = gp.bounds
        tries = min(40, max(4, int(poly_area_m2(gp) / 1400.0)))
        for _ in range(tries):
            if len(tree_feats) >= 950:
                break
            tx = rng.uniform(b[0], b[2])
            ty = rng.uniform(b[1], b[3])
            tp = Point(tx, ty)
            if gp.contains(tp) and not overlaps_road(tp):
                h = round(rng.uniform(5.2, 10.5), 1)
                r_deg = 0.000028 + rng.uniform(0, 0.000018)
                ring = [[round(tx + math.cos(a) * r_deg, 5), round(ty + math.sin(a) * r_deg, 5)] for a in [i * math.pi / 4 for i in range(8)]]
                ring.append(ring[0])
                tree_feats.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [ring]}, "properties": {"h": h, "mh": 1.8, "c": rng.choice(["#2D6A4F", "#40916C", "#52B788"])}})
        if len(tree_feats) >= 950:
            break

    # 7. Night street lamps along major coastal & downtown boulevards
    lamps = []
    for ls in road_lines_for_lamps:
        if len(lamps) >= 360:
            break
        steps = max(1, int(ls.length / 0.0009))
        for k in range(steps):
            pt = ls.interpolate((k + 0.5) / steps, normalized=True)
            lamps.append({"lat": round(pt.y, 5), "lng": round(pt.x, 5)})
            if len(lamps) >= 360:
                break

    # 8. Encode MBTiles (z11..z14)
    mbtiles_path = os.path.join(OUT_DIR, "tiles.mbtiles")
    if os.path.exists(mbtiles_path):
        os.remove(mbtiles_path)
    con = sqlite3.connect(mbtiles_path)
    con.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    con.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    con.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")

    def proj_mvt(g, lon_w, my_s, span_lon, span_my):
        def p(pt):
            return ((pt[0] - lon_w) / span_lon * EXTENT, (merc_y(pt[1]) - my_s) / span_my * EXTENT)
        gt = g.geom_type
        if gt == "Point":
            return {"type": "Point", "coordinates": p((g.x, g.y))}
        if gt == "LineString":
            pts = [p(c) for c in g.coords]
            return {"type": "LineString", "coordinates": pts} if len(pts) >= 2 else None
        if gt == "MultiLineString":
            lines = [[p(c) for c in ls.coords] for ls in g.geoms if len(ls.coords) >= 2]
            return {"type": "MultiLineString", "coordinates": lines} if lines else None
        if gt == "Polygon":
            ext = [p(c) for c in g.exterior.coords]
            if len(ext) < 4:
                return None
            ints = [[p(c) for c in r.coords] for r in g.interiors if len(r.coords) >= 4]
            return {"type": "Polygon", "coordinates": [ext, *ints]}
        if gt == "MultiPolygon":
            polys = []
            for poly in g.geoms:
                ext = [p(c) for c in poly.exterior.coords]
                if len(ext) < 4:
                    continue
                ints = [[p(c) for c in r.coords] for r in poly.interiors if len(r.coords) >= 4]
                polys.append([ext, *ints])
            return {"type": "MultiPolygon", "coordinates": polys} if polys else None
        if gt == "GeometryCollection":
            for sub in g.geoms:
                res = proj_mvt(sub, lon_w, my_s, span_lon, span_my)
                if res:
                    return res
        return None

    rows = []
    for z in range(11, 15):
        x0, y0 = lnglat_to_tile(W, N, z)
        x1, y1 = lnglat_to_tile(E, S, z)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                lw, ls_b, le, ln_b = tile_bounds_lnglat(z, x, y)
                my_s, my_n = merc_y(ls_b), merc_y(ln_b)
                pad_x = (le - lw) * 0.03
                pad_y = (ln_b - ls_b) * 0.03
                clip = box(lw - pad_x, ls_b - pad_y, le + pad_x, ln_b + pad_y)
                ml = []
                for lname, items in layers.items():
                    feats = []
                    for geom, props, mz, xz in items:
                        if z < mz or z > xz:
                            continue
                        gb = geom.bounds
                        if gb[2] < lw - pad_x or gb[0] > le + pad_x or gb[3] < ls_b - pad_y or gb[1] > ln_b + pad_y:
                            continue
                        try:
                            cg = geom if geom.geom_type == "Point" else geom.intersection(clip)
                            if cg.is_empty:
                                continue
                            mg = proj_mvt(cg, lw, my_s, le - lw, my_n - my_s)
                            if mg:
                                feats.append({"geometry": mg, "properties": props})
                        except Exception:
                            continue
                    if feats:
                        ml.append({"name": lname, "features": feats})
                if ml:
                    raw = mapbox_vector_tile.encode(ml, default_options={"extents": EXTENT, "quantize_bounds": None})
                    rows.append((z, x, (1 << z) - 1 - y, gzip.compress(raw, compresslevel=9)))

    con.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", rows)
    con.executemany("INSERT INTO metadata VALUES (?, ?)", [
        ("name", "Sihanoukville"), ("format", "pbf"), ("type", "overlay"),
        ("minzoom", "11"), ("maxzoom", "14"), ("bounds", f"{W},{S},{E},{N}"),
    ])
    con.commit()
    con.execute("VACUUM")
    con.close()

    # 9. Build real offline A* routing_graph.bin (TNRG v1)
    key_to_id: dict = {}
    nodes: list = []
    adj: list = []
    streets = [""]
    street_to_idx = {"": 0}
    for ls, tier, ow, nm in road_lines_for_graph:
        si = street_to_idx.get(nm)
        if si is None:
            si = len(streets)
            streets.append(nm)
            street_to_idx[nm] = si
        prev = -1
        for x, y in ls.coords:
            k = (round(y * 100_000), round(x * 100_000))
            nid = key_to_id.get(k)
            if nid is None:
                nid = len(nodes)
                key_to_id[k] = nid
                nodes.append((y, x))
                adj.append([])
            if prev != -1 and prev != nid:
                w = dist_m(nodes[prev][0], nodes[prev][1], nodes[nid][0], nodes[nid][1])
                adj[prev].append((nid, w, si))
                if ow != 1:
                    adj[nid].append((prev, w, si))
            prev = nid

    with open(os.path.join(OUT_DIR, "routing_graph.bin"), "wb") as f:
        f.write(struct.pack(">II", 0x544E5247, 1))
        f.write(struct.pack(">I", len(streets)))
        for s_name in streets:
            b = s_name.encode("utf-8")
            f.write(struct.pack(">H", len(b)))
            f.write(b)
        f.write(struct.pack(">I", len(nodes)))
        for lat, lng in nodes:
            f.write(struct.pack(">ff", lat, lng))
        for edges in adj:
            ed = edges[:32000]
            f.write(struct.pack(">H", len(ed)))
            for to_id, w, s_idx in ed:
                f.write(struct.pack(">IfI", to_id, w, s_idx))

    # 10. Save all companion assets (landing right at Golden Lions / Ochheuteal Beach!)
    manifest = {
        "id": "sihanoukville",
        "name": "Sihanoukville",
        "nameKm": "ព្រះសីហនុ",
        "bounds": {"south": S, "west": W, "north": N, "east": E},
        "defaultCenter": {"lat": 10.6085, "lng": 103.5110, "zoom": 15.1, "tilt": 58.0, "bearing": -28.0},
        "spots": [
            {"id": 3001, "name": "Golden Lions", "nameKm": "រង្វង់មូលតោពីរ", "lat": 10.6085, "lng": 103.5110, "zoom": 16.0, "tilt": 58.0, "bearing": -28.0},
            {"id": 3002, "name": "Ochheuteal Beach", "nameKm": "ឆ្នេរអូឈើទាល", "lat": 10.6025, "lng": 103.5130, "zoom": 15.6, "tilt": 56.0, "bearing": -35.0},
            {"id": 3003, "name": "Independence Beach", "nameKm": "ឆ្នេរឯករាជ្យ", "lat": 10.6200, "lng": 103.4925, "zoom": 15.6, "tilt": 56.0, "bearing": 25.0},
            {"id": 3004, "name": "Victory Hill", "nameKm": "ភ្នំជ័យជម្នះ", "lat": 10.6285, "lng": 103.5020, "zoom": 15.6, "tilt": 56.0, "bearing": -15.0},
        ],
    }
    json.dump(manifest, open(os.path.join(OUT_DIR, "manifest.json"), "w", encoding="utf-8"), ensure_ascii=False)
    json.dump(pois, open(os.path.join(OUT_DIR, "pois.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(search_idx, open(os.path.join(OUT_DIR, "search_index.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(street_labels, open(os.path.join(OUT_DIR, "street_labels.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(road_signs, open(os.path.join(OUT_DIR, "road_signs.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": tree_feats}, open(os.path.join(OUT_DIR, "trees_3d.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": beach_features}, open(os.path.join(OUT_DIR, "city_details.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"trafficSignals": traffic_signals, "streetLamps": lamps}, open(os.path.join(OUT_DIR, "world_env.json"), "w", encoding="utf-8"), separators=(",", ":"))

    mb_tiles = os.path.getsize(mbtiles_path) / 1048576
    mb_rg = os.path.getsize(os.path.join(OUT_DIR, "routing_graph.bin")) / 1048576
    print(f"[DONE] Sihanoukville PP-grade in {time.time() - t0:.1f}s!")
    print(f"  tiles.mbtiles: {mb_tiles:.2f} MB ({len(rows)} tiles)")
    print(f"  routing_graph.bin: {mb_rg:.2f} MB ({len(nodes):,} nodes)")
    print(f"  buildings: {bldg_count:,} | crosswalks: {cw_count} | arrows: {arrow_count} | trees: {len(tree_feats)} | lamps: {len(lamps)} | signals: {len(traffic_signals)} | POIs: {len(pois)}")


if __name__ == "__main__":
    main()
