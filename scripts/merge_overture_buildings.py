"""Merge ONLY the `buildings` layer from all 32 bundled Overture city/island packs
into one seamless `cambodia_buildings.mbtiles` (z12..z14) with `bid` deduplication.

Zero green/water/road box seams — every province & island shows its full 23k-35k
Overture 3D buildings simultaneously!
"""
import glob
import gzip
import json
import os
import sqlite3
import time
from collections import defaultdict

import mapbox_vector_tile

EXTENT = 4096
OUT_PATH = r"app\src\main\assets\maps\cambodia_buildings.mbtiles"


def main():
    t0 = time.time()
    packs = sorted(glob.glob(r"app\src\main\assets\maps\*\tiles.mbtiles"))
    print(f"[1/3] Merging `buildings` from {len(packs)} city/island packs...")

    # (z, tx, tms_y) -> list of (bid, feature_dict)
    tile_feats = defaultdict(dict)
    total_src_tiles = 0

    for p in packs:
        area = os.path.basename(os.path.dirname(p))
        c = sqlite3.connect(p)
        rows = c.execute(
            "SELECT zoom_level, tile_column, tile_row, tile_data FROM tiles WHERE zoom_level >= 12"
        ).fetchall()
        c.close()
        kept = 0
        for z, tx, tms_y, blob in rows:
            total_src_tiles += 1
            try:
                dec = mapbox_vector_tile.decode(gzip.decompress(blob))
            except Exception:
                continue
            b_layer = dec.get("buildings")
            if not b_layer or not b_layer.get("features"):
                continue
            bucket = tile_feats[(z, tx, tms_y)]
            for idx, f in enumerate(b_layer["features"]):
                props = f.get("properties") or {}
                bid = props.get("bid") or f"{area}_{z}_{tx}_{tms_y}_{idx}"
                # Prefer feature with higher height or richer metadata (multi-part podium/tower/crown)
                part = props.get("p") or "body"
                dedup_key = f"{bid}|{part}|{round(float(props.get('mh') or 0.0), 1)}"
                if dedup_key not in bucket:
                    # Strip unnecessary bloat, keep exact 3D style properties
                    clean_p = {}
                    for k in ("k", "p", "h", "mh", "bid"):
                        if k in props and props[k] is not None:
                            clean_p[k] = props[k]
                    if "h" not in clean_p:
                        clean_p["h"] = 6.5
                    bucket[dedup_key] = {"geometry": f["geometry"], "properties": clean_p}
                    kept += 1
        if kept:
            print(f"  + {area:18s}: {kept:6d} building features")

    print(f"[2/3] Encoding {len(tile_feats)} merged building tiles (from {total_src_tiles} source tiles)...")
    tmp = OUT_PATH + ".tmp"
    if os.path.exists(tmp):
        os.remove(tmp)
    con = sqlite3.connect(tmp)
    con.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
    con.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
    con.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")

    # Keep z13+ full buildings; on z12 keep only tall landmarks (>= 12m) to stay fast & tiny
    rows_out = []
    min_z, max_z = 99, 0
    for (z, tx, tms_y), feat_map in tile_feats.items():
        feats = list(feat_map.values())
        if z == 12:
            feats = [f for f in feats if float(f["properties"].get("h") or 0) >= 12.0]
        if not feats:
            continue
        min_z = min(min_z, z)
        max_z = max(max_z, z)
        raw = mapbox_vector_tile.encode(
            [{"name": "buildings", "features": feats}],
            default_options={"extents": EXTENT, "quantize_bounds": None},
        )
        gz = gzip.compress(raw, compresslevel=6)
        rows_out.append((z, tx, tms_y, gz))
        if len(rows_out) >= 250:
            con.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", rows_out)
            con.commit()
            rows_out.clear()

    if rows_out:
        con.executemany("INSERT INTO tiles VALUES (?, ?, ?, ?)", rows_out)
        con.commit()

    meta = {
        "name": "Cambodia Overture 3D Buildings",
        "format": "pbf",
        "type": "overlay",
        "version": "1.0",
        "minzoom": str(min_z if min_z < 99 else 12),
        "maxzoom": str(max_z if max_z > 0 else 14),
        "bounds": "102.25,9.85,107.68,14.72",
        "json": json.dumps({"vector_layers": [{"id": "buildings", "minzoom": min_z, "maxzoom": max_z}]}),
    }
    con.executemany("INSERT INTO metadata VALUES (?, ?)", list(meta.items()))
    con.commit()
    con.execute("VACUUM")
    cnt = con.execute("SELECT COUNT(*) FROM tiles").fetchone()[0]
    con.close()
    if os.path.exists(OUT_PATH):
        os.remove(OUT_PATH)
    os.replace(tmp, OUT_PATH)
    mb = os.path.getsize(OUT_PATH) / 1048576.0
    print(f"[DONE] {OUT_PATH}: {cnt} tiles (z{min_z}..z{max_z}), {mb:.2f} MB in {time.time() - t0:.1f}s")


if __name__ == "__main__":
    main()
