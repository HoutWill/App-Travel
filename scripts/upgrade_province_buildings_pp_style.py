import gzip
import os
import sqlite3
import sys
import time
from collections import Counter

import mapbox_vector_tile
from shapely import affinity
from shapely.geometry import Polygon, shape

BASE_DIR = r"c:\Users\MSI\AndroidStudioProjects\TravelApp\app\src\main\assets\maps"
SKIP_PROVINCES = {"phnom_penh", "siem_reap"}


def scale_geom(geom, factor: float):
    if geom.geom_type != "Polygon" or geom.is_empty:
        return None
    scaled = affinity.scale(geom, xfact=factor, yfact=factor, origin="centroid")
    if scaled.is_empty or scaled.geom_type != "Polygon":
        return None
    if not scaled.is_valid:
        scaled = scaled.buffer(0)
    return scaled if scaled.geom_type == "Polygon" and not scaled.is_empty else None


def to_feat(geom, props: dict) -> dict:
    ext = [[round(x, 1), round(y, 1)] for x, y in geom.exterior.coords]
    holes = [[[round(x, 1), round(y, 1)] for x, y in h.coords] for h in geom.interiors if len(h.coords) >= 4]
    return {"geometry": {"type": "Polygon", "coordinates": [ext] + holes}, "properties": props}


def expand_building_pp_style(feat: dict) -> list[dict]:
    """Replicate Phnom Penh's exact multi-part architectural recipe (base/tower/penthouse/awning/roof)."""
    props = dict(feat["properties"])
    arch = str(props.get("k") or "house")
    if arch == "temple":
        return [feat]
    geom_dict = feat["geometry"]
    if geom_dict.get("type") != "Polygon":
        return [feat]
    g = shape(geom_dict)
    if not g.is_valid:
        g = g.buffer(0)
    if g.geom_type != "Polygon" or g.is_empty:
        return [feat]
    # Keep tiny sheds / garages single-part (approx < ~22 m^2 at z14) to avoid clutter & bloat
    if g.area < 45.0:
        return [feat]

    try:
        height = float(props.get("h") or 6.5)
    except Exception:
        height = 6.5
    if height < 3.8:
        return [feat]

    base_props = {k: v for k, v in props.items() if k not in ("p", "h", "mh")}

    def part(poly, role: str, mh: float, h: float) -> dict:
        p = dict(base_props)
        p["p"] = role
        p["h"] = round(h, 1)
        if mh > 0.0:
            p["mh"] = round(mh, 1)
        return to_feat(poly, p)

    out = []
    if arch == "hotel":
        podium_h = min(4.2, height * 0.28)
        tower_top = max(podium_h + 3.0, height - 1.6)
        out.append(part(g, "base", 0.0, podium_h))
        tw = scale_geom(g, 0.86)
        if tw is not None:
            out.append(part(tw, "tower", podium_h, tower_top))
            if height >= 12.0 and g.area >= 120.0:
                cr = scale_geom(g, 0.62)
                if cr is not None:
                    out.append(part(cr, "penthouse", tower_top, height))
        else:
            out.append(part(g, "body", podium_h, height))
    elif arch == "apartment":
        body_top = max(3.6, height - 1.5)
        out.append(part(g, "body", 0.0, body_top))
        if height >= 10.5 and g.area >= 90.0:
            pt = scale_geom(g, 0.56)
            if pt is not None:
                out.append(part(pt, "penthouse", body_top, height))
        else:
            rf = scale_geom(g, 0.94)
            if rf is not None:
                out.append(part(rf, "roof", body_top, height))
    elif arch == "shophouse":
        awning_h = min(3.6, height * 0.42)
        roof_base = max(awning_h + 1.5, height - 1.2)
        aw = scale_geom(g, 1.07)
        if aw is not None:
            out.append(part(aw, "awning", max(0.2, awning_h - 0.55), awning_h))
        out.append(part(g, "body", 0.0, roof_base))
        rf = scale_geom(g, 0.88)
        if rf is not None:
            out.append(part(rf, "roof", roof_base, height))
    elif arch == "commercial":
        hall_top = max(4.0, height - 2.0)
        out.append(part(g, "body", 0.0, hall_top))
        cl = scale_geom(g, 0.68)
        if cl is not None:
            out.append(part(cl, "roof", hall_top, height))
    elif arch == "civic":
        wall_top = max(4.0, height - 1.4)
        out.append(part(g, "body", 0.0, wall_top))
        tr = scale_geom(g, 0.90)
        if tr is not None:
            out.append(part(tr, "roof", wall_top, height))
    else:  # house / villa — wall body + stepped hipped roof cap (exact PP 0.78x inset!)
        wall_top = max(3.0, height - 1.5)
        out.append(part(g, "body", 0.0, wall_top))
        rf = scale_geom(g, 0.78)
        if rf is not None:
            out.append(part(rf, "roof", wall_top, height))

    return out if out else [feat]


