"""Build ALL 18 remaining Cambodia provinces to Phnom Penh 3D quality (AGENTS.md `/learn` rule).

Batches Overture S3 scans (1 scan per unique building shard + 1 combined scan for land_cover)
so all 18 provinces build quickly with zero wasted network bandwidth!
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
import sys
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
CACHE_DIR = os.path.join(SCRATCH, "kh18")
ASSETS_MAPS = os.path.join("app", "src", "main", "assets", "maps")
EXTENT = 4096

SHARDS_LC = [
    "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=base/type=land_cover/part-00085-8c1afc2e-b2cd-57df-a79c-4e5c3ee6ad3a-c000.zstd.parquet",
    "https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/release/2026-12-16.0/theme=base/type=land_cover/part-00086-8bcb04fb-4285-5bed-b90a-5bd14b833083-c000.zstd.parquet",
]
OVERPASS_URLS = ("https://overpass-api.de/api/interpreter", "https://overpass.kumi.systems/api/interpreter")
HEADERS = {"User-Agent": "TovNaTravelApp/1.0 (Cambodia 25-province 3D builder)"}

POI_CAT_MAP = {
    "restaurant": "food", "fast_food": "food", "food_court": "food", "cafe": "cafe",
    "hotel": "hotel", "guest_house": "hotel", "hostel": "hotel", "motel": "hotel", "resort": "hotel",
    "fuel": "gas", "atm": "atm", "bank": "atm", "pharmacy": "pharmacy",
    "hospital": "hospital", "clinic": "hospital", "doctors": "hospital",
    "marketplace": "market", "supermarket": "market", "convenience": "market", "mall": "market",
    "place_of_worship": "temple", "attraction": "attraction", "museum": "attraction",
    "viewpoint": "attraction", "bus_station": "transit", "ferry_terminal": "transit", "police": "police",
}

PROVINCES = [
    # (id, name_en, name_km, name_zh, s, w, n, e, sea_pt_or_none, peak_h)
    ("koh_kong",         "Koh Kong",         "កោះកុង",         "国公",       11.58, 102.94, 11.66, 103.03, (11.60, 102.95), 26.0),
    ("kampong_cham",     "Kampong Cham",     "កំពង់ចាម",       "磅湛",       11.96, 105.42, 12.03, 105.50, None,              28.0),
    ("tboung_khmum",     "Tboung Khmum",     "ត្បូងឃ្មុំ",      "特本克蒙",   11.88, 105.61, 11.95, 105.69, None,              22.0),
    ("kampong_chhnang",  "Kampong Chhnang",  "កំពង់ឆ្នាំង",     "磅清扬",     12.22, 104.63, 12.29, 104.71, None,              22.0),
    ("kampong_thom",     "Kampong Thom",     "កំពង់ធំ",        "磅通",       12.68, 104.85, 12.75, 104.93, None,              24.0),
    ("kandal",           "Kandal",           "កណ្តាល",         "干拉",       11.44, 104.91, 11.51, 104.99, None,              34.0),
    ("takeo",            "Takeo",            "តាកែវ",          "茶胶",       10.95, 104.74, 11.03, 104.82, None,              22.0),
    ("prey_veng",        "Prey Veng",        "ព្រៃវែង",         "波萝勉",     11.45, 105.28, 11.52, 105.36, None,              22.0),
    ("svay_rieng",       "Svay Rieng",       "ស្វាយរៀង",        "柴桢",       11.05, 105.76, 11.13, 105.84, None,              26.0),
    ("pursat",           "Pursat",           "ពោធិ៍សាត់",       "菩萨",       12.50, 103.88, 12.58, 103.96, None,              22.0),
    ("pailin",           "Pailin",           "ប៉ៃលិន",         "拜林",       12.81, 102.57, 12.89, 102.65, None,              20.0),
    ("banteay_meanchey", "Banteay Meanchey", "បន្ទាយមានជ័យ",    "班迭棉吉",   13.55, 102.93, 13.62, 103.02, None,              24.0),
    ("oddar_meanchey",   "Oddar Meanchey",   "ឧត្តរមានជ័យ",     "奥多棉吉",   14.14, 103.48, 14.22, 103.56, None,              20.0),
    ("preah_vihear",     "Preah Vihear",     "ព្រះវិហារ",       "柏威夏",     13.77, 104.94, 13.85, 105.02, None,              20.0),
    ("kratie",           "Kratie",           "ក្រចេះ",          "桔井",       12.45, 105.98, 12.53, 106.06, None,              22.0),
    ("stung_treng",      "Stung Treng",      "ស្ទឹងត្រែង",      "上丁",       13.49, 105.93, 13.56, 106.01, None,              22.0),
    ("ratanakiri",       "Ratanakiri",       "រតនគិរី",         "拉达那基里", 13.70, 106.95, 13.78, 107.03, None,              22.0),
    ("mondulkiri",       "Mondulkiri",       "មណ្ឌលគិរី",       "蒙多基里",   12.42, 107.15, 12.50, 107.23, None,              22.0),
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


def scale_poly(poly: Polygon, factor: float) -> Polygon | None:
    try:
        c = poly.centroid
        p = Polygon([(c.x + (x - c.x) * factor, c.y + (y - c.y) * factor) for x, y in poly.exterior.coords]).buffer(0)
        return None if p.is_empty or p.geom_type != "Polygon" else p
    except Exception:
        return None


def trim_line(ls: LineString, trim_deg: float = 0.00011) -> LineString | None:
    if ls.length <= trim_deg * 2.4:
        return None
    try:
        t = substring(ls, trim_deg, ls.length - trim_deg)
        return t if t.geom_type == "LineString" and len(t.coords) >= 2 else None
    except Exception:
        return None


def overpass(ql: str, label: str) -> list[dict]:
    for attempt in range(3):
        for url in OVERPASS_URLS:
            try:
                r = requests.post(url, data={"data": ql}, headers=HEADERS, timeout=90)
                if r.ok:
                    return r.json().get("elements", [])
            except Exception as e:
                log(f"  [OSM retry] {label} ({url}): {e}")
        time.sleep(2 * (attempt + 1))
    log(f"  [OSM WARN] {label} failed, returning empty")
    return []


def batch_download_overture(con):
    os.makedirs(CACHE_DIR, exist_ok=True)
    shard_map = json.load(open(os.path.join(SCRATCH, "kh18_shards.json"), encoding="utf-8"))
    by_shard: dict[str, list[tuple]] = defaultdict(list)
    for row in PROVINCES:
        cid, _, _, _, s, w, n, e, _, _ = row
        pq = os.path.join(CACHE_DIR, f"{cid}_b.parquet")
        if os.path.exists(pq) and os.path.getsize(pq) > 500:
            continue
        sh = shard_map[cid][0]
        by_shard[sh].append((cid, s, w, n, e))

    for sh_url, items in by_shard.items():
        t0 = time.time()
        sh_name = sh_url.split("/")[-1][:10]
        ors = " OR ".join(f"(bbox.xmin <= {e} AND bbox.xmax >= {w} AND bbox.ymin <= {n} AND bbox.ymax >= {s})" for _, s, w, n, e in items)
        tmp_pq = os.path.join(CACHE_DIR, f"_tmp_{sh_name}.parquet").replace(os.sep, "/")
        log(f"[OV-B] Scanning {sh_name} for {len(items)} provinces...")
        con.execute(f"""
            COPY (
                SELECT names.primary AS name, id, class, height, num_floors,
                       bbox.xmin AS xmin, bbox.ymin AS ymin, bbox.xmax AS xmax, bbox.ymax AS ymax,
                       geometry AS geom_wkb
                FROM read_parquet('{sh_url}')
                WHERE {ors}
            ) TO '{tmp_pq}' (FORMAT PARQUET, COMPRESSION ZSTD);
        """)
        for cid, s, w, n, e in items:
            out_pq = os.path.join(CACHE_DIR, f"{cid}_b.parquet").replace(os.sep, "/")
            con.execute(f"""
                COPY (
                    SELECT id, name, class, height, num_floors, geom_wkb
                    FROM read_parquet('{tmp_pq}')
                    WHERE xmin <= {e} AND xmax >= {w} AND ymin <= {n} AND ymax >= {s}
                ) TO '{out_pq}' (FORMAT PARQUET, COMPRESSION ZSTD);
            """)
        os.remove(tmp_pq.replace("/", os.sep))
        log(f"  [OV-B] Done {sh_name} in {time.time()-t0:.1f}s")

    # Single combined land_cover scan across all 18 bboxes!
    lc_all = os.path.join(CACHE_DIR, "_all18_lc.parquet")
    if not os.path.exists(lc_all):
        t0 = time.time()
        ors = " OR ".join(
            f"(bbox.xmin <= {e+0.01} AND bbox.xmax >= {w-0.01} AND bbox.ymin <= {n+0.01} AND bbox.ymax >= {s-0.01})"
            for _, _, _, _, s, w, n, e, _, _ in PROVINCES
        )
        log("[OV-LC] Single combined scan of land_cover shards...")
        con.execute(f"""
            COPY (
                SELECT subtype, bbox.xmin AS xmin, bbox.ymin AS ymin, bbox.xmax AS xmax, bbox.ymax AS ymax, geometry AS geom_wkb
                FROM read_parquet({SHARDS_LC!r})
                WHERE {ors}
            ) TO '{lc_all.replace(os.sep, "/")}' (FORMAT PARQUET, COMPRESSION ZSTD);
        """)
        log(f"  [OV-LC] Saved {os.path.getsize(lc_all)/1048576:.2f} MB in {time.time()-t0:.1f}s")


def build_one(row: tuple, con):
    t0 = time.time()
    cid, name_en, name_km, name_zh, s, w, n, e, sea_pt, peak_h = row
    pad = 0.025 if sea_pt else 0.0
    out_dir = os.path.join(ASSETS_MAPS, cid)
    os.makedirs(out_dir, exist_ok=True)
    clat, clng = (s + n) * 0.5, (w + e) * 0.5

    els = overpass(
        f'[out:json][timeout:85];('
        f'way["highway"]({s},{w},{n},{e});'
        f'node["highway"~"^(traffic_signals|stop)$"]({s},{w},{n},{e});'
        f'node["maxspeed"]({s},{w},{n},{e});'
        f'way["natural"~"^(water|coastline|wood|scrub|beach|sand)$"]({s-pad},{w-pad},{n+pad},{e+pad});'
        f'way["waterway"~"^(river|canal)$"]({s},{w},{n},{e});'
        f'way["leisure"~"^(park|garden|pitch|recreation_ground)$"]({s},{w},{n},{e});'
        f'way["landuse"~"^(forest|grass|meadow|farmland|orchard)$"]({s},{w},{n},{e});'
        f'way["building"]({s},{w},{n},{e});'
        f'nwr["amenity"~"^(restaurant|cafe|fast_food|bank|atm|fuel|pharmacy|hospital|clinic|marketplace|bus_station|police|place_of_worship)$"]({s},{w},{n},{e});'
        f'nwr["tourism"~"^(hotel|guest_house|hostel|attraction|museum|viewpoint)$"]({s},{w},{n},{e});'
        f'nwr["shop"~"^(supermarket|convenience|mall)$"]({s},{w},{n},{e});'
        f');out center geom;',
        cid,
    )

    layers: dict[str, list] = defaultdict(list)
    coast_lines, road_buffers, road_lines_graph, road_lines_lamps = [], [], [], []
    road_node_counts: Counter = Counter()
    green_polys_trees, beach_features, pois, street_labels = [], [], [], []
    seen_cells = set()
    traffic_signals, road_signs, osm_buildings, search_idx = [], [], [], []
    bbox_poly = box(w - pad, s - pad, e + pad, n + pad)
    city_clip = box(w, s, e, n)

    for el in els:
        et, tags = el.get("type"), el.get("tags", {})
        if et == "node":
            lat, lng = el["lat"], el["lon"]
            hn = tags.get("highway")
            if hn == "traffic_signals":
                traffic_signals.append({"lat": round(lat, 5), "lng": round(lng, 5), "hlat": round(lat, 5), "hlng": round(lng, 5), "alat": round(lat, 5), "alng": round(lng, 5), "alen": 2.4, "aang": 0.0})
                road_signs.append({"k": "signal", "lat": round(lat, 5), "lng": round(lng, 5)})
            elif hn == "stop":
                road_signs.append({"k": "stop", "lat": round(lat, 5), "lng": round(lng, 5)})
            if "maxspeed" in tags:
                ms = "".join(c for c in str(tags["maxspeed"]) if c.isdigit())
                if ms: road_signs.append({"k": "speed", "lat": round(lat, 5), "lng": round(lng, 5), "v": int(ms)})
        else:
            pts = [(p["lon"], p["lat"]) for p in el.get("geometry", []) if "lon" in p and "lat" in p]
            nat = tags.get("natural", "")
            if nat == "coastline" and len(pts) >= 2:
                coast_lines.append(LineString(pts)); continue
            if "highway" in tags and len(pts) >= 2:
                hw = tags["highway"]; ls = LineString(pts)
                if hw in ("footway", "path", "pedestrian", "steps", "cycleway"):
                    layers["walkways"].append((ls, {"k": hw, "br": 1 if tags.get("bridge") in ("yes", "viaduct") else 0}, 13, 14)); continue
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
                    road_buffers.append(ls.buffer(0.00009 if tier == 1 else (0.00007 if tier == 2 else 0.000046)))
                    props = {"t": tier, "ow": ow, "ln": ln}
                    if nm: props["n"] = nm
                    if sf: props["sf"] = sf
                    if is_br:
                        br_p = {"t": tier, "ow": ow, "ln": ln, "lv": 1}
                        layers["bridge_l1"].append((ls, br_p, 11, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2: layers["lane_lines"].append((tr, br_p, 14, 14))
                    else:
                        layers["roads"].append((ls, props, 11 if tier <= 2 else 12, 14))
                        tr = trim_line(ls)
                        if tr and tier <= 2: layers["lane_lines"].append((tr, {"t": tier, "ow": ow, "ln": ln, "lv": 0}, 14, 14))
                    if nm:
                        mid = ls.interpolate(0.5, normalized=True)
                        cell = (round(mid.y * 380), round(mid.x * 380), nm)
                        if cell not in seen_cells:
                            seen_cells.add(cell); street_labels.append([tier, round(mid.y, 5), round(mid.x, 5), nm])
            elif tags.get("waterway") in ("river", "canal") and len(pts) >= 2:
                layers["water_lines"].append((LineString(pts), {"w": tags["waterway"]}, 11, 14))
            elif nat == "water" and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty: layers["water_polys"].append((poly, {"k": tags.get("water", "water")}, 11, 14))
            elif (nat in ("wood", "scrub", "beach", "sand") or tags.get("leisure") in ("park", "garden", "pitch", "recreation_ground") or tags.get("landuse") in ("forest", "grass", "meadow", "farmland", "orchard")) and len(pts) >= 4:
                if pts[0] != pts[-1]: pts.append(pts[0])
                poly = Polygon(pts).buffer(0)
                if not poly.is_empty:
                    kind = nat or tags.get("leisure") or tags.get("landuse") or "park"
                    layers["green"].append((poly, {"k": kind, "n": ""}, 11, 14))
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

    # Overture land_cover green from single combined cache
    lc_all = os.path.join(CACHE_DIR, "_all18_lc.parquet").replace(os.sep, "/")
    for subtype, gwkb in con.execute(f"SELECT subtype, geom_wkb FROM read_parquet('{lc_all}') WHERE xmin <= {e} AND xmax >= {w} AND ymin <= {n} AND ymax >= {s}").fetchall():
        st = str(subtype or "").lower()
        if st not in ("forest", "tree", "shrub", "grass", "crop", "wetland"): continue
        try:
            g = wkb.loads(bytes(gwkb)).intersection(city_clip).buffer(0)
            if g.is_empty: continue
            ps = [g] if g.geom_type == "Polygon" else (list(g.geoms) if g.geom_type == "MultiPolygon" else [])
            for p in ps:
                if p.area < 0.000003: continue
                layers["green"].append((p.simplify(0.00004, preserve_topology=True), {"k": "forest" if st in ("forest", "tree") else ("crop" if st == "crop" else "grass"), "n": ""}, 11, 14))
                if st in ("forest", "tree", "shrub", "grass"): green_polys_trees.append(p)
        except Exception: continue

    # Coastal sea polygon (Koh Kong!)
    if sea_pt and coast_lines:
        try:
            sp = Point(sea_pt[1], sea_pt[0])
            for f in polygonize(unary_union([bbox_poly.boundary, *coast_lines])):
                if f.contains(sp):
                    layers["water_polys"].append((f, {"k": "sea"}, 11, 14))
        except Exception: pass

    road_tree = STRtree(road_buffers) if road_buffers else None
    def on_road(pt: Point) -> bool:
        if road_tree is None: return False
        return any(road_buffers[i].contains(pt) for i in road_tree.query(pt))

    seen_c = set(); bldg_cnt = 0
    def add_b(bid, poly, cls, hr, flr, nm):
        nonlocal bldg_cnt
        c = poly.centroid
        if on_road(c): return
        ck = (round(c.x, 5), round(c.y, 5))
        if ck in seen_c: return
        seen_c.add(ck)
        area = poly_area_m2(poly); u = hash_u(bid); cl = (cls or "").lower()
        try: rh = float(str(hr).lower().replace("m", "").strip()) if hr not in (None, "") else None
        except Exception: rh = None
        if rh and rh > 0:
            h = round(max(3.6, min(120.0, rh)), 1); fl = max(1, int(round(h / 3.5))); hs = "osm"
            arch = "temple" if cl in ("temple", "pagoda", "place_of_worship") else ("hotel" if h >= 18 else ("commercial" if cl in ("commercial", "office", "retail") else "house"))
        elif cl in ("temple", "pagoda", "shrine", "place_of_worship") or "wat " in nm.lower():
            arch, h, fl, hs = "temple", round(11.0 + u * 8.0, 1), 2, "est"
        else:
            d = dist_m(c.y, c.x, clat, clng)
            sky = peak_h * ((1.0 - d / 900.0) ** 1.3) if d < 900.0 else 0.0
            if area >= 550.0 and sky >= 14.0:
                h = round(max(16.0, sky * (0.6 + 0.5 * u)), 1); arch, fl, hs = "hotel", max(4, int(round(h / 3.5))), "est"
            elif area >= 220.0 and (cl in ("commercial", "office", "retail", "supermarket") or u > 0.55):
                h = round(8.0 + u * 9.0 + sky * 0.15, 1); arch, fl, hs = "commercial", max(2, int(round(h / 3.5))), "est"
            elif area >= 80.0 and sky >= 7.0 and u > 0.42:
                fl = 2 + int(u * 2); arch, h, hs = "shophouse", round(fl * 3.4, 1), "est"
            else:
                fl = 1 if (area < 65.0 and u < 0.6) else 2
                arch, h, hs = "house", round(max(4.4, fl * 3.3 + u * 1.2), 1), "est"
        bp = {"bid": bid, "k": arch, "fl": fl, "hs": hs, "n": nm}
        if arch == "hotel" and h >= 20.0:
            ph = round(min(9.0, max(5.0, h * 0.25)), 1)
            layers["buildings"].append((poly, {**bp, "p": "base", "h": ph, "mh": 0.0}, 13, 14))
            tw = scale_poly(poly, 0.72)
            if tw: layers["buildings"].append((tw, {**bp, "p": "tower", "h": h, "mh": ph}, 13, 14))
        else:
            layers["buildings"].append((poly, {**bp, "p": "body", "h": h, "mh": 0.0}, 13, 14))
        bldg_cnt += 1
        if nm: search_idx.append({"bid": bid, "n": nm, "k": arch, "h": h, "fl": fl, "hs": hs, "lat": round(c.y, 5), "lng": round(c.x, 5)})

    for bid, poly, cls, hr, flr, nm in osm_buildings: add_b(bid, poly, cls, hr, flr, nm)
    b_pq = os.path.join(CACHE_DIR, f"{cid}_b.parquet").replace(os.sep, "/")
    for oid, nm, cls, hr, flr, gwkb in con.execute(f"SELECT id, name, class, height, num_floors, geom_wkb FROM read_parquet('{b_pq}')").fetchall():
        try:
            g = wkb.loads(bytes(gwkb))
            if g.geom_type == "MultiPolygon": g = max(g.geoms, key=lambda x: x.area)
            if g.geom_type == "Polygon" and not g.is_empty:
                add_b(f"v{str(oid)[:10]}", g.simplify(0.00001, preserve_topology=True), str(cls or ""), hr, flr, str(nm or "").strip()[:48])
        except Exception: continue

    # Crosswalks, arrows, trees, lamps
    cw_cnt = 0
    for ls, tier, ow, nm in road_lines_graph:
        if tier > 2 or ls.length < 0.0003: continue
        if road_node_counts[(round(ls.coords[0][0], 5), round(ls.coords[0][1], 5))] >= 3 and cw_cnt < 250:
            cp = ls.interpolate(0.1, normalized=True); pp = ls.interpolate(0.06, normalized=True)
            a = math.atan2(cp.y - pp.y, cp.x - pp.x); nx, ny = -math.sin(a) * 0.000045, math.cos(a) * 0.000045; dx, dy = math.cos(a) * 0.00002, math.sin(a) * 0.00002
            layers["crosswalks"].append((Polygon([(cp.x-nx-dx, cp.y-ny-dy),(cp.x+nx-dx, cp.y+ny-dy),(cp.x+nx+dx, cp.y+ny+dy),(cp.x-nx+dx, cp.y-ny+dy)]), {"lv": 0}, 14, 14))
            cw_cnt += 1
        if ls.length >= 0.0008:
            mp = ls.interpolate(0.5, normalized=True); mp2 = ls.interpolate(0.56, normalized=True)
            brg = (math.degrees(math.atan2(mp2.x - mp.x, mp2.y - mp.y)) + 360.0) % 360.0
            layers["lane_arrows"].append((mp, {"ak": "s", "rot": round(brg, 1), "lv": 0, "t": tier}, 14, 14))

    rng = random.Random(42); tree_feats = []; rng.shuffle(green_polys_trees)
    for gp in green_polys_trees:
        if len(tree_feats) >= 520: break
        gb = gp.bounds
        for _ in range(min(18, max(2, int(poly_area_m2(gp) / 3000.0)))):
            if len(tree_feats) >= 520: break
            tx, ty = rng.uniform(gb[0], gb[2]), rng.uniform(gb[1], gb[3]); tp = Point(tx, ty)
            if gp.contains(tp) and not on_road(tp):
                rd = 0.00003 + rng.uniform(0, 0.00002)
                ring = [[round(tx + math.cos(a) * rd, 5), round(ty + math.sin(a) * rd, 5)] for a in [i * math.pi / 4 for i in range(8)]]
                ring.append(ring[0])
                tree_feats.append({"type": "Feature", "geometry": {"type": "Polygon", "coordinates": [ring]}, "properties": {"h": round(rng.uniform(5.0, 10.2), 1), "mh": 1.6, "c": rng.choice(["#2D6A4F", "#40916C", "#52B788"])}})

    lamps = []
    for ls in road_lines_lamps:
        if len(lamps) >= 180: break
        for k in range(max(1, int(ls.length / 0.0012))):
            pt = ls.interpolate((k + 0.5) / max(1, int(ls.length / 0.0012)), normalized=True)
            lamps.append([round(pt.y, 5), round(pt.x, 5), 1, 0.0])
            if len(lamps) >= 180: break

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

    json.dump({"id": cid, "name": name_en, "nameKm": name_km, "bounds": {"south": s, "west": w, "north": n, "east": e}, "defaultCenter": {"lat": clat, "lng": clng, "zoom": 15.1, "tilt": 54.0, "bearing": -18.0}, "spots": []}, open(os.path.join(out_dir, "manifest.json"), "w", encoding="utf-8"), ensure_ascii=False)
    json.dump(pois, open(os.path.join(out_dir, "pois.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(search_idx, open(os.path.join(out_dir, "search_index.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(street_labels, open(os.path.join(out_dir, "street_labels.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(road_signs, open(os.path.join(out_dir, "road_signs.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": tree_feats}, open(os.path.join(out_dir, "trees_3d.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"type": "FeatureCollection", "features": beach_features}, open(os.path.join(out_dir, "city_details.geojson"), "w", encoding="utf-8"), separators=(",", ":"))
    json.dump({"rivers": [], "streetLamps": lamps, "trafficSignals": traffic_signals}, open(os.path.join(out_dir, "world_env.json"), "w", encoding="utf-8"), separators=(",", ":"))

    mb_t = os.path.getsize(mbtiles_path) / 1048576
    mb_r = os.path.getsize(os.path.join(out_dir, "routing_graph.bin")) / 1048576
    log(f"  [OK] {cid:17s} tiles={mb_t:.2f}MB rg={mb_r:.2f}MB bldgs={bldg_cnt:6,} br={len(layers['bridge_l1']):2d} grn={len(layers['green']):3d} tr={len(tree_feats):3d} poi={len(pois):3d} ({time.time()-t0:.1f}s)")
    return {"id": cid, "mb": round(mb_t + mb_r, 2), "bldgs": bldg_cnt, "pois": len(pois)}


def main():
    con = duckdb.connect()
    con.execute("INSTALL httpfs; LOAD httpfs; SET s3_region='us-west-2'; SET enable_progress_bar=false;")
    batch_download_overture(con)
    summary = []
    for row in PROVINCES:
        summary.append(build_one(row, con))
    json.dump(summary, open(os.path.join(CACHE_DIR, "summary.json"), "w"), indent=2)
    tot_mb = sum(x["mb"] for x in summary)
    tot_b = sum(x["bldgs"] for x in summary)
    tot_p = sum(x["pois"] for x in summary)
    log(f"\n[ALL 18 DONE] total={tot_mb:.2f}MB | buildings={tot_b:,} | POIs={tot_p:,}")


if __name__ == "__main__":
    main()
