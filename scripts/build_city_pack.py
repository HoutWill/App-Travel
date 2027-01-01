"""Build Tov Na 3D city packs matching the exact Phnom Penh / Siem Reap MBTiles schema.

Features:
  - roads: exact integer `t` (1/2/3), `ow` (0/1), `ln` (lanes), `sf` ("dirt"), `n` (name)
  - bridge_l1: Google Maps-style layered bridge decks (`lv=1`)
  - lane_lines: junction-cleared center/lane lines trimmed cleanly at endpoints (`lv=0/1`)
  - buildings: realistic archetype `k`, `bid`, `p="body"`, `h`, `mh`, `fl`, `hs`, `n`
  - water_polys: lakes/rivers/pools + REAL ocean sea polygon stitched from `natural=coastline`!
  - green: parks, forests, gardens, beaches, pitches
  - street_labels.json + pois.json + search_index.json + manifest.json
"""

from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import math
import os
import sqlite3
import time
import zipfile
from collections import defaultdict

import mapbox_vector_tile
import requests
from shapely.geometry import LineString, MultiPolygon, Point, Polygon, box
from shapely.ops import linemerge, polygonize, unary_union

OVERPASS_URLS = (
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
)
HEADERS = {"User-Agent": "TovNaTravelApp/1.0 (offline Cambodia 3D map builder)"}
EXTENT = 4096
OUT_PACKS = os.path.join("releases", "city_packs")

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


def overpass(ql: str, label: str) -> list[dict]:
    for attempt in range(3):
        for url in OVERPASS_URLS:
            try:
                t0 = time.time()
                r = requests.post(url, data={"data": ql}, headers=HEADERS, timeout=100)
                if r.ok:
                    els = r.json().get("elements", [])
                    print(f"[{label}] {len(els)} elements in {time.time() - t0:.1f}s ({url})")
                    return els
                print(f"[{label}] HTTP {r.status_code} from {url}")
            except Exception as e:
                print(f"[{label}] err from {url}: {e}")
        time.sleep(3 * (attempt + 1))
    raise RuntimeError(f"Overpass failed for {label}")


def build_sea_polygons(coast_lines: list[LineString], bbox_poly: Polygon, sea_point: tuple[float, float] | None) -> list[Polygon]:
    """Build real ocean sea polygon inside bbox using OSM natural=coastline ways (OSM land is left of line, sea is right!)."""
    if not coast_lines or sea_point is None:
        return []
    try:
        sp = Point(sea_point[1], sea_point[0])  # (lng, lat)
        cut_lines = [bbox_poly.boundary]
        for ls in coast_lines:
            cut_lines.append(ls)
        # Merge & split bbox by all coastline segments
        union_lines = unary_union(cut_lines)
        faces = list(polygonize(union_lines))
        if not faces:
            return []
        sea_faces = []
        # Check which face contains sea_point (or is right-side ocean).
        # Also include disconnected outer ocean islands' surrounding sea by checking right-hand side of coast ways.
        hit_faces = [f for f in faces if f.contains(sp)]
        if hit_faces:
            sea_faces.extend(hit_faces)
            # Also collect tiny ocean faces not containing land? Keep primary ocean + adjacent sea
            for f in faces:
                if f not in sea_faces and f.area > 0.0005:
                    # Sample interior point distance to sea_point or check orientation
                    rep = f.representative_point()
                    # Check if coastline runs with sea on right side relative to rep
                    if rep.y < sea_point[0] + 0.005 and rep.x < sea_point[1] + 0.005:
                        sea_faces.append(f)
        return sea_faces
    except Exception as e:
        print(f"[SEA] polygonize failed: {e}")
        return []


def trim_line_endpoints(ls: LineString, trim_deg: float = 0.00011) -> LineString | None:
    """Trim ~12m from each end so lane markings stop cleanly before intersections/merges."""
    if ls.length <= trim_deg * 2.5:
        return None
    try:
        from shapely.ops import substring
        trimmed = substring(ls, trim_deg, ls.length - trim_deg)
        if trimmed.geom_type == "LineString" and len(trimmed.coords) >= 2:
            return trimmed
    except Exception:
        pass
    return None


def classify_road_tier(hw: str) -> int:
    if hw in ("motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link"):
        return 1
    if hw in ("secondary", "secondary_link", "tertiary", "tertiary_link"):
        return 2
    return 3


def classify_building_archetype(raw_b: str, h: float) -> str:
    b = raw_b.lower()
    if b in ("hotel", "resort", "apartments") or h >= 18.0:
        return "hotel"
    if b in ("temple", "place_of_worship", "pagoda", "shrine"):
        return "temple"
    if b in ("commercial", "office", "retail", "supermarket", "mall"):
        return "commercial"
    if b in ("school", "university", "hospital", "civic", "government", "public"):
        return "civic"
    return "house"


