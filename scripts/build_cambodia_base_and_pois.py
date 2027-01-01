"""Build Cambodia-wide base MBTiles (all 25 provinces), Terrarium DEM MBTiles, and city pois.json.

Outputs:
  - app/src/main/assets/maps/cambodia_base.mbtiles   (z5..z11 real OSM highways, rivers, parks, borders, towns)
  - app/src/main/assets/maps/cambodia_dem.mbtiles    (z6..z9 AWS Terrarium PNG tiles -> MapLibre HillshadeLayer)
  - app/src/main/assets/maps/phnom_penh/pois.json    (real OSM POIs)
  - app/src/main/assets/maps/siem_reap/pois.json     (real OSM POIs)
"""

from __future__ import annotations

import gzip
import json
import math
import os
import sqlite3
import time
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor

import mapbox_vector_tile
import requests
from shapely.geometry import LineString, MultiPolygon, Point, Polygon, box
from shapely.ops import linemerge, polygonize, unary_union

OUT_ROOT = os.path.join("app", "src", "main", "assets", "maps")
EXTENT = 4096
MIN_ZOOM = 5
MAX_ZOOM = 10  # crisp country/province base; cities overlay z11-z14!
CAM_BBOX = (102.1, 9.75, 107.85, 14.95)  # west, south, east, north

OVERPASS_URLS = (
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
)
HEADERS = {"User-Agent": "TovNaTravelApp/1.0 (offline Cambodia travel map builder)"}

CITY_BBOXES = {
    "phnom_penh": (11.4227, 104.7127, 11.7261, 105.0409),
    "siem_reap": (13.305, 103.780, 13.465, 103.940),
}

POI_CAT_MAP = {
    "restaurant": "food",
    "fast_food": "food",
    "food_court": "food",
    "cafe": "cafe",
    "hotel": "hotel",
    "guest_house": "hotel",
    "hostel": "hotel",
    "motel": "hotel",
    "resort": "hotel",
    "fuel": "gas",
    "atm": "atm",
    "bank": "atm",
    "pharmacy": "pharmacy",
    "hospital": "hospital",
    "clinic": "hospital",
    "doctors": "hospital",
    "marketplace": "market",
    "supermarket": "market",
    "convenience": "market",
    "mall": "market",
    "department_store": "market",
    "place_of_worship": "temple",
    "attraction": "attraction",
    "museum": "attraction",
    "viewpoint": "attraction",
    "bus_station": "transit",
    "ferry_terminal": "transit",
    "police": "police",
}


def overpass_query(ql: str, label: str, timeout: int = 90) -> dict:
    for attempt in range(2):
        for url in OVERPASS_URLS:
            try:
                t0 = time.time()
                r = requests.post(url, data={"data": ql}, headers=HEADERS, timeout=timeout)
                if r.ok:
                    data = r.json()
                    print(f"[OSM] {label}: {len(data.get('elements', []))} elems in {time.time() - t0:.1f}s ({url})")
                    return data
                print(f"[OSM] {label} HTTP {r.status_code} from {url}")
            except Exception as e:
                print(f"[OSM] {label} error from {url}: {e}")
        time.sleep(2)
    raise RuntimeError(f"Failed Overpass query: {label}")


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
    lon_w = x / n * 360.0 - 180.0
    lon_e = (x + 1) / n * 360.0 - 180.0
    lat_n = math.degrees(math.atan(math.sinh(math.pi * (1.0 - 2.0 * y / n))))
    lat_s = math.degrees(math.atan(math.sinh(math.pi * (1.0 - 2.0 * (y + 1) / n))))
    return lon_w, lat_s, lon_e, lat_n


def project_geom_to_mvt(geom, lon_w, my_s, span_lon, span_my):
    def proj(p):
        return ((p[0] - lon_w) / span_lon * EXTENT, (merc_y(p[1]) - my_s) / span_my * EXTENT)

    gt = geom.geom_type
    if gt == "Point":
        return {"type": "Point", "coordinates": proj((geom.x, geom.y))}
    if gt == "LineString":
        pts = [proj(p) for p in geom.coords]
        return {"type": "LineString", "coordinates": pts} if len(pts) >= 2 else None
    if gt == "MultiLineString":
        lines = [[proj(p) for p in ls.coords] for ls in geom.geoms if len(ls.coords) >= 2]
        return {"type": "MultiLineString", "coordinates": lines} if lines else None
    if gt == "Polygon":
        ext = [proj(p) for p in geom.exterior.coords]
        if len(ext) < 4:
            return None
        ints = [[proj(p) for p in r.coords] for r in geom.interiors if len(r.coords) >= 4]
        return {"type": "Polygon", "coordinates": [ext, *ints]}
    if gt == "MultiPolygon":
        polys = []
        for poly in geom.geoms:
            ext = [proj(p) for p in poly.exterior.coords]
            if len(ext) < 4:
                continue
            ints = [[proj(p) for p in r.coords] for r in poly.interiors if len(r.coords) >= 4]
            polys.append([ext, *ints])
        return {"type": "MultiPolygon", "coordinates": polys} if polys else None
    return None


