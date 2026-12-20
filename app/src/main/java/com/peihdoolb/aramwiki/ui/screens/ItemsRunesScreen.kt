package com.peihdoolb.aramwiki.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.data.model.RuneEntry
import com.peihdoolb.aramwiki.data.model.ShopItem
import com.peihdoolb.aramwiki.ui.components.*
import com.peihdoolb.aramwiki.ui.theme.AramColors

private enum class EncyclopediaTab { ITEMS, RUNES }

private const val ALL_FILTER = "Tất cả"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemsRunesScreen(
    repository: AramRepository,
    langMode: LanguageMode,
    onOpenSheet: (SheetTarget) -> Unit
) {
    var tab by remember { mutableStateOf(EncyclopediaTab.ITEMS) }
    var itemQuery by remember { mutableStateOf("") }
    var runeQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ALL_FILTER) }
    var onlyAaa by remember { mutableStateOf(false) }
    var onlyKejin by remember { mutableStateOf(false) }
    var selectedPath by remember { mutableStateOf(ALL_FILTER) }
    var selectedRuneTier by remember { mutableStateOf(ALL_FILTER) }

    val regularCount = remember(repository.items) { repository.items.count { !it.kejin } }
    val kejinCount = remember(repository.items) { repository.items.count { it.kejin } }
    val aaaCount = remember(repository.items) { repository.items.count { it.aaaOnly } }

    val categoryOptions = remember(repository.items) {
        listOf(ALL_FILTER) + listOf("physical", "magic", "defense", "boots", "support")
            .filter { code -> repository.items.any { it.category == code } }
            .map { SearchUtils.categoryVi(it) }
    }
    val runePathOptions = remember(repository.runes) {
        listOf(ALL_FILTER) + listOf("keystone", "domination", "precision", "resolve", "inspiration", "sorcery")
            .filter { path -> repository.runes.any { it.path == path } }
            .map { SearchUtils.runePathVi(it) }
    }
    val runeTierOptions = remember(repository.runes) {
        listOf(ALL_FILTER) + repository.runes.map { it.aramTier }.filter { it.isNotBlank() }.distinct()
            .sortedBy { SearchUtils.tierRank(it) }
    }

    val filteredItems = remember(repository.items, itemQuery, selectedCategory, onlyAaa, onlyKejin, langMode) {
        repository.items.filter { item ->
            val categoryLabel = SearchUtils.categoryVi(item.category)
            val filtersOk = (selectedCategory == ALL_FILTER || categoryLabel == selectedCategory) &&
                (!onlyAaa || item.aaaOnly) &&
                (!onlyKejin || item.kejin)
            filtersOk && SearchUtils.matches(
                itemQuery,
                item.id,
                item.slug,
                item.name,
                repository.itemName(item, LanguageMode.VI_ONLY),
                item.stats,
                repository.itemStats(item, LanguageMode.VI_ONLY),
                item.effect,
                repository.itemEffect(item, LanguageMode.VI_ONLY),
                item.aramNote,
                item.tag,
                item.category,
                categoryLabel,
                item.roles.joinToString(" "),
                if (item.kejin) "đại gia big spender độc quyền 4000" else "trang bị thường",
                if (item.aaaOnly) "chỉ aaa aram aaa-only" else ""
            )
        }
    }

    val filteredRunes = remember(repository.runes, runeQuery, selectedPath, selectedRuneTier, langMode) {
        repository.runes.filter { rune ->
            val filterOk = (selectedPath == ALL_FILTER || SearchUtils.runePathVi(rune.path) == selectedPath) &&
                (selectedRuneTier == ALL_FILTER || rune.aramTier.equals(selectedRuneTier, ignoreCase = true))
            filterOk && SearchUtils.matches(
                runeQuery,
                rune.id,
                rune.slug,
                rune.en,
                repository.runeName(rune, LanguageMode.VI_ONLY),
                rune.descEn,
                repository.runeDesc(rune, LanguageMode.VI_ONLY),
                rune.aramNoteEn,
                repository.runeAramNote(rune, LanguageMode.VI_ONLY),
                rune.path,
                SearchUtils.runePathVi(rune.path),
                "ngọc bổ trợ rune"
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
                "Đồ & Ngọc",
                color = AramColors.Gold,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "$regularCount trang bị chuẩn · $kejinCount độc quyền Đại Gia · ${repository.runes.size} ngọc bổ trợ",
                color = AramColors.TextMuted,
                fontSize = 11.5.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EncyclopediaTabButton(
                    text = "Trang bị · ${repository.items.size}",
                    selected = tab == EncyclopediaTab.ITEMS,
                    modifier = Modifier.weight(1f)
                ) { tab = EncyclopediaTab.ITEMS }
                EncyclopediaTabButton(
                    text = "Ngọc · ${repository.runes.size}",
                    selected = tab == EncyclopediaTab.RUNES,
                    modifier = Modifier.weight(1f)
                ) { tab = EncyclopediaTab.RUNES }
            }

            AramSearchBar(
                query = if (tab == EncyclopediaTab.ITEMS) itemQuery else runeQuery,
                onQueryChange = {
                    if (tab == EncyclopediaTab.ITEMS) itemQuery = it else runeQuery = it
                },
                placeholder = if (tab == EncyclopediaTab.ITEMS)
                    "Tìm trang bị theo tên VI/EN, chỉ số, nội tại..."
                else
                    "Tìm ngọc theo tên VI/EN, nhánh, mô tả, mẹo ARAM..."
            )

            if (tab == EncyclopediaTab.ITEMS) {
                FilterChipRow(
                    items = categoryOptions,
                    selected = selectedCategory,
                    label = { it },
                    onSelect = { selectedCategory = it },
                    accentColor = { if (it == ALL_FILTER) AramColors.Gold else AramColors.Cyan }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToggleFilterPill(
                        text = "Chỉ AAA ARAM · $aaaCount",
                        selected = onlyAaa,
                        accent = AramColors.Rose
                    ) { onlyAaa = !onlyAaa }
                    ToggleFilterPill(
                        text = "Đại Gia · $kejinCount",
                        selected = onlyKejin,
                        accent = AramColors.Purple
                    ) { onlyKejin = !onlyKejin }
                }
            } else {
                FilterChipRow(
                    items = runePathOptions,
                    selected = selectedPath,
                    label = { if (it == ALL_FILTER) "Mọi nhánh" else it },
                    onSelect = { selectedPath = it },
                    accentColor = { if (it == ALL_FILTER) AramColors.Gold else AramColors.Purple }
                )
                FilterChipRow(
                    items = runeTierOptions,
                    selected = selectedRuneTier,
                    label = { if (it == ALL_FILTER) "Mọi Tier" else it },
                    onSelect = { selectedRuneTier = it },
                    accentColor = { if (it == ALL_FILTER) AramColors.Gold else AramColors.tierColor(it) }
                )
            }
        }
        HorizontalDivider(color = AramColors.Border)

        if (tab == EncyclopediaTab.ITEMS) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item {
                    Text(
                        "Hiển thị ${filteredItems.size}/${repository.items.size} trang bị · Chạm để xem chỉ số, nội tại, hướng dẫn mua và thẻ cộng hưởng",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
                if (filteredItems.isEmpty()) {
                    item { EmptyResultBox("Không tìm thấy trang bị nào phù hợp với bộ lọc hiện tại.") }
                } else {
                    items(filteredItems, key = { it.id }) { item ->
                        ShopItemListCard(
                            item = item,
                            repository = repository,
                            langMode = langMode,
                            onClick = { onOpenSheet(SheetTarget.Item(item.id)) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item {
                    Text(
                        "Hiển thị ${filteredRunes.size}/${repository.runes.size} ngọc · Chạm để xem hiệu ứng, mẹo AAA ARAM và thẻ kích hoạt",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
                if (filteredRunes.isEmpty()) {
                    item { EmptyResultBox("Không tìm thấy ngọc nào phù hợp với bộ lọc hiện tại.") }
                } else {
                    items(filteredRunes, key = { it.id }) { rune ->
                        RuneListCard(
                            rune = rune,
                            repository = repository,
                            langMode = langMode,
                            onClick = { onOpenSheet(SheetTarget.Rune(rune.id)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EncyclopediaTabButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) AramColors.GoldSoft else AramColors.SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) AramColors.Gold else AramColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = if (selected) AramColors.Gold else AramColors.TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToggleFilterPill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else AramColors.Surface,
        border = BorderStroke(1.dp, if (selected) accent else AramColors.Border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = if (selected) accent else AramColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopItemListCard(
    item: ShopItem,
    repository: AramRepository,
    langMode: LanguageMode,
    onClick: () -> Unit
) {
    val accent = if (item.kejin) AramColors.Purple else AramColors.tierColor(item.tier)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameIcon(
                uri = repository.itemIconUri(item.id),
                fallbackText = item.name,
                size = 52.dp,
                borderColor = accent,
                borderWidth = 1.5.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LocalizedHeading(
                    primary = repository.itemName(item, langMode),
                    englishOriginal = item.name,
                    mode = langMode,
                    fontSize = 14f,
                    maxLines = 2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TierBadge(item.tier)
                    SmallTagPill(SearchUtils.categoryVi(item.category), AramColors.Cyan)
                    if (item.price > 0) {
                        SmallTagPill("${item.price} vàng", AramColors.Gold)
                    }
                    if (item.kejin) {
                        SmallTagPill("Đại Gia", AramColors.Purple)
                    } else if (item.aaaOnly) {
                        SmallTagPill("Chỉ AAA ARAM", AramColors.Rose)
                    }
                }
                val stats = repository.itemStats(item, langMode)
                if (stats.isNotBlank()) {
                    Text(
                        text = stats,
                        color = AramColors.Gold,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val effect = repository.itemEffect(item, langMode)
                if (effect.isNotBlank()) {
                    Text(
                        text = effect,
                        color = AramColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.tag.isNotBlank()) {
                    Text(
                        text = item.tag,
                        color = AramColors.TextMuted,
                        fontSize = 10.sp,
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
private fun RuneListCard(
    rune: RuneEntry,
    repository: AramRepository,
    langMode: LanguageMode,
    onClick: () -> Unit
) {
    val accent = AramColors.tierColor(rune.aramTier)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameIcon(
                uri = repository.runeIconUri(rune.id),
                fallbackText = rune.en,
                size = 52.dp,
                isCircle = true,
                borderColor = accent,
                borderWidth = 1.5.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LocalizedHeading(
                    primary = repository.runeName(rune, langMode),
                    englishOriginal = rune.en,
                    mode = langMode,
                    fontSize = 14f,
                    maxLines = 2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TierBadge(rune.aramTier)
                    SmallTagPill(SearchUtils.runePathVi(rune.path), AramColors.Purple)
                    if (rune.usedByChampions > 0) {
                        SmallTagPill("${rune.usedByChampions} tướng dùng", AramColors.Emerald)
                    }
                }
                val note = repository.runeAramNote(rune, langMode)
                val desc = repository.runeDesc(rune, langMode)
                Text(
                    text = note.ifBlank { desc },
                    color = AramColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
