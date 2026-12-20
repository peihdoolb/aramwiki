#!/usr/bin/env python3
"""Offline integrity checks for the bundled AAA ARAM Wiki VN snapshot.

Validates:
  * counts and unique IDs of every data envelope;
  * cross-file ID references used by the Compose screens;
  * presence and magic bytes of every bundled icon;
  * complete key-by-key Vietnamese overlay coverage;
  * that every number written in the English source survives in Vietnamese.

Run locally or from GitHub Actions:
    python scripts/validate_project.py
"""
from __future__ import annotations

import json
import re
import sys
from collections import Counter
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
DATA = ASSETS / "data"
ICONS = ASSETS / "icons"
OVERLAY = ASSETS / "vi" / "translations_vi.json"

EXPECTED = {
    "cards": 209,
    "combos": 97,
    "sets": 23,
    "items": 113,
    "kejin": 20,
    "runes": 55,
    "champions": 144,
}
NUMBER_RE = re.compile(r"\d+(?:[.,]\d+)?")
ORDINAL_RE = re.compile(r"\b\d+(?:st|nd|rd|th)\b", re.IGNORECASE)

failures: list[str] = []
checks = 0


def check(condition: bool, message: str) -> None:
    global checks
    checks += 1
    if not condition:
        failures.append(message)


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as handle:
        return json.load(handle)


def numbers(text: str) -> list[str]:
    # "1st" in an English purchase tip is an ordinal, not a numeric stat.
    return NUMBER_RE.findall(ORDINAL_RE.sub("", text or ""))


def check_numbers(label: str, english: str, vietnamese: str) -> None:
    if not english:
        return
    translated = set(numbers(vietnamese))
    for token in set(numbers(english)):
        check(token in translated, f"{label}: số '{token}' bị thiếu trong bản dịch")


def check_id_set(label: str, actual: set[str], expected: set[str], *, allow_extra: bool = False) -> None:
    missing = expected - actual
    extra = actual - expected
    check(not missing, f"{label}: thiếu ID {sorted(missing)[:8]}")
    if not allow_extra:
        check(not extra, f"{label}: ID thừa {sorted(extra)[:8]}")


def unique_ids(label: str, rows: list[dict[str, Any]]) -> set[str]:
    ids = [str(row.get("id", "")) for row in rows]
    duplicates = [item for item, count in Counter(ids).items() if count > 1]
    check(all(ids), f"{label}: có ID rỗng")
    check(not duplicates, f"{label}: ID trùng {duplicates[:8]}")
    return set(ids)


