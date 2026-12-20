#!/usr/bin/env python3
"""
Download and bundle offline AAA ARAM data + icons from aramwiki.com and Riot Data Dragon.
Usage:
    python scripts/sync_data.py
Outputs:
    app/src/main/assets/data/*.json
    app/src/main/assets/icons/{cards,items,runes,champions}/*
    scripts/raw_en_strings.json  (for Vietnamese translation generation & verification)
"""
import concurrent.futures
import json
import os
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

from kejin_sync import STATIC_CATALOG_URL, build_kejin_payload, parse_static_catalog

ROOT = Path(__file__).resolve().parent.parent
ASSETS_DATA = ROOT / "app" / "src" / "main" / "assets" / "data"
ASSETS_ICONS = ROOT / "app" / "src" / "main" / "assets" / "icons"
SCRIPTS_DIR = ROOT / "scripts"

BASE = "https://aramwiki.com"
UA = {"User-Agent": "AAA-ARAM-Wiki-VN-Sync/1.0 (+https://github.com/peihdoolb/aramwiki)"}


def fetch_bytes(url: str, retries: int = 3) -> bytes:
    last_err = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=20) as resp:
                return resp.read()
        except Exception as e:
            last_err = e
    raise RuntimeError(f"Failed to fetch {url}: {last_err}")


def fetch_json(url: str):
    return json.loads(fetch_bytes(url).decode("utf-8"))


def save_json(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))


def norm_name(s: str) -> str:
    return re.sub(r"[^a-zA-Z0-9]", "", s or "").lower()


def strip_cjk(obj):
    """Remove unused zh/zhTw/ko localized fields to keep offline APK compact & fast."""
    drop_keys = {
        "zh", "zhTw", "ko", "titleZh", "titleZhTw", "titleKo",
        "descZh", "descZhTw", "descKo", "summaryZh", "summaryZhTw", "summaryKo",
        "reasonZh", "reasonZhTw", "reasonKo", "tipsZh", "tipsZhTw", "tipsKo",
        "balanceZh", "balanceZhTw", "balanceKo", "labelZh", "labelZhTw", "labelKo",
        "noteZh", "noteZhTw", "noteKo", "bodyZh", "bodyZhTw", "bodyKo",
        "aramNoteZh", "aramNoteZhTw", "aramNoteKo",
        "urlZh", "urlZhTw", "urlKo", "zhUrl", "zhTwUrl", "koUrl",
        "zhPageUrl", "zhTwPageUrl", "koPageUrl",
        "cardZhUrls", "cardKoUrls", "zhHiddenMechanicsUrl", "koHiddenMechanicsUrl",
        "aliases",
    }
    if isinstance(obj, dict):
        # Special case: nested localized maps like item.name/stats/effect.
        # aramwiki now also ships a "vi" entry, so flatten any {en + locales} map.
        if "en" in obj and set(obj.keys()).issubset({"en", "zh", "zh-tw", "zhTw", "ko", "vi"}):
            return obj["en"]
        return {k: strip_cjk(v) for k, v in obj.items() if k not in drop_keys}
    if isinstance(obj, list):
        return [strip_cjk(x) for x in obj]
    return obj


def download_icon(url: str, dest: Path) -> tuple[str, bool, str]:
    if dest.exists() and dest.stat().st_size > 100:
        return (str(dest), True, "cached")
    dest.parent.mkdir(parents=True, exist_ok=True)
    try:
        data = fetch_bytes(url)
        dest.write_bytes(data)
        return (str(dest), True, "downloaded")
    except Exception as e:
        return (str(dest), False, str(e))


