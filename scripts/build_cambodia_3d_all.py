"""Build ONE unified seamless Cambodia 3D offline vector map + national road signs/hazards dataset
from Geofabrik `cambodia-latest.osm.pbf`:
  - cambodia_3d.mbtiles (z5..z13):
      country, borders, kh_places, green, water_polys, water_lines,
      roads (t/ow/ln/sf/rb/n), bridge_l1 (t/ow/ln/lv=1), buildings (bid/k/p/h/mh/fl/n)
  - cambodia_road_signs.json:
      real OSM police, border_control, speed_camera, toll_booth, speed_bump,
      traffic_signals, stop, crossing, and highway maxspeed points nationwide!

Usage:
  python scripts/build_cambodia_3d_all.py --pbf <path> --out-mbtiles <path> --out-signs <path>
"""
import argparse
import gzip
import json
import math
import os
import re
import sqlite3
import time
from collections import Counter, defaultdict

import mapbox_vector_tile
import osmium
from shapely.geometry import LineString, MultiLineString, MultiPolygon, Point, Polygon, box

CAM_BBOX = (102.25, 9.85, 107.68, 14.72)  # west, south, east, north
MIN_ZOOM = 5
MAX_ZOOM = 13
EXTENT = 4096

# highway -> (tier 1/2/3, default_lanes, min_zoom, base_class)
ROAD_MAP = {
    "motorway": (1, 2, 5, "motorway"),
    "motorway_link": (1, 1, 7, "motorway"),
    "trunk": (1, 2, 5, "trunk"),
    "trunk_link": (1, 1, 8, "trunk"),
    "primary": (1, 2, 6, "primary"),
    "primary_link": (1, 1, 9, "primary"),
    "secondary": (2, 2, 7, "secondary"),
    "secondary_link": (2, 1, 10, "secondary"),
    "tertiary": (2, 1, 9, "tertiary"),
    "tertiary_link": (2, 1, 10, "tertiary"),
    "unclassified": (3, 1, 10, "minor"),
    "residential": (3, 1, 11, "minor"),
    "living_street": (3, 1, 11, "minor"),
    "track": (3, 1, 11, "track"),
}
DIRT_SURFACES = {"dirt", "unpaved", "earth", "ground", "sand", "gravel", "compacted", "fine_gravel", "mud", "clay", "laterite"}
ONEWAY_YES = {"yes", "true", "1", "-1"}


def parse_maxspeed(raw: str) -> int:
    if not raw:
        return 0
    m = re.search(r"\d+", raw)
    if not m:
        return 0
    v = int(m.group(0))
    return v if 10 <= v <= 130 else 0


def parse_height(tags):
    h_raw = tags.get("height") or ""
    m = re.search(r"(\d+(?:\.\d+)?)", h_raw)
    if m:
        try:
            h = float(m.group(1))
            if 2.0 <= h <= 300.0:
                return round(h, 1), max(1, int(round(h / 3.4))), "osm"
        except Exception:
            pass
    fl_raw = tags.get("building:levels") or ""
    m2 = re.search(r"(\d+)", fl_raw)
    if m2:
        fl = max(1, min(80, int(m2.group(1))))
        return round(fl * 3.4, 1), fl, "osm"
    b = (tags.get("building") or "yes").lower()
    if b in ("hotel",):
        return 16.0, 5, "est"
    if b in ("apartments", "office", "commercial"):
        return 11.5, 3, "est"
    if b in ("temple", "pagoda", "place_of_worship"):
        return 12.0, 2, "est"
    if b in ("hospital", "school", "university", "public", "civic", "government"):
        return 9.5, 3, "est"
    if b in ("warehouse", "industrial", "factory"):
        return 8.0, 2, "est"
    return 6.5, 2, "est"


def classify_building(tags):
    b = (tags.get("building") or "").lower()
    am = (tags.get("amenity") or "").lower()
    tu = (tags.get("tourism") or "").lower()
    if tu in ("hotel", "resort", "guest_house") or b == "hotel":
        return "hotel"
    if am == "place_of_worship" or b in ("temple", "pagoda", "mosque", "church"):
        return "temple"
    if am in ("hospital", "clinic", "school", "university", "townhall", "courthouse", "police") or b in ("civic", "public", "government", "school", "hospital", "university"):
        return "civic"
    if b in ("apartments", "dormitory"):
        return "apartment"
    if b in ("commercial", "retail", "office", "supermarket", "mall", "warehouse", "industrial") or tags.get("shop"):
        return "commercial"
    return "house"


