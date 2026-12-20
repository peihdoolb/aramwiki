#!/usr/bin/env python3
"""Refresh only the 20 Big Spender items and their icons.

Useful when the regular snapshot in app/src/main/assets/data is already up to
date and only the exclusive-item atlas changed.

Usage:
    python scripts/sync_big_spender.py
"""
from __future__ import annotations

import concurrent.futures
import json
from pathlib import Path

from kejin_sync import STATIC_CATALOG_URL, build_kejin_payload, parse_static_catalog
from sync_data import ASSETS_DATA, ASSETS_ICONS, BASE, download_icon, fetch_bytes

ROOT = Path(__file__).resolve().parent.parent


def save_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(data, handle, ensure_ascii=False, separators=(",", ":"))


def main() -> None:
    cards = json.loads((ASSETS_DATA / "cards.json").read_text(encoding="utf-8"))
    details = json.loads((ASSETS_DATA / "champion_details.json").read_text(encoding="utf-8"))
    catalog = parse_static_catalog(fetch_bytes(STATIC_CATALOG_URL).decode("utf-8"))
    payload = build_kejin_payload(catalog, details, cards.get("patch", ""))
    if payload["count"] != 20:
        raise RuntimeError(f"Expected 20 Big Spender items, got {payload['count']}")
    save_json(ASSETS_DATA / "kejin_items.json", payload)
    print(f"Saved {payload['count']} Big Spender items ({payload['patch']}).")

    tasks = [
        (f"{BASE}/icons/items/{item['slug']}.webp", ASSETS_ICONS / "items" / f"{item['id']}.webp")
        for item in payload["items"]
    ]
    ok = 0
    failed = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
        futures = [pool.submit(download_icon, url, dest) for url, dest in tasks]
        for future in concurrent.futures.as_completed(futures):
            dest, success, message = future.result()
            if success:
                ok += 1
            else:
                failed.append((dest, message))
    print(f"Exclusive icons OK: {ok}/{len(tasks)} | Failed: {len(failed)}")
    if failed:
        for dest, message in failed:
            print(f"  FAIL {dest}: {message}")
        raise SystemExit(1)


if __name__ == "__main__":
    main()