def main():
    for d in [ASSETS_DATA, ASSETS_ICONS / "cards", ASSETS_ICONS / "items", ASSETS_ICONS / "runes", ASSETS_ICONS / "champions"]:
        d.mkdir(parents=True, exist_ok=True)

    print("1) Fetching core JSON endpoints from aramwiki.com...")
    cards_raw = fetch_json(f"{BASE}/data/cards.json")
    champs_idx_raw = fetch_json(f"{BASE}/data/champions.json")
    api_champs_raw = fetch_json(f"{BASE}/api/champions")
    sets_raw = fetch_json(f"{BASE}/api/sets")
    items_raw = fetch_json(f"{BASE}/api/items")
    runes_raw = fetch_json(f"{BASE}/api/runes")
    sim_raw = fetch_json(f"{BASE}/data/sim-card-bench.json")
    static_catalog = parse_static_catalog(fetch_bytes(STATIC_CATALOG_URL).decode("utf-8"))

    patch = cards_raw.get("patch", "")
    date_mod = cards_raw.get("dateModified", "")
    print(f"   Patch: {patch} | Updated: {date_mod}")
    print(f"   Cards: {len(cards_raw['cards'])} | Combos: {len(cards_raw['combos'])} | Sets: {len(sets_raw['sets'])}")
    print(f"   Items: {len(items_raw['items'])} | Runes: {len(runes_raw['runes'])} | Champions: {len(champs_idx_raw['champions'])}")
    print(f"   Big Spender exclusive items: {len(static_catalog.get('kejinItems', {}))}")

    print("2) Fetching Riot Data Dragon vi_VN titles & portrait mapping...")
    dd_versions = fetch_json("https://ddragon.leagueoflegends.com/api/versions.json")
    dd_ver = dd_versions[0]
    dd_vi = fetch_json(f"https://ddragon.leagueoflegends.com/cdn/{dd_ver}/data/vi_VN/champion.json")["data"]
    dd_en = fetch_json(f"https://ddragon.leagueoflegends.com/cdn/{dd_ver}/data/en_US/champion.json")["data"]

    dd_by_norm = {}
    for key, val in dd_en.items():
        dd_by_norm[norm_name(val["name"])] = key
        dd_by_norm[norm_name(key)] = key

    dd_map = {}
    missing_dd = []
    for c in champs_idx_raw["champions"]:
        cid = c["id"]
        n = norm_name(c["en"])
        dd_key = dd_by_norm.get(n) or dd_by_norm.get(norm_name(cid))
        if dd_key and dd_key in dd_vi:
            vi_title = dd_vi[dd_key].get("title", "")
            # Capitalize first char nicely
            if vi_title:
                vi_title = vi_title[0].upper() + vi_title[1:]
            dd_map[cid] = {"ddId": dd_key, "titleVi": vi_title}
        else:
            missing_dd.append(cid)
            dd_map[cid] = {"ddId": None, "titleVi": ""}
    print(f"   DDragon {dd_ver}: matched {len(dd_map) - len(missing_dd)}/{len(dd_map)} | missing: {missing_dd}")

    print("3) Fetching all 144 champion detail JSONs...")
    api_champ_by_id = {c["id"]: c for c in api_champs_raw.get("champions", [])}
    champ_details = {}

    def fetch_champ_detail(c):
        slug = c["slug"]
        detail = fetch_json(f"{BASE}/data/champions/{slug}.json")
        return c["id"], detail

    with concurrent.futures.ThreadPoolExecutor(max_workers=12) as ex:
        futs = [ex.submit(fetch_champ_detail, c) for c in champs_idx_raw["champions"]]
        for fut in concurrent.futures.as_completed(futs):
            cid, detail = fut.result()
            api_extra = api_champ_by_id.get(cid, {})
            cleaned = strip_cjk(detail)
            # Merge hiddenMechanics from /api/champions (crucial!)
            hm = strip_cjk(api_extra.get("hiddenMechanics", []))
            cleaned["hiddenMechanics"] = hm
            # Preserve curated combo IDs explicitly
            cleaned["pinnedComboIds"] = [co["id"] for co in detail.get("combos", []) if co.get("id")]
            # Also add DDragon info
            cleaned["ddId"] = dd_map.get(cid, {}).get("ddId")
            cleaned["titleVi"] = dd_map.get(cid, {}).get("titleVi", "")
            champ_details[cid] = cleaned
    print(f"   Downloaded {len(champ_details)} champion details.")

    # Check if any curated combo ID is missing from cards.json
    all_combo_ids = {co["id"] for co in cards_raw["combos"]}
    missing_combos = set()
    for cid, det in champ_details.items():
        for coid in det.get("pinnedComboIds", []):
            if coid not in all_combo_ids:
                missing_combos.add((cid, coid))
    print(f"   Missing pinned combo IDs in cards.json: {len(missing_combos)}")
    if missing_combos:
        print("   WARNING missing:", missing_combos)

    # Also build reverse index of all combos for each champion (pinned + api/combos?champion= union)
    combo_by_id = {co["id"]: co for co in cards_raw["combos"]}
    for cid, det in champ_details.items():
        pinned_set = set(det.get("pinnedComboIds", []))
        all_for_champ = list(det.get("pinnedComboIds", []))
        for co in cards_raw["combos"]:
            if cid in (co.get("champions") or []) and co["id"] not in pinned_set:
                all_for_champ.append(co["id"])
        det["allComboIds"] = all_for_champ

    kejin_payload = build_kejin_payload(static_catalog, champ_details, patch)
    if kejin_payload["count"] != 20:
        raise RuntimeError(f"Expected 20 Big Spender items, got {kejin_payload['count']}")

    # Normalize & save compact JSON assets
    meta = {
        "patch": patch,
        "dateModified": date_mod,
        "ddragonVersion": dd_ver,
        "counts": {
            "champions": len(champs_idx_raw["champions"]),
            "cards": len(cards_raw["cards"]),
            "combos": len(cards_raw["combos"]),
            "sets": len(sets_raw["sets"]),
            "items": len(items_raw["items"]),
            "runes": len(runes_raw["runes"]),
        },
        "source": "https://aramwiki.com",
    }
    save_json(ASSETS_DATA / "meta.json", meta)

    cards_clean = {
        "patch": patch,
        "dateModified": date_mod,
        "cards": strip_cjk(cards_raw["cards"]),
        "combos": strip_cjk(cards_raw["combos"]),
    }
    save_json(ASSETS_DATA / "cards.json", cards_clean)
    save_json(ASSETS_DATA / "sets.json", {"patch": patch, "sets": strip_cjk(sets_raw["sets"])})
    save_json(ASSETS_DATA / "items.json", {"patch": patch, "items": strip_cjk(items_raw["items"])})
    save_json(ASSETS_DATA / "kejin_items.json", kejin_payload)
    save_json(ASSETS_DATA / "runes.json", {"patch": patch, "runes": strip_cjk(runes_raw["runes"])})
    save_json(ASSETS_DATA / "sim_bench.json", {"patch": patch, "cards": sim_raw.get("cards", {})})

    champs_clean_list = []
    for c in champs_idx_raw["champions"]:
        cid = c["id"]
        det = champ_details[cid]
        champs_clean_list.append({
            "id": cid,
            "slug": c["slug"],
            "en": c["en"],
            "role": c.get("role", ""),
            "tier": c.get("tier", ""),
            "archetype": det.get("archetype", ""),
            "tags": det.get("tags", []),
            "ddId": dd_map.get(cid, {}).get("ddId"),
            "titleVi": dd_map.get(cid, {}).get("titleVi", ""),
            "hiddenCount": len(det.get("hiddenMechanics", [])),
            "comboCount": len(det.get("allComboIds", [])),
            "pinnedComboCount": len(det.get("pinnedComboIds", [])),
        })
    save_json(ASSETS_DATA / "champions.json", {"patch": patch, "champions": champs_clean_list})
    save_json(ASSETS_DATA / "champion_details.json", champ_details)

    print("4) Downloading all offline icons...")
    tasks = []
    for card in cards_raw["cards"]:
        icon = card.get("icon") or f"/icons/{card['id']}.webp"
        tasks.append((f"{BASE}{icon}", ASSETS_ICONS / "cards" / f"{card['id']}.webp"))
    for item in items_raw["items"]:
        icon = item.get("icon") or f"/icons/items/{item['slug']}.webp"
        tasks.append((f"{BASE}{icon}", ASSETS_ICONS / "items" / f"{item['id']}.webp"))
    for rune in runes_raw["runes"]:
        icon = rune.get("icon") or f"/icons/runes/{rune['id']}.webp"
        tasks.append((f"{BASE}{icon}", ASSETS_ICONS / "runes" / f"{rune['id']}.webp"))
    for item in kejin_payload["items"]:
        tasks.append((f"{BASE}/icons/items/{item['slug']}.webp", ASSETS_ICONS / "items" / f"{item['id']}.webp"))
    for cid, info in dd_map.items():
        if info["ddId"]:
            tasks.append((
                f"https://ddragon.leagueoflegends.com/cdn/{dd_ver}/img/champion/{info['ddId']}.png",
                ASSETS_ICONS / "champions" / f"{cid}.png",
            ))

    ok = 0
    failed = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as ex:
        futs = [ex.submit(download_icon, u, d) for u, d in tasks]
        for fut in concurrent.futures.as_completed(futs):
            dest, success, msg = fut.result()
            if success:
                ok += 1
            else:
                failed.append((dest, msg))
    print(f"   Icons OK: {ok}/{len(tasks)} | Failed: {len(failed)}")
    if failed:
        for dest, msg in failed[:15]:
            print(f"     FAIL {dest}: {msg}")

    # Export raw EN strings for Vietnamese translation pipeline
    raw_en = {
        "cards": {c["id"]: {"en": c["en"], "descEn": c.get("descEn", "")} for c in cards_clean["cards"]},
        "sets": {s["id"]: {"en": s["en"], "summaryEn": s.get("summaryEn", "")} for s in strip_cjk(sets_raw["sets"])},
        "combos": {co["id"]: {"en": co["en"], "descEn": co.get("descEn", "")} for co in cards_clean["combos"]},
        "items": {i["id"]: {"name": i["name"], "stats": i.get("stats", ""), "effect": i.get("effect", "")} for i in strip_cjk(items_raw["items"])},
        "runes": {r["id"]: {"en": r["en"], "descEn": r.get("descEn", ""), "aramNoteEn": r.get("aramNoteEn", "")} for r in strip_cjk(runes_raw["runes"])},
        "bigSpenderItems": {i["id"]: {"name": i["name"], "stats": i["stats"], "effect": i["effect"], "buyRule": i["aramNote"]} for i in kejin_payload["items"]},
        "champions": {
            cid: {
                "tipsEn": det.get("tipsEn", ""),
                "balanceEn": det.get("balanceEn", ""),
                "coreReasons": {cc["id"]: cc.get("reasonEn", "") for cc in det.get("coreCards", []) if cc.get("reasonEn")},
                "runeBuilds": {rb["id"]: {"labelEn": rb.get("labelEn", ""), "noteEn": rb.get("noteEn", "")} for rb in det.get("runeBuilds", [])},
                "hiddenMechanics": [
                    {"titleEn": hm.get("titleEn", ""), "bodyEn": hm.get("bodyEn", "")}
                    for hm in det.get("hiddenMechanics", [])
                ],
            }
            for cid, det in champ_details.items()
        },
        "simNotes": sorted({v.get("note", "") for v in sim_raw.get("cards", {}).values() if v.get("note")}),
    }
    save_json(SCRIPTS_DIR / "raw_en_strings.json", raw_en)

    # Report sizes
    def dir_size_mb(p: Path) -> float:
        return sum(f.stat().st_size for f in p.rglob("*") if f.is_file()) / (1024 * 1024)

    print(f"   Assets JSON size: {dir_size_mb(ASSETS_DATA):.2f} MB")
    print(f"   Assets Icons size: {dir_size_mb(ASSETS_ICONS):.2f} MB")
    print("DONE!")


if __name__ == "__main__":
    main()