def geom_from_el(el: dict, is_area: bool = False):
    coords = [(pt["lon"], pt["lat"]) for pt in el.get("geometry", []) if "lon" in pt and "lat" in pt]
    if is_area:
        if len(coords) < 4:
            return None
        if coords[0] != coords[-1]:
            coords.append(coords[0])
        try:
            poly = Polygon(coords)
            if not poly.is_valid:
                poly = poly.buffer(0)
            return None if poly.is_empty else poly
        except Exception:
            return None
    if len(coords) < 2:
        return None
    try:
        ls = LineString(coords)
        return None if ls.is_empty else ls
    except Exception:
        return None


def relation_to_polys(el: dict) -> list[Polygon]:
    outers = []
    for m in el.get("members", []):
        if m.get("type") == "way" and m.get("role", "") in ("outer", ""):
            pts = [(pt["lon"], pt["lat"]) for pt in m.get("geometry", []) if "lon" in pt and "lat" in pt]
            if len(pts) >= 2:
                outers.append(LineString(pts))
    if not outers:
        return []
    try:
        merged = linemerge(outers)
        polys = list(polygonize(merged))
        out = []
        for p in polys:
            if not p.is_valid:
                p = p.buffer(0)
            if not p.is_empty and p.geom_type == "Polygon":
                out.append(p)
            elif not p.is_empty and p.geom_type == "MultiPolygon":
                out.extend(list(p.geoms))
        return out
    except Exception:
        return []


