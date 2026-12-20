package com.peihdoolb.aramwiki.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.data.prefs.AppPreferences
import com.peihdoolb.aramwiki.ui.components.AramDetailSheet
import com.peihdoolb.aramwiki.ui.components.SheetTarget
import com.peihdoolb.aramwiki.ui.screens.CardsSetsScreen
import com.peihdoolb.aramwiki.ui.screens.ChampionDetailScreen
import com.peihdoolb.aramwiki.ui.screens.ChampionsScreen
import com.peihdoolb.aramwiki.ui.screens.CombosScreen
import com.peihdoolb.aramwiki.ui.screens.GuideSettingsScreen
import com.peihdoolb.aramwiki.ui.screens.ItemsRunesScreen
import com.peihdoolb.aramwiki.ui.theme.AramColors
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    CHAMPIONS("Tướng", Icons.Rounded.Person),
    COMBOS("Combo", Icons.Rounded.AutoAwesome),
    CARDS("Thẻ & Bộ", Icons.Rounded.Style),
    ITEMS("Đồ & Ngọc", Icons.Rounded.ShoppingBag),
    GUIDE("Hướng dẫn", Icons.Rounded.MenuBook)
}

@Composable
fun AramWikiRoot(
    repository: AramRepository,
    preferences: AppPreferences
) {
    val langMode by preferences.languageMode.collectAsStateWithLifecycle(initialValue = LanguageMode.BILINGUAL)
    val pinnedIds by preferences.pinnedChampions.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentIds by preferences.recentChampions.collectAsStateWithLifecycle(initialValue = emptyList())

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedChampionId by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetTarget by remember { mutableStateOf<SheetTarget?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reloadKey) {
        isLoading = true
        loadError = null
        try {
            repository.loadAll()
        } catch (t: Throwable) {
            loadError = t.message ?: t::class.simpleName ?: "Lỗi không xác định"
        } finally {
            isLoading = false
        }
    }

    BackHandler(enabled = selectedChampionId != null && sheetTarget == null) {
        selectedChampionId = null
    }
    BackHandler(enabled = selectedChampionId == null && selectedTab != 0 && sheetTarget == null) {
        sheetTarget = null
        selectedTab = 0
    }

    when {
        isLoading -> AppLoadingScreen()
        loadError != null -> AppLoadErrorScreen(
            message = loadError.orEmpty(),
            onRetry = {
                reloadKey += 1
                selectedTab = 0
                selectedChampionId = null
            }
        )
        else -> {
            val openChampion: (String) -> Unit = { champId ->
                sheetTarget = null
                selectedChampionId = champId
                scope.launch { preferences.addRecentChampion(champId) }
            }

            val championId = selectedChampionId
            if (championId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AramColors.Background)
                        .systemBarsPadding()
                ) {
                    ChampionDetailScreen(
                        champId = championId,
                        repository = repository,
                        langMode = langMode,
                        isPinned = championId in pinnedIds,
                        onTogglePin = {
                            scope.launch { preferences.togglePinChampion(championId) }
                        },
                        onBack = { selectedChampionId = null },
                        onOpenSheet = { sheetTarget = it }
                    )
                }
            } else {
                Scaffold(
                    modifier = Modifier.fillMaxSize().background(AramColors.Background),
                    containerColor = AramColors.Background,
                    bottomBar = {
                        AppBottomBar(
                            selectedIndex = selectedTab,
                            onSelect = { index ->
                                sheetTarget = null
                                selectedTab = index
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            0 -> ChampionsScreen(
                                repository = repository,
                                pinnedIds = pinnedIds,
                                recentIds = recentIds,
                                onSelectChampion = openChampion
                            )
                            1 -> CombosScreen(
                                repository = repository,
                                langMode = langMode,
                                onOpenSheet = { sheetTarget = it },
                                onOpenChampion = openChampion
                            )
                            2 -> CardsSetsScreen(
                                repository = repository,
                                langMode = langMode,
                                onOpenSheet = { sheetTarget = it }
                            )
                            3 -> ItemsRunesScreen(
                                repository = repository,
                                langMode = langMode,
                                onOpenSheet = { sheetTarget = it }
                            )
                            else -> GuideSettingsScreen(
                                repository = repository,
                                langMode = langMode,
                                onLanguageChange = { mode ->
                                    scope.launch { preferences.setLanguageMode(mode) }
                                }
                            )
                        }
                    }
                }
            }

            sheetTarget?.let { target ->
                AramDetailSheet(
                    target = target,
                    repository = repository,
                    langMode = langMode,
                    onDismiss = { sheetTarget = null },
                    onOpenSheet = { sheetTarget = it },
                    onOpenChampion = openChampion
                )
            }
        }
    }
}

@Composable
private fun AppBottomBar(selectedIndex: Int, onSelect: (Int) -> Unit) {
    Surface(color = AramColors.Surface) {
        NavigationBar(
            containerColor = AramColors.Surface,
            tonalElevation = 0.dp
        ) {
            MainTab.values().forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(index) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AramColors.Gold,
                        selectedTextColor = AramColors.Gold,
                        indicatorColor = AramColors.GoldSoft,
                        unselectedIconColor = AramColors.TextMuted,
                        unselectedTextColor = AramColors.TextMuted
                    )
                )
            }
        }
    }
}

@Composable
private fun AppLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AramColors.Background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "AAA ARAM Wiki VN",
                color = AramColors.Gold,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            )
            CircularProgressIndicator(color = AramColors.Gold, strokeWidth = 3.dp)
            Text(
                "Đang nạp dữ liệu offline...",
                color = AramColors.TextSecondary,
                fontSize = 13.sp
            )
            Text(
                "Lần đầu mở có thể mất vài giây để đọc trọn bộ dữ liệu.",
                color = AramColors.TextMuted,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AppLoadErrorScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AramColors.Background)
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Không thể nạp dữ liệu offline",
                color = AramColors.Rose,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                message,
                color = AramColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AramColors.Gold,
                    contentColor = AramColors.Background
                )
            ) {
                Text("Thử lại", fontWeight = FontWeight.Bold)
            }
        }
    }
}
