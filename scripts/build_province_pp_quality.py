"""Reusable Phnom Penh-grade 3D city pack builder following AGENTS.md `/learn` standard.

Upgrades Sihanoukville, Battambang, Kampot, Kep, and Kampong Speu with:
  - Overture Maps buildings (road-cleared via STRtree, multi-part podium+tower+crown heights)
  - Overture Maps `land_cover` green polygons (forest/grass/shrub/crop -> zero bare white ground!)
  - Off-road 3D trees (`trees_3d.geojson`, up to 1,200/city!)
  - Exact Phnom Penh MBTiles schema (`roads` t/ow/ln/sf/n, `bridge_l1`, junction-cleared `lane_lines`,
    `crosswalks`, `lane_arrows`, `walkways`, `water_polys`, `water_lines`, `green`, `buildings`)
  - Real `natural=coastline` ocean sea polygon for coastal cities (Sihanoukville, Kep)
  - Exact `road_signs.json` objects, `world_env.json` lamps `[lat,lng,1,deg]` & signals, `routing_graph.bin` (TNRG v1)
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

SCRATCH = r"C:\Users\MSI\.gemini\antigravity\brain\5e0d8dbc-4e07-41fe-88d1-416fcd51ee7d\scratch"
ASSETS_MAPS = os.path.join("app", "src", "main", "assets", "maps")
EXTENT = 4096

SHARD_B_SOUTH = "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=buildings/type=building/part-00343-de92cdc5-2b9f-5cb0-aea7-62e9c69ea8f2-c000.zstd.parquet"
SHARD_B_BB    = "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=buildings/type=building/part-00360-12ef64eb-774c-5647-ae58-26c31293024e-c000.zstd.parquet"
SHARD_B_KPS   = "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=buildings/type=building/part-00361-b4cd14e2-fed8-5e09-977b-41ad970ab10d-c000.zstd.parquet"
SHARDS_LC = [
    "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=base/type=land_cover/part-00085-8c1afc2e-b2cd-57df-a79c-4e5c3ee6ad3a-c000.zstd.parquet",
    "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=base/type=land_cover/part-00086-8bcb04fb-4285-5bed-b90a-5bd14b833083-c000.zstd.parquet",
]

OVERPASS_URLS = (
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
)
HEADERS = {"User-Agent": "TovNaTravelApp/1.0 (Cambodia 3D city builder)"}

POI_CAT_MAP = {
    "restaurant": "food", "fast_food": "food", "food_court": "food", "cafe": "cafe",
    "hotel": "hotel", "guest_house": "hotel", "hostel": "hotel", "motel": "hotel", "resort": "hotel",
    "fuel": "gas", "atm": "atm", "bank": "atm", "pharmacy": "pharmacy",
    "hospital": "hospital", "clinic": "hospital", "doctors": "hospital",
    "marketplace": "market", "supermarket": "market", "convenience": "market", "mall": "market",
    "place_of_worship": "temple", "attraction": "attraction", "museum": "attraction",
    "viewpoint": "attraction", "bus_station": "transit", "ferry_terminal": "transit", "police": "police",
}

CITIES = [
    {
        "id": "sihanoukville", "name": "Sihanoukville", "nameKm": "ព្រះសីហនុ",
        "bbox": (10.57, 103.47, 10.68, 103.59),
        "center": (10.6085, 103.5110, 15.1, 58.0, -28.0),
        "shard_b": SHARD_B_SOUTH, "sea_pt": (10.59, 103.48),
        "hubs": [(10.6085, 103.5110, 950.0, 110.0), (10.6250, 103.5050, 850.0, 85.0), (10.6190, 103.4940, 700.0, 72.0), (10.5940, 103.5240, 800.0, 78.0)],
        "spots": [
            {"id": 3001, "name": "Golden Lions", "nameKm": "រង្វង់មូលតោពីរ", "lat": 10.6085, "lng": 103.5110, "zoom": 16.0, "tilt": 58.0, "bearing": -28.0},
            {"id": 3002, "name": "Ochheuteal Beach", "nameKm": "ឆ្នេរអូឈើទាល", "lat": 10.6025, "lng": 103.5130, "zoom": 15.6, "tilt": 56.0, "bearing": -35.0},
            {"id": 3003, "name": "Independence Beach", "nameKm": "ឆ្នេរឯករាជ្យ", "lat": 10.6200, "lng": 103.4925, "zoom": 15.6, "tilt": 56.0, "bearing": 25.0},
            {"id": 3004, "name": "Victory Hill", "nameKm": "ភ្នំជ័យជម្នះ", "lat": 10.6285, "lng": 103.5020, "zoom": 15.6, "tilt": 56.0, "bearing": -15.0},
        ],
        "max_trees": 1150,
    },
    {
        "id": "battambang", "name": "Battambang", "nameKm": "បាត់ដំបង",
        "bbox": (13.04, 103.14, 13.16, 103.26),
        "center": (13.0957, 103.2022, 15.4, 54.0, -22.0),
        "shard_b": SHARD_B_BB, "sea_pt": None,
        "hubs": [(13.0957, 103.2022, 850.0, 28.0), (13.1020, 103.1960, 650.0, 22.0)],
        "spots": [
            {"id": 4001, "name": "Central Market", "nameKm": "ផ្សារណាត់", "lat": 13.0998, "lng": 103.1995, "zoom": 16.0, "tilt": 56.0, "bearing": -20.0},
            {"id": 4002, "name": "Lok Ta Dambang", "nameKm": "លោកតាដំបងក្រញូង", "lat": 13.0933, "lng": 103.2116, "zoom": 15.8, "tilt": 54.0, "bearing": 15.0},
            {"id": 4003, "name": "Sangker River", "nameKm": "ស្ទឹងសង្កែ", "lat": 13.0965, "lng": 103.2025, "zoom": 15.6, "tilt": 54.0, "bearing": -12.0},
        ],
        "max_trees": 900,
    },
    {
        "id": "kampot", "name": "Kampot", "nameKm": "កំពត",
        "bbox": (10.55, 104.12, 10.66, 104.23),
        "center": (10.6104, 104.1814, 15.3, 54.0, -18.0),
        "shard_b": SHARD_B_SOUTH, "sea_pt": None,
        "hubs": [(10.6104, 104.1814, 700.0, 24.0), (10.6060, 104.1780, 600.0, 22.0)],
        "spots": [
            {"id": 5001, "name": "Durian Roundabout", "nameKm": "រង្វង់មូលធូរេន", "lat": 10.6096, "lng": 104.1820, "zoom": 16.0, "tilt": 56.0, "bearing": -20.0},
            {"id": 5002, "name": "Old Bridge", "nameKm": "ស្ពានចាស់", "lat": 10.6114, "lng": 104.1753, "zoom": 15.8, "tilt": 54.0, "bearing": 15.0},
        ],
        "max_trees": 900,
    },
    {
        "id": "kep", "name": "Kep", "nameKm": "កែប",
        "bbox": (10.44, 104.26, 10.53, 104.36),
        "center": (10.4833, 104.3030, 14.9, 54.0, -24.0),
        "shard_b": SHARD_B_SOUTH, "sea_pt": (10.46, 104.28),
        "hubs": [(10.4833, 104.2980, 650.0, 18.0)],
        "spots": [
            {"id": 6001, "name": "Kep Beach", "nameKm": "ឆ្នេរកែប", "lat": 10.4830, "lng": 104.2972, "zoom": 15.6, "tilt": 54.0, "bearing": -25.0},
            {"id": 6002, "name": "Crab Market", "nameKm": "ផ្សារក្តាម", "lat": 10.4910, "lng": 104.2896, "zoom": 15.8, "tilt": 54.0, "bearing": -15.0},
        ],
        "max_trees": 950,
    },
    {
        "id": "kampong_speu", "name": "Kampong Speu", "nameKm": "កំពង់ស្ពឺ",
        "bbox": (11.40, 104.44, 11.54, 104.60),
        "center": (11.4533, 104.5209, 15.2, 54.0, -18.0),
        "shard_b": SHARD_B_KPS, "sea_pt": None,
        "hubs": [(11.4533, 104.5209, 750.0, 22.0)],
        "spots": [
            {"id": 7001, "name": "Chbar Mon", "nameKm": "ច្បារមន", "lat": 11.4533, "lng": 104.5209, "zoom": 15.5, "tilt": 54.0, "bearing": -18.0},
            {"id": 7002, "name": "E4 Expressway", "nameKm": "ផ្លូវល្បឿនលឿន E4", "lat": 11.4835, "lng": 104.5220, "zoom": 14.8, "tilt": 52.0, "bearing": 10.0},
        ],
        "max_trees": 800,
    },
]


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
    dx = (lng2 - lng1) * 111_320.0 * math.cos(math.radians((lat1 + lat2) * 0.5))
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
                    print(f"  [OSM] {label}: {len(els)} elems ({time.time()-t0:.1f}s)")
                    return els
                print(f"  [OSM] {label} HTTP {r.status_code}")
            except Exception as e:
                print(f"  [OSM] {label} err: {e}")
        time.sleep(3 * (attempt + 1))
    raise RuntimeError(f"Overpass failed: {label}")


def fetch_duckdb_parquet(con, url_or_list, bbox, out_path: str, cols_sql: str):
    if os.path.exists(out_path) and os.path.getsize(out_path) > 1000:
        return out_path
    s, w, n, e = bbox
    src = f"read_parquet({url_or_list!r})" if isinstance(url_or_list, list) else f"read_parquet('{url_or_list}')"
    con.execute(f"""
        COPY (
            SELECT {cols_sql}
            FROM {src}
            WHERE bbox.xmin <= {e} AND bbox.xmax >= {w}
              AND bbox.ymin <= {n} AND bbox.ymax >= {s}
        ) TO '{out_path.replace(os.sep, "/")}' (FORMAT PARQUET, COMPRESSION ZSTD);
    """)
    return out_path


def scale_poly(poly: Polygon, factor: float) -> Polygon | None:
    try:
        c = poly.centroid
        p = Polygon([(c.x + (x - c.x) * factor, c.y + (y - c.y) * factor) for x, y in poly.exterior.coords]).buffer(0)
        return None if p.is_empty or p.geom_type != "Polygon" else p
    except Exception:
        return None


def poly_area_m2(poly: Polygon) -> float:
    b = poly.bounds
    lat_m = (b[1] + b[3]) * 0.5
    return (b[2] - b[0]) * 111_320.0 * math.cos(math.radians(lat_m)) * (b[3] - b[1]) * 110_540.0 * 0.72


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


def build_sea_polygons(coast_lines: list[LineString], bbox_poly: Polygon, sea_point: tuple[float, float] | None) -> list[Polygon]:
    if not coast_lines or sea_point is None:
        return []
    try:
        sp = Point(sea_point[1], sea_point[0])
        faces = list(polygonize(unary_union([bbox_poly.boundary, *coast_lines])))
        sea = [f for f in faces if f.contains(sp)]
        for f in faces:
            if f not in sea and f.area > 0.0005:
                rp = f.representative_point()
                if rp.x < sea_point[1] + 0.012 and rp.y < sea_point[0] + 0.018:
                    sea.append(f)
        return sea
    except Exception as e:
        print("  [SEA] err:", e)
        return []


def build_city(cfg: dict, con):
    t0 = time.time()
    cid = cfg["id"]
    s, w, n, e = cfg["bbox"]
    pad = 0.03 if cfg["sea_pt"] else 0.0
    out_dir = os.path.join(ASSETS_MAPS, cid)
    os.makedirs(out_dir, exist_ok=True)
    print(f"\n=== BUILDING {cid.upper()} ===")

    # 1. Fetch Overture buildings & land_cover parquets (cached in scratch!)
    b_pq = os.path.join(SCRATCH, f"{cid[:3]}_overture_buildings.parquet")
    if cid == "sihanoukville" and os.path.exists(os.path.join(SCRATCH, "shv_overture_buildings.parquet")):
        b_pq = os.path.join(SCRATCH, "shv_overture_buildings.parquet")
    else:
        fetch_duckdb_parquet(con, cfg["shard_b"], cfg["bbox"], b_pq, "id, names.primary AS name, class, height, num_floors, geometry AS geom_wkb")
    lc_pq = os.path.join(SCRATCH, f"{cid[:3]}_overture_lc.parquet")
    fetch_duckdb_parquet(con, SHARDS_LC, (s - pad, w - pad, n + pad, e + pad), lc_pq, "subtype, geometry AS geom_wkb")

    # 2. Fetch OSM vector network, coastline, parks, signals, POIs
    els = overpass(
        f'[out:json][timeout:90];('
        f'way["highway"]({s},{w},{n},{e});'
        f'node["highway"~"^(traffic_signals|stop)$"]({s},{w},{n},{e});'
        f'node["maxspeed"]({s},{w},{n},{e});'
        f'way["natural"~"^(water|coastline|wood|scrub|beach|sand)$"]({s-pad},{w-pad},{n+pad},{e+pad});'
        f'way["waterway"~"^(river|canal|stream)$"]({s},{w},{n},{e});'
        f'way["leisure"~"^(park|garden|pitch|recreation_ground)$"]({s},{w},{n},{e});'
        f'way["landuse"~"^(forest|grass|meadow|farmland|orchard)$"]({s},{w},{n},{e});'
        f'way["building"]({s},{w},{n},{e});'
        f'nwr["amenity"~"^(restaurant|cafe|fast_food|food_court|bank|atm|fuel|pharmacy|hospital|clinic|doctors|marketplace|bus_station|ferry_terminal|police|place_of_worship)$"]({s},{w},{n},{e});'
        f'nwr["tourism"~"^(hotel|guest_house|hostel|motel|resort|attraction|museum|viewpoint)$"]({s},{w},{n},{e});'
        f'nwr["shop"~"^(supermarket|convenience|mall|department_store)$"]({s},{w},{n},{e});'
        f');out center geom;',
        cid,
    )

    layers: dict[str, list] = defaultdict(list)
    coast_lines: list[LineString] = []
    road_buffers = []
    road_node_counts: Counter = Counter()
    road_lines_graph = []
    road_lines_lamps = []
    green_polys_trees: list[Polygon] = []
    beach_features = []
    pois = []
    street_labels = []
    seen_cells = set()
    traffic_signals = []
    road_signs = []
    osm_buildings = []
    search_idx = []
    bbox_poly = box(w - pad, s - pad, e + pad, n + pad)
    city_clip = box(w, s, e, n)

    for el in els:
        et = el.get("type")
        tags = el.get("tags", {})
        if et == "node":
            lat, lng = el["lat"], el["lon"]
            hw_n = tags.get("highway")
            if hw_n == "traffic_signals":
                traffic_signals.append({"lat": round(lat, 5), "lng": round(lng, 5), "hlat": round(lat, 5), "hlng": round(lng, 5), "alat": round(lat, 5), "alng": round(lng, 5), "alen": 2.4, "aang": 0.0})
                road_signs.append({"k": "signal", "lat": round(lat, 5), "lng": round(lng, 5)})
            elif hw_n == "stop":
                road_signs.append({"k": "stop", "lat": round(lat, 5), "lng": round(lng, 5)})
            if "maxspeed" in tags:
                ms = "".join(ch for ch in str(tags["maxspeed"]) if ch.isdigit())
                if ms:
                    road_signs.append({"k": "speed", "lat": round(lat, 5), "lng": round(lng, 5), "v": int(ms)})
        else:
            pts = [(p["lon"], p["lat"]) for p in el.get("geometry", []) if "lon" in p and "lat" in p]
            nat = tags.get("natural", "")
            if nat == "coastline" and len(pts) >= 2:
                coast_lines.append(LineString(pts))
                continue
            if "highway" in tags and len(pts) >= 2:
                hw = tags["highway"]
                ls = LineString(pts)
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
                    for x, y in ls.coords:
                        road_node_counts[(round(x, 5), round(y, 5))] += 1
                    road_lines_graph.append((ls, tier, ow, nm))
                    if tier <= 2:
                        road_lines_lamps.append(ls)
                    road_buffers.append(ls.buffer(0.000095 if tier == 1 else (0.000072 if tier == 2 else 0.000048)))
                    props = {"t": tier, "ow": ow, "ln": ln}
                    if nm: props["n"] = nm
                    if sf: props["sf"] = sf
                    if is_br:
                        br_p = {"t": tier, "ow": ow, "ln": ln, "lv": 1}
                        layers["bridge_l1"].append((ls, br_p, 11, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2:
                            layers["lane_lines"].append((tr, br_p, 14, 14))
                    else:
                        layers["roads"].append((ls, props, 11 if tier <= 2 else 12, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2:
                            layers["lane_lines"].append((tr, {"t": tier, "ow": ow, "ln": ln, "lv": 0}, 14, 14))
                    if nm:
                        mid = ls.interpolate(0.5, normalized=True)
                        cell = (round(mid.y * 380), round(mid.x * 380), nm)
                        if cell not in seen_cells:
                            seen_cells.add(cell)
                            street_labels.append([tier, round(mid.y, 5), round(mid.x, 5), nm])
            elif tags.get("waterway") in ("river", "canal") and len(pts) >= 2:
                layers["water_lines"].append((LineString(pts), {"w": tags["waterway"]}, 11, 14))
            elif nat == "water" and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty:
                    layers["water_polys"].append((poly, {"k": tags.get("water", "water")}, 11, 14))
            elif (nat in ("wood", "scrub", "beach", "sand") or tags.get("leisure") in ("park", "garden", "pitch", "recreation_ground") or tags.get("landuse") in ("forest", "grass", "meadow", "farmland", "orchard")) and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty:
                    kind = nat or tags.get("leisure") or tags.get("landuse") or "park"
                    layers["green"].append((poly, {"k": kind, "n": (tags.get("name:en") or tags.get("name") or "")[:36]}, 11, 14))
                    if kind in ("beach", "sand") and poly.geom_type == "Polygon":
                        beach_features.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [[[round(x, 5), round(y, 5)] for x, y in poly.exterior.coords]]}, "properties": {"k": "sand"}})
                    elif kind in ("wood", "forest", "park", "garden", "scrub") and poly.geom_type == "Polygon":
                        green_polys_trees.append(poly)
            elif "building" in tags and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty and poly.geom_type == "Polygon":
                    osm_buildings.append((f"o{el['id']}", poly, tags.get("building", ""), tags.get("height"), tags.get("building:levels"), (tags.get("name:en") or tags.get("name") or "").strip()[:48]))

        raw_cat = tags.get("amenity") or tags.get("tourism") or tags.get("shop")
        if raw_cat in POI_CAT_MAP:
            lat = el.get("lat") or el.get("center", {}).get("lat")
            lng = el.get("lon") or el.get("center", {}).get("lon")
            nm = (tags.get("name:en") or tags.get("name") or tags.get("brand") or "").strip()
            if lat and lng and nm:
                rec = {"id": f"{et[0]}{el['id']}", "n": nm[:64], "c": POI_CAT_MAP[raw_cat], "lat": round(float(lat), 5), "lng": round(float(lng), 5)}
                if tags.get("name:km"): rec["nk"] = tags["name:km"][:64]
                if tags.get("opening_hours"): rec["oh"] = tags["opening_hours"][:48]
                if tags.get("phone") or tags.get("contact:phone"): rec["ph"] = (tags.get("phone") or tags.get("contact:phone"))[:32]
                pois.append(rec)

    # 3. Merge Overture `land_cover` green polygons (real forest, grass, shrub, crop — kills bare white ground!)
    lc_rows = con.execute(f"SELECT subtype, geom_wkb FROM read_parquet('{lc_pq.replace(os.sep, '/')}')").fetchall()
    lc_added = 0
    for subtype, gwkb in lc_rows:
        st = str(subtype or "").lower()
        if st not in ("forest", "tree", "shrub", "grass", "crop", "wetland"):
            continue
        try:
            g = wkb.loads(bytes(gwkb)).intersection(city_clip).buffer(0)
            if g.is_empty:
                continue
            polys = [g] if g.geom_type == "Polygon" else (list(g.geoms) if g.geom_type == "MultiPolygon" else [])
            for p in polys:
                if p.area < 0.000002:
                    continue
                k = "forest" if st in ("forest", "tree") else ("crop" if st == "crop" else "grass")
                layers["green"].append((p.simplify(0.00003, preserve_topology=True), {"k": k, "n": ""}, 11, 14))
                if st in ("forest", "tree", "shrub", "grass"):
                    green_polys_trees.append(p)
                lc_added += 1
        except Exception:
            continue
    print(f"  [LC] Added {lc_added} real Overture green land_cover polygons")

    # 4. Sea polygons (Gulf of Thailand!)
    sea_polys = build_sea_polygons(coast_lines, bbox_poly, cfg["sea_pt"])
    for spoly in sea_polys:
        layers["water_polys"].append((spoly, {"k": "sea"}, 11, 14))
    if sea_polys:
        print(f"  [SEA] {len(sea_polys)} ocean sea polygon(s)")

    # 5. Road STRtree + Overture buildings with multi-part skyline heights
    road_tree = STRtree(road_buffers) if road_buffers else None

    def overlaps_road(geom_pt: Point) -> bool:
        if road_tree is None:
            return False
        idxs = road_tree.query(geom_pt)
        return any(road_buffers[i].contains(geom_pt) for i in idxs)

    b_rows = con.execute(f"SELECT id, name, class, height, num_floors, geom_wkb FROM read_parquet('{b_pq.replace(os.sep, '/')}')").fetchall()
    seen_c = set()
    bldg_cnt = 0
    dropped = 0
    arch_cnt: Counter = Counter()

    def add_bldg(bid: str, poly: Polygon, raw_cls: str, h_raw, fl_raw, name: str):
        nonlocal bldg_cnt, dropped
        c = poly.centroid
        if overlaps_road(c):
            dropped += 1
            return
        ck = (round(c.x, 5), round(c.y, 5))
        if ck in seen_c:
            return
        seen_c.add(ck)
        area = poly_area_m2(poly)
        u = hash_u(bid)
        cls = (raw_cls or "").lower()
        try:
            rh = float(str(h_raw).lower().replace("m", "").strip()) if h_raw not in (None, "") else None
        except Exception:
            rh = None
        try:
            rfl = int(float(str(fl_raw).strip())) if fl_raw not in (None, "") else None
        except Exception:
            rfl = None

        if rh and rh > 0:
            h = max(3.6, min(145.0, rh))
            fl = rfl if rfl and rfl > 0 else max(1, int(round(h / 3.5)))
            arch = "temple" if cls in ("temple", "pagoda", "place_of_worship") else ("hotel" if h >= 18 else ("commercial" if cls in ("commercial", "office", "retail") else "house"))
            hs = "osm"
        elif cls in ("temple", "pagoda", "shrine", "place_of_worship") or "wat " in name.lower():
            arch, h, fl, hs = "temple", round(12.0 + u * 10.0, 1), 2, "est"
        else:
            sky = 0.0
            for hl, hn, rad, pk in cfg["hubs"]:
                d = dist_m(c.y, c.x, hl, hn)
                if d < rad:
                    sky = max(sky, pk * ((1.0 - d / rad) ** 1.35))
            if area >= 620.0 and sky >= 20.0:
                h = round(min(122.0, max(22.0, sky * (0.55 + 0.55 * u))), 1)
                arch, fl, hs = "hotel", max(6, int(round(h / 3.6))), "est"
            elif area >= 300.0 and sky >= 12.0:
                h = round(min(54.0, 13.0 + sky * (0.28 + 0.35 * u)), 1)
                arch, fl, hs = "apartment", max(4, int(round(h / 3.4))), "est"
            elif cls in ("commercial", "office", "retail", "supermarket", "hotel") or (area >= 220.0 and u > 0.55):
                h = round(min(36.0, 8.5 + u * 11.0 + sky * 0.14), 1)
                arch, fl, hs = "commercial", max(2, int(round(h / 3.5))), "est"
            elif area >= 80.0 and sky >= 8.0 and u > 0.38:
                fl = 2 + int(u * 3)
                arch, h, hs = "shophouse", round(fl * 3.4, 1), "est"
            elif cls in ("school", "university", "hospital", "civic", "government"):
                arch, h, fl, hs = "civic", round(9.5 + u * 6.0, 1), 3, "est"
            else:
                fl = 1 if (area < 65.0 and u < 0.55) else (2 if u < 0.85 else 3)
                arch, h, hs = "house", round(max(4.4, fl * 3.3 + u * 1.4), 1), "est"

        arch_cnt[arch] += 1
        bp = {"bid": bid, "k": arch, "fl": fl, "hs": hs, "n": name}
        if arch == "hotel" and h >= 22.0:
            ph = round(min(10.5, max(5.5, h * 0.22)), 1)
            layers["buildings"].append((poly, {**bp, "p": "base", "h": ph, "mh": 0.0}, 13, 14))
            tw = scale_poly(poly, 0.72)
            if tw:
                layers["buildings"].append((tw, {**bp, "p": "tower", "h": round(h - 2.4, 1), "mh": ph}, 13, 14))
                cr = scale_poly(poly, 0.44)
                if cr:
                    layers["buildings"].append((cr, {**bp, "p": "crown", "h": h, "mh": round(h - 2.4, 1)}, 13, 14))
        elif arch == "apartment" and h >= 16.0:
            layers["buildings"].append((poly, {**bp, "p": "body", "h": round(h - 2.6, 1), "mh": 0.0}, 13, 14))
            pt = scale_poly(poly, 0.60)
            if pt:
                layers["buildings"].append((pt, {**bp, "p": "crown", "h": h, "mh": round(h - 2.6, 1)}, 13, 14))
        else:
            layers["buildings"].append((poly, {**bp, "p": "body", "h": h, "mh": 0.0}, 13, 14))
        bldg_cnt += 1
        if name:
            search_idx.append({"bid": bid, "n": name, "k": arch, "h": h, "fl": fl, "hs": hs, "lat": round(c.y, 5), "lng": round(c.x, 5)})

    for bid, poly, cls, hr, flr, nm in osm_buildings:
        add_bldg(bid, poly, cls, hr, flr, nm)
    for oid, nm, cls, hr, flr, gwkb in b_rows:
        try:
            g = wkb.loads(bytes(gwkb))
            if g.geom_type == "MultiPolygon":
                g = max(g.geoms, key=lambda x: x.area)
            if g.geom_type == "Polygon" and not g.is_empty:
                add_bldg(f"v{str(oid)[:10]}", g.simplify(0.000008, preserve_topology=True), str(cls or ""), hr, flr, str(nm or "").strip()[:48])
        except Exception:
            continue
    print(f"  [BLDG] {bldg_cnt:,} road-cleared ({dropped} dropped) | {dict(arch_cnt)}")

    # 6. Crosswalks & arrows
    cw_cnt = arrow_cnt = 0
    for ls, tier, ow, nm in road_lines_graph:
        if tier > 2 or ls.length < 0.00025:
            continue
        for pt_raw, t_val in ((ls.coords[0], 0.08), (ls.coords[-1], 0.92)):
            if road_node_counts[(round(pt_raw[0], 5), round(pt_raw[1], 5))] >= 3 and cw_cnt < 900:
                c_pt = ls.interpolate(t_val, normalized=True)
                p_pr = ls.interpolate(max(0.0, t_val - 0.03), normalized=True)
                ang = math.atan2(c_pt.y - p_pr.y, c_pt.x - p_pr.x)
                nx, ny = -math.sin(ang) * 0.000045, math.cos(ang) * 0.000045
                dx, dy = math.cos(ang) * 0.00002, math.sin(ang) * 0.00002
                layers["crosswalks"].append((Polygon([(c_pt.x - nx - dx, c_pt.y - ny - dy), (c_pt.x + nx - dx, c_pt.y + ny - dy), (c_pt.x + nx + dx, c_pt.y + ny + dy), (c_pt.x - nx + dx, c_pt.y - ny + dy)]), {"lv": 0}, 14, 14))
                cw_cnt += 1
        if ls.length >= 0.0007 and arrow_cnt < 1600:
            mp = ls.interpolate(0.5, normalized=True)
            mp2 = ls.interpolate(0.56, normalized=True)
            brg = (math.degrees(math.atan2(mp2.x - mp.x, mp2.y - mp.y)) + 360.0) % 360.0
            layers["lane_arrows"].append((mp, {"ak": "s", "rot": round(brg, 1), "lv": 0, "t": tier}, 14, 14))
            arrow_cnt += 1

    # 7. Off-road trees strictly inside real green/land_cover polygons!
    rng = random.Random(42)
    tree_feats = []
    max_trees = cfg["max_trees"]
    rng.shuffle(green_polys_trees)
    for gp in green_polys_trees:
        if len(tree_feats) >= max_trees:
            break
        gb = gp.bounds
        tries = min(35, max(3, int(poly_area_m2(gp) / 2200.0)))
        for _ in range(tries):
            if len(tree_feats) >= max_trees:
                break
            tx, ty = rng.uniform(gb[0], gb[2]), rng.uniform(gb[1], gb[3])
            tp = Point(tx, ty)
            if gp.contains(tp) and not overlaps_road(tp):
                h = round(rng.uniform(5.2, 11.2), 1)
                rd = 0.000032 + rng.uniform(0, 0.000022)
                ring = [[round(tx + math.cos(a) * rd, 5), round(ty + math.sin(a) * rd, 5)] for a in [i * math.pi / 4 for i in range(8)]]
                ring.append(ring[0])
                tree_feats.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [ring]}, "properties": {"h": h, "mh": 1.6, "c": rng.choice(["#2D6A4F", "#40916C", "#52B788", "#386641"])}})

    # 8. Night street lamps (`[lat, lng, 1, bearingDeg]` exact PP schema!)
    lamps = []
    for ls in road_lines_lamps:
        if len(lamps) >= 360: break
        steps = max(1, int(ls.length / 0.0009))
        for k in range(steps):
            pt = ls.interpolate((k + 0.5) / steps, normalized=True)
            lamps.append([round(pt.y, 5), round(pt.x, 5), 1, 0.0])
            if len(lamps) >= 360: break

    # 9. Encode MBTiles (z11..z14)
    mbtiles_path = os.path.join(out_dir, "tiles.mbtiles")
    if os.path.exists(mbtiles_path):
        os.remove(mbtiles_path)
    db = sqlite3.connect(mbtiles_path)
    db.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    db.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    db.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")

    def proj_mvt(g, lw, my_s, span_lon, span_my):
        def p(pt): return ((pt[0] - lw) / span_lon * EXTENT, (merc_y(pt[1]) - my_s) / span_my * EXTENT)
        gt = g.geom_type
        if gt == "Point": return {"type": "Point", "coordinates": p((g.x, g.y))}
        if gt == "LineString":
            pts = [p(c) for c in g.coords]
            return {"type": "LineString", "coordinates": pts} if len(pts) >= 2 else None
        if gt == "MultiLineString":
            ls_list = [[p(c) for c in ls.coords] for ls in g.geoms if len(ls.coords) >= 2]
            return {"type": "MultiLineString", "coordinates": ls_list} if ls_list else None
        if gt == "Polygon":
            ext = [p(c) for c in g.exterior.coords]
            if len(ext) < 4: return None
            return {"type": "Polygon", "coordinates": [ext, *[[p(c) for c in r.coords] for r in g.interiors if len(r.coords) >= 4]]}
        if gt == "MultiPolygon":
            ps = []
            for poly in g.geoms:
                ext = [p(c) for c in poly.exterior.coords]
                if len(ext) >= 4:
                    ps.append([ext, *[[p(c) for c in r.coords] for r in poly.interiors if len(r.coords) >= 4]])
            return {"type": "MultiPolygon", "coordinates": ps} if ps else None
        if gt == "GeometryCollection":
            for sub in g.geoms:
                res = proj_mvt(sub, lw, my_s, span_lon, span_my)
                if res: return res
        return None

    rows = []
    for z in range(11, 15):
        x0, y0 = lnglat_to_tile(w, n, z)
        x1, y1 = lnglat_to_tile(e, s, z)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                lw, ls_b, le, ln_b = tile_bounds_lnglat(z, x, y)
                my_s, my_n = merc_y(ls_b), merc_y(ln_b)
                px, py = (le - lw) * 0.03, (ln_b - ls_b) * 0.03
                clip = box(lw - px, ls_b - py, le + px, ln_b + py)
                ml = []
                for lname, items in layers.items():
                    feats = []
                    for geom, props, mz, xz in items:
                        if z < mz or z > xz: continue
                        gb = geom.bounds
                        if gb[2] < lw - px or gb[0] > le + px or gb[3] < ls_b - py or gb[1] > ln_b + py: continue
                        try:
                            cg = geom if geom.geom_type == "Point" else geom.intersection(clip)
                            if cg.is_empty: continue
                            mg = proj_mvt(cg, lw, my_s, le - lw, my_n - my_s)
                            if mg: feats.append({"geometry": mg, "properties": props})
                        except Exception:
                            continue
                    if feats: ml.append({"name": lname, "features": feats})
                if ml:
                    raw = mapbox_vector_tile.encode(ml, default_options={"extents": EXTENT, "quantize_bounds": None})
                    rows.append((z, x, (1 << z) - 1 - y, gzip.compress(raw, compresslevel=9)))
    db.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", rows)
    db.executemany("INSERT INTO metadata VALUES (?, ?)", [("name", cfg["name"]), ("format", "pbf"), ("type", "overlay"), ("minzoom", "11"), ("maxzoom", "14"), ("bounds", f"{w},{s},{e},{n}")])
    db.commit(); db.execute("VACUUM"); db.close()

    # 10. Binary A* routing graph (`TNRG` v1)
    key_to_id: dict = {}; nodes: list = []; adj: list = []
    streets = [""]; s2i = {"": 0}
    for ls, tier, ow, nm in road_lines_graph:
        si = s2i.get(nm)
        if si is None: si = len(streets); streets.append(nm); s2i[nm] = si
        prev = -1
        for x, y in ls.coords:
            k = (round(y * 100_000), round(x * 100_000))
            nid = key_to_id.get(k)
            if nid is None: nid = len(nodes); key_to_id[k] = nid; nodes.append((y, x)); adj.append([])
            if prev != -1 and prev != nid:
                wt = dist_m(nodes[prev][0], nodes[prev][1], nodes[nid][0], nodes[nid][1])
                adj[prev].append((nid, wt, si))
                if ow != 1: adj[nid].append((prev, wt, si))
            prev = nid
    with open(os.path.join(out_dir, "routing_graph.bin"), "wb") as f:
        f.write(struct.pack(">II", 0x544E5247, 1))
        f.write(struct.pack(">I", len(streets)))
        for sn in streets:
            b = sn.encode("utf-8"); f.write(struct.pack(">H", len(b))); f.write(b)
        f.write(struct.pack(">I", len(nodes)))
        for lat, lng in nodes: f.write(struct.pack(">ff", lat, lng))
        for eds in adj:
            ed = eds[:32000]; f.write(struct.pack(">H", len(ed)))
            for to_id, wt, si in ed: f.write(struct.pack(">IfI", to_id, wt, si))

    # 11. Save companion files (exact PP schemas!)
    clat, clng, cz, ctilt, cbrg = cfg["center"]
    json.dump({"id": cid, "name": cfg["name"], "nameKm": cfg["nameKm"], "bounds": {"south": s, "west": w, "north": n, "east": e}, "defaultCenter": {"lat": clat, "lng": clng, "zoom": cz, "tilt": ctilt, "bearing": cbrg}, "spots": cfg["spots"]}, open(os.path.join(out_dir, "manifest.json"), "w", encoding="utf-8"), ensure_ascii=False)
    json.dump(pois, open(os.path.join(out_dir, "pois.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(search_idx, open(os.path.join(out_dir, "search_index.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(street_labels, open(os.path.join(out_dir, "street_labels.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(road_signs, open(os.path.join(out_dir, "road_signs.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": tree_feats}, open(os.path.join(out_dir, "trees_3d.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": beach_features}, open(os.path.join(out_dir, "city_details.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"rivers": [], "streetLamps": lamps, "trafficSignals": traffic_signals}, open(os.path.join(out_dir, "world_env.json"), "w", encoding="utf-8"), separators=(",", ":"))

    mb_t = os.path.getsize(mbtiles_path) / 1048576
    mb_r = os.path.getsize(os.path.join(out_dir, "routing_graph.bin")) / 1048576
    print(f"  [OK] {cid}: tiles={mb_t:.2f}MB ({len(rows)}), rg={mb_r:.2f}MB ({len(nodes):,} nodes), bldgs={bldg_cnt:,}, green={len(layers['green'])}, trees={len(tree_feats)}, pois={len(pois)} in {time.time()-t0:.1f}s")


def main():
    con = duckdb.connect()
    con.execute("INSTALL httpfs; LOAD httpfs; SET s3_region='us-west-2'; SET enable_progress_bar=false;")
    for cfg in CITIES:
        build_city(cfg, con)
    print("\n[ALL DONE] Upgraded all 5 provinces to Phnom Penh 3D quality!")


if __name__ == "__main__":
    main()