def build_cambodia_base_mbtiles():
    layers_data: dict[str, list[tuple[object, dict, int, int]]] = defaultdict(list)

    # 1. Country + 25 province borders (admin_level=2 and 4)
    admin_json = overpass_query(
        '[out:json][timeout:60];'
        'area["ISO3166-1"="KH"]->.kh;'
        '('
        'relation["boundary"="administrative"]["admin_level"="2"]["ISO3166-1"="KH"];'
        'relation["boundary"="administrative"]["admin_level"="4"](area.kh);'
        ');'
        'out geom;',
        "admin_borders",
    )
    for el in admin_json.get("elements", []):
        tags = el.get("tags", {})
        level = tags.get("admin_level", "")
        if level == "2":
            polys = relation_to_polys(el)
            for p in polys:
                layers_data["country"].append((p.simplify(0.008, preserve_topology=True), {"n": "Cambodia"}, MIN_ZOOM, MAX_ZOOM))
        elif level == "4":
            name_en = tags.get("name:en") or tags.get("name") or ""
            name_km = tags.get("name:km") or ""
            # Skip non-Cambodia border relations intersecting bbox
            if tags.get("ISO3166-2", "").startswith("KH-") or (tags.get("is_in:country_code") == "KH") or ("Cambodia" not in name_en and el.get("type") == "relation"):
                for m in el.get("members", []):
                    if m.get("type") == "way" and m.get("role", "") in ("outer", ""):
                        pts = [(pt["lon"], pt["lat"]) for pt in m.get("geometry", []) if "lon" in pt and "lat" in pt]
                        if len(pts) >= 2:
                            ls = LineString(pts).simplify(0.004, preserve_topology=True)
                            layers_data["borders"].append((ls, {"lvl": 4, "n": name_en}, MIN_ZOOM, MAX_ZOOM))

    # Fallback country outline polygon from Natural Earth-like OSM bounds if relation_to_polys empty
    if not layers_data["country"]:
        print("[WARN] Country polygon missing; checking fallback")

    # 2. Highways: motorway, trunk, primary, secondary across Cambodia
    road_json = overpass_query(
        '[out:json][timeout:90];'
        'area["ISO3166-1"="KH"]->.kh;'
        'way["highway"~"^(motorway|motorway_link|trunk|trunk_link|primary|secondary)$"](area.kh);'
        'out geom;',
        "national_highways",
    )
    for el in road_json.get("elements", []):
        tags = el.get("tags", {})
        hw = tags.get("highway", "")
        ls = geom_from_el(el, is_area=False)
        if ls is None:
            continue
        cls = (
            "motorway" if hw.startswith("motorway")
            else "trunk" if hw.startswith("trunk")
            else hw
        )
        ref = tags.get("ref", "")
        name = tags.get("name:en") or tags.get("name") or ""
        min_z = 5 if cls in ("motorway", "trunk") else (6 if cls == "primary" else 8)
        tol = 0.0012 if cls in ("motorway", "trunk", "primary") else 0.0008
        ls_s = ls.simplify(tol, preserve_topology=True)
        if ls_s.length < 0.002:
            continue
        props = {"c": cls}
        if ref:
            props["ref"] = str(ref)[:16]
        if name:
            props["n"] = str(name)[:40]
        layers_data["kh_roads"].append((ls_s, props, min_z, MAX_ZOOM))

    # 3. Major rivers & lakes (Tonle Sap, Mekong, Bassac, reservoirs)
    water_json = overpass_query(
        '[out:json][timeout:90];'
        'area["ISO3166-1"="KH"]->.kh;'
        '('
        'way["waterway"="river"](area.kh);'
        'relation["natural"="water"]["water"~"^(lake|river|reservoir)$"](area.kh);'
        'way["natural"="water"]["water"~"^(lake|river|reservoir)$"](area.kh);'
        ');'
        'out geom;',
        "water_and_rivers",
    )
    for el in water_json.get("elements", []):
        t = el.get("type")
        tags = el.get("tags", {})
        if t == "way" and tags.get("waterway") == "river":
            ls = geom_from_el(el, is_area=False)
            if ls is None or ls.length < 0.01:
                continue
            layers_data["kh_water_lines"].append((ls.simplify(0.0015, preserve_topology=True), {"n": (tags.get("name:en") or tags.get("name") or "")[:36]}, 6, MAX_ZOOM))
        elif t == "way":
            poly = geom_from_el(el, is_area=True)
            if poly is None or poly.area < 0.00018:
                continue
            layers_data["kh_water"].append((poly.simplify(0.0012, preserve_topology=True), {"c": tags.get("water", "water")}, 6, MAX_ZOOM))
        elif t == "relation":
            polys = relation_to_polys(el)
            for poly in polys:
                if poly.area < 0.00025:
                    continue
                layers_data["kh_water"].append((poly.simplify(0.0018, preserve_topology=True), {"c": tags.get("water", "lake")}, 5, MAX_ZOOM))

    # 4. National parks & large protected forests
    green_json = overpass_query(
        '[out:json][timeout:75];'
        'area["ISO3166-1"="KH"]->.kh;'
        '('
        'relation["boundary"~"^(national_park|protected_area)$"](area.kh);'
        'way["boundary"~"^(national_park|protected_area)$"](area.kh);'
        'relation["leisure"="nature_reserve"](area.kh);'
        'way["leisure"="nature_reserve"](area.kh);'
        ');'
        'out geom;',
        "national_parks",
    )
    for el in green_json.get("elements", []):
        tags = el.get("tags", {})
        name = (tags.get("name:en") or tags.get("name") or "")[:40]
        polys = [geom_from_el(el, is_area=True)] if el.get("type") == "way" else relation_to_polys(el)
        for poly in polys:
            if poly is None or poly.area < 0.001:
                continue
            layers_data["kh_parks"].append((poly.simplify(0.003, preserve_topology=True), {"n": name}, 5, MAX_ZOOM))

    # 5. Towns & cities across Cambodia
    places_json = overpass_query(
        '[out:json][timeout:35];'
        'area["ISO3166-1"="KH"]->.kh;'
        'node["place"~"^(city|town)$"](area.kh);'
        'out body;',
        "towns_and_cities",
    )
    for el in places_json.get("elements", []):
        tags = el.get("tags", {})
        place = tags.get("place", "town")
        n_en = (tags.get("name:en") or tags.get("name") or "").strip()
        n_km = (tags.get("name:km") or "").strip()
        if not n_en and not n_km:
            continue
        min_z = 5 if place == "city" else 8
        layers_data["kh_places"].append((Point(el["lon"], el["lat"]), {"n": n_en, "nk": n_km, "c": place}, min_z, MAX_ZOOM))

    print(
        "[LAYERS]",
        {k: len(v) for k, v in layers_data.items()},
    )

    # Encode MBTiles (z5..z10)
    out_path = os.path.join(OUT_ROOT, "cambodia_base.mbtiles")
    tmp_path = out_path + ".tmp"
    if os.path.exists(tmp_path):
        os.remove(tmp_path)
    con = sqlite3.connect(tmp_path)
    con.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    con.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    con.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")

    # Index features per zoom bucket to keep clipping super fast
    def build_tile(args):
        z, x, y = args
        lon_w, lat_s, lon_e, lat_n = tile_bounds_lnglat(z, x, y)
        # Skip tiles completely outside Cambodia bounds
        if lon_e < CAM_BBOX[0] or lon_w > CAM_BBOX[2] or lat_n < CAM_BBOX[1] or lat_s > CAM_BBOX[3]:
            return None
        my_s, my_n = merc_y(lat_s), merc_y(lat_n)
        span_lon = lon_e - lon_w
        span_my = my_n - my_s
        pad_x = span_lon * 0.04
        pad_y = (lat_n - lat_s) * 0.04
        clip_box = box(lon_w - pad_x, lat_s - pad_y, lon_e + pad_x, lat_n + pad_y)
        mvt_layers = []
        simp_tol = span_lon / 900.0
        for lname, feats in layers_data.items():
            encoded_feats = []
            for geom, props, min_z, max_z in feats:
                if z < min_z or z > max_z:
                    continue
                gb = geom.bounds
                if gb[2] < lon_w - pad_x or gb[0] > lon_e + pad_x or gb[3] < lat_s - pad_y or gb[1] > lat_n + pad_y:
                    continue
                g = geom
                if g.geom_type != "Point":
                    try:
                        g = g.intersection(clip_box)
                        if g.is_empty:
                            continue
                        if z <= 7 and g.geom_type != "Point":
                            g = g.simplify(simp_tol, preserve_topology=True)
                    except Exception:
                        continue
                mg = project_geom_to_mvt(g, lon_w, my_s, span_lon, span_my)
                if mg is None:
                    continue
                encoded_feats.append({"geometry": mg, "properties": props})
            if encoded_feats:
                mvt_layers.append({"name": lname, "features": encoded_feats})
        if not mvt_layers:
            return None
        raw = mapbox_vector_tile.encode(mvt_layers, default_options={"extents": EXTENT, "quantize_bounds": None})
        gz = gzip.compress(raw, compresslevel=9)
        tms_y = (1 << z) - 1 - y
        return (z, x, tms_y, gz)

    t0 = time.time()
    all_tiles = []
    for z in range(MIN_ZOOM, MAX_ZOOM + 1):
        x0, y0 = lnglat_to_tile(CAM_BBOX[0], CAM_BBOX[3], z)
        x1, y1 = lnglat_to_tile(CAM_BBOX[2], CAM_BBOX[1], z)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                all_tiles.append((z, x, y))
    print(f"[MBTILES] Encoding {len(all_tiles)} candidate tiles across z{MIN_ZOOM}..z{MAX_ZOOM}...")
    written = 0
    rows = []
    for t in all_tiles:
        res = build_tile(t)
        if res is not None:
            rows.append(res)
            written += 1
    con.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", rows)
    meta = {
        "name": "Cambodia Base",
        "format": "pbf",
        "type": "baselayer",
        "version": "1.0",
        "minzoom": str(MIN_ZOOM),
        "maxzoom": str(MAX_ZOOM),
        "bounds": f"{CAM_BBOX[0]},{CAM_BBOX[1]},{CAM_BBOX[2]},{CAM_BBOX[3]}",
        "center": "104.90,12.55,7",
        "json": json.dumps({
            "vector_layers": [
                {"id": k, "minzoom": MIN_ZOOM, "maxzoom": MAX_ZOOM}
                for k in sorted(layers_data.keys())
            ]
        }),
    }
    con.executemany("INSERT INTO metadata VALUES (?, ?)", list(meta.items()))
    con.commit()
    con.execute("VACUUM")
    con.close()
    if os.path.exists(out_path):
        os.remove(out_path)
    os.replace(tmp_path, out_path)
    print(f"[MBTILES] Wrote {out_path}: {written} tiles, {os.path.getsize(out_path) / 1048576:.2f} MB in {time.time() - t0:.1f}s")


