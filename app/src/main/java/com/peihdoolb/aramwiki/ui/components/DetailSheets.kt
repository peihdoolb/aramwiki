package com.peihdoolb.aramwiki.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.*
import com.peihdoolb.aramwiki.ui.theme.AramColors
import java.util.Locale

sealed class SheetTarget {
    data class Card(val id: String) : SheetTarget()
    data class Item(val id: String) : SheetTarget()
    data class Rune(val id: String) : SheetTarget()
    data class Combo(val id: String, val championId: String? = null) : SheetTarget()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AramDetailSheet(
    target: SheetTarget,
    repository: AramRepository,
    langMode: LanguageMode,
    onDismiss: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit,
    onOpenChampion: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AramColors.Surface,
        contentColor = AramColors.TextPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = AramColors.BorderLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (target) {
                is SheetTarget.Card -> {
                    val card = repository.cardById[target.id]
                    if (card != null) {
                        CardSheetBody(card, repository, langMode, onDismiss, onOpenSheet)
                    } else {
                        MissingBox("Không tìm thấy thẻ: ${target.id}", onDismiss)
                    }
                }
                is SheetTarget.Item -> {
                    val item = repository.itemById[target.id]
                    if (item != null) {
                        ItemSheetBody(item, repository, langMode, onDismiss, onOpenSheet)
                    } else {
                        MissingBox("Không tìm thấy trang bị: ${target.id}", onDismiss)
                    }
                }
                is SheetTarget.Rune -> {
                    val rune = repository.runeById[target.id]
                    if (rune != null) {
                        RuneSheetBody(rune, repository, langMode, onDismiss, onOpenSheet)
                    } else {
                        MissingBox("Không tìm thấy ngọc: ${target.id}", onDismiss)
                    }
                }
                is SheetTarget.Combo -> {
                    val combo = repository.comboById[target.id]
                    if (combo != null) {
                        ComboSheetBody(combo, repository, langMode, target.championId, onDismiss, onOpenSheet, onOpenChampion)
                    } else {
                        MissingBox("Không tìm thấy combo: ${target.id}", onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingBox(msg: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(msg, color = AramColors.TextSecondary)
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = AramColors.TextSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardSheetBody(
    card: AugmentCard,
    repo: AramRepository,
    mode: LanguageMode,
    onDismiss: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit
) {
    val name = repo.cardName(card, mode)
    val desc = repo.cardDesc(card, mode)
    val setObj = repo.setById[card.set]
    val bench = repo.simBench[card.id]
    val combos = repo.combosByCardId[card.id].orEmpty()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GameIcon(
            uri = repo.cardIconUri(card.id),
            fallbackText = card.en,
            size = 64.dp,
            borderColor = AramColors.tierColor(card.tier),
            borderWidth = 2.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LocalizedHeading(name, card.en, mode, fontSize = 17f, maxLines = 2)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TierBadge(card.tier)
                if (setObj != null) {
                    SmallTagPill(repo.setName(setObj, mode), AramColors.Purple)
                }
                if (card.bonus) {
                    SmallTagPill("Thẻ thưởng", AramColors.Amber)
                }
                if (mode != LanguageMode.EN_ONLY && repo.vi.cards[card.id]?.descVi.isNullOrBlank()) {
                    SmallTagPill("EN · chưa có bản dịch", AramColors.Amber)
                }
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = AramColors.TextSecondary)
        }
    }

    // Full description box
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AramColors.SurfaceElevated,
        border = BorderStroke(1.dp, AramColors.Border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Hiệu ứng chi tiết", color = AramColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = AramColors.TextPrimary, fontSize = 14.sp, lineHeight = 21.sp)
            if (mode == LanguageMode.BILINGUAL && card.descEn.isNotBlank() && card.descEn != desc) {
                HorizontalDivider(color = AramColors.Border, modifier = Modifier.padding(vertical = 2.dp))
                Text(card.descEn, color = AramColors.TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }

    // Tags & best roles
    if (card.tags.isNotEmpty() || card.bestRoles.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            card.bestRoles.forEach { role ->
                SmallTagPill(SearchUtils.roleVi(role), AramColors.Emerald)
            }
            card.tags.forEach { tag ->
                SmallTagPill(SearchUtils.tagVi(tag), AramColors.Cyan)
            }
        }
    }

    // Set bonus guide
    if (setObj != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AramColors.PurpleSoft,
            border = BorderStroke(1.dp, AramColors.Purple.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = AramColors.Purple, modifier = Modifier.size(16.dp))
                    Text(
                        "Bộ thẻ: ${repo.setName(setObj, mode)} (${setObj.cardCount} thẻ)",
                        color = AramColors.Purple,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(repo.setSummary(setObj, mode), color = AramColors.TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }

    // Lv15 benchmark
    if (bench != null) {
        fun signedPct(value: Double): String =
            (if (value >= 0) "+" else "") + String.format(Locale.US, "%.1f", value) + "%"
        val parts = buildList {
            bench.liftPct?.let { add("Mức tăng: ${signedPct(it)}") }
            bench.burstLiftPct?.let { add("Sốc sát thương: ${signedPct(it)}") }
            bench.theoretical?.liftPct?.let { add("Lý thuyết: ${signedPct(it)}") }
        }
        if (parts.isNotEmpty() || bench.note.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AramColors.SurfaceMuted,
                    border = BorderStroke(1.dp, AramColors.Border)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val level = bench.level ?: 15
                    val sourceLabel = if (bench.src.equals("official", ignoreCase = true)) "chính thức" else "ước tính"
                    Text(
                        "Mô phỏng cấp $level · nguồn $sourceLabel (aramwiki)",
                        color = AramColors.Cyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (parts.isNotEmpty()) {
                        Text(parts.joinToString("  ·  "), color = AramColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (bench.note.isNotBlank()) {
                        Text(bench.note, color = AramColors.TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
                    } else if (parts.isEmpty()) {
                        Text("Không có chênh lệch mô phỏng đáng kể trên tướng tham chiếu.", color = AramColors.TextMuted, fontSize = 12.sp)
                    }
                    if (bench.champ.isNotBlank()) {
                        val champName = repo.champById[bench.champ]?.en ?: bench.champ
                        Text("Tướng tham chiếu: $champName", color = AramColors.TextMuted, fontSize = 11.5.sp)
                    }
                    if (bench.incomplete.isNotEmpty()) {
                        Text(
                            "Chưa mô phỏng đủ: ${bench.incomplete.joinToString("; ")}",
                            color = AramColors.TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }

    // Powered runes
    if (card.poweredRunes.isNotEmpty()) {
        SectionHeader("Ngọc cộng hưởng", card.poweredRunes.size)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            card.poweredRunes.mapNotNull { repo.runeById[it] }.forEach { rune ->
                Row(
                    modifier = Modifier
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                        .clickable { onOpenSheet(SheetTarget.Rune(rune.id)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameIcon(repo.runeIconUri(rune.id), rune.en, 24.dp, isCircle = true)
                    Text(
                        text = repo.runeName(rune, mode),
                        color = AramColors.TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Related combos
    if (combos.isNotEmpty()) {
        SectionHeader("Combo liên quan", combos.size)
        combos.forEach { combo ->
            MiniComboRow(combo, repo, mode) { onOpenSheet(SheetTarget.Combo(combo.id)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemSheetBody(
    item: ShopItem,
    repo: AramRepository,
    mode: LanguageMode,
    onDismiss: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit
) {
    val name = repo.itemName(item, mode)
    val stats = repo.itemStats(item, mode)
    val effect = repo.itemEffect(item, mode)
    val combos = (item.synergyCombos.mapNotNull { repo.comboById[it] } + repo.combos.filter { item.id in it.items })
        .distinctBy { it.id }
    val synergyCards = item.synergyCards.mapNotNull { repo.cardById[it] }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GameIcon(
            uri = repo.itemIconUri(item.id),
            fallbackText = item.name,
            size = 64.dp,
            borderColor = AramColors.tierColor(item.tier),
            borderWidth = 2.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LocalizedHeading(name, item.name, mode, fontSize = 17f, maxLines = 2)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TierBadge(item.tier)
                SmallTagPill(SearchUtils.categoryVi(item.category), AramColors.Cyan)
                if (item.price > 0) {
                    SmallTagPill("${item.price} vàng", AramColors.Gold)
                }
                if (item.aaaOnly) {
                    SmallTagPill("Chỉ AAA ARAM", AramColors.Rose)
                }
                if (item.kejin) {
                    SmallTagPill("Đại Gia · 4000 vàng", AramColors.Purple)
                }
                if (mode != LanguageMode.EN_ONLY && repo.vi.items[item.id]?.effectVi.isNullOrBlank()) {
                    SmallTagPill("EN · chưa có bản dịch", AramColors.Amber)
                }
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = AramColors.TextSecondary)
        }
    }

    if (stats.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AramColors.GoldSoft,
            border = BorderStroke(1.dp, AramColors.Gold.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text("Chỉ số", color = AramColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(stats, color = AramColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (effect.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AramColors.SurfaceElevated,
            border = BorderStroke(1.dp, AramColors.Border)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Nội tại / Kích hoạt & Hướng dẫn", color = AramColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(effect, color = AramColors.TextPrimary, fontSize = 14.sp, lineHeight = 21.sp)
                if (mode == LanguageMode.BILINGUAL && item.effect.isNotBlank() && item.effect != effect) {
                    HorizontalDivider(color = AramColors.Border, modifier = Modifier.padding(vertical = 2.dp))
                    Text(item.effect, color = AramColors.TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }
    }

    if (synergyCards.isNotEmpty()) {
        SectionHeader("Thẻ cường hóa cộng hưởng", synergyCards.size)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            synergyCards.forEach { card ->
                Row(
                    modifier = Modifier
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                        .clickable { onOpenSheet(SheetTarget.Card(card.id)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameIcon(repo.cardIconUri(card.id), card.en, 26.dp)
                    Text(
                        text = repo.cardName(card, mode),
                        color = AramColors.TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (combos.isNotEmpty()) {
        SectionHeader("Combo khuyên dùng trang bị này", combos.size)
        combos.forEach { combo ->
            MiniComboRow(combo, repo, mode) { onOpenSheet(SheetTarget.Combo(combo.id)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuneSheetBody(
    rune: RuneEntry,
    repo: AramRepository,
    mode: LanguageMode,
    onDismiss: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit
) {
    val name = repo.runeName(rune, mode)
    val desc = repo.runeDesc(rune, mode)
    val note = repo.runeAramNote(rune, mode)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GameIcon(
            uri = repo.runeIconUri(rune.id),
            fallbackText = rune.en,
            size = 64.dp,
            isCircle = true,
            borderColor = AramColors.tierColor(rune.aramTier),
            borderWidth = 2.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LocalizedHeading(name, rune.en, mode, fontSize = 17f, maxLines = 2)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TierBadge(rune.aramTier)
                SmallTagPill(SearchUtils.runePathVi(rune.path), AramColors.Cyan)
                if (rune.usedByChampions > 0) {
                    SmallTagPill("${rune.usedByChampions} tướng dùng", AramColors.Emerald)
                }
                if (mode != LanguageMode.EN_ONLY && repo.vi.runes[rune.id]?.descVi.isNullOrBlank()) {
                    SmallTagPill("EN · chưa có bản dịch", AramColors.Amber)
                }
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = AramColors.TextSecondary)
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AramColors.SurfaceElevated,
        border = BorderStroke(1.dp, AramColors.Border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Info, null, tint = AramColors.Cyan, modifier = Modifier.size(16.dp))
                Text("Hiệu ứng ngọc", color = AramColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text(desc, color = AramColors.TextPrimary, fontSize = 14.sp, lineHeight = 21.sp)
        }
    }

    if (note.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AramColors.EmeraldSoft,
            border = BorderStroke(1.dp, AramColors.Emerald.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = AramColors.Emerald, modifier = Modifier.size(16.dp))
                    Text("Mẹo dùng trong AAA ARAM", color = AramColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(note, color = AramColors.TextPrimary, fontSize = 13.5.sp, lineHeight = 20.sp)
            }
        }
    }

    if (rune.poweredBy.isNotEmpty()) {
        SectionHeader("Thẻ cường hóa kích hoạt ngọc này", rune.poweredBy.size)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rune.poweredBy.mapNotNull { repo.cardById[it] }.forEach { card ->
                Row(
                    modifier = Modifier
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                        .clickable { onOpenSheet(SheetTarget.Card(card.id)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameIcon(repo.cardIconUri(card.id), card.en, 26.dp)
                    Text(
                        text = repo.cardName(card, mode),
                        color = AramColors.TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComboSheetBody(
    combo: ComboEntry,
    repo: AramRepository,
    mode: LanguageMode,
    championId: String?,
    onDismiss: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit,
    onOpenChampion: (String) -> Unit
) {
    val name = repo.comboName(combo, mode)
    val desc = repo.comboDesc(combo, mode)
    val champion = championId?.let { repo.champById[it] }
    val globalBuild = repo.globalBuild(combo.id)
    val championEquipment = championId?.let { repo.webGuideFor(it)?.combos?.get(combo.id) }
    val displayedEquipment = championEquipment ?: globalBuild
        ?.takeIf { !it.useHeroBuild && it.items.isNotEmpty() }
        ?.let { ComboEquipment(items = it.items, kejin = it.kejin) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LocalizedHeading(name, combo.en, mode, fontSize = 17f, maxLines = 3)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TierBadge(combo.tier)
                SmallTagPill(SearchUtils.categoryVi(combo.category), AramColors.Cyan)
                if (combo.community) {
                    PinKindBadge(ComboPinKind.COMMUNITY)
                } else if (combo.tier.equals("EX", true) || combo.category.equals("bug", true)) {
                    PinKindBadge(ComboPinKind.PINNED_EX)
                }
                if (!combo.verifiedPatch.isNullOrBlank()) {
                    SmallTagPill("Xác nhận ${combo.verifiedPatch}", AramColors.Emerald)
                }
                if (mode != LanguageMode.EN_ONLY && repo.vi.combos[combo.id]?.descVi.isNullOrBlank()) {
                    SmallTagPill("EN · chưa có bản dịch", AramColors.Amber)
                }
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = AramColors.TextSecondary)
        }
    }

    // Core cards row
    SectionHeader("Thẻ bắt buộc", combo.cards.size)
    combo.cards.mapNotNull { repo.cardById[it] }.forEach { card ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AramColors.SurfaceElevated, RoundedCornerShape(12.dp))
                .border(1.dp, AramColors.tierColor(card.tier).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .clickable { onOpenSheet(SheetTarget.Card(card.id)) }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameIcon(repo.cardIconUri(card.id), card.en, 44.dp, borderColor = AramColors.tierColor(card.tier))
            Column(modifier = Modifier.weight(1f)) {
                LocalizedHeading(repo.cardName(card, mode), card.en, mode, fontSize = 14f)
                Text(
                    repo.cardDesc(card, mode),
                    color = AramColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TierBadge(card.tier)
        }
    }

    // Equipment that belongs to this combo on the web.
    if (displayedEquipment != null) {
        SectionHeader(
            title = if (champion != null) "Bản dựng 6 trang bị cho ${champion.en}" else "Trang bị combo gợi ý",
            count = displayedEquipment.items.size,
            subtitle = if (champion != null) "Thứ tự mua riêng theo tướng, kèm ô thứ 7 Đại Gia nếu có"
            else "Bản dựng chung của combo; chọn tướng phù hợp để xem bản dựng riêng"
        )
        EquipmentBuildStrip(
            equipment = displayedEquipment,
            repository = repo,
            langMode = mode,
            onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
            title = if (champion != null) "Bản dựng cho ${champion.en}" else "Bản dựng gợi ý",
            subtitle = "Chạm từng món để xem giá vàng, chỉ số và nội tại tiếng Việt"
        )
    } else if (champion == null && globalBuild?.useHeroBuild == true) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AramColors.CyanSoft,
            border = BorderStroke(1.dp, AramColors.Cyan.copy(alpha = 0.4f))
        ) {
            Text(
                "Combo này có bản dựng 6 trang bị riêng cho từng tướng. Chạm vào một tướng phù hợp ở mục bên dưới để mở đúng thứ tự mua.",
                color = AramColors.TextPrimary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(10.dp)
            )
        }
    } else if (combo.items.isNotEmpty()) {
        SectionHeader("Trang bị gợi ý", combo.items.size)
        EquipmentBuildStrip(
            equipment = ComboEquipment(items = combo.items),
            repository = repo,
            langMode = mode,
            onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
            title = "Trang bị combo gợi ý"
        )
    }

    // Full combo guide
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AramColors.GoldSoft,
        border = BorderStroke(1.dp, AramColors.Gold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Lightbulb, null, tint = AramColors.Gold, modifier = Modifier.size(16.dp))
                Text("Hướng dẫn vận hành combo", color = AramColors.Gold, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
            Text(desc, color = AramColors.TextPrimary, fontSize = 14.sp, lineHeight = 21.sp)
            if (mode == LanguageMode.BILINGUAL && combo.descEn.isNotBlank() && combo.descEn != desc) {
                HorizontalDivider(color = AramColors.Border, modifier = Modifier.padding(vertical = 2.dp))
                Text(combo.descEn, color = AramColors.TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }

    // Optional cards
    if (combo.optionalCards.isNotEmpty()) {
        SectionHeader("Thẻ nâng cấp / tùy chọn", combo.optionalCards.size)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            combo.optionalCards.mapNotNull { repo.cardById[it] }.forEach { card ->
                Row(
                    modifier = Modifier
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                        .clickable { onOpenSheet(SheetTarget.Card(card.id)) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameIcon(repo.cardIconUri(card.id), card.en, 28.dp)
                    Text(repo.cardName(card, mode), color = AramColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }
    }

    // Compatible champions
    if (combo.champions.isNotEmpty()) {
        SectionHeader("Tướng phù hợp", combo.champions.size, "Chạm để mở build chi tiết của tướng")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            combo.champions.mapNotNull { repo.champById[it] }.forEach { ch ->
                Row(
                    modifier = Modifier
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(20.dp))
                        .border(1.dp, AramColors.Border, RoundedCornerShape(20.dp))
                        .clickable {
                            onDismiss()
                            onOpenChampion(ch.id)
                        }
                        .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameIcon(repo.champIconUri(ch.id), ch.en, 26.dp, isCircle = true)
                    Text(ch.en, color = AramColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun MiniComboRow(
    combo: ComboEntry,
    repo: AramRepository,
    mode: LanguageMode,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
            .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            combo.cards.take(2).forEach { cid ->
                val c = repo.cardById[cid]
                GameIcon(repo.cardIconUri(cid), c?.en ?: cid, 30.dp, borderColor = AramColors.Surface)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                repo.comboName(combo, mode),
                color = AramColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                repo.comboDesc(combo, mode),
                color = AramColors.TextMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TierBadge(combo.tier)
    }
}