def merc_y(lat: float) -> float:
    lat = max(-85.05112878, min(85.05112878, lat))
    r = math.radians(lat)
    return math.log(math.tan(math.pi / 4.0 + r / 2.0))


def lnglat_to_tile(lon: float, lat: float, z: int):
    n = 1 << z
    x = int((lon + 180.0) / 360.0 * n)
    lat_rad = math.radians(max(-85.0511, min(85.0511, lat)))
    y = int((1.0 - math.asinh(math.tan(lat_rad)) / math.pi) / 2.0 * n)
    return max(0, min(n - 1, x)), max(0, min(n - 1, y))


def tile_bounds_lnglat(z: int, x: int, y: int):
    n = 1 << z
    lon_w = x / n * 360.0 - 180.0
    lon_e = (x + 1) / n * 360.0 - 180.0
    lat_n = math.degrees(math.atan(math.sinh(math.pi * (1.0 - 2.0 * y / n))))
    lat_s = math.degrees(math.atan(math.sinh(math.pi * (1.0 - 2.0 * (y + 1) / n))))
    return lon_w, lat_s, lon_e, lat_n


def project_coords(coords, lon_w, my_s, span_lon, span_my):
    pts = []
    prev = None
    for lon, lat in coords:
        px = int(round((lon - lon_w) / span_lon * EXTENT))
        py = int(round((merc_y(lat) - my_s) / span_my * EXTENT))
        pt = (px, py)
        if pt != prev:
            pts.append(pt)
            prev = pt
    return pts


