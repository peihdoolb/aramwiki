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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.ComboEquipment
import com.peihdoolb.aramwiki.data.model.ComboEntry
import com.peihdoolb.aramwiki.data.model.ComboPinKind
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.ui.components.*
import com.peihdoolb.aramwiki.ui.theme.AramColors

private val COMBO_TIERS = listOf("Tất cả", "Cộng đồng", "EX", "S+", "S", "A+", "A", "B")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CombosScreen(
    repository: AramRepository,
    langMode: LanguageMode,
    onOpenSheet: (SheetTarget) -> Unit,
    onOpenChampion: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf("Tất cả") }
    var selectedCat by remember { mutableStateOf("Tất cả") }

    val categories = remember(repository.combos) {
        listOf("Tất cả") + repository.combos.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(repository.combos, query, selectedTier, selectedCat, langMode) {
        repository.combos.filter { cb ->
            val tierOk = when (selectedTier) {
                "Tất cả" -> true
                "Cộng đồng" -> cb.community
                else -> cb.tier.equals(selectedTier, true)
            }
            val catOk = selectedCat == "Tất cả" || cb.category.equals(selectedCat, true)
            if (!tierOk || !catOk) return@filter false
            if (query.isBlank()) return@filter true

            val cardNames = (cb.cards + cb.optionalCards).mapNotNull { repository.cardById[it] }
                .joinToString(" ") { "${it.en} ${repository.cardName(it, LanguageMode.VI_ONLY)}" }
            val champNames = cb.champions.mapNotNull { repository.champById[it]?.en }.joinToString(" ")
            val itemNames = cb.items.mapNotNull { repository.itemById[it] }
                .joinToString(" ") { "${it.name} ${repository.itemName(it, LanguageMode.VI_ONLY)}" }

            SearchUtils.matches(
                query,
                cb.en,
                repository.comboName(cb, LanguageMode.VI_ONLY),
                cb.descEn,
                repository.comboDesc(cb, LanguageMode.VI_ONLY),
                SearchUtils.categoryVi(cb.category),
                cardNames,
                champNames,
                itemNames
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AramColors.Background)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AramColors.Surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Combo Thẻ Cường Hóa (${filtered.size}/${repository.combos.size})",
                color = AramColors.Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Ưu tiên BUG/EX → Cộng đồng đã ghim → S+ → các bậc còn lại",
                color = AramColors.TextMuted,
                fontSize = 11.sp
            )
            AramSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Tìm combo theo tên thẻ, tướng hoặc trang bị..."
            )
            FilterChipRow(
                items = COMBO_TIERS,
                selected = selectedTier,
                label = { it },
                onSelect = { selectedTier = it },
                accentColor = {
                    when (it) {
                        "Cộng đồng" -> AramColors.Amber
                        "Tất cả" -> AramColors.Gold
                        else -> AramColors.tierColor(it)
                    }
                }
            )
            FilterChipRow(
                items = categories,
                selected = selectedCat,
                label = { if (it == "Tất cả") "Mọi nhóm" else SearchUtils.categoryVi(it) },
                onSelect = { selectedCat = it },
                accentColor = { AramColors.Cyan }
            )
        }
        HorizontalDivider(color = AramColors.Border)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item { EmptyResultBox("Không tìm thấy combo nào phù hợp.") }
            } else {
                items(filtered, key = { it.id }) { combo ->
                    ComboListCard(combo, repository, langMode, onOpenSheet, onOpenChampion)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComboListCard(
    combo: ComboEntry,
    repo: AramRepository,
    mode: LanguageMode,
    onOpenSheet: (SheetTarget) -> Unit,
    onOpenChampion: (String) -> Unit
) {
    val border = when {
        combo.community -> AramColors.Amber.copy(alpha = 0.7f)
        combo.tier.equals("EX", true) || combo.category.equals("bug", true) -> AramColors.Rose.copy(alpha = 0.7f)
        else -> AramColors.Border
    }
    val globalBuild = repo.globalBuild(combo.id)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSheet(SheetTarget.Combo(combo.id)) }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
            }

            LocalizedHeading(
                primary = repo.comboName(combo, mode),
                englishOriginal = combo.en,
                mode = mode,
                fontSize = 14.5f,
                maxLines = 2
            )

            // Cards row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                combo.cards.forEachIndexed { idx, cid ->
                    if (idx > 0) Text("+", color = AramColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    val card = repo.cardById[cid]
                    Row(
                        modifier = Modifier
                            .background(AramColors.SurfaceElevated, RoundedCornerShape(9.dp))
                            .clickable { onOpenSheet(SheetTarget.Card(cid)) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        GameIcon(repo.cardIconUri(cid), card?.en ?: cid, 28.dp)
                        Text(
                            card?.let { repo.cardName(it, mode) } ?: cid,
                            color = AramColors.TextPrimary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            // Full guide
            Text(
                repo.comboDesc(combo, mode),
                color = AramColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            // Same item presentation as the web combo explorer: a generic build
            // for global combos, or a prompt to choose a champion when the build
            // is computed per champion.
            when {
                globalBuild?.useHeroBuild == true -> {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = AramColors.CyanSoft,
                        border = BorderStroke(1.dp, AramColors.Cyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            "Chọn một tướng phù hợp bên dưới để xem bản dựng 6 trang bị riêng.",
                            color = AramColors.TextPrimary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                globalBuild != null && (globalBuild.items.isNotEmpty() || globalBuild.kejin.isNotEmpty()) -> {
                    EquipmentBuildStrip(
                        equipment = ComboEquipment(items = globalBuild.items, kejin = globalBuild.kejin),
                        repository = repo,
                        langMode = mode,
                        onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
                        title = "Trang bị gợi ý theo combo",
                        subtitle = "Bản dựng chung · Mở tướng phù hợp để xem bản dựng 6 món riêng"
                    )
                }
                combo.items.isNotEmpty() -> {
                    EquipmentBuildStrip(
                        equipment = ComboEquipment(items = combo.items),
                        repository = repo,
                        langMode = mode,
                        onOpenItem = { iid -> onOpenSheet(SheetTarget.Item(iid)) },
                        title = "Trang bị gợi ý theo combo",
                        subtitle = "Bản dựng chung"
                    )
                }
            }

            // Compatible champions preview
            if (combo.champions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("Tướng:", color = AramColors.TextMuted, fontSize = 10.5.sp)
                    combo.champions.take(10).forEach { chId ->
                        val ch = repo.champById[chId]
                        if (ch != null) {
                            GameIcon(
                                uri = repo.champIconUri(ch.id),
                                fallbackText = ch.en,
                                size = 26.dp,
                                isCircle = true,
                                modifier = Modifier.clickable { onOpenChampion(ch.id) }
                            )
                        }
                    }
                    if (combo.champions.size > 10) {
                        Box(
                            modifier = Modifier
                                .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text("+${combo.champions.size - 10}", color = AramColors.TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
