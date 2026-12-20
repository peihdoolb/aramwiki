#!/usr/bin/env python3
"""Build the compact offline guide snapshot consumed by ChampionDetailScreen.

Research inputs (produced with jsdom against the public aramwiki interactive app):
  dist/webprobe/web_guides_en.json   rendered order, quick picks, extra card guides (EN)
  dist/webprobe/web_guides_vi.json   the same rendered guides in Vietnamese
  dist/webprobe/computed_builds.json site's buildEquipment() for every app combo pair

Output:
  app/src/main/assets/data/web_guides.json

The website computes champion-specific 6-item builds at runtime.  We snapshot
those results so the Android app can show the same builds completely offline.
"""
from __future__ import annotations

import json
from collections import Counter
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "app" / "src" / "main" / "assets" / "data"
PROBE = ROOT / "dist" / "webprobe"
OUTPUT = DATA / "web_guides.json"


def read(path: Path) -> Any:
    return json.loads(path.read_text(encoding="utf-8"))


def main() -> None:
    en = read(PROBE / "web_guides_en.json")
    vi = read(PROBE / "web_guides_vi.json")
    computed = read(PROBE / "computed_builds.json")
    static_combos = read(PROBE / "static_combos.json")
    details = read(DATA / "champion_details.json")
    cards = read(DATA / "cards.json")
    items = {row["id"] for row in read(DATA / "items.json")["items"]}
    items |= {row["id"] for row in read(DATA / "kejin_items.json")["items"]}
    card_ids = {row["id"] for row in cards["cards"]}
    combo_by_id = {row["id"]: row for row in cards["combos"]}

    en_champs = en["champions"]
    vi_champs = vi["champions"]
    computed_champs = computed["champions"]
    assert set(en_champs) == set(details) == set(vi_champs) == set(computed_champs)

    champions: dict[str, Any] = {}
    for cid in sorted(details):
        e = en_champs[cid]
        v = vi_champs[cid]
        assert [q["id"] for q in e["quickPicks"]] == [q["id"] for q in v["quickPicks"]], cid
        assert e["comboOrder"] == v["comboOrder"], cid

        quick_picks = []
        for qe, qv in zip(e["quickPicks"], v["quickPicks"]):
            assert qe["id"] in card_ids, (cid, qe["id"])
            quick_picks.append({
                "id": qe["id"],
                "group": qe["group"],
                "rank": qe["rank"],
                "guideTarget": qe["guideTarget"],
                "whyEn": qe.get("whyEnOrVi", ""),
                "whyVi": qv.get("whyEnOrVi", ""),
            })

        # Rendered DOM values win (they are exactly what a visitor sees). The
        # site's own buildEquipment result fills the remaining related combos
        # that are below its top-8 display cut but still shown by the app.
        builds: dict[str, dict[str, list[str]]] = {}
        for cb in e["combos"]:
            builds[cb["id"]] = {"items": cb["items"], "kejin": cb["kejin"]}
        for combo_id, build in computed_champs[cid].items():
            builds.setdefault(combo_id, {"items": build["items"], "kejin": build["kejin"]})

        for combo_id, build in builds.items():
            assert combo_id in combo_by_id, (cid, combo_id)
            assert len(build["items"]) == 6, (cid, combo_id, build)
            assert all(item_id in items for item_id in build["items"] + build["kejin"]), (cid, combo_id)

        extra = []
        assert len(e["extraGuides"]) == len(v["extraGuides"]), cid
        for ge, gv in zip(e["extraGuides"], v["extraGuides"]):
            assert ge["cardId"] == gv["cardId"] and ge["cardId"] in card_ids, cid
            assert ge["items"] and gv["items"], (cid, ge["cardId"])
            assert all(x["id"] in items for x in ge["items"]), (cid, ge["cardId"], ge["items"])
            assert all(p in card_ids for p in ge["partners"]), (cid, ge["cardId"], ge["partners"])
            extra.append({
                "cardId": ge["cardId"],
                "tierLabel": ge["tierLabel"],
                "whyEn": ge["why"],
                "whyVi": gv["why"],
                "loopEn": ge["loop"],
                "loopVi": gv["loop"],
                "partners": ge["partners"],
                "items": ge["items"],
                "strategyId": ge["strategyId"],
            })

        champions[cid] = {
            "quickPicks": quick_picks,
            "comboOrder": e["comboOrder"],
            "combos": builds,
            "extraGuides": extra,
        }

    global_combos: dict[str, Any] = {}
    for combo_id, row in static_combos.items():
        assert combo_id in combo_by_id
        assert all(item_id in items for item_id in row["itemIds"] + row["kejinItemIds"]), combo_id
        global_combos[combo_id] = {
            "useHeroBuild": row["useHeroBuild"],
            "items": row["itemIds"],
            "kejin": row["kejinItemIds"],
        }

    payload = {
        "patch": cards["patch"],
        "source": "https://aramwiki.com/ (interactive champion guide snapshot)",
        "globalCombos": global_combos,
        "champions": champions,
    }
    with OUTPUT.open("w", encoding="utf-8") as handle:
        json.dump(payload, handle, ensure_ascii=False, separators=(",", ":"))

    pair_count = sum(len(champ["combos"]) for champ in champions.values())
    extra_count = sum(len(champ["extraGuides"]) for champ in champions.values())
    pick_count = sum(len(champ["quickPicks"]) for champ in champions.values())
    print(f"Wrote {OUTPUT.relative_to(ROOT)} ({OUTPUT.stat().st_size / 1024:.0f} KB)")
    print(f"  {len(champions)} champions · {pair_count} champion/combo builds · {pick_count} quick picks · {extra_count} remaining card guides")
    print("  guide groups:", dict(Counter(cb for c in en_champs.values() for g in c["extraGuides"] for cb in [g["tierLabel"].split(" · ")[0]])))


if __name__ == "__main__":
    main()
