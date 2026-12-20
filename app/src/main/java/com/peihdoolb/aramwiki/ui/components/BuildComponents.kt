package com.peihdoolb.aramwiki.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.model.ComboEquipment
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.data.model.ShopItem
import com.peihdoolb.aramwiki.ui.theme.AramColors

/**
 * Numbered equipment order matching the web combo card: the six regular items
 * in buy order, followed by the optional 7th-slot Big Spender alternatives.
 * Every tile opens the localized item detail bottom sheet.
 */
@Composable
fun EquipmentBuildStrip(
    equipment: ComboEquipment?,
    repository: AramRepository,
    langMode: LanguageMode,
    onOpenItem: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Bản dựng 6 trang bị",
    subtitle: String = "Thứ tự mua · Chạm từng món để xem chi tiết",
    accent: Color = AramColors.Cyan
) {
    if (equipment == null) return
    val regular = equipment.items.mapNotNull { repository.itemById[it] }
    val kejin = equipment.kejin.mapNotNull { repository.itemById[it] }
    if (regular.isEmpty() && kejin.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (regular.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    title,
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    subtitle,
                    color = AramColors.TextMuted,
                    fontSize = 10.5.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.Top
            ) {
                regular.forEachIndexed { index, item ->
                    EquipmentSlotTile(
                        order = index + 1,
                        item = item,
                        repository = repository,
                        langMode = langMode,
                        onClick = { onOpenItem(item.id) }
                    )
                }
            }
        }

        if (kejin.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Diamond,
                        contentDescription = null,
                        tint = AramColors.Purple,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        "Ô thứ 7 · Đại Gia 4000 vàng",
                        color = AramColors.Purple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    kejin.forEach { item ->
                        Row(
                            modifier = Modifier
                                .background(AramColors.PurpleSoft, RoundedCornerShape(9.dp))
                                .border(1.dp, AramColors.Purple.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                                .clickable { onOpenItem(item.id) }
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            GameIcon(
                                uri = repository.itemIconUri(item.id),
                                fallbackText = item.name,
                                size = 26.dp,
                                borderColor = AramColors.Purple
                            )
                            Text(
                                text = repository.itemName(item, langMode),
                                color = AramColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipmentSlotTile(
    order: Int,
    item: ShopItem,
    repository: AramRepository,
    langMode: LanguageMode,
    onClick: () -> Unit
) {
    val accent = when {
        item.category == "boots" -> AramColors.Cyan
        item.kejin -> AramColors.Purple
        else -> AramColors.tierColor(item.tier)
    }
    Column(
        modifier = Modifier.width(68.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box {
            GameIcon(
                uri = repository.itemIconUri(item.id),
                fallbackText = item.name,
                size = 40.dp,
                borderColor = accent,
                borderWidth = 1.5.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-3).dp, y = (-3).dp)
                    .background(accent, RoundedCornerShape(7.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = order.toString(),
                    color = AramColors.Background,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            text = repository.itemName(item, langMode),
            color = AramColors.TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (item.price > 0) {
            Text("${item.price}g", color = AramColors.Gold, fontSize = 9.sp)
        }
    }
}
