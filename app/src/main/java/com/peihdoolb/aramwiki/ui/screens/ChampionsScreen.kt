package com.peihdoolb.aramwiki.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.ChampionSummary
import com.peihdoolb.aramwiki.ui.components.*
import com.peihdoolb.aramwiki.ui.theme.AramColors

private val TIER_OPTIONS = listOf("Tất cả", "S+", "S", "A", "B", "C")
private val ROLE_OPTIONS = listOf("Tất cả", "Mage", "Marksman", "Fighter", "Assassin", "Tank", "Support")

@Composable
fun ChampionsScreen(
    repository: AramRepository,
    pinnedIds: List<String>,
    recentIds: List<String>,
    onSelectChampion: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf("Tất cả") }
    var selectedRole by remember { mutableStateOf("Tất cả") }

    val filtered = remember(repository.champions, query, selectedTier, selectedRole) {
        repository.champions.filter { ch ->
            (selectedTier == "Tất cả" || ch.tier.equals(selectedTier, true)) &&
                (selectedRole == "Tất cả" || ch.role.equals(selectedRole, true)) &&
                SearchUtils.matches(
                    query,
                    ch.en,
                    ch.id,
                    ch.titleVi,
                    SearchUtils.roleVi(ch.role),
                    ch.role,
                    SearchUtils.archetypeVi(ch.archetype),
                    ch.tags.joinToString(" ") { "$it ${SearchUtils.tagVi(it)}" }
                )
        }
    }

    val pinnedChamps = remember(pinnedIds, repository.champById) {
        pinnedIds.mapNotNull { repository.champById[it] }
    }
    val recentChamps = remember(recentIds, pinnedIds, repository.champById) {
        recentIds.filterNot { it in pinnedIds }.mapNotNull { repository.champById[it] }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AramColors.Background)
    ) {
        // Header + Search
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
                Column {
                    Text(
                        "AAA ARAM Wiki VN",
                        color = AramColors.Gold,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Patch ${repository.meta.patch} · Offline 100% · ${repository.champions.size} tướng",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .background(AramColors.GoldSoft, RoundedCornerShape(8.dp))
                        .border(1.dp, AramColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "${repository.combos.size} combo",
                        color = AramColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AramSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Tìm nhanh tướng, vai trò, poke, tank, on-hit..."
            )

            FilterChipRow(
                items = TIER_OPTIONS,
                selected = selectedTier,
                label = { if (it == "Tất cả") "Mọi Tier" else it },
                onSelect = { selectedTier = it },
                accentColor = { if (it == "Tất cả") AramColors.Gold else AramColors.tierColor(it) }
            )

            FilterChipRow(
                items = ROLE_OPTIONS,
                selected = selectedRole,
                label = { if (it == "Tất cả") "Mọi vai trò" else SearchUtils.roleVi(it) },
                onSelect = { selectedRole = it },
                accentColor = { AramColors.Cyan }
            )
        }

        HorizontalDivider(color = AramColors.Border)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (query.isBlank() && selectedTier == "Tất cả" && selectedRole == "Tất cả") {
                if (pinnedChamps.isNotEmpty() || recentChamps.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier.padding(bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                if (pinnedChamps.isNotEmpty()) "Đã ghim & Xem gần đây" else "Xem gần đây",
                                color = AramColors.Gold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(pinnedChamps + recentChamps, key = { "quick_${it.id}" }) { ch ->
                                    val isPinned = ch.id in pinnedIds
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(62.dp)
                                            .clickable { onSelectChampion(ch.id) }
                                    ) {
                                        Box {
                                            GameIcon(
                                                uri = repository.champIconUri(ch.id),
                                                fallbackText = ch.en,
                                                size = 50.dp,
                                                isCircle = true,
                                                borderColor = if (isPinned) AramColors.Gold else AramColors.tierColor(ch.tier),
                                                borderWidth = 2.dp
                                            )
                                            if (isPinned) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(16.dp)
                                                        .background(AramColors.Gold, RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        contentDescription = null,
                                                        tint = AramColors.Background,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            ch.en,
                                            color = AramColors.TextPrimary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyResultBox("Không tìm thấy tướng nào phù hợp với \"$query\".")
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Hiển thị ${filtered.size} tướng · Chạm để xem full build & combo ghim",
                        color = AramColors.TextMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                items(filtered, key = { it.id }) { champ ->
                    ChampionGridTile(
                        champ = champ,
                        iconUri = repository.champIconUri(champ.id),
                        comboCount = repository.getChampionCombos(champ.id).size,
                        isPinned = champ.id in pinnedIds,
                        onClick = { onSelectChampion(champ.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChampionGridTile(
    champ: ChampionSummary,
    iconUri: String,
    comboCount: Int,
    isPinned: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(
            1.dp,
            if (isPinned) AramColors.Gold.copy(alpha = 0.7f) else AramColors.Border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box {
                GameIcon(
                    uri = iconUri,
                    fallbackText = champ.en,
                    size = 56.dp,
                    isCircle = true,
                    borderColor = AramColors.tierColor(champ.tier),
                    borderWidth = 2.dp
                )
                TierBadge(
                    tier = champ.tier,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 2.dp)
                )
                if (isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (-2).dp, y = (-2).dp)
                            .size(18.dp)
                            .background(AramColors.Gold, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Đã ghim",
                            tint = AramColors.Background,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = champ.en,
                color = AramColors.TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = SearchUtils.roleVi(champ.role),
                color = AramColors.TextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (comboCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .background(AramColors.CyanSoft, RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AramColors.Cyan,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        "$comboCount combo",
                        color = AramColors.Cyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