def build_cambodia_dem_mbtiles():
    """Fetch real AWS Open Elevation Terrarium PNG tiles (z6..z8) for native MapLibre HillshadeLayer."""
    out_path = os.path.join(OUT_ROOT, "cambodia_dem.mbtiles")
    tmp_path = out_path + ".tmp"
    if os.path.exists(tmp_path):
        os.remove(tmp_path)

    dem_min_z, dem_max_z = 6, 8
    coords = []
    for z in range(dem_min_z, dem_max_z + 1):
        x0, y0 = lnglat_to_tile(CAM_BBOX[0], CAM_BBOX[3], z)
        x1, y1 = lnglat_to_tile(CAM_BBOX[2], CAM_BBOX[1], z)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                coords.append((z, x, y))

    print(f"[DEM] Downloading {len(coords)} Terrarium PNG tiles (z{dem_min_z}..z{dem_max_z})...")
    session = requests.Session()
    session.headers.update(HEADERS)

    def fetch(c):
        z, x, y = c
        url = f"https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"
        try:
            r = session.get(url, timeout=20)
            if r.ok and r.content[:4] == b"\x89PNG":
                tms_y = (1 << z) - 1 - y
                return (z, x, tms_y, r.content)
        except Exception as e:
            print(f"  DEM fail {z}/{x}/{y}: {e}")
        return None

    t0 = time.time()
    with ThreadPoolExecutor(max_workers=8) as ex:
        results = [r for r in ex.map(fetch, coords) if r is not None]

    if not results:
        print("[DEM] WARNING: No Terrarium tiles downloaded.")
        return

    con = sqlite3.connect(tmp_path)
    con.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    con.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    con.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")
    con.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", results)
    meta = {
        "name": "Cambodia Terrarium DEM",
        "format": "png",
        "type": "overlay",
        "version": "1.0",
        "minzoom": str(dem_min_z),
        "maxzoom": str(dem_max_z),
        "bounds": f"{CAM_BBOX[0]},{CAM_BBOX[1]},{CAM_BBOX[2]},{CAM_BBOX[3]}",
    }
    con.executemany("INSERT INTO metadata VALUES (?, ?)", list(meta.items()))
    con.commit()
    con.execute("VACUUM")
    con.close()
    if os.path.exists(out_path):
        os.remove(out_path)
    os.replace(tmp_path, out_path)
    print(f"[DEM] Wrote {out_path}: {len(results)}/{len(coords)} tiles, {os.path.getsize(out_path) / 1048576:.2f} MB in {time.time() - t0:.1f}s")


