package com.peihdoolb.aramwiki.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.peihdoolb.aramwiki.data.model.AugmentCard
import com.peihdoolb.aramwiki.data.model.AugmentSet
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.ui.components.*
import com.peihdoolb.aramwiki.ui.theme.AramColors

private enum class CardBrowserMode { CARDS, SETS }

private const val ALL = "Tất cả"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsSetsScreen(
    repository: AramRepository,
    langMode: LanguageMode,
    onOpenSheet: (SheetTarget) -> Unit
) {
    var mode by remember { mutableStateOf(CardBrowserMode.CARDS) }
    var query by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf(ALL) }
    var selectedSetId by remember { mutableStateOf(ALL) }
    var selectedRole by remember { mutableStateOf(ALL) }
    var selectedTag by remember { mutableStateOf(ALL) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var expandedSetId by remember { mutableStateOf<String?>(null) }

    val tiers = remember(repository.cards) {
        listOf(ALL) + repository.cards.map { it.tier }.filter { it.isNotBlank() }.distinct()
            .sortedBy { SearchUtils.tierRank(it) }
    }
    val roles = remember(repository.cards) {
        listOf(ALL) + repository.cards.flatMap { it.bestRoles }.filter { it.isNotBlank() }.distinct()
            .sortedBy { SearchUtils.roleVi(it) }
    }
    val tags = remember(repository.cards) {
        listOf(ALL) + repository.cards.flatMap { it.tags }.filter { it.isNotBlank() }.distinct()
            .sortedBy { SearchUtils.tagVi(it) }
    }

    val filteredCards = remember(
        repository.cards, query, selectedTier, selectedSetId, selectedRole, selectedTag, langMode
    ) {
        repository.cards.filter { card ->
            val set = repository.setById[card.set]
            val setSearch = set?.let { "${it.en} ${repository.setName(it, LanguageMode.VI_ONLY)} ${it.id}" }.orEmpty()
            (selectedTier == ALL || card.tier.equals(selectedTier, ignoreCase = true)) &&
                (selectedSetId == ALL || card.set == selectedSetId) &&
                (selectedRole == ALL || card.bestRoles.any { it.equals(selectedRole, ignoreCase = true) }) &&
                (selectedTag == ALL || card.tags.any { it.equals(selectedTag, ignoreCase = true) }) &&
                SearchUtils.matches(
                    query,
                    card.en,
                    card.id,
                    card.slug,
                    repository.cardName(card, LanguageMode.VI_ONLY),
                    card.descEn,
                    repository.cardDesc(card, LanguageMode.VI_ONLY),
                    setSearch,
                    card.bestRoles.joinToString(" ") { "$it ${SearchUtils.roleVi(it)}" },
                    card.tags.joinToString(" ") { "$it ${SearchUtils.tagVi(it)}" },
                    if (card.bonus) "bonus thẻ thưởng" else ""
                )
        }
    }

    val filteredSets = remember(repository.sets, query, langMode) {
        repository.sets.filter { set ->
            SearchUtils.matches(
                query,
                set.id,
                set.en,
                repository.setName(set, LanguageMode.VI_ONLY),
                set.summaryEn,
                repository.setSummary(set, LanguageMode.VI_ONLY),
                "bộ thẻ set"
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Thẻ & Bộ Thẻ",
                        color = AramColors.Gold,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "${repository.cards.size} thẻ cường hóa · ${repository.sets.size} bộ thẻ · Patch ${repository.meta.patch}",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrowserModeButton(
                    text = "Tất cả thẻ · ${repository.cards.size}",
                    selected = mode == CardBrowserMode.CARDS,
                    modifier = Modifier.weight(1f)
                ) {
                    mode = CardBrowserMode.CARDS
                    expandedSetId = null
                }
                BrowserModeButton(
                    text = "Bộ thẻ · ${repository.sets.size}",
                    selected = mode == CardBrowserMode.SETS,
                    modifier = Modifier.weight(1f)
                ) {
                    mode = CardBrowserMode.SETS
                }
            }

            AramSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = if (mode == CardBrowserMode.CARDS)
                    "Tìm thẻ theo tên VI/EN, mô tả, tag, bộ thẻ..."
                else
                    "Tìm bộ thẻ theo tên, mô tả hoặc ID..."
            )

            if (mode == CardBrowserMode.CARDS) {
                FilterChipRow(
                    items = tiers,
                    selected = selectedTier,
                    label = { if (it == ALL) "Mọi Tier" else it },
                    onSelect = { selectedTier = it },
                    accentColor = { if (it == ALL) AramColors.Gold else AramColors.tierColor(it) }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (filtersExpanded) "Bộ lọc nâng cao" else "Lọc theo bộ thẻ, vai trò, tag",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (filtersExpanded) AramColors.GoldSoft else AramColors.SurfaceElevated,
                        border = BorderStroke(1.dp, if (filtersExpanded) AramColors.Gold else AramColors.Border),
                        modifier = Modifier.clickable { filtersExpanded = !filtersExpanded }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                if (filtersExpanded) "Thu gọn" else "Mở bộ lọc",
                                color = if (filtersExpanded) AramColors.Gold else AramColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (filtersExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = if (filtersExpanded) AramColors.Gold else AramColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (filtersExpanded) {
                    Text("Bộ thẻ", color = AramColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    FilterChipRow(
                        items = listOf(ALL) + repository.sets.map { it.id },
                        selected = selectedSetId,
                        label = { id ->
                            if (id == ALL) "Mọi bộ"
                            else repository.setById[id]?.let { repository.setName(it, LanguageMode.VI_ONLY) } ?: id
                        },
                        onSelect = { selectedSetId = it },
                        accentColor = { AramColors.Purple }
                    )
                    Text("Vai trò phù hợp", color = AramColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    FilterChipRow(
                        items = roles,
                        selected = selectedRole,
                        label = { if (it == ALL) "Mọi vai trò" else SearchUtils.roleVi(it) },
                        onSelect = { selectedRole = it },
                        accentColor = { AramColors.Emerald }
                    )
                    Text("Tag cường hóa", color = AramColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    FilterChipRow(
                        items = tags,
                        selected = selectedTag,
                        label = { if (it == ALL) "Mọi tag" else SearchUtils.tagVi(it) },
                        onSelect = { selectedTag = it },
                        accentColor = { AramColors.Cyan }
                    )
                }
            }
        }
        HorizontalDivider(color = AramColors.Border)

        if (mode == CardBrowserMode.CARDS) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Hiển thị ${filteredCards.size}/${repository.cards.size} thẻ · Chạm để xem chi tiết, bộ, mô phỏng và combo",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                if (filteredCards.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyResultBox("Không tìm thấy thẻ nào phù hợp với bộ lọc hiện tại.")
                    }
                } else {
                    gridItems(filteredCards, key = { it.id }) { card ->
                        AugmentCardGridTile(
                            card = card,
                            repository = repository,
                            langMode = langMode,
                            onClick = { onOpenSheet(SheetTarget.Card(card.id)) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "Hiển thị ${filteredSets.size}/${repository.sets.size} bộ · Chạm vào bộ để xem toàn bộ thẻ và hiệu ứng cộng hưởng",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
                if (filteredSets.isEmpty()) {
                    item { EmptyResultBox("Không tìm thấy bộ thẻ nào phù hợp.") }
                } else {
                    listItems(filteredSets, key = { it.id }) { set ->
                        AugmentSetCard(
                            set = set,
                            repository = repository,
                            langMode = langMode,
                            expanded = expandedSetId == set.id,
                            onToggle = { expandedSetId = if (expandedSetId == set.id) null else set.id },
                            onOpenCard = { cid -> onOpenSheet(SheetTarget.Card(cid)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserModeButton(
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
private fun AugmentCardGridTile(
    card: AugmentCard,
    repository: AramRepository,
    langMode: LanguageMode,
    onClick: () -> Unit
) {
    val set = repository.setById[card.set]
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, AramColors.tierColor(card.tier).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameIcon(
                    uri = repository.cardIconUri(card.id),
                    fallbackText = card.en,
                    size = 44.dp,
                    borderColor = AramColors.tierColor(card.tier),
                    borderWidth = 1.5.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    LocalizedHeading(
                        primary = repository.cardName(card, langMode),
                        englishOriginal = card.en,
                        mode = langMode,
                        fontSize = 13f,
                        maxLines = 2
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TierBadge(card.tier)
                        if (card.bonus) {
                            SmallTagPill("Thưởng", AramColors.Amber)
                        }
                    }
                }
            }
            if (set != null) {
                SmallTagPill(repository.setName(set, langMode), AramColors.Purple)
            }
            Text(
                text = repository.cardDesc(card, langMode),
                color = AramColors.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (card.tags.isNotEmpty()) {
                Text(
                    text = card.tags.take(3).joinToString(" · ") { SearchUtils.tagVi(it) },
                    color = AramColors.TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AugmentSetCard(
    set: AugmentSet,
    repository: AramRepository,
    langMode: LanguageMode,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenCard: (String) -> Unit
) {
    val cards = set.cardIds.mapNotNull { repository.cardById[it] }
        .sortedWith(compareBy({ SearchUtils.tierRank(it.tier) }, { it.en.lowercase() }))
    val first = cards.firstOrNull()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, if (expanded) AramColors.Purple.copy(alpha = 0.75f) else AramColors.Border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GameIcon(
                    uri = repository.cardIconUri(first?.id.orEmpty()),
                    fallbackText = set.en,
                    size = 46.dp,
                    borderColor = AramColors.Purple,
                    borderWidth = 1.5.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LocalizedHeading(
                        primary = repository.setName(set, langMode),
                        englishOriginal = set.en,
                        mode = langMode,
                        fontSize = 14.5f,
                        maxLines = 2
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallTagPill("${set.cardCount} thẻ", AramColors.Gold)
                        if (set.patch.isNotBlank()) {
                            SmallTagPill("Patch ${set.patch}", AramColors.TextMuted)
                        }
                    }
                    Text(
                        text = repository.setSummary(set, langMode),
                        color = AramColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Thu gọn bộ thẻ" else "Mở bộ thẻ",
                    tint = AramColors.Purple,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (expanded) {
                HorizontalDivider(color = AramColors.Border)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Thẻ trong bộ · Chạm một thẻ để xem chi tiết",
                        color = AramColors.Purple,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        cards.forEach { card ->
                            Row(
                                modifier = Modifier
                                    .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                                    .border(1.dp, AramColors.tierColor(card.tier).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable { onOpenCard(card.id) }
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GameIcon(
                                    uri = repository.cardIconUri(card.id),
                                    fallbackText = card.en,
                                    size = 28.dp,
                                    borderColor = AramColors.tierColor(card.tier)
                                )
                                Column {
                                    Text(
                                        repository.cardName(card, langMode),
                                        color = AramColors.TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        card.tier,
                                        color = AramColors.tierColor(card.tier),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