def main() -> int:
    cards_payload = load_json(DATA / "cards.json")
    sets_payload = load_json(DATA / "sets.json")
    items_payload = load_json(DATA / "items.json")
    kejin_payload = load_json(DATA / "kejin_items.json")
    runes_payload = load_json(DATA / "runes.json")
    champions_payload = load_json(DATA / "champions.json")
    details = load_json(DATA / "champion_details.json")
    sim_payload = load_json(DATA / "sim_bench.json")
    meta = load_json(DATA / "meta.json")
    overlay = load_json(OVERLAY)
    web_guides = load_json(DATA / "web_guides.json")

    cards = cards_payload.get("cards", [])
    combos = cards_payload.get("combos", [])
    sets = sets_payload.get("sets", [])
    items = items_payload.get("items", [])
    kejin = kejin_payload.get("items", [])
    runes = runes_payload.get("runes", [])
    champions = champions_payload.get("champions", [])
    sim_cards = sim_payload.get("cards", {})

    actual_counts = {
        "cards": len(cards),
        "combos": len(combos),
        "sets": len(sets),
        "items": len(items),
        "kejin": len(kejin),
        "runes": len(runes),
        "champions": len(champions),
    }
    for name, expected in EXPECTED.items():
        check(actual_counts[name] == expected, f"Số lượng {name}: {actual_counts[name]} != {expected}")
    check(len(details) == EXPECTED["champions"], f"Số chi tiết tướng: {len(details)} != {EXPECTED['champions']}")
    check(meta.get("patch") == "7.3h", f"Patch snapshot: {meta.get('patch')} != 7.3h")
    check(meta.get("dateModified") == "2026-12-17", f"Ngày snapshot: {meta.get('dateModified')}")
    check(meta.get("ddragonVersion") == "16.24.1", f"DDragon: {meta.get('ddragonVersion')}")
    check(bool(sim_cards), "sim_bench.json rỗng")

    card_ids = unique_ids("cards", cards)
    combo_ids = unique_ids("combos", combos)
    set_ids = unique_ids("sets", sets)
    item_ids = unique_ids("items", items)
    kejin_ids = unique_ids("kejin_items", kejin)
    rune_ids = unique_ids("runes", runes)
    champion_ids = unique_ids("champions", champions)

    all_item_ids = item_ids | kejin_ids
    check(not (item_ids & kejin_ids), "Trang bị thường và Big Spender trùng ID")
    check_id_set("champions/details", set(details), champion_ids)

    # Cross references used by repository indexes and screens.
    for card in cards:
        check(card.get("set") in set_ids, f"Thẻ {card.get('id')}: bộ '{card.get('set')}' không tồn tại")
        for rune_id in card.get("poweredRunes", []):
            check(rune_id in rune_ids, f"Thẻ {card.get('id')}: ngọc {rune_id} không tồn tại")
    for set_row in sets:
        ids = set(set_row.get("cardIds", []))
        check_id_set(f"bộ {set_row.get('id')}", ids, ids & card_ids)
        check(set_row.get("cardCount") == len(set_row.get("cardIds", [])), f"Bộ {set_row.get('id')}: cardCount lệch")
    for combo in combos:
        for key in ("cards", "optionalCards"):
            bad = [x for x in combo.get(key, []) if x not in card_ids]
            check(not bad, f"Combo {combo.get('id')}: {key} thiếu {bad[:4]}")
        for key in ("champions", "items"):
            domain = champion_ids if key == "champions" else all_item_ids
            bad = [x for x in combo.get(key, []) if x not in domain]
            check(not bad, f"Combo {combo.get('id')}: {key} thiếu {bad[:4]}")
    for item in items:
        for key, domain in (("synergyCards", card_ids), ("synergyCombos", combo_ids), ("usedByChampions", champion_ids)):
            bad = [x for x in item.get(key, []) if x not in domain]
            check(not bad, f"Trang bị {item.get('id')}: {key} thiếu {bad[:4]}")
    for item in kejin:
        bad = [x for x in item.get("usedByChampions", []) if x not in champion_ids]
        check(not bad, f"Big Spender {item.get('id')}: usedByChampions thiếu {bad[:4]}")
    for rune in runes:
        bad = [x for x in rune.get("poweredBy", []) if x not in card_ids]
        check(not bad, f"Ngọc {rune.get('id')}: poweredBy thiếu {bad[:4]}")

    core_reason_count = 0
    rune_build_count = 0
    hidden_count = 0
    for champ_id, detail in details.items():
        check(detail.get("id") == champ_id, f"Chi tiết {champ_id}: id bên trong là {detail.get('id')}")
        for rec in detail.get("coreCards", []):
            check(rec.get("id") in card_ids, f"{champ_id}: coreCard {rec.get('id')} không tồn tại")
            if rec.get("reasonEn"):
                core_reason_count += 1
        for rec in detail.get("flexCards", []):
            check(rec.get("id") in card_ids, f"{champ_id}: flexCard {rec.get('id')} không tồn tại")
        for ref in detail.get("coreItems", []) + detail.get("bigSpenderItems", []):
            check(ref.get("id") in all_item_ids, f"{champ_id}: trang bị {ref.get('id')} không tồn tại")
        boot = detail.get("preferredBoot")
        if boot:
            check(boot.get("id") in item_ids, f"{champ_id}: giày {boot.get('id')} không tồn tại")
        for rb in detail.get("runeBuilds", []):
            rune_build_count += 1
            for key in ("keystone", "secondary"):
                if rb.get(key):
                    check(rb[key] in rune_ids, f"{champ_id}/{rb.get('id')}: {key} không tồn tại")
            for key in ("primary",):
                for rid in rb.get(key, []):
                    check(rid in rune_ids, f"{champ_id}/{rb.get('id')}: ngọc {rid} không tồn tại")
            for cid in rb.get("cards", []):
                check(cid in card_ids, f"{champ_id}/{rb.get('id')}: thẻ {cid} không tồn tại")
        for combo_ref in detail.get("combos", []):
            check(combo_ref.get("id") in combo_ids, f"{champ_id}: combo {combo_ref.get('id')} không tồn tại")
        hidden_count += len(detail.get("hiddenMechanics", []))
    for key in sim_cards:
        check(key in card_ids, f"sim_bench: thẻ {key} không tồn tại")

    # Live-web guide snapshot: exact ordering, per-champion 6-item builds and
    # the "Remaining Recommended Card Guides" content.
    web_champs = web_guides.get("champions", {})
    global_builds = web_guides.get("globalCombos", {})
    check(web_guides.get("patch") == "7.3h", "web_guides: patch khác 7.3h")
    check_id_set("web_guides.champions", set(web_champs), champion_ids)
    check_id_set("web_guides.globalCombos", set(global_builds), combo_ids)
    check(sum(1 for b in global_builds.values() if b.get("useHeroBuild")) == 28, "web_guides: số combo dùng bản dựng theo tướng khác 28")
    for combo_id, build in global_builds.items():
        check(all(i in item_ids for i in build.get("items", [])), f"globalBuild {combo_id}: item thường không hợp lệ")
        check(all(i in kejin_ids for i in build.get("kejin", [])), f"globalBuild {combo_id}: Đại Gia không hợp lệ")
        if not build.get("useHeroBuild"):
            check(bool(build.get("items")), f"globalBuild {combo_id}: combo chung không có trang bị")

    guide_pair_count = 0
    guide_extra_count = 0
    guide_pick_count = 0
    for cid, web in web_champs.items():
        order = web.get("comboOrder", [])
        builds = web.get("combos", {})
        picks = web.get("quickPicks", [])
        extras = web.get("extraGuides", [])
        guide_pair_count += len(builds)
        guide_extra_count += len(extras)
        guide_pick_count += len(picks)
        check(len(order) == len(set(order)), f"web_guides {cid}: comboOrder trùng ID")
        check(set(order) <= set(builds), f"web_guides {cid}: comboOrder thiếu build")
        check(all(x in combo_ids for x in order), f"web_guides {cid}: comboOrder có ID lạ")
        for combo_id, build in builds.items():
            check(combo_id in combo_ids, f"web_guides {cid}: combo {combo_id} không tồn tại")
            ids = build.get("items", [])
            check(len(ids) == 6 and len(set(ids)) == 6, f"web_guides {cid}/{combo_id}: bản dựng phải có đúng 6 món khác nhau")
            check(all(i in item_ids for i in ids), f"web_guides {cid}/{combo_id}: có item thường không hợp lệ")
            check(all(i in kejin_ids for i in build.get("kejin", [])), f"web_guides {cid}/{combo_id}: có Đại Gia không hợp lệ")

        # The app's old related-combo union plus the web's displayed guide must
        # all have a concrete champion-specific build in the new snapshot.
        detail = details[cid]
        related = set(detail.get("pinnedComboIds", [])) | set(detail.get("allComboIds", [])) | {x["id"] for x in detail.get("combos", [])}
        related |= {co["id"] for co in combos if cid in (co.get("champions") or [])}
        related |= set(order)
        related &= combo_ids
        check(related <= set(builds), f"web_guides {cid}: thiếu bản dựng cho {sorted(related - set(builds))[:5]}")

        extra_by_card = {g["cardId"]: g for g in extras}
        check(len(extra_by_card) == len(extras), f"web_guides {cid}: extraGuides trùng thẻ")
        check(len(picks) in (8, 9), f"web_guides {cid}: số quick picks bất thường ({len(picks)})")
        seen_pick_ids = set()
        for pick in picks:
            pid = pick.get("id", "")
            check(pid in card_ids, f"web_guides {cid}: quick pick thẻ lạ {pid}")
            check(pid not in seen_pick_ids, f"web_guides {cid}: quick pick lặp {pid}")
            seen_pick_ids.add(pid)
            check(pick.get("group") in {"qp-core", "qp-synergy", "qp-poke"}, f"web_guides {cid}/{pid}: nhóm lạ {pick.get('group')}")
            target = pick.get("guideTarget", "")
            if target.startswith("guide-combo-"):
                check(target.removeprefix("guide-combo-") in builds, f"web_guides {cid}/{pid}: đích combo không có build")
            elif target.startswith("guide-card-"):
                check(target.removeprefix("guide-card-") == pid and pid in extra_by_card, f"web_guides {cid}/{pid}: đích thẻ không khớp extra guide")
            else:
                check(False, f"web_guides {cid}/{pid}: thiếu đích hướng dẫn")
        for g in extras:
            card_id = g.get("cardId", "")
            check(card_id in card_ids, f"web_guides {cid}: extra guide thẻ lạ {card_id}")
            check(card_id in seen_pick_ids, f"web_guides {cid}: extra guide {card_id} không nằm trong quick picks")
            for field in ("tierLabel", "whyEn", "whyVi", "loopEn", "loopVi"):
                check(bool(str(g.get(field, "")).strip()), f"web_guides {cid}/{card_id}: {field} trống")
            check(all(x in card_ids for x in g.get("partners", [])), f"web_guides {cid}/{card_id}: partner thẻ lạ")
            for ref in g.get("items", []):
                domain = kejin_ids if ref.get("isKejin") else item_ids
                check(ref.get("id") in domain, f"web_guides {cid}/{card_id}: item ref sai {ref}")
            strategy = g.get("strategyId", "")
            check(strategy == "__default__" or strategy in combo_ids, f"web_guides {cid}/{card_id}: strategyId lạ {strategy}")
    check(guide_pair_count == 1596, f"web_guides: số cặp tướng/combo {guide_pair_count} != 1596")
    check(guide_pick_count == 1159, f"web_guides: số quick picks {guide_pick_count} != 1159")
    check(guide_extra_count == 615, f"web_guides: số Remaining Card Guides {guide_extra_count} != 615")

    # Icon binaries: verify references, exact expected set and container magic bytes.
    def is_webp(path: Path) -> bool:
        if not path.exists() or path.stat().st_size < 100:
            return False
        head = path.read_bytes()[:12]
        return head[:4] == b"RIFF" and head[8:12] == b"WEBP"

    def is_png(path: Path) -> bool:
        if not path.exists() or path.stat().st_size < 100:
            return False
        return path.read_bytes()[:8] == b"\x89PNG\r\n\x1a\n"

    expected_files: set[str] = set()
    for cid in card_ids:
        expected_files.add(f"cards/{cid}.webp")
    for iid in all_item_ids:
        expected_files.add(f"items/{iid}.webp")
    for rid in rune_ids:
        expected_files.add(f"runes/{rid}.webp")
    for cid in champion_ids - {"norra"}:
        expected_files.add(f"champions/{cid}.png")
    actual_files = {
        p.relative_to(ICONS).as_posix()
        for p in ICONS.rglob("*")
        if p.is_file() and p.suffix.lower() in (".webp", ".png")
    }
    check(actual_files == expected_files, f"Tập icon lệch: thiếu {sorted(expected_files - actual_files)[:6]}, thừa {sorted(actual_files - expected_files)[:6]}")
    check(not (ICONS / "champions" / "norra.png").exists(), "Norra phải dùng avatar dự phòng, không có file icon")
    for rel in sorted(expected_files):
        path = ICONS / rel
        check(is_webp(path) if rel.endswith(".webp") else is_png(path), f"Icon hỏng/không đúng định dạng: {rel}")
    check(len(expected_files) == 540, f"Số icon dự kiến: {len(expected_files)} != 540")

    # Vietnamese overlay coverage.
    for section in ("cards", "sets", "combos", "items", "runes", "champions"):
        check(isinstance(overlay.get(section), dict), f"Overlay thiếu section {section}")
    check_id_set("overlay.cards", set(overlay["cards"]), card_ids)
    check_id_set("overlay.sets", set(overlay["sets"]), set_ids)
    check_id_set("overlay.combos", set(overlay["combos"]), combo_ids)
    check_id_set("overlay.items", set(overlay["items"]), all_item_ids)
    check_id_set("overlay.runes", set(overlay["runes"]), rune_ids)
    check_id_set("overlay.champions", set(overlay["champions"]), champion_ids)

    required_strings = {
        "cards": ("nameVi", "descVi"),
        "sets": ("nameVi", "summaryVi"),
        "combos": ("nameVi", "descVi"),
        "items": ("nameVi", "statsVi", "effectVi"),
        "runes": ("nameVi", "descVi", "aramNoteVi"),
    }
    for section, fields in required_strings.items():
        for object_id, translated in overlay[section].items():
            for field in fields:
                value = translated.get(field) if isinstance(translated, dict) else None
                check(isinstance(value, str) and bool(value.strip()), f"Bản dịch {section}/{object_id}.{field} trống hoặc sai kiểu")

    for card in cards:
        vi = overlay["cards"][card["id"]]
        check_numbers(f"card {card['id']} desc", card.get("descEn", ""), vi.get("descVi", ""))
    for set_row in sets:
        vi = overlay["sets"][set_row["id"]]
        check_numbers(f"set {set_row['id']} summary", set_row.get("summaryEn", ""), vi.get("summaryVi", ""))
    for combo in combos:
        vi = overlay["combos"][combo["id"]]
        check_numbers(f"combo {combo['id']} desc", combo.get("descEn", ""), vi.get("descVi", ""))
    for item in items:
        vi = overlay["items"][item["id"]]
        check_numbers(f"item {item['id']} effect", item.get("effect", ""), vi.get("effectVi", ""))
        check(
            Counter(numbers(item.get("stats", ""))) == Counter(numbers(vi.get("statsVi", ""))),
            f"item {item['id']}: số liệu chỉ số khác bản gốc",
        )
    for item in kejin:
        vi = overlay["items"][item["id"]]
        check(
            Counter(numbers(item.get("stats", ""))) == Counter(numbers(vi.get("statsVi", ""))),
            f"Big Spender {item['id']}: số liệu chỉ số khác bản gốc",
        )
        check_numbers(f"Big Spender {item['id']} desc", item.get("effect", ""), vi.get("effectVi", ""))
        check_numbers(f"Big Spender {item['id']} buy rule", item.get("aramNote", ""), vi.get("effectVi", ""))
    for rune in runes:
        vi = overlay["runes"][rune["id"]]
        check_numbers(f"rune {rune['id']} desc", rune.get("descEn", ""), vi.get("descVi", ""))
        check_numbers(f"rune {rune['id']} note", rune.get("aramNoteEn", ""), vi.get("aramNoteVi", ""))

    for champion in champions:
        cid = champion["id"]
        detail = details[cid]
        vi = overlay["champions"][cid]
        check(isinstance(vi.get("tipsVi"), str) and bool(vi["tipsVi"].strip()), f"{cid}: tipsVi trống")
        check_numbers(f"{cid} tips", detail.get("tipsEn", ""), vi.get("tipsVi", ""))
        if detail.get("balanceEn"):
            check(bool(vi.get("balanceVi", "").strip()), f"{cid}: thiếu balanceVi")
            check_numbers(f"{cid} balance", detail.get("balanceEn", ""), vi.get("balanceVi", ""))
        reasons = vi.get("coreReasonsVi", {})
        expected_reason_ids = {rec["id"] for rec in detail.get("coreCards", []) if rec.get("reasonEn")}
        check(set(reasons) == expected_reason_ids, f"{cid}: coreReasonsVi không khớp coreCards")
        for rec in detail.get("coreCards", []):
            if rec.get("reasonEn"):
                translated = reasons.get(rec["id"], "")
                check(bool(translated.strip()), f"{cid}/{rec['id']}: thiếu lý do chọn thẻ")
                check_numbers(f"{cid}/{rec['id']} reason", rec.get("reasonEn", ""), translated)
        builds_vi = vi.get("runeBuildsVi", {})
        expected_builds = {rb["id"] for rb in detail.get("runeBuilds", [])}
        check(set(builds_vi) == expected_builds, f"{cid}: runeBuildsVi không khớp runeBuilds")
        for rb in detail.get("runeBuilds", []):
            translated = builds_vi.get(rb["id"], {})
            label_vi = translated.get("labelVi", "")
            note_vi = translated.get("noteVi", "")
            check(bool(label_vi.strip()), f"{cid}/{rb['id']}: thiếu labelVi")
            check(bool(note_vi.strip()), f"{cid}/{rb['id']}: thiếu noteVi")
            check_numbers(f"{cid}/{rb['id']} label", rb.get("labelEn", ""), label_vi)
            check_numbers(f"{cid}/{rb['id']} note", rb.get("noteEn", ""), note_vi)
        hms = detail.get("hiddenMechanics", [])
        hms_vi = vi.get("hiddenMechanicsVi", [])
        check(len(hms_vi) == len(hms), f"{cid}: hiddenMechanicsVi lệch số lượng")
        for index, hm in enumerate(hms):
            translated = hms_vi[index] if index < len(hms_vi) else {}
            title_vi = translated.get("titleVi", "")
            body_vi = translated.get("bodyVi", "")
            check(bool(title_vi.strip()) and bool(body_vi.strip()), f"{cid}/hm[{index}]: thiếu bản dịch cơ chế ẩn")
            check_numbers(f"{cid}/hm[{index}] title", hm.get("titleEn", ""), title_vi)
            check_numbers(f"{cid}/hm[{index}] body", hm.get("bodyEn", ""), body_vi)

    # Counts used in documentation/summary should remain stable.
    check(core_reason_count == 241, f"Số core reason có chữ: {core_reason_count} != 241")
    check(rune_build_count == 315, f"Số bảng ngọc: {rune_build_count} != 315")
    check(hidden_count == 90, f"Số cơ chế ẩn: {hidden_count} != 90")

    if failures:
        print(f"FAILED: {len(failures)} lỗi / {checks} kiểm tra")
        for failure in failures[:80]:
            print("  -", failure)
        if len(failures) > 80:
            print(f"  ... và {len(failures) - 80} lỗi khác")
        return 1
    print(f"OK: {checks} kiểm tra dữ liệu, icon, ID, bản dịch và số liệu đều đạt.")
    print(f"   {len(cards)} thẻ · {len(combos)} combo · {len(sets)} bộ · {len(items)} trang bị chuẩn + {len(kejin)} Đại Gia · {len(runes)} ngọc · {len(champions)} tướng")
    print(f"   {len(expected_files)} icon hợp lệ · {len(overlay['champions'])} hồ sơ tướng đã bản địa hóa")
    return 0


if __name__ == "__main__":
    sys.exit(main())
