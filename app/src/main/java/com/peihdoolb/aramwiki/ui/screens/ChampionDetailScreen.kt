package com.peihdoolb.aramwiki.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.*
import com.peihdoolb.aramwiki.ui.components.*
import com.peihdoolb.aramwiki.ui.theme.AramColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChampionDetailScreen(
    champId: String,
    repository: AramRepository,
    langMode: LanguageMode,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onBack: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit
) {
    val detail = repository.championDetails[champId]
    val summary = repository.champById[champId]
    if (detail == null || summary == null) {
        Column(
            modifier = Modifier.fillMaxSize().background(AramColors.Background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Quay lại", tint = AramColors.TextPrimary)
            }
            EmptyResultBox("Chưa tìm thấy dữ liệu chi tiết cho tướng \"$champId\".")
        }
        return
    }

    val webGuide = remember(champId, repository.webGuides) { repository.webGuideFor(champId) }
    val allCombos = remember(champId, repository.combosByChampId, repository.webGuides) {
        repository.getChampionCombos(champId)
    }
    val quickPickRank = remember(webGuide) {
        webGuide?.quickPicks?.mapIndexed { index, pick -> pick.id to index }?.toMap().orEmpty()
    }
    val sortedCore = remember(detail, quickPickRank) {
        detail.coreCards.sortedWith(
            compareBy(
                { SearchUtils.tierRank(repository.cardById[it.id]?.tier.orEmpty()) },
                { quickPickRank[it.id] ?: Int.MAX_VALUE },
                { it.id }
            )
        )
    }
    val sortedFlex = remember(detail, quickPickRank) {
        detail.flexCards.sortedWith(
            compareBy(
                { SearchUtils.tierRank(repository.cardById[it.id]?.tier.orEmpty()) },
                { quickPickRank[it.id] ?: Int.MAX_VALUE },
                { it.id }
            )
        )
    }
    val defaultEquipment = remember(detail, repository.items) { repository.defaultEquipment(detail) }
    val extraGuides = webGuide?.extraGuides.orEmpty()

    var selectedRuneBuildIdx by remember(champId) { mutableIntStateOf(0) }
    val selectedRuneBuild = detail.runeBuilds.getOrNull(
        selectedRuneBuildIdx.coerceIn(0, (detail.runeBuilds.size - 1).coerceAtLeast(0))
    )
    val selectedRuneCardIds = selectedRuneBuild?.cards?.toSet().orEmpty()
    val selectedRuneLabel = selectedRuneBuild
        ?.let { repository.runeBuildLabel(detail.id, it, langMode) }
        .orEmpty()

    val bugExCount = allCombos.count {
        it.combo.category.equals("bug", ignoreCase = true) || it.combo.tier.equals("EX", ignoreCase = true)
    }
    val pinnedCount = allCombos.count { it.pinKind != ComboPinKind.RECOMMENDED && it.pinKind != ComboPinKind.PINNED_EX }
    val sPlusCount = allCombos.count { it.combo.tier.equals("S+", ignoreCase = true) }
    val totalRecommended = webGuide?.quickPicks?.size ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AramColors.Background)
    ) {
        // Sticky Champion Header
        Surface(
            color = AramColors.Surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Quay lại", tint = AramColors.TextPrimary)
                    }
                    GameIcon(
                        uri = repository.champIconUri(detail.id),
                        fallbackText = detail.en,
                        size = 52.dp,
                        isCircle = true,
                        borderColor = AramColors.tierColor(detail.tier),
                        borderWidth = 2.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                detail.en,
                                color = AramColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TierBadge(detail.tier)
                        }
                        if (detail.titleVi.isNotBlank()) {
                            Text(
                                detail.titleVi,
                                color = AramColors.Gold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "${SearchUtils.roleVi(detail.role)} · ${SearchUtils.archetypeVi(detail.archetype)}",
                            color = AramColors.TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) "Bỏ ghim" else "Ghim tướng",
                            tint = if (isPinned) AramColors.Gold else AramColors.TextMuted
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = AramColors.Border)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Quick tips & balance note
            val tips = repository.champTips(detail, langMode)
            val balance = repository.champBalance(detail, langMode)
            if (tips.isNotBlank() || balance.isNotBlank() || detail.tags.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tips.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AramColors.GoldSoft,
                                border = BorderStroke(1.dp, AramColors.Gold.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lightbulb, null, tint = AramColors.Gold, modifier = Modifier.size(16.dp))
                                        Text("Hướng dẫn nhanh", color = AramColors.Gold, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        if (langMode != LanguageMode.EN_ONLY && repository.vi.champions[detail.id]?.tipsVi.isNullOrBlank()) {
                                            SmallTagPill("EN · chưa có bản dịch", AramColors.Amber)
                                        }
                                    }
                                    Text(tips, color = AramColors.TextPrimary, fontSize = 13.5.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                        if (balance.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AramColors.CyanSoft,
                                border = BorderStroke(1.dp, AramColors.Cyan.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Tune, null, tint = AramColors.Cyan, modifier = Modifier.size(15.dp))
                                        Text(
                                            "Điều chỉnh ARAM (Patch ${detail.patch.ifBlank { repository.meta.patch }})",
                                            color = AramColors.Cyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (langMode != LanguageMode.EN_ONLY && repository.vi.champions[detail.id]?.balanceVi.isNullOrBlank()) {
                                            SmallTagPill("EN", AramColors.Amber)
                                        }
                                    }
                                    Text(balance, color = AramColors.TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                        if (detail.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                detail.tags.forEach { SmallTagPill(SearchUtils.tagVi(it), AramColors.Cyan) }
                            }
                        }
                    }
                }
            }

            // 2. RUNE BUILDS FIRST: choose the playstyle before the in-game combo/items.
            if (detail.runeBuilds.isNotEmpty()) {
                item {
                    val safeIdx = selectedRuneBuildIdx.coerceIn(0, detail.runeBuilds.lastIndex)
                    val rb = detail.runeBuilds[safeIdx]
                    val orderedRuneCards = rb.cards.mapNotNull { repository.cardById[it] }
                        .sortedWith(compareBy({ SearchUtils.tierRank(it.tier) }, { it.en.lowercase() }))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Bảng ngọc gợi ý",
                            count = detail.runeBuilds.size,
                            subtitle = "Bước 1 · Chọn bảng ngọc theo lối chơi trước khi vào trận"
                        )
                        if (detail.runeBuilds.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                detail.runeBuilds.forEachIndexed { idx, build ->
                                    val selected = idx == safeIdx
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) AramColors.PurpleSoft else AramColors.Surface,
                                        border = BorderStroke(1.dp, if (selected) AramColors.Purple else AramColors.Border),
                                        modifier = Modifier.clickable { selectedRuneBuildIdx = idx }
                                    ) {
                                        Text(
                                            repository.runeBuildLabel(detail.id, build, langMode).ifBlank { "Bộ ${idx + 1}" },
                                            color = if (selected) AramColors.Purple else AramColors.TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AramColors.Surface,
                            border = BorderStroke(1.dp, AramColors.Border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LocalizedHeading(
                                    primary = repository.runeBuildLabel(detail.id, rb, langMode),
                                    englishOriginal = rb.labelEn,
                                    mode = langMode,
                                    fontSize = 14.5f,
                                    maxLines = 2
                                )
                                val note = repository.runeBuildNote(detail.id, rb, langMode)
                                if (note.isNotBlank()) {
                                    Text(note, color = AramColors.TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val runeIds = buildList {
                                        if (rb.keystone.isNotBlank()) add(rb.keystone)
                                        addAll(rb.primary)
                                        if (rb.secondary.isNotBlank()) add(rb.secondary)
                                    }
                                    runeIds.forEachIndexed { rIdx, rid ->
                                        val rune = repository.runeById[rid]
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(66.dp)
                                                .clickable { onOpenSheet(SheetTarget.Rune(rid)) }
                                        ) {
                                            GameIcon(
                                                uri = repository.runeIconUri(rid),
                                                fallbackText = rune?.en ?: rid,
                                                size = if (rIdx == 0) 48.dp else 40.dp,
                                                isCircle = true,
                                                borderColor = if (rIdx == 0) AramColors.Gold else AramColors.Border,
                                                borderWidth = if (rIdx == 0) 2.dp else 1.dp
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = rune?.let { repository.runeName(it, langMode) } ?: rid,
                                                color = if (rIdx == 0) AramColors.Gold else AramColors.TextSecondary,
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 12.sp
                                            )
                                        }
                                    }
                                }
                                if (orderedRuneCards.isNotEmpty()) {
                                    HorizontalDivider(color = AramColors.Border)
                                    Text(
                                        "Thẻ cộng hưởng với bảng ngọc · ${orderedRuneCards.size} thẻ",
                                        color = AramColors.TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        orderedRuneCards.forEach { card ->
                                            Row(
                                                modifier = Modifier
                                                    .background(AramColors.SurfaceElevated, RoundedCornerShape(8.dp))
                                                    .border(1.dp, AramColors.tierColor(card.tier).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                    .clickable { onOpenSheet(SheetTarget.Card(card.id)) }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                GameIcon(repository.cardIconUri(card.id), card.en, 20.dp, borderColor = AramColors.tierColor(card.tier))
                                                Text(
                                                    card.let { repository.cardName(it, langMode) },
                                                    color = AramColors.TextPrimary,
                                                    fontSize = 11.sp
                                                )
                                                TierBadge(card.tier)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Recommended augment cards, grouped by Tier with S+ first.
            if (sortedCore.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Thẻ cường hóa cốt lõi",
                        count = sortedCore.size,
                        subtitle = "Xếp theo Tier: S+ → S → A → B · Ưu tiên bốc đầu tiên khi xuất hiện"
                    )
                }
                items(sortedCore, key = { "core_${it.id}" }) { rec ->
                    val card = repository.cardById[rec.id]
                    ChampionCardRow(
                        cardId = rec.id,
                        card = card,
                        fallbackName = rec.en,
                        reasonText = repository.coreReason(detail.id, rec, langMode),
                        repository = repository,
                        langMode = langMode,
                        isCore = true,
                        onClick = { onOpenSheet(SheetTarget.Card(rec.id)) }
                    )
                }
            }

            if (sortedFlex.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Thẻ linh hoạt (tùy tình huống)",
                        count = sortedFlex.size,
                        subtitle = "Cũng được xếp S+ → S → A → B, không để thẻ Tier thấp xen giữa"
                    )
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sortedFlex.forEach { rec ->
                            val card = repository.cardById[rec.id]
                            Row(
                                modifier = Modifier
                                    .background(AramColors.Surface, RoundedCornerShape(10.dp))
                                    .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                                    .clickable { onOpenSheet(SheetTarget.Card(rec.id)) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GameIcon(
                                    repository.cardIconUri(rec.id),
                                    rec.en,
                                    30.dp,
                                    borderColor = AramColors.tierColor(card?.tier ?: "")
                                )
                                Column {
                                    LocalizedHeading(
                                        primary = card?.let { repository.cardName(it, langMode) } ?: rec.en,
                                        englishOriginal = card?.en ?: rec.en,
                                        mode = langMode,
                                        fontSize = 12f,
                                        maxLines = 1
                                    )
                                    if (!card?.tier.isNullOrBlank()) {
                                        TierBadge(card?.tier.orEmpty())
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. COMBOS: exact web guide order, each with its champion-specific 6-item build.
            if (allCombos.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Combo đề xuất",
                        count = allCombos.size,
                        subtitle = "Bước 2 · Ưu tiên BUG/EX ($bugExCount) → đã ghim ($pinnedCount) → S+ ($sPlusCount) → bậc thấp · Cùng nhóm xếp theo thứ tự web · Mỗi combo kèm bản dựng 6 trang bị riêng"
                    )
                }
                items(allCombos, key = { "combo_${it.combo.id}" }) { comboItem ->
                    ChampionComboCard(
                        item = comboItem,
                        championId = detail.id,
                        championName = detail.en,
                        repository = repository,
                        langMode = langMode,
                        selectedRuneBuildLabel = selectedRuneLabel,
                        selectedRuneCardIds = selectedRuneCardIds,
                        onOpenSheet = onOpenSheet
                    )
                }
            }

            // 5. Remaining Recommended Card Guides (the extra quick-pick cards not covered by a combo above).
            if (extraGuides.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Hướng dẫn các thẻ đề xuất còn lại",
                        count = extraGuides.size,
                        subtitle = "Remaining Recommended Card Guides · Bổ sung ${extraGuides.size} thẻ để phủ đủ $totalRecommended/$totalRecommended thẻ đề xuất"
                    )
                }
                items(extraGuides, key = { "guide_${it.cardId}" }) { guide ->
                    RemainingCardGuideCard(
                        guide = guide,
                        repository = repository,
                        langMode = langMode,
                        onOpenCard = { cid -> onOpenSheet(SheetTarget.Card(cid)) },
                        onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
                        onOpenCombo = { comboId -> onOpenSheet(SheetTarget.Combo(comboId, detail.id)) }
                    )
                }
            }

            // 6. DEFAULT ITEMS LAST: choose after champion -> rune -> combo.
            if (defaultEquipment.items.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Lộ trình Trang bị",
                            count = defaultEquipment.items.size,
                            subtitle = "Bước 3 · Bản dựng mặc định khi chưa áp dụng combo riêng · Chạm từng món để xem giá vàng, chỉ số, nội tại tiếng Việt"
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AramColors.Surface,
                            border = BorderStroke(1.dp, AramColors.Border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EquipmentBuildStrip(
                                    equipment = defaultEquipment,
                                    repository = repository,
                                    langMode = langMode,
                                    onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
                                    title = "Bản dựng mặc định · ${defaultEquipment.items.size} trang bị",
                                    subtitle = "Thứ tự mua: Giày ưu tiên → 5 món cốt lõi → ô thứ 7 Đại Gia nếu có thẻ"
                                )
                                HorizontalDivider(color = AramColors.Border)
                                Text(
                                    "Mỗi combo ở trên đã kèm bản dựng 6 món riêng của ${detail.en}. Khi không theo combo nào, hãy dùng bản dựng mặc định này. Chỉ mua món Đại Gia 4000 vàng sau khi đã có thẻ Đại Gia và hoàn thành trang bị lõi thường.",
                                    color = AramColors.TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // 7. Hidden mechanics & special interactions
            if (detail.hiddenMechanics.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Cơ chế ẩn & Tương tác đặc biệt",
                        count = detail.hiddenMechanics.size
                    )
                }
                items(detail.hiddenMechanics.indices.toList(), key = { "hm_$it" }) { idx ->
                    val hm = detail.hiddenMechanics[idx]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AramColors.Surface,
                        border = BorderStroke(1.dp, AramColors.Amber.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, null, tint = AramColors.Amber, modifier = Modifier.size(16.dp))
                                SmallTagPill(SearchUtils.hiddenCategoryVi(hm.category), AramColors.Amber)
                            }
                            Text(
                                repository.hiddenTitle(detail.id, idx, hm, langMode),
                                color = AramColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                repository.hiddenBody(detail.id, idx, hm, langMode),
                                color = AramColors.TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            if (hm.cardIds.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    hm.cardIds.forEach { cid ->
                                        val card = repository.cardById[cid]
                                        Row(
                                            modifier = Modifier
                                                .background(AramColors.SurfaceElevated, RoundedCornerShape(8.dp))
                                                .clickable { onOpenSheet(SheetTarget.Card(cid)) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            GameIcon(repository.cardIconUri(cid), card?.en ?: cid, 18.dp)
                                            Text(
                                                card?.let { repository.cardName(it, langMode) } ?: cid,
                                                color = AramColors.Gold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChampionComboCard(
    item: ChampionComboItem,
    championId: String,
    championName: String,
    repository: AramRepository,
    langMode: LanguageMode,
    selectedRuneBuildLabel: String,
    selectedRuneCardIds: Set<String>,
    onOpenSheet: (SheetTarget) -> Unit
) {
    val combo = item.combo
    val borderColor = when (item.pinKind) {
        ComboPinKind.COMMUNITY -> AramColors.Amber.copy(alpha = 0.8f)
        ComboPinKind.PINNED_EX -> AramColors.Rose.copy(alpha = 0.8f)
        ComboPinKind.CURATED -> AramColors.Cyan.copy(alpha = 0.55f)
        ComboPinKind.RECOMMENDED -> AramColors.Border
    }
    val runeOverlap = combo.cards.count { it in selectedRuneCardIds }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSheet(SheetTarget.Combo(combo.id, championId)) }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (item.webOrder != null) {
                    SmallTagPill("WEB #${item.webOrder + 1}", AramColors.TextSecondary)
                }
                PinKindBadge(item.pinKind)
                TierBadge(combo.tier)
                SmallTagPill(SearchUtils.categoryVi(combo.category), AramColors.Cyan)
                if (runeOverlap > 0) {
                    SmallTagPill(
                        "Hợp bảng ngọc · $runeOverlap/${combo.cards.size}",
                        AramColors.Emerald
                    )
                }
            }

            LocalizedHeading(
                primary = repository.comboName(combo, langMode),
                englishOriginal = combo.en,
                mode = langMode,
                fontSize = 14.5f,
                maxLines = 2
            )

            // Cards equation row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                combo.cards.forEachIndexed { idx, cid ->
                    if (idx > 0) {
                        Text("+", color = AramColors.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    val card = repository.cardById[cid]
                    Row(
                        modifier = Modifier
                            .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                            .border(1.dp, AramColors.tierColor(card?.tier ?: "").copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { onOpenSheet(SheetTarget.Card(cid)) }
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameIcon(repository.cardIconUri(cid), card?.en ?: cid, 30.dp)
                        Text(
                            card?.let { repository.cardName(it, langMode) } ?: cid,
                            color = AramColors.TextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Exact champion-specific build shown by the web for this combo.
            if (item.equipment != null) {
                EquipmentBuildStrip(
                    equipment = item.equipment,
                    repository = repository,
                    langMode = langMode,
                    onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
                    title = "Bản dựng 6 trang bị cho $championName",
                    subtitle = "Thứ tự mua riêng theo tướng · Chạm từng món để xem chi tiết"
                )
            } else {
                Text(
                    "Web chưa có bản dựng riêng cho combo này ở tướng $championName.",
                    color = AramColors.TextMuted,
                    fontSize = 11.5.sp
                )
            }

            // Full guide text
            val desc = repository.comboDesc(combo, langMode)
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    color = AramColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            // Optional cards
            if (combo.optionalCards.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Tùy chọn:", color = AramColors.TextMuted, fontSize = 11.sp)
                    combo.optionalCards.forEach { cid ->
                        val card = repository.cardById[cid]
                        Row(
                            modifier = Modifier
                                .background(AramColors.SurfaceMuted, RoundedCornerShape(8.dp))
                                .clickable { onOpenSheet(SheetTarget.Card(cid)) }
                                .padding(horizontal = 5.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GameIcon(repository.cardIconUri(cid), card?.en ?: cid, 20.dp)
                            Text(
                                card?.let { repository.cardName(it, langMode) } ?: cid,
                                color = AramColors.TextSecondary,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }

            if (selectedRuneBuildLabel.isNotBlank() && runeOverlap > 0) {
                Text(
                    "Bảng ngọc đang chọn: $selectedRuneBuildLabel · Thẻ trong combo trùng ${runeOverlap}/${combo.cards.size} thẻ cộng hưởng.",
                    color = AramColors.Emerald.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ChampionCardRow(
    cardId: String,
    card: AugmentCard?,
    fallbackName: String,
    reasonText: String,
    repository: AramRepository,
    langMode: LanguageMode,
    isCore: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AramColors.Surface,
        border = BorderStroke(
            1.dp,
            if (isCore) AramColors.tierColor(card?.tier ?: "").copy(alpha = 0.45f) else AramColors.Border
        ),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameIcon(
                uri = repository.cardIconUri(cardId),
                fallbackText = card?.en ?: fallbackName,
                size = 48.dp,
                borderColor = AramColors.tierColor(card?.tier ?: ""),
                borderWidth = 1.5.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LocalizedHeading(
                        primary = card?.let { repository.cardName(it, langMode) } ?: fallbackName,
                        englishOriginal = card?.en ?: fallbackName,
                        mode = langMode,
                        fontSize = 13.5f,
                        modifier = Modifier.weight(1f)
                    )
                    if (!card?.tier.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        TierBadge(card!!.tier)
                    }
                }
                val body = reasonText.ifBlank { card?.let { repository.cardDesc(it, langMode) }.orEmpty() }
                if (body.isNotBlank()) {
                    Text(
                        body,
                        color = AramColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