def project_geom(geom, lon_w, my_s, span_lon, span_my):
    gt = geom.geom_type
    if gt == "Point":
        px = int(round((geom.x - lon_w) / span_lon * EXTENT))
        py = int(round((merc_y(geom.y) - my_s) / span_my * EXTENT))
        return Point(px, py)
    if gt == "LineString":
        pts = project_coords(geom.coords, lon_w, my_s, span_lon, span_my)
        return LineString(pts) if len(pts) >= 2 else None
    if gt == "MultiLineString":
        lines = [pts for ls in geom.geoms if len(pts := project_coords(ls.coords, lon_w, my_s, span_lon, span_my)) >= 2]
        if not lines:
            return None
        return LineString(lines[0]) if len(lines) == 1 else MultiLineString(lines)
    if gt == "Polygon":
        ext = project_coords(geom.exterior.coords, lon_w, my_s, span_lon, span_my)
        if len(ext) < 4:
            return None
        if ext[0] != ext[-1]:
            ext.append(ext[0])
        holes = []
        for r in geom.interiors:
            hp = project_coords(r.coords, lon_w, my_s, span_lon, span_my)
            if len(hp) >= 4:
                if hp[0] != hp[-1]:
                    hp.append(hp[0])
                holes.append(hp)
        try:
            p = Polygon(ext, holes)
            return p if p.is_valid and not p.is_empty else None
        except Exception:
            return None
    if gt == "MultiPolygon":
        polys = []
        for sp in geom.geoms:
            mp = project_geom(sp, lon_w, my_s, span_lon, span_my)
            if mp is None or mp.is_empty:
                continue
            if mp.geom_type == "Polygon":
                polys.append(mp)
            elif mp.geom_type == "MultiPolygon":
                polys.extend(list(mp.geoms))
        if not polys:
            return None
        return polys[0] if len(polys) == 1 else MultiPolygon(polys)
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--pbf", required=True)
    ap.add_argument("--out-mbtiles", required=True)
    ap.add_argument("--out-signs", required=True)
    ap.add_argument("--maxzoom", type=int, default=MAX_ZOOM)
    args = ap.parse_args()

    max_z = args.maxzoom
    t0 = time.time()
    print(f"[1/3] Extracting Cambodia 3D features + signs from {args.pbf} ...")

    layers = defaultdict(list)
    signs = []
    sign_counts = Counter()
    seen_speed_cells = set()

    def add_sign(kind: str, lat: float, lng: float, val: int = 0, name: str = ""):
        if not (CAM_BBOX[0] <= lng <= CAM_BBOX[2] and CAM_BBOX[1] <= lat <= CAM_BBOX[3]):
            return
        obj = {"k": kind, "lat": round(lat, 5), "lng": round(lng, 5)}
        if val > 0:
            obj["v"] = val
        if name:
            obj["n"] = name[:28]
        signs.append(obj)
        sign_counts[kind] += 1

    class H(osmium.SimpleHandler):
        def __init__(self):
            super().__init__()
            self.n_roads = 0
            self.n_bridges = 0
            self.n_bldgs = 0

        def node(self, n):
            if not n.location.valid():
                return
            t = n.tags
            lat, lon = n.location.lat, n.location.lon
            place = t.get("place")
            if place in ("city", "town", "village") and CAM_BBOX[0] <= lon <= CAM_BBOX[2] and CAM_BBOX[1] <= lat <= CAM_BBOX[3]:
                n_en = (t.get("name:en") or t.get("name") or "")[:36]
                if n_en:
                    min_z = 5 if place == "city" else (8 if place == "town" else 11)
                    g = Point(lon, lat)
                    layers["kh_places"].append((g, {"n": n_en, "nk": (t.get("name:km") or "")[:36], "c": place}, min_z, max_z, g.bounds))

            hw = t.get("highway")
            if hw == "traffic_signals":
                add_sign("signal", lat, lon)
            elif hw == "stop":
                add_sign("stop", lat, lon)
            elif hw == "crossing":
                add_sign("crosswalk", lat, lon)
            elif hw == "speed_camera":
                add_sign("camera", lat, lon, parse_maxspeed(t.get("maxspeed") or ""))
            if t.get("amenity") == "police":
                add_sign("police", lat, lon, name=t.get("name:en") or t.get("name") or "")
            if t.get("barrier") == "toll_booth":
                add_sign("toll", lat, lon, name=t.get("name:en") or t.get("name") or "")
            if t.get("barrier") in ("border_control", "checkpoint"):
                add_sign("checkpoint", lat, lon, name=t.get("name:en") or t.get("name") or "")
            if t.get("traffic_calming"):
                add_sign("bump", lat, lon)
            ms = parse_maxspeed(t.get("maxspeed") or "")
            if ms > 0 and hw != "speed_camera":
                add_sign("speed", lat, lon, ms)

        def way(self, w):
            t = w.tags
            hw = t.get("highway")
            if hw in ROAD_MAP:
                tier, def_ln, min_z, cls = ROAD_MAP[hw]
                if t.get("access") == "private" and tier == 3:
                    return
                coords = [(nd.location.lon, nd.location.lat) for nd in w.nodes if nd.location.valid()]
                if len(coords) < 2:
                    return
                g = LineString(coords)
                gb = g.bounds
                if gb[2] < CAM_BBOX[0] or gb[0] > CAM_BBOX[2] or gb[3] < CAM_BBOX[1] or gb[1] > CAM_BBOX[3]:
                    return
                ow = 1 if (t.get("oneway") or "").lower() in ONEWAY_YES or t.get("junction") == "roundabout" else 0
                ln = def_ln
                ln_raw = t.get("lanes") or ""
                if ln_raw.isdigit():
                    ln = max(1, min(3, int(ln_raw)))
                surf = (t.get("surface") or "").lower()
                is_dirt = (cls == "track") or (surf in DIRT_SURFACES)
                is_bridge = t.get("bridge") in ("yes", "viaduct", "movable")
                is_rb = 1 if t.get("junction") == "roundabout" else 0

                props = {"t": tier, "ow": ow, "ln": ln, "c": cls}
                if is_dirt:
                    props["sf"] = "dirt"
                if is_rb:
                    props["rb"] = 1
                nm = (t.get("name:en") or t.get("name") or t.get("ref") or "").strip()[:32]
                if nm and tier <= 2:
                    props["n"] = nm

                if is_bridge:
                    bp = {"t": tier, "ow": ow, "ln": ln, "lv": 1, "c": cls}
                    if nm and tier <= 2:
                        bp["n"] = nm
                    layers["bridge_l1"].append((g, bp, max(8, min_z), max_z, gb))
                    self.n_bridges += 1
                layers["roads"].append((g, props, min_z, max_z, gb))
                self.n_roads += 1

                # Real maxspeed sign points spaced ~1 km apart along tagged highways
                ms = parse_maxspeed(t.get("maxspeed") or "")
                if ms > 0 and tier <= 2:
                    mid = coords[len(coords) // 2]
                    cell = (round(mid[1] * 100), round(mid[0] * 100), ms)
                    if cell not in seen_speed_cells:
                        seen_speed_cells.add(cell)
                        add_sign("speed", mid[1], mid[0], ms)
                return

            if t.get("amenity") == "police" and w.is_closed():
                coords = [(nd.location.lon, nd.location.lat) for nd in w.nodes if nd.location.valid()]
                if coords:
                    cy = sum(c[1] for c in coords) / len(coords)
                    cx = sum(c[0] for c in coords) / len(coords)
                    add_sign("police", cy, cx, name=t.get("name:en") or t.get("name") or "")

            if "building" in t and w.is_closed():
                coords = [(nd.location.lon, nd.location.lat) for nd in w.nodes if nd.location.valid()]
                if len(coords) < 4:
                    return
                try:
                    p = Polygon(coords)
                    if not p.is_valid or p.is_empty:
                        p = p.buffer(0)
                    if p.is_empty:
                        return
                except Exception:
                    return
                gb = p.bounds
                if gb[2] < CAM_BBOX[0] or gb[0] > CAM_BBOX[2] or gb[3] < CAM_BBOX[1] or gb[1] > CAM_BBOX[3]:
                    return
                h, fl, hs = parse_height(t)
                k = classify_building(t)
                props = {"bid": f"w{w.id}", "k": k, "p": "body", "h": h, "mh": 0.0, "fl": fl, "hs": hs}
                nm = (t.get("name:en") or t.get("name") or "").strip()[:30]
                if nm:
                    props["n"] = nm
                # Tall landmarks visible from z12; all regular houses/buildings from z13
                min_bz = 12 if (h >= 15.0 or k in ("temple", "hotel")) else 13
                layers["buildings"].append((p, props, min_bz, max_z, gb))
                self.n_bldgs += 1
                return

            ww = t.get("waterway")
            if ww in ("river", "canal", "stream"):
                coords = [(nd.location.lon, nd.location.lat) for nd in w.nodes if nd.location.valid()]
                if len(coords) < 2:
                    return
                g = LineString(coords)
                gb = g.bounds
                if gb[2] < CAM_BBOX[0] or gb[0] > CAM_BBOX[2] or gb[3] < CAM_BBOX[1] or gb[1] > CAM_BBOX[3]:
                    return
                min_z = 6 if ww == "river" else (9 if ww == "canal" else 11)
                layers["water_lines"].append((g, {"c": ww}, min_z, max_z, gb))
                return

            if (t.get("natural") == "water" or t.get("water") in ("lake", "river", "reservoir", "pond")) and w.is_closed():
                coords = [(nd.location.lon, nd.location.lat) for nd in w.nodes if nd.location.valid()]
                if len(coords) < 4:
                    return
                try:
                    p = Polygon(coords)
                    if not p.is_valid or p.is_empty:
                        p = p.buffer(0)
                    if p.is_empty:
                        return
                except Exception:
                    return
                gb = p.bounds
                if gb[2] < CAM_BBOX[0] or gb[0] > CAM_BBOX[2] or gb[3] < CAM_BBOX[1] or gb[1] > CAM_BBOX[3]:
                    return
                area_deg = (gb[2] - gb[0]) * (gb[3] - gb[1])
                min_z = 5 if area_deg > 0.005 else (7 if area_deg > 0.0005 else (9 if area_deg > 0.00005 else 11))
                layers["water_polys"].append((p, {"k": t.get("water", "water")}, min_z, max_z, gb))
                return

            is_green = (
                t.get("boundary") == "national_park"
                or t.get("leisure") in ("park", "nature_reserve", "pitch")
                or t.get("landuse") in ("forest", "meadow", "grass", "orchard")
                or t.get("natural") in ("wood", "wetland", "scrub")
            )
            if is_green and w.is_closed():
                coords = [(nd.location.lon, nd.location.lat) for nd in w.nodes if nd.location.valid()]
                if len(coords) < 4:
                    return
                try:
                    p = Polygon(coords)
                    if not p.is_valid or p.is_empty:
                        p = p.buffer(0)
                    if p.is_empty:
                        return
                except Exception:
                    return
                gb = p.bounds
                area_deg = (gb[2] - gb[0]) * (gb[3] - gb[1])
                if area_deg < 0.00002:
                    return
                gk = "park" if t.get("leisure") in ("park", "pitch") else ("crop" if t.get("landuse") in ("meadow", "orchard") else "forest")
                min_z = 5 if area_deg > 0.01 else (7 if area_deg > 0.001 else (9 if area_deg > 0.0002 else 11))
                layers["green"].append((p, {"k": gk}, min_z, max_z, gb))

        def area(self, a):
            t = a.tags
            al = t.get("admin_level")
            is_country = t.get("boundary") == "administrative" and al == "2" and (
                "Cambodia" in (t.get("name:en") or "") or t.get("ISO3166-1") == "KH"
            )
            is_prov = t.get("boundary") == "administrative" and al == "4"
            is_lake = t.get("natural") == "water" or t.get("water") in ("lake", "river", "reservoir")
            is_park = (
                t.get("boundary") in ("national_park", "protected_area")
                or t.get("leisure") == "nature_reserve"
                or t.get("landuse") == "forest"
                or t.get("natural") in ("wood", "wetland")
            )
            if not (is_country or is_prov or is_lake or is_park):
                return
            try:
                polys = []
                for ring in a.outer_rings():
                    ext = [(nd.lon, nd.lat) for nd in ring if nd.location.valid()]
                    if len(ext) < 4:
                        continue
                    holes = [[(nd.lon, nd.lat) for nd in ir if nd.location.valid()] for ir in a.inner_rings(ring)]
                    holes = [h for h in holes if len(h) >= 4]
                    polys.append(Polygon(ext, holes))
                if not polys:
                    return
                mp = polys[0] if len(polys) == 1 else MultiPolygon(polys)
                if not mp.is_valid:
                    mp = mp.buffer(0)
                if mp.is_empty:
                    return
            except Exception:
                return
            gb = mp.bounds
            if gb[2] < CAM_BBOX[0] or gb[0] > CAM_BBOX[2] or gb[3] < CAM_BBOX[1] or gb[1] > CAM_BBOX[3]:
                return
            if is_country:
                mp_s = mp.simplify(0.004, preserve_topology=True)
                layers["country"].append((mp_s, {"n": "Cambodia"}, MIN_ZOOM, max_z, mp_s.bounds))
            elif is_prov:
                g_b = mp.boundary.simplify(0.003, preserve_topology=True)
                if not g_b.is_empty:
                    layers["borders"].append((g_b, {"lvl": 4, "n": (t.get("name:en") or t.get("name") or "")[:30]}, MIN_ZOOM, max_z, g_b.bounds))
            elif is_lake:
                area_deg = (gb[2] - gb[0]) * (gb[3] - gb[1])
                min_z = 5 if area_deg > 0.002 else (7 if area_deg > 0.0003 else 9)
                layers["water_polys"].append((mp.simplify(0.0002, preserve_topology=True), {"k": t.get("water", "water")}, min_z, max_z, gb))
            elif is_park:
                area_deg = (gb[2] - gb[0]) * (gb[3] - gb[1])
                if area_deg < 0.00008:
                    return
                min_z = 5 if area_deg > 0.01 else (7 if area_deg > 0.001 else 9)
                layers["green"].append((mp.simplify(0.0005, preserve_topology=True), {"k": "forest"}, min_z, max_z, gb))

    handler = H()
    handler.apply_file(args.pbf, locations=True, idx="flex_mem")
    print(
        f"[1/3] Extracted in {time.time() - t0:.1f}s: "
        f"roads={handler.n_roads}, bridges={handler.n_bridges}, buildings={handler.n_bldgs}, "
        f"water={len(layers['water_polys'])}+{len(layers['water_lines'])}, green={len(layers['green'])}"
    )
    print(f"[2/3] Writing {len(signs)} real OSM national road signs: {dict(sign_counts)}")
    os.makedirs(os.path.dirname(os.path.abspath(args.out_signs)), exist_ok=True)
    with open(args.out_signs, "w", encoding="utf-8") as f:
        json.dump(signs, f, ensure_ascii=False, separators=(",", ":"))
    print(f"      Signs size: {os.path.getsize(args.out_signs) / 1024:.1f} KB")

    # Encode MBTiles zoom-by-zoom
    tmp_path = args.out_mbtiles + ".tmp"
    os.makedirs(os.path.dirname(os.path.abspath(args.out_mbtiles)), exist_ok=True)
    if os.path.exists(tmp_path):
        os.remove(tmp_path)
    con = sqlite3.connect(tmp_path)
    con.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    con.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    con.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")

    total_tiles = 0
    for z in range(MIN_ZOOM, max_z + 1):
        tz = time.time()
        buckets = defaultdict(lambda: defaultdict(list))
        for lname, feats in layers.items():
            for geom, props, min_zf, max_zf, gb in feats:
                if z < min_zf or z > max_zf:
                    continue
                x0, y0 = lnglat_to_tile(gb[0], gb[3], z)
                x1, y1 = lnglat_to_tile(gb[2], gb[1], z)
                for tx in range(x0, x1 + 1):
                    for ty in range(y0, y1 + 1):
                        buckets[(tx, ty)][lname].append((geom, props, gb))

        rows = []
        simp_tol = 0.0 if z >= 12 else (360.0 / (1 << z) / 650.0)
        for (tx, ty), lmap in buckets.items():
            lon_w, lat_s, lon_e, lat_n = tile_bounds_lnglat(z, tx, ty)
            if lon_e < CAM_BBOX[0] or lon_w > CAM_BBOX[2] or lat_n < CAM_BBOX[1] or lat_s > CAM_BBOX[3]:
                continue
            my_s, my_n = merc_y(lat_s), merc_y(lat_n)
            span_lon = lon_e - lon_w
            span_my = my_n - my_s
            pad_x = span_lon * 0.03
            pad_y = (lat_n - lat_s) * 0.03
            cb_w, cb_s, cb_e, cb_n = lon_w - pad_x, lat_s - pad_y, lon_e + pad_x, lat_n + pad_y
            clip_box = None

            mvt_layers = []
            for lname, items in lmap.items():
                encoded = []
                for geom, props, gb in items:
                    g = geom
                    if g.geom_type != "Point":
                        fully_inside = (gb[0] >= cb_w and gb[2] <= cb_e and gb[1] >= cb_s and gb[3] <= cb_n)
                        if not fully_inside:
                            if clip_box is None:
                                clip_box = box(cb_w, cb_s, cb_e, cb_n)
                            try:
                                g = g.intersection(clip_box)
                                if g.is_empty:
                                    continue
                            except Exception:
                                continue
                        if simp_tol > 0.0 and lname not in ("roads", "bridge_l1", "buildings"):
                            try:
                                g = g.simplify(simp_tol, preserve_topology=True)
                                if g.is_empty:
                                    continue
                            except Exception:
                                pass
                    mg = project_geom(g, lon_w, my_s, span_lon, span_my)
                    if mg is None:
                        continue
                    if mg.geom_type in ("LineString", "MultiLineString") and mg.length < 1.5 and z <= 10:
                        continue
                    encoded.append({"geometry": mg, "properties": props})
                if encoded:
                    mvt_layers.append({"name": lname, "features": encoded})
            if not mvt_layers:
                continue
            raw = mapbox_vector_tile.encode(mvt_layers, default_options={"extents": EXTENT, "quantize_bounds": None})
            gz = gzip.compress(raw, compresslevel=6 if z >= 12 else 9)
            tms_y = (1 << z) - 1 - ty
            rows.append((z, tx, tms_y, gz))

        con.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", rows)
        con.commit()
        total_tiles += len(rows)
        print(f"  z{z:2d}: {len(rows):5d} tiles in {time.time() - tz:.1f}s")

    meta = {
        "name": "Cambodia 3D Unified",
        "format": "pbf",
        "type": "baselayer",
        "version": "3.0",
        "minzoom": str(MIN_ZOOM),
        "maxzoom": str(max_z),
        "bounds": f"{CAM_BBOX[0]},{CAM_BBOX[1]},{CAM_BBOX[2]},{CAM_BBOX[3]}",
        "center": "104.90,12.55,7",
        "json": json.dumps({
            "vector_layers": [
                {"id": k, "minzoom": MIN_ZOOM, "maxzoom": max_z}
                for k in sorted(layers.keys())
            ]
        }),
    }
    con.executemany("INSERT INTO metadata VALUES (?, ?)", list(meta.items()))
    con.commit()
    con.execute("VACUUM")
    con.close()
    if os.path.exists(args.out_mbtiles):
        os.remove(args.out_mbtiles)
    os.replace(tmp_path, args.out_mbtiles)
    mb = os.path.getsize(args.out_mbtiles) / 1048576.0
    print(f"[DONE] {args.out_mbtiles}: {total_tiles} tiles, {mb:.2f} MB in {time.time() - t0:.1f}s total")


if __name__ == "__main__":
    main()
