#!/usr/bin/env python3
"""Helpers for the 20 exclusive 4000g Big Spender items.

The public /api/items endpoint intentionally lists only the 113 regular items.
The 20 exclusive items live in the website's static catalog (kejinItems).  This
module converts them to the same shape as regular app items so they can be
shown in the item encyclopedia and resolved from champion builds.
"""
from __future__ import annotations

import json
import re
from typing import Any

STATIC_CATALOG_URL = "https://aramwiki.com/static_catalog.js?v=73h-regional-v36"
PREFIX = "window.AAA_STATIC = "

CATEGORY_MAP = {
    "adc": "physical",
    "fighter": "physical",
    "ap": "magic",
    "tank": "defense",
    "support": "support",
}


def parse_static_catalog(raw: str) -> dict[str, Any]:
    """Parse the pure JSON object assigned by aramwiki's static_catalog.js."""
    marker = raw.find(PREFIX)
    if marker < 0:
        raise ValueError("static_catalog.js no longer contains window.AAA_STATIC")
    body = raw[marker + len(PREFIX):].strip().rstrip(";").rstrip()
    data = json.loads(body)
    if not isinstance(data, dict) or "kejinItems" not in data:
        raise ValueError("static catalog has no kejinItems atlas")
    return data


def build_kejin_items(catalog: dict[str, Any], champion_details: dict[str, Any]) -> list[dict[str, Any]]:
    """Return the 20 Big Spender items using the ShopItem schema of items.json."""
    used_by: dict[str, list[str]] = {}
    for champion_id, detail in champion_details.items():
        for ref in detail.get("bigSpenderItems", []) or []:
            item_id = ref.get("id", "")
            if item_id:
                used_by.setdefault(item_id, []).append(champion_id)

    result: list[dict[str, Any]] = []
    for key, raw in (catalog.get("kejinItems") or {}).items():
        # The site's icon filenames are based on the English display name
        # (e.g. diamond-tipped-spear.webp), not always on the catalog key.
        slug = re.sub(r"[^a-z0-9]+", "-", str(raw.get("en", key)).lower().replace("'", "")).strip("-")
        tier_raw = str(raw.get("tier", "T0"))
        tier = "ĐẶC BIỆT" if tier_raw == "特化" else tier_raw
        result.append({
            "id": key,
            "equipId": 0,
            "slug": slug,
            "icon": f"/icons/items/{slug}.webp",
            "price": int(raw.get("price") or 4000),
            "category": CATEGORY_MAP.get(str(raw.get("cat", "")), "physical"),
            "tier": tier,
            "aaaOnly": True,
            "kejin": True,
            "name": raw.get("en", key),
            "stats": raw.get("statsEn", ""),
            "effect": raw.get("descEn", ""),
            "aramNote": raw.get("buyRuleEn", ""),
            "tag": raw.get("tagEn", ""),
            "roles": raw.get("roles", []),
            "usedByChampions": sorted(used_by.get(key, [])),
            "synergyCards": [],
            "synergyCombos": [],
        })
    return result


def build_kejin_payload(catalog: dict[str, Any], champion_details: dict[str, Any], patch: str) -> dict[str, Any]:
    items = build_kejin_items(catalog, champion_details)
    return {
        "patch": patch or catalog.get("patch", ""),
        "source": "https://aramwiki.com/static_catalog.js",
        "count": len(items),
        "items": items,
    }
