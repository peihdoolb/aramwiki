#!/usr/bin/env python3
"""Merge the human-curated Vietnamese translation parts into the single
offline overlay consumed by the Android app.

Inputs : scripts/vi_parts/*.json
Output : app/src/main/assets/vi/translations_vi.json

The overlay is keyed by the stable IDs from aramwiki.com.  When a new patch
adds an item that is not present in the overlay, the app falls back to English
instead of showing an empty label.
"""
from __future__ import annotations

import json
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
PARTS = ROOT / "scripts" / "vi_parts"
ASSETS = ROOT / "app" / "src" / "main" / "assets"
OUTPUT = ASSETS / "vi" / "translations_vi.json"


def read_json(path: Path) -> Any:
    return json.loads(path.read_text(encoding="utf-8"))


def load_parts() -> dict[str, Any]:
    part = lambda name: read_json(PARTS / name)
    sets_combos = part("sets_combos_vi.json")
    meta = part("champs_meta_vi.json")
    tips = part("champs_tips_vi.json")
    core_translations = meta["coreReasons"]
    label_translations = meta["runeBuildLabels"]
    note_translations = meta["runeBuildNotes"]
    hidden_translations = meta["hiddenMechanics"]

    cards = {**part("cards_1_vi.json"), **part("cards_2_vi.json")}
    items = {**part("items_vi.json"), **part("kejin_items_vi.json")}
    runes = part("runes_vi.json")

    details: dict[str, Any] = read_json(ASSETS / "data" / "champion_details.json")
    champions: dict[str, Any] = {}
    for champ_id, detail in details.items():
        entry: dict[str, Any] = {
            "tipsVi": tips["tips"].get(champ_id, ""),
            "balanceVi": tips["balance"].get(champ_id, ""),
        }

        reasons: dict[str, str] = {}
        for rec in detail.get("coreCards", []) or []:
            translated = core_translations.get(rec.get("reasonEn", ""))
            if translated:
                reasons[rec["id"]] = translated
        entry["coreReasonsVi"] = reasons

        builds: dict[str, dict[str, str]] = {}
        for build in detail.get("runeBuilds", []) or []:
            label = label_translations.get(build.get("labelEn", ""), "")
            note = note_translations.get(build.get("noteEn", ""), "")
            if label or note:
                builds[build["id"]] = {"labelVi": label, "noteVi": note}
        entry["runeBuildsVi"] = builds

        mechanics = []
        for hm in detail.get("hiddenMechanics", []) or []:
            key = hm.get("titleEn", "") + "|||" + hm.get("bodyEn", "")
            translated = hidden_translations.get(key, {})
            mechanics.append({
                "titleVi": translated.get("titleVi", ""),
                "bodyVi": translated.get("bodyVi", ""),
            })
        entry["hiddenMechanicsVi"] = mechanics
        champions[champ_id] = entry

    return {
        "cards": cards,
        "sets": sets_combos["sets"],
        "combos": sets_combos["combos"],
        "items": items,
        "runes": runes,
        "champions": champions,
    }


def main() -> None:
    overlay = load_parts()
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT.open("w", encoding="utf-8") as handle:
        json.dump(overlay, handle, ensure_ascii=False, separators=(",", ":"))
    print(f"Wrote {OUTPUT.relative_to(ROOT)} ({OUTPUT.stat().st_size / 1024:.0f} KB)")
    for section in ("cards", "sets", "combos", "items", "runes", "champions"):
        print(f"  {section}: {len(overlay[section])}")


if __name__ == "__main__":
    main()
