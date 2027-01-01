"""Build Cambodia's 7 coastal islands to Phnom Penh 3D quality (AGENTS.md `/learn` rule).

Islands:
  1. Koh Rong           (koh_rong)
  2. Koh Rong Samloem   (koh_rong_samloem)
  3. Koh Sdach          (koh_sdach)
  4. Koh Tonsay         (koh_tonsay - Rabbit Island off Kep)
  5. Koh Ta Kiev        (koh_ta_kiev)
  6. Koh Thmei          (koh_thmei)
  7. Koh Kong Island    (koh_kong_island - Koh Kong Krau)

Ocean polygonizing handles closed OSM island coastline loops cleanly:
  land = polygonized closed coastline rings (validated against sea corners)
  sea  = padded_bbox.difference(land)
So islands NEVER flood underwater and sit inside a crisp Gulf of Thailand ocean!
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
from shapely.ops import linemerge, polygonize, substring, unary_union
from shapely.strtree import STRtree

SCRATCH = r"C:\Users\MSI\.gemini\antigravity\brain\5e0d8dbc-4e07-41fe-88d1-416fcd51ee7d\scratch"
CACHE_DIR = os.path.join(SCRATCH, "kh_islands")
ASSETS_MAPS = os.path.join("app", "src", "main", "assets", "maps")
EXTENT = 4096

SHARD_B_SOUTH = "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=buildings/type=building/part-00343-de92cdc5-2b9f-5cb0-aea7-62e9c69ea8f2-c000.zstd.parquet"
SHARDS_LC = [
    "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=base/type=land_cover/part-00085-8c1afc2e-b2cd-57df-a79c-4e5c3ee6ad3a-c000.zstd.parquet",
    "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=base/type=land_cover/part-00086-8bcb04fb-4285-5bed-b90a-5bd14b833083-c000.zstd.parquet",
]

OVERPASS_URLS = (
    "https://overpass.openstreetmap.fr/api/interpreter",
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
)
HEADERS = {"User-Agent": "TovNaTravelApp/1.0 (Cambodia 3D islands builder)"}

POI_CAT_MAP = {
    "restaurant": "food", "fast_food": "food", "food_court": "food", "cafe": "cafe", "bar": "food",
    "hotel": "hotel", "guest_house": "hotel", "hostel": "hotel", "motel": "hotel", "resort": "hotel",
    "chalet": "hotel", "camp_site": "hotel", "beach_resort": "hotel",
    "fuel": "gas", "atm": "atm", "bank": "atm", "pharmacy": "pharmacy",
    "hospital": "hospital", "clinic": "hospital", "doctors": "hospital",
    "marketplace": "market", "supermarket": "market", "convenience": "market", "mall": "market",
    "place_of_worship": "temple", "attraction": "attraction", "museum": "attraction",
    "viewpoint": "attraction", "beach": "attraction",
    "bus_station": "transit", "ferry_terminal": "transit", "police": "police",
}

ISLANDS = [
    # (id, name_en, name_km, name_zh, s, w, n, e, clat, clng, max_h, max_trees, spots)
    (
        "koh_rong", "Koh Rong", "កោះរ៉ុង", "高龙岛",
        10.65, 103.17, 10.79, 103.33, 10.7080, 103.2680, 14.0, 680,
        [
            {"id": 9101, "name": "Koh Touch Pier", "nameKm": "ផែកោះតូច", "lat": 10.6752, "lng": 103.2852, "zoom": 15.6, "tilt": 54.0, "bearing": -25.0},
            {"id": 9102, "name": "Long Set Beach", "nameKm": "ឆ្នេរឡុងសិត", "lat": 10.6928, "lng": 103.2998, "zoom": 15.3, "tilt": 52.0, "bearing": -35.0},
            {"id": 9103, "name": "Sok San Beach", "nameKm": "ឆ្នេរសុខសាន្ត", "lat": 10.7200, "lng": 103.2100, "zoom": 15.2, "tilt": 52.0, "bearing": 35.0},
        ],
    ),
    (
        "koh_rong_samloem", "Koh Rong Samloem", "កោះរ៉ុងសន្លឹម", "高龙撒冷岛",
        10.54, 103.25, 10.65, 103.36, 10.5920, 103.3110, 13.0, 620,
        [
            {"id": 9201, "name": "Saracen Bay", "nameKm": "ឈូងសមុទ្រសារ៉ាសេន", "lat": 10.5890, "lng": 103.3145, "zoom": 15.3, "tilt": 54.0, "bearing": -30.0},
            {"id": 9202, "name": "M'Pai Bay", "nameKm": "ភូមិម្ភៃបី", "lat": 10.6258, "lng": 103.3130, "zoom": 15.6, "tilt": 54.0, "bearing": -15.0},
            {"id": 9203, "name": "Lazy Beach", "nameKm": "ឆ្នេរឡេហ្ស៊ី", "lat": 10.5855, "lng": 103.2930, "zoom": 15.4, "tilt": 52.0, "bearing": 40.0},
        ],
    ),
    (
        "koh_sdach", "Koh Sdach", "កោះស្ដេច", "国公王岛",
        10.89, 103.00, 10.96, 103.08, 10.9235, 103.0410, 12.0, 420,
        [
            {"id": 9301, "name": "Koh Sdach Pier", "nameKm": "ផែកោះស្ដេច", "lat": 10.9228, "lng": 103.0455, "zoom": 15.8, "tilt": 54.0, "bearing": -20.0},
        ],
    ),
    (
        "koh_tonsay", "Koh Tonsay (Rabbit Island)", "កោះទន្សាយ", "兔子岛",
        10.41, 104.29, 10.46, 104.36, 10.4335, 104.3245, 9.5, 420,
        [
            {"id": 9401, "name": "Rabbit Island Beach", "nameKm": "ឆ្នេរកោះទន្សាយ", "lat": 10.4328, "lng": 104.3195, "zoom": 15.6, "tilt": 52.0, "bearing": 25.0},
        ],
    ),
    (
        "koh_ta_kiev", "Koh Ta Kiev", "កោះតាកៀវ", "高塔基岛",
        10.45, 103.54, 10.51, 103.60, 10.4835, 103.5700, 10.0, 480,
        [
            {"id": 9501, "name": "Long Beach", "nameKm": "ឆ្នេរវែង", "lat": 10.4785, "lng": 103.5625, "zoom": 15.4, "tilt": 52.0, "bearing": 30.0},
        ],
    ),
    (
        "koh_thmei", "Koh Thmei", "កោះថ្មី", "新岛",
        10.43, 103.65, 10.51, 103.72, 10.4680, 103.6880, 10.0, 520,
        [
            {"id": 9601, "name": "Koh Thmei Resort Beach", "nameKm": "ឆ្នេរកោះថ្មី", "lat": 10.4740, "lng": 103.6805, "zoom": 15.2, "tilt": 52.0, "bearing": 20.0},
        ],
    ),
    (
        "koh_kong_island", "Koh Kong Island", "កោះកុងក្រៅ", "外高公岛",
        11.20, 102.97, 11.45, 103.07, 11.3250, 103.0150, 10.0, 620,
        [
            {"id": 9701, "name": "Koh Kong Krau Beach", "nameKm": "ឆ្នេរកោះកុងក្រៅ", "lat": 11.3500, "lng": 103.0050, "zoom": 14.4, "tilt": 50.0, "bearing": 15.0},
        ],
    ),
]


def log(msg: str):
    print(msg, flush=True)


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


def dist_m(lat1, lng1, lat2, lng2):
    dy = (lat2 - lat1) * 110_540.0
    dx = (lng2 - lng1) * 111_320.0 * math.cos(math.radians((lat1 + lat2) * 0.5))
    return math.sqrt(dx * dx + dy * dy)


def hash_u(seed: str) -> float:
    return int.from_bytes(hashlib.md5(seed.encode("utf-8")).digest()[:4], "big") / 0xFFFFFFFF


def poly_area_m2(poly: Polygon) -> float:
    b = poly.bounds
    return (b[2] - b[0]) * 111_320.0 * math.cos(math.radians((b[1] + b[3]) * 0.5)) * (b[3] - b[1]) * 110_540.0 * 0.72


def trim_line(ls: LineString, trim_deg: float = 0.00008) -> LineString | None:
    if ls.length <= trim_deg * 2.4:
        return None
    try:
        t = substring(ls, trim_deg, ls.length - trim_deg)
        return t if t.geom_type == "LineString" and len(t.coords) >= 2 else None
    except Exception:
        return None


def overpass_with_retry(ql: str, label: str) -> list[dict]:
    for attempt in range(4):
        for url in OVERPASS_URLS:
            try:
                r = requests.post(url, data={"data": ql}, headers=HEADERS, timeout=110)
                if r.ok:
                    els = r.json().get("elements", [])
                    if els:
                        return els
                    log(f"  [OSM empty] {label} via {url}")
                else:
                    log(f"  [OSM HTTP {r.status_code}] {label} via {url}")
            except Exception as e:
                log(f"  [OSM retry] {label} via {url}: {str(e)[:120]}")
            time.sleep(2.5)
        time.sleep(3.0 * (attempt + 1))
    return []


def download_overture_islands(con):
    os.makedirs(CACHE_DIR, exist_ok=True)
    b_all = os.path.join(CACHE_DIR, "_islands_b.parquet")
    if not os.path.exists(b_all):
        t0 = time.time()
        ors = " OR ".join(
            f"(bbox.xmin <= {e} AND bbox.xmax >= {w} AND bbox.ymin <= {n} AND bbox.ymax >= {s})"
            for _, _, _, _, s, w, n, e, *_ in ISLANDS
        )
        log("[OV-B] Single scan of part-00343 for all 7 Cambodia islands...")
        con.execute(f"""
            COPY (
                SELECT names.primary AS name, id, class, height, num_floors,
                       bbox.xmin AS xmin, bbox.ymin AS ymin, bbox.xmax AS xmax, bbox.ymax AS ymax,
                       geometry AS geom_wkb
                FROM read_parquet('{SHARD_B_SOUTH}')
                WHERE {ors}
            ) TO '{b_all.replace(os.sep, "/")}' (FORMAT PARQUET, COMPRESSION ZSTD);
        """)
        log(f"  [OV-B] Saved {os.path.getsize(b_all)/1048576:.2f} MB in {time.time()-t0:.1f}s")

    lc_all = os.path.join(CACHE_DIR, "_islands_lc.parquet")
    if not os.path.exists(lc_all):
        t0 = time.time()
        ors = " OR ".join(
            f"(bbox.xmin <= {e+0.01} AND bbox.xmax >= {w-0.01} AND bbox.ymin <= {n+0.01} AND bbox.ymax >= {s-0.01})"
            for _, _, _, _, s, w, n, e, *_ in ISLANDS
        )
        log("[OV-LC] Single scan of land_cover shards for all 7 Cambodia islands...")
        con.execute(f"""
            COPY (
                SELECT subtype, bbox.xmin AS xmin, bbox.ymin AS ymin, bbox.xmax AS xmax, bbox.ymax AS ymax, geometry AS geom_wkb
                FROM read_parquet({SHARDS_LC!r})
                WHERE {ors}
            ) TO '{lc_all.replace(os.sep, "/")}' (FORMAT PARQUET, COMPRESSION ZSTD);
        """)
        log(f"  [OV-LC] Saved {os.path.getsize(lc_all)/1048576:.2f} MB in {time.time()-t0:.1f}s")


def fetch_island_osm(cid: str, s: float, w: float, n: float, e: float) -> list[dict]:
    os.makedirs(CACHE_DIR, exist_ok=True)
    cache_path = os.path.join(CACHE_DIR, f"{cid}_osm.json")
    if os.path.exists(cache_path) and os.path.getsize(cache_path) > 100:
        return json.load(open(cache_path, encoding="utf-8"))
    pad = 0.02
    ql = (
        f'[out:json][timeout:85];('
        f'way["natural"~"^(coastline|beach|sand|wood|scrub|water)$"]({s-pad},{w-pad},{n+pad},{e+pad});'
        f'way["highway"]({s},{w},{n},{e});'
        f'way["man_made"="pier"]({s},{w},{n},{e});'
        f'way["waterway"~"^(river|stream|canal)$"]({s},{w},{n},{e});'
        f'way["leisure"~"^(park|garden|pitch|recreation_ground|nature_reserve)$"]({s},{w},{n},{e});'
        f'way["landuse"~"^(forest|grass|meadow|farmland|orchard)$"]({s},{w},{n},{e});'
        f'way["building"]({s},{w},{n},{e});'
        f'nwr["amenity"~"^(restaurant|cafe|fast_food|bar|bank|atm|fuel|pharmacy|hospital|clinic|marketplace|ferry_terminal|police|place_of_worship)$"]({s},{w},{n},{e});'
        f'nwr["tourism"~"^(hotel|guest_house|hostel|resort|chalet|camp_site|beach_resort|attraction|museum|viewpoint)$"]({s},{w},{n},{e});'
        f'nwr["shop"~"^(supermarket|convenience|mall)$"]({s},{w},{n},{e});'
        f'node["natural"="beach"]({s},{w},{n},{e});'
        f');out center geom;'
    )
    els = overpass_with_retry(ql, cid)
    if els:
        json.dump(els, open(cache_path, "w", encoding="utf-8"))
    return els


def build_island_land_and_sea(coast_lines: list[LineString], padded_box: Polygon) -> tuple[list[Polygon], list[Polygon]]:
    """Return (land_polys, sea_polys) cleanly without flooding islands."""
    if not coast_lines:
        return [], []
    # 1. Try merging open coastline segments into closed island rings
    merged = linemerge(unary_union(coast_lines))
    rings = [merged] if merged.geom_type == "LineString" else (list(merged.geoms) if merged.geom_type == "MultiLineString" else [])
    land_polys = []
    open_lines = []
    for r in rings:
        coords = list(r.coords)
        if len(coords) >= 4 and (coords[0] == coords[-1] or Point(coords[0]).distance(Point(coords[-1])) < 0.0005):
            if coords[0] != coords[-1]:
                coords.append(coords[0])
            p = Polygon(coords).buffer(0)
            if not p.is_empty and p.area > 0.000001:
                if p.geom_type == "Polygon":
                    land_polys.append(p)
                elif p.geom_type == "MultiPolygon":
                    land_polys.extend(list(p.geoms))
        else:
            open_lines.append(r)

    # 2. If any open lines remain (e.g., clipped mainland coast), polygonize with padded box boundary
    if not land_polys and open_lines:
        try:
            faces = list(polygonize(unary_union([padded_box.boundary, *coast_lines])))
            corners = [
                Point(padded_box.bounds[0] + 0.002, padded_box.bounds[1] + 0.002),
                Point(padded_box.bounds[2] - 0.002, padded_box.bounds[1] + 0.002),
                Point(padded_box.bounds[0] + 0.002, padded_box.bounds[3] - 0.002),
                Point(padded_box.bounds[2] - 0.002, padded_box.bounds[3] - 0.002),
            ]
            sea_polys = [f for f in faces if any(f.contains(c) for c in corners)]
            land_polys = [f for f in faces if f not in sea_polys]
            return land_polys, sea_polys
        except Exception:
            pass

    if not land_polys:
        return [], []
    land_union = unary_union(land_polys).buffer(0)
    sea = padded_box.difference(land_union).buffer(0)
    sea_polys = [sea] if sea.geom_type == "Polygon" else (list(sea.geoms) if sea.geom_type == "MultiPolygon" else [])
    return land_polys, sea_polys


def build_one(row: tuple, con):
    t0 = time.time()
    cid, name_en, name_km, name_zh, s, w, n, e, clat, clng, max_h, max_trees, spots = row
    out_dir = os.path.join(ASSETS_MAPS, cid)
    os.makedirs(out_dir, exist_ok=True)
    pad = 0.025
    padded_box = box(w - pad, s - pad, e + pad, n + pad)
    city_clip = box(w, s, e, n)

    els = fetch_island_osm(cid, s, w, n, e)

    layers: dict[str, list] = defaultdict(list)
    coast_lines, road_buffers, road_lines_graph, road_lines_lamps = [], [], [], []
    road_node_counts: Counter = Counter()
    green_polys_trees, beach_features, pois, street_labels = [], [], [], []
    seen_cells = set()
    traffic_signals, road_signs, osm_buildings, search_idx = [], [], [], []

    for el in els:
        et, tags = el.get("type"), el.get("tags", {})
        if et == "node":
            lat, lng = el["lat"], el["lon"]
            if tags.get("natural") == "beach" and (tags.get("name:en") or tags.get("name")):
                pois.append({"id": f"n{el['id']}", "n": (tags.get("name:en") or tags.get("name"))[:64], "c": "attraction", "lat": round(lat, 5), "lng": round(lng, 5)})
        else:
            pts = [(p["lon"], p["lat"]) for p in el.get("geometry", []) if "lon" in p and "lat" in p]
            nat = tags.get("natural", "")
            if nat == "coastline" and len(pts) >= 2:
                coast_lines.append(LineString(pts))
                continue
            if tags.get("man_made") == "pier" and len(pts) >= 2:
                layers["walkways"].append((LineString(pts), {"k": "pier", "br": 1}, 11, 14))
                road_lines_graph.append((LineString(pts), 3, 0, (tags.get("name:en") or tags.get("name") or "Pier").strip()[:42]))
                continue
            if "highway" in tags and len(pts) >= 2:
                hw = tags["highway"]; ls = LineString(pts)
                if hw in ("footway", "path", "pedestrian", "steps", "cycleway"):
                    layers["walkways"].append((ls, {"k": hw, "br": 1 if tags.get("bridge") in ("yes", "viaduct") else 0}, 12, 14))
                    road_lines_graph.append((ls, 3, 0, (tags.get("name:en") or tags.get("name") or "").strip()[:42]))
                    continue
                if hw in ("motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link", "unclassified", "residential", "service", "track"):
                    tier = 1 if hw.startswith(("motorway", "trunk", "primary")) else (2 if hw.startswith(("secondary", "tertiary")) else 3)
                    ow = 1 if tags.get("oneway") in ("yes", "1", "true") else 0
                    ln_raw = str(tags.get("lanes", "")).strip()
                    ln = int(ln_raw) if ln_raw.isdigit() else (2 if tier <= 2 else 0)
                    is_br = tags.get("bridge") in ("yes", "viaduct")
                    sf = "dirt" if tags.get("surface") in ("unpaved", "dirt", "sand", "gravel", "earth", "ground") or hw == "track" else ""
                    nm = (tags.get("name:en") or tags.get("name") or "").strip()[:42]
                    for x, y in ls.coords: road_node_counts[(round(x, 5), round(y, 5))] += 1
                    road_lines_graph.append((ls, tier, ow, nm))
                    if tier <= 2: road_lines_lamps.append(ls)
                    road_buffers.append(ls.buffer(0.00008 if tier == 1 else (0.00006 if tier == 2 else 0.000042)))
                    props = {"t": tier, "ow": ow, "ln": ln}
                    if nm: props["n"] = nm
                    if sf: props["sf"] = sf
                    if is_br:
                        br_p = {"t": tier, "ow": ow, "ln": ln, "lv": 1}
                        layers["bridge_l1"].append((ls, br_p, 11, 14))
                    else:
                        layers["roads"].append((ls, props, 11, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2: layers["lane_lines"].append((tr, {"t": tier, "ow": ow, "ln": ln, "lv": 0}, 14, 14))
                    if nm:
                        mid = ls.interpolate(0.5, normalized=True)
                        cell = (round(mid.y * 380), round(mid.x * 380), nm)
                        if cell not in seen_cells:
                            seen_cells.add(cell); street_labels.append([tier, round(mid.y, 5), round(mid.x, 5), nm])
            elif tags.get("waterway") in ("river", "stream", "canal") and len(pts) >= 2:
                layers["water_lines"].append((LineString(pts), {"w": tags["waterway"]}, 12, 14))
            elif nat == "water" and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty: layers["water_polys"].append((poly, {"k": tags.get("water", "water")}, 11, 14))
            elif (nat in ("wood", "scrub", "beach", "sand") or tags.get("leisure") in ("park", "garden", "pitch", "recreation_ground", "nature_reserve") or tags.get("landuse") in ("forest", "grass", "meadow", "farmland", "orchard")) and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty:
                    kind = nat or tags.get("leisure") or tags.get("landuse") or "forest"
                    if kind in ("beach", "sand"):
                        if poly.geom_type == "Polygon":
                            beach_features.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [[[round(x, 5), round(y, 5)] for x, y in poly.exterior.coords]]}, "properties": {"k": "sand"}})
                    else:
                        layers["green"].append((poly, {"k": kind, "n": ""}, 11, 14))
                        if poly.geom_type == "Polygon":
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

    # Real ocean sea polygon + island lush green land base!
    land_polys, sea_polys = build_island_land_and_sea(coast_lines, padded_box)
    for lp in land_polys:
        layers["green"].insert(0, (lp.simplify(0.00003, preserve_topology=True), {"k": "forest", "n": ""}, 11, 14))
        green_polys_trees.append(lp)
    for sp in sea_polys:
        layers["water_polys"].insert(0, (sp.simplify(0.00003, preserve_topology=True), {"k": "sea"}, 11, 14))

    # Overture land_cover clipped to island bbox
    lc_all = os.path.join(CACHE_DIR, "_islands_lc.parquet").replace(os.sep, "/")
    for subtype, gwkb in con.execute(f"SELECT subtype, geom_wkb FROM read_parquet('{lc_all}') WHERE xmin <= {e} AND xmax >= {w} AND ymin <= {n} AND ymax >= {s}").fetchall():
        st = str(subtype or "").lower()
        if st not in ("forest", "tree", "shrub", "grass", "wetland"): continue
        try:
            g = wkb.loads(bytes(gwkb)).intersection(city_clip).buffer(0)
            if g.is_empty: continue
            ps = [g] if g.geom_type == "Polygon" else (list(g.geoms) if g.geom_type == "MultiPolygon" else [])
            for p in ps:
                if p.area < 0.000002: continue
                layers["green"].append((p.simplify(0.00003, preserve_topology=True), {"k": "forest" if st in ("forest", "tree") else "grass", "n": ""}, 11, 14))
                green_polys_trees.append(p)
        except Exception: continue

    # Keep trees and buildings off roads and OUT of the ocean!
    road_tree = STRtree(road_buffers) if road_buffers else None
    land_union = unary_union(land_polys).buffer(0) if land_polys else None
    def on_road(pt: Point) -> bool:
        if road_tree is None: return False
        return any(road_buffers[i].contains(pt) for i in road_tree.query(pt))
    def on_land(pt: Point) -> bool:
        return True if land_union is None else land_union.contains(pt)

    seen_c = set(); bldg_cnt = 0
    def add_b(bid, poly, cls, hr, flr, nm):
        nonlocal bldg_cnt
        c = poly.centroid
        if on_road(c) or not on_land(c): return
        ck = (round(c.x, 5), round(c.y, 5))
        if ck in seen_c: return
        seen_c.add(ck)
        area = poly_area_m2(poly); u = hash_u(bid); cl = (cls or "").lower()
        try: rh = float(str(hr).lower().replace("m", "").strip()) if hr not in (None, "") else None
        except Exception: rh = None
        if rh and rh > 0:
            h = round(max(3.2, min(max_h + 4.0, rh)), 1); fl = max(1, int(round(h / 3.3))); hs = "osm"
            arch = "temple" if cl in ("temple", "pagoda", "place_of_worship") else ("hotel" if area >= 140 else "house")
        elif cl in ("temple", "pagoda", "shrine", "place_of_worship") or "wat " in nm.lower():
            arch, h, fl, hs = "temple", round(8.5 + u * 4.5, 1), 2, "est"
        elif cl in ("hotel", "resort", "bungalow") or area >= 180.0:
            h = round(min(max_h, 5.2 + u * 5.8), 1); arch, fl, hs = "hotel", max(1, int(round(h / 3.4))), "est"
        else:
            fl = 1 if (area < 90.0 or u < 0.72) else 2
            arch, h, hs = "house", round(max(3.6, min(max_h, fl * 3.2 + u * 1.4)), 1), "est"
        bp = {"bid": bid, "k": arch, "p": "body", "h": h, "mh": 0.0, "fl": fl, "hs": hs, "n": nm}
        layers["buildings"].append((poly, bp, 13, 14))
        bldg_cnt += 1
        if nm: search_idx.append({"bid": bid, "n": nm, "k": arch, "h": h, "fl": fl, "hs": hs, "lat": round(c.y, 5), "lng": round(c.x, 5)})

    for bid, poly, cls, hr, flr, nm in osm_buildings: add_b(bid, poly, cls, hr, flr, nm)
    b_all = os.path.join(CACHE_DIR, "_islands_b.parquet").replace(os.sep, "/")
    for oid, nm, cls, hr, flr, gwkb in con.execute(f"SELECT id, name, class, height, num_floors, geom_wkb FROM read_parquet('{b_all}') WHERE xmin <= {e} AND xmax >= {w} AND ymin <= {n} AND ymax >= {s}").fetchall():
        try:
            g = wkb.loads(bytes(gwkb))
            if g.geom_type == "MultiPolygon": g = max(g.geoms, key=lambda x: x.area)
            if g.geom_type == "Polygon" and not g.is_empty:
                add_b(f"v{str(oid)[:10]}", g.simplify(0.00001, preserve_topology=True), str(cls or ""), hr, flr, str(nm or "").strip()[:48])
        except Exception: continue

    # Tropical off-road trees (never in ocean or on roads!)
    rng = random.Random(77); tree_feats = []; rng.shuffle(green_polys_trees)
    for gp in green_polys_trees:
        if len(tree_feats) >= max_trees: break
        gb = gp.bounds
        tries = min(60, max(6, int(poly_area_m2(gp) / 8000.0)))
        for _ in range(tries):
            if len(tree_feats) >= max_trees: break
            tx, ty = rng.uniform(gb[0], gb[2]), rng.uniform(gb[1], gb[3]); tp = Point(tx, ty)
            if gp.contains(tp) and on_land(tp) and not on_road(tp):
                rd = 0.000035 + rng.uniform(0, 0.000025)
                ring = [[round(tx + math.cos(a) * rd, 5), round(ty + math.sin(a) * rd, 5)] for a in [i * math.pi / 4 for i in range(8)]]
                ring.append(ring[0])
                tree_feats.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [ring]}, "properties": {"h": round(rng.uniform(5.2, 11.4), 1), "mh": 1.6, "c": rng.choice(["#1B4332", "#2D6A4F", "#40916C", "#52B788"])}})

    lamps = []
    for ls in road_lines_lamps:
        if len(lamps) >= 80: break
        for k in range(max(1, int(ls.length / 0.0014))):
            pt = ls.interpolate((k + 0.5) / max(1, int(ls.length / 0.0014)), normalized=True)
            lamps.append([round(pt.y, 5), round(pt.x, 5), 1, 0.0])
            if len(lamps) >= 80: break

    # Encode MBTiles (z11..z14)
    mbtiles_path = os.path.join(out_dir, "tiles.mbtiles")
    if os.path.exists(mbtiles_path): os.remove(mbtiles_path)
    db = sqlite3.connect(mbtiles_path)
    db.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    db.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    db.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")
    def proj(g, lw, ms, sl, sm):
        def p(pt): return ((pt[0] - lw) / sl * EXTENT, (merc_y(pt[1]) - ms) / sm * EXTENT)
        gt = g.geom_type
        if gt == "Point": return {"type": "Point", "coordinates": p((g.x, g.y))}
        if gt == "LineString":
            pts = [p(c) for c in g.coords]; return {"type": "LineString", "coordinates": pts} if len(pts) >= 2 else None
        if gt == "MultiLineString":
            ls_l = [[p(c) for c in l.coords] for l in g.geoms if len(l.coords) >= 2]; return {"type": "MultiLineString", "coordinates": ls_l} if ls_l else None
        if gt == "Polygon":
            ext = [p(c) for c in g.exterior.coords]; return {"type": "Polygon", "coordinates": [ext, *[[p(c) for c in r.coords] for r in g.interiors if len(r.coords) >= 4]]} if len(ext) >= 4 else None
        if gt == "MultiPolygon":
            ps = [[ [p(c) for c in pl.exterior.coords], *[[p(c) for c in r.coords] for r in pl.interiors if len(r.coords) >= 4] ] for pl in g.geoms if len(pl.exterior.coords) >= 4]
            return {"type": "MultiPolygon", "coordinates": ps} if ps else None
        if gt == "GeometryCollection":
            for sub in g.geoms:
                res = proj(sub, lw, ms, sl, sm)
                if res: return res
        return None
    trows = []
    for z in range(11, 15):
        x0, y0 = lnglat_to_tile(w, n, z); x1, y1 = lnglat_to_tile(e, s, z)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                lw, lb, le, ln_b = tile_bounds_lnglat(z, x, y); ms, mn = merc_y(lb), merc_y(ln_b)
                clip = box(lw - (le-lw)*0.03, lb - (ln_b-lb)*0.03, le + (le-lw)*0.03, ln_b + (ln_b-lb)*0.03)
                ml = []
                for lname, items in layers.items():
                    fs = []
                    for geom, props, mz, xz in items:
                        if z < mz or z > xz: continue
                        gb = geom.bounds
                        if gb[2] < clip.bounds[0] or gb[0] > clip.bounds[2] or gb[3] < clip.bounds[1] or gb[1] > clip.bounds[3]: continue
                        try:
                            cg = geom if geom.geom_type == "Point" else geom.intersection(clip)
                            if cg.is_empty: continue
                            mg = proj(cg, lw, ms, le - lw, mn - ms)
                            if mg: fs.append({"geometry": mg, "properties": props})
                        except Exception: continue
                    if fs: ml.append({"name": lname, "features": fs})
                if ml: trows.append((z, x, (1 << z) - 1 - y, gzip.compress(mapbox_vector_tile.encode(ml, default_options={"extents": EXTENT, "quantize_bounds": None}), compresslevel=9)))
    db.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", trows)
    db.executemany("INSERT INTO metadata VALUES (?, ?)", [("name", name_en), ("format", "pbf"), ("type", "overlay"), ("minzoom", "11"), ("maxzoom", "14"), ("bounds", f"{w},{s},{e},{n}")])
    db.commit(); db.execute("VACUUM"); db.close()

    # Binary A* routing graph (`TNRG` v1)
    k2i, nodes, adj, streets, s2i = {}, [], [], [""], {"": 0}
    for ls, tier, ow, nm in road_lines_graph:
        si = s2i.get(nm)
        if si is None: si = len(streets); streets.append(nm); s2i[nm] = si
        prev = -1
        for x, y in ls.coords:
            k = (round(y * 100_000), round(x * 100_000)); nid = k2i.get(k)
            if nid is None: nid = len(nodes); k2i[k] = nid; nodes.append((y, x)); adj.append([])
            if prev != -1 and prev != nid:
                wt = dist_m(nodes[prev][0], nodes[prev][1], nodes[nid][0], nodes[nid][1])
                adj[prev].append((nid, wt, si))
                if ow != 1: adj[nid].append((prev, wt, si))
            prev = nid
    with open(os.path.join(out_dir, "routing_graph.bin"), "wb") as f:
        f.write(struct.pack(">II", 0x544E5247, 1)); f.write(struct.pack(">I", len(streets)))
        for sn in streets: b = sn.encode("utf-8"); f.write(struct.pack(">H", len(b))); f.write(b)
        f.write(struct.pack(">I", len(nodes)))
        for lat, lng in nodes: f.write(struct.pack(">ff", lat, lng))
        for eds in adj:
            ed = eds[:32000]; f.write(struct.pack(">H", len(ed)))
            for to_id, wt, si in ed: f.write(struct.pack(">IfI", to_id, wt, si))

    json.dump({"id": cid, "name": name_en, "nameKm": name_km, "bounds": {"south": s, "west": w, "north": n, "east": e}, "defaultCenter": {"lat": clat, "lng": clng, "zoom": 13.8, "tilt": 50.0, "bearing": -18.0}, "spots": spots}, open(os.path.join(out_dir, "manifest.json"), "w", encoding="utf-8"), ensure_ascii=False)
    json.dump(pois, open(os.path.join(out_dir, "pois.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(search_idx, open(os.path.join(out_dir, "search_index.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(street_labels, open(os.path.join(out_dir, "street_labels.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(road_signs, open(os.path.join(out_dir, "road_signs.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": tree_feats}, open(os.path.join(out_dir, "trees_3d.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": beach_features}, open(os.path.join(out_dir, "city_details.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"rivers": [], "streetLamps": lamps, "trafficSignals": traffic_signals}, open(os.path.join(out_dir, "world_env.json"), "w", encoding="utf-8"), separators=(",", ":"))

    mb_all = sum(os.path.getsize(os.path.join(out_dir, fn)) for fn in os.listdir(out_dir) if os.path.isfile(os.path.join(out_dir, fn))) / 1048576
    log(f"  [OK] {cid:17s} total={mb_all:.2f}MB land={len(land_polys):2d} sea={len(sea_polys):2d} bldgs={bldg_cnt:5,} rds={len(layers['roads']):3d} wk={len(layers['walkways']):3d} bch={len(beach_features):2d} tr={len(tree_feats):3d} poi={len(pois):3d} ({time.time()-t0:.1f}s)")
    return {"id": cid, "mb": round(mb_all, 2), "land": len(land_polys), "sea": len(sea_polys), "bldgs": bldg_cnt, "pois": len(pois), "roads": len(layers["roads"]), "beaches": len(beach_features)}


def main():
    con = duckdb.connect()
    con.execute("INSTALL httpfs; LOAD httpfs; SET s3_region='us-west-2'; SET enable_progress_bar=false;")
    download_overture_islands(con)
    summary = []
    for row in ISLANDS:
        summary.append(build_one(row, con))
    json.dump(summary, open(os.path.join(CACHE_DIR, "summary.json"), "w"), indent=2)
    log(f"\n[ALL 7 ISLANDS DONE] total={sum(x['mb'] for x in summary):.2f}MB | buildings={sum(x['bldgs'] for x in summary):,} | POIs={sum(x['pois'] for x in summary):,}")


if __name__ == "__main__":
    main()