def upgrade_province(city: str):
    t0 = time.time()
    p = os.path.join(BASE_DIR, city, "tiles.mbtiles")
    if not os.path.exists(p):
        return
    old_mb = os.path.getsize(p) / (1024 * 1024)
    con = sqlite3.connect(p)
    cur = con.cursor()
    maxz_row = cur.execute("SELECT MAX(zoom_level) FROM tiles").fetchone()
    maxz = int(maxz_row[0]) if maxz_row and maxz_row[0] is not None else 14
    rows = cur.execute("SELECT tile_column, tile_row, tile_data FROM tiles WHERE zoom_level=?", (maxz,)).fetchall()
    parts_cnt = Counter()
    upgraded_tiles = 0

    for x, y, blob in rows:
        is_gz = blob[:2] == b"\x1f\x8b"
        dec = mapbox_vector_tile.decode(gzip.decompress(blob) if is_gz else blob)
        bl = dec.get("buildings")
        if not bl or not bl.get("features"):
            continue
        feats = bl["features"]
        bid_counts = Counter(f["properties"].get("bid") for f in feats if f["properties"].get("bid") is not None)
        new_feats = []
        changed = False
        for f in feats:
            pr = f["properties"]
            bid = pr.get("bid")
            # Leave already multi-part buildings untouched!
            if pr.get("p") != "body" or (bid is not None and bid_counts[bid] > 1):
                new_feats.append(f)
                parts_cnt[pr.get("p")] += 1
                continue
            expanded = expand_building_pp_style(f)
            if len(expanded) > 1:
                changed = True
            for ef in expanded:
                new_feats.append(ef)
                parts_cnt[ef["properties"].get("p")] += 1
        if changed:
            layers_out = []
            for lname, lval in dec.items():
                lf = new_feats if lname == "buildings" else lval.get("features", [])
                if lf:
                    layers_out.append({"name": lname, "features": lf})
            enc = mapbox_vector_tile.encode(layers_out, default_options={"extents": 4096})
            out_blob = gzip.compress(enc, compresslevel=6) if is_gz else enc
            cur.execute("UPDATE tiles SET tile_data=? WHERE zoom_level=? AND tile_column=? AND tile_row=?", (out_blob, maxz, x, y))
            upgraded_tiles += 1

    con.commit()
    con.execute("VACUUM")
    con.close()
    new_mb = os.path.getsize(p) / (1024 * 1024)
    print(f"[{city:17s}] z{maxz} tiles={upgraded_tiles:3d} | {old_mb:.2f} -> {new_mb:.2f} MB | {time.time()-t0:.1f}s | p={dict(parts_cnt)}", flush=True)


def main():
    targets = sys.argv[1:] if len(sys.argv) > 1 else [
        n for n in sorted(os.listdir(BASE_DIR))
        if n not in SKIP_PROVINCES and os.path.exists(os.path.join(BASE_DIR, n, "tiles.mbtiles"))
    ]
    for city in targets:
        upgrade_province(city)


if __name__ == "__main__":
    main()