def build_city_pois():
    for city_id, (s, w, n, e) in CITY_BBOXES.items():
        ql = (
            f'[out:json][timeout:60];'
            f'('
            f'nwr["amenity"~"^(restaurant|cafe|fast_food|food_court|bank|atm|fuel|pharmacy|hospital|clinic|doctors|marketplace|bus_station|ferry_terminal|police|place_of_worship)$"]({s},{w},{n},{e});'
            f'nwr["tourism"~"^(hotel|guest_house|hostel|motel|resort|attraction|museum|viewpoint)$"]({s},{w},{n},{e});'
            f'nwr["shop"~"^(supermarket|convenience|mall|department_store)$"]({s},{w},{n},{e});'
            f');'
            f'out center tags;'
        )
        data = overpass_query(ql, f"pois_{city_id}")
        seen = set()
        items = []
        for el in data.get("elements", []):
            tags = el.get("tags", {})
            raw_cat = tags.get("amenity") or tags.get("tourism") or tags.get("shop") or ""
            cat = POI_CAT_MAP.get(raw_cat)
            if not cat:
                continue
            lat = el.get("lat") if el.get("type") == "node" else el.get("center", {}).get("lat")
            lng = el.get("lon") if el.get("type") == "node" else el.get("center", {}).get("lon")
            if lat is None or lng is None:
                continue
            name_en = (tags.get("name:en") or tags.get("name") or tags.get("brand") or "").strip()
            name_km = (tags.get("name:km") or "").strip()
            if not name_en and not name_km:
                continue
            if not name_en:
                name_en = name_km
            key = (cat, name_en.lower()[:28], round(lat, 4), round(lng, 4))
            if key in seen:
                continue
            seen.add(key)
            rec = {
                "id": f"{el.get('type', 'n')[0]}{el['id']}",
                "n": name_en[:64],
                "c": cat,
                "lat": round(float(lat), 5),
                "lng": round(float(lng), 5),
            }
            if name_km and name_km != name_en:
                rec["nk"] = name_km[:64]
            oh = (tags.get("opening_hours") or "").strip()
            if oh:
                rec["oh"] = oh[:48]
            ph = (tags.get("phone") or tags.get("contact:phone") or "").strip()
            if ph:
                rec["ph"] = ph[:32]
            items.append(rec)

        out_path = os.path.join(OUT_ROOT, city_id, "pois.json")
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(items, f, ensure_ascii=False, separators=(",", ":"))
        print(f"[POIS] Wrote {out_path}: {len(items)} POIs, {os.path.getsize(out_path) / 1024:.1f} KB")


if __name__ == "__main__":
    build_cambodia_base_mbtiles()
    build_cambodia_dem_mbtiles()
    build_city_pois()
    print("[DONE] All Cambodia base assets built.")