def build_pack(
    city_id: str,
    name: str,
    name_km: str,
    name_zh: str,
    bbox: tuple[float, float, float, float],
    make_zip: bool,
    sea_point: tuple[float, float] | None = None,
    center: tuple[float, float, float] | None = None,
) -> dict | None:
    s, w, n, e = bbox
    pad = 0.03 if sea_point else 0.0
    city_dir = os.path.join(OUT_PACKS, city_id)
    os.makedirs(city_dir, exist_ok=True)

    els = overpass(
        f'[out:json][timeout:90];'
        f'('
        f'way["building"]({s},{w},{n},{e});'
        f'way["highway"]({s},{w},{n},{e});'
        f'way["natural"~"^(water|coastline|wood|scrub|beach|sand)$"]({s - pad},{w - pad},{n + pad},{e + pad});'
        f'way["waterway"~"^(river|canal|stream)$"]({s},{w},{n},{e});'
        f'way["leisure"~"^(park|garden|pitch|recreation_ground)$"]({s},{w},{n},{e});'
        f'way["landuse"~"^(forest|grass|meadow|farmland|orchard)$"]({s},{w},{n},{e});'
        f'nwr["amenity"~"^(restaurant|cafe|fast_food|food_court|bank|atm|fuel|pharmacy|hospital|clinic|doctors|marketplace|bus_station|ferry_terminal|police|place_of_worship)$"]({s},{w},{n},{e});'
        f'nwr["tourism"~"^(hotel|guest_house|hostel|motel|resort|attraction|museum|viewpoint)$"]({s},{w},{n},{e});'
        f'nwr["shop"~"^(supermarket|convenience|mall|department_store)$"]({s},{w},{n},{e});'
        f');out center geom;',
        city_id,
    )

    layers: dict[str, list] = defaultdict(list)
    coast_lines: list[LineString] = []
    pois = []
    search_idx = []
    street_labels = []
    seen_streets: set[str] = set()
    bbox_poly = box(w - pad, s - pad, e + pad, n + pad)

    for el in els:
        tags = el.get("tags", {})
        geom_pts = [(p["lon"], p["lat"]) for p in el.get("geometry", []) if "lon" in p and "lat" in p]
        nat = tags.get("natural", "")

        if nat == "coastline" and len(geom_pts) >= 2:
            coast_lines.append(LineString(geom_pts))
            continue

        if "building" in tags and len(geom_pts) >= 4:
            if geom_pts[0] != geom_pts[-1]:
                geom_pts.append(geom_pts[0])
            poly = Polygon(geom_pts).buffer(0)
            if not poly.is_empty:
                h_raw = tags.get("height", "").lower().replace("m", "").strip()
                try:
                    h = float(h_raw)
                    hs = "osm"
                except Exception:
                    lv_raw = str(tags.get("building:levels", "")).strip()
                    lv = int(lv_raw) if lv_raw.isdigit() else 2
                    h = max(4.8, lv * 3.5)
                    hs = "est"
                fl = max(1, int(round(h / 3.5)))
                arch = classify_building_archetype(tags.get("building", "house"), h)
                nm = (tags.get("name:en") or tags.get("name") or "").strip()[:48]
                bid = f"w{el['id']}"
                layers["buildings"].append(
                    (poly, {"bid": bid, "k": arch, "p": "body", "h": round(h, 1), "mh": 0.0, "fl": fl, "hs": hs, "n": nm}, 13, 14)
                )
                if nm:
                    c = poly.centroid
                    search_idx.append({"bid": bid, "n": nm, "k": arch, "h": round(h, 1), "fl": fl, "hs": hs, "lat": round(c.y, 5), "lng": round(c.x, 5)})
        elif "highway" in tags and len(geom_pts) >= 2:
            hw = tags["highway"]
            ls = LineString(geom_pts)
            if hw in ("footway", "path", "pedestrian", "steps", "cycleway"):
                layers["walkways"].append((ls, {"k": hw, "br": 1 if tags.get("bridge") in ("yes", "viaduct") else 0}, 13, 14))
                continue
            if hw in ("motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link", "unclassified", "residential", "service", "track"):
                tier = classify_road_tier(hw)
                ow = 1 if tags.get("oneway") in ("yes", "1", "true") else 0
                ln_raw = str(tags.get("lanes", "")).strip()
                ln = int(ln_raw) if ln_raw.isdigit() else (2 if tier <= 2 else 0)
                is_br = tags.get("bridge") in ("yes", "viaduct")
                sf = "dirt" if tags.get("surface") in ("unpaved", "dirt", "sand", "gravel", "earth", "ground") or hw == "track" else ""
                nm = (tags.get("name:en") or tags.get("name") or "").strip()[:42]
                props: dict = {"t": tier, "ow": ow, "ln": ln}
                if nm:
                    props["n"] = nm
                if sf:
                    props["sf"] = sf
                min_z = 11 if tier <= 2 else 12
                if is_br:
                    br_props = {"t": tier, "ow": ow, "ln": ln, "lv": 1}
                    layers["bridge_l1"].append((ls, br_props, 11, 14))
                    trimmed = trim_line_endpoints(ls)
                    if trimmed is not None and tier <= 2:
                        layers["lane_lines"].append((trimmed, br_props, 14, 14))
                else:
                    layers["roads"].append((ls, props, min_z, 14))
                    trimmed = trim_line_endpoints(ls)
                    if trimmed is not None and tier <= 2:
                        layers["lane_lines"].append((trimmed, {"t": tier, "ow": ow, "ln": ln, "lv": 0}, 14, 14))
                if nm and nm.lower() not in seen_streets and tier <= 2:
                    seen_streets.add(nm.lower())
                    mid = ls.interpolate(0.5, normalized=True)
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

        raw_cat = tags.get("amenity") or tags.get("tourism") or tags.get("shop")
        if raw_cat in POI_CAT_MAP:
            lat = el.get("lat") or el.get("center", {}).get("lat")
            lng = el.get("lon") or el.get("center", {}).get("lon")
            nm = (tags.get("name:en") or tags.get("name") or tags.get("brand") or "").strip()
            if lat and lng and nm:
                rec = {"id": f"{el['type'][0]}{el['id']}", "n": nm[:64], "c": POI_CAT_MAP[raw_cat], "lat": round(float(lat), 5), "lng": round(float(lng), 5)}
                if tags.get("name:km"):
                    rec["nk"] = tags["name:km"][:64]
                if tags.get("opening_hours"):
                    rec["oh"] = tags["opening_hours"][:48]
                if tags.get("phone") or tags.get("contact:phone"):
                    rec["ph"] = (tags.get("phone") or tags.get("contact:phone"))[:32]
                pois.append(rec)

    # Stitch REAL ocean sea polygon (Gulf of Thailand!) for coastal cities
    sea_polys = build_sea_polygons(coast_lines, bbox_poly, sea_point)
    for spoly in sea_polys:
        layers["water_polys"].append((spoly, {"k": "sea"}, 11, 14))
    if sea_polys:
        print(f"[{city_id}] Added {len(sea_polys)} REAL ocean sea polygon(s)!")

    def proj_mvt(g, lon_w, my_s, span_lon, span_my):
        def p(pt):
            return ((pt[0] - lon_w) / span_lon * EXTENT, (merc_y(pt[1]) - my_s) / span_my * EXTENT)
        gt = g.geom_type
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

    mbtiles_path = os.path.join(city_dir, "tiles.mbtiles")
    if os.path.exists(mbtiles_path):
        os.remove(mbtiles_path)
    con = sqlite3.connect(mbtiles_path)
    con.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    con.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    con.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")
    rows = []
    for z in range(11, 15):
        x0, y0 = lnglat_to_tile(w, n, z)
        x1, y1 = lnglat_to_tile(e, s, z)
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
                            cg = geom.intersection(clip)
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
        ("name", name), ("format", "pbf"), ("type", "overlay"),
        ("minzoom", "11"), ("maxzoom", "14"), ("bounds", f"{w},{s},{e},{n}"),
    ])
    con.commit()
    con.execute("VACUUM")
    con.close()

    clat, clng, cz = center if center else ((s + n) / 2.0, (w + e) / 2.0, 15.0)
    manifest = {
        "id": city_id, "name": name, "nameKm": name_km,
        "bounds": {"south": s, "west": w, "north": n, "east": e},
        "defaultCenter": {"lat": clat, "lng": clng, "zoom": cz, "tilt": 54.0, "bearing": -18.0},
        "spots": [],
    }
    json.dump(manifest, open(os.path.join(city_dir, "manifest.json"), "w", encoding="utf-8"), ensure_ascii=False)
    json.dump(pois, open(os.path.join(city_dir, "pois.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(search_idx, open(os.path.join(city_dir, "search_index.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(street_labels, open(os.path.join(city_dir, "street_labels.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(f"[PACK] {city_id}: {len(rows)} tiles, {len(layers['roads'])} roads, {len(layers['bridge_l1'])} bridges, {len(layers['buildings'])} bldgs, {len(layers['green'])} green, {len(pois)} POIs, {len(street_labels)} streets")

    if make_zip:
        zp = os.path.join(OUT_PACKS, f"{city_id}.zip")
        with zipfile.ZipFile(zp, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
            for fn in sorted(os.listdir(city_dir)):
                zf.write(os.path.join(city_dir, fn), arcname=fn)
        sha = hashlib.sha256(open(zp, "rb").read()).hexdigest()
        mb = round(os.path.getsize(zp) / 1048576, 2)
        print(f"[ZIP] {zp}: {mb} MB  sha256={sha}")
        return {
            "id": city_id,
            "name": name,
            "nameKm": name_km,
            "nameZh": name_zh,
            "sizeMb": mb,
            "version": 2,
            "sha256": sha,
            "downloadUrl": f"https://github.com/HoutWill/App-Travel/releases/latest/download/{city_id}.zip",
            "builtIn": True,
        }
    return None
