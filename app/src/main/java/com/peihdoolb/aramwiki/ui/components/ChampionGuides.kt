package com.peihdoolb.aramwiki.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.ComboEquipment
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.data.model.RemainingCardGuide
import com.peihdoolb.aramwiki.ui.theme.AramColors

/**
 * "Remaining Recommended Card Guides" from aramwiki's interactive web guide:
 * recommended augment cards not already covered by a combo card above. Each
 * entry includes why it fits, how to play the loop, partner cards and items.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemainingCardGuideCard(
    guide: RemainingCardGuide,
    repository: AramRepository,
    langMode: LanguageMode,
    onOpenCard: (String) -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenCombo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val card = repository.cardById[guide.cardId] ?: return
    val accent = AramColors.tierColor(card.tier)
    val why = SearchUtils.pickText(guide.whyVi, guide.whyEn, langMode)
    val loop = SearchUtils.pickText(guide.loopVi, guide.loopEn, langMode)
    val loopParts = loop.split(" · ", limit = 2)
    val partnerCards = guide.partners.mapNotNull { repository.cardById[it] }
    val regularIds = guide.items.filter { !it.isKejin }.map { it.id }
    val kejinIds = guide.items.filter { it.isKejin }.map { it.id }
    val relatedCombo = guide.strategyId
        .takeIf { it.isNotBlank() && it != "__default__" }
        ?.let { repository.comboById[it] }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onOpenCard(card.id) },
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                GameIcon(
                    uri = repository.cardIconUri(card.id),
                    fallbackText = card.en,
                    size = 44.dp,
                    borderColor = accent,
                    borderWidth = 1.5.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SmallTagPill(guide.tierLabel.ifBlank { card.tier }, accent)
                        SmallTagPill("Thẻ đề xuất", AramColors.Amber)
                    }
                    LocalizedHeading(
                        primary = repository.cardName(card, langMode),
                        englishOriginal = card.en,
                        mode = langMode,
                        fontSize = 14f,
                        maxLines = 2
                    )
                }
            }

            if (why.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AramColors.GoldSoft, RoundedCornerShape(9.dp))
                        .border(1.dp, AramColors.Gold.copy(alpha = 0.32f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = AramColors.Gold,
                        modifier = Modifier.size(15.dp).padding(top = 1.dp)
                    )
                    Text(
                        text = why,
                        color = AramColors.TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            if (loopParts.firstOrNull().orEmpty().isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(9.dp))
                        .border(1.dp, AramColors.Border, RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = AramColors.Cyan,
                            modifier = Modifier.size(15.dp).padding(top = 1.dp)
                        )
                        Text(
                            text = loopParts.first(),
                            color = AramColors.TextPrimary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    }
                    if (loopParts.size > 1 && loopParts[1].isNotBlank()) {
                        Text(
                            text = loopParts[1],
                            color = AramColors.Gold.copy(alpha = 0.92f),
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            if (partnerCards.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Kết hợp cùng",
                        color = AramColors.TextMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        partnerCards.forEach { partner ->
                            Row(
                                modifier = Modifier
                                    .background(AramColors.SurfaceElevated, RoundedCornerShape(9.dp))
                                    .border(1.dp, AramColors.Border, RoundedCornerShape(9.dp))
                                    .clickable { onOpenCard(partner.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GameIcon(
                                    uri = repository.cardIconUri(partner.id),
                                    fallbackText = partner.en,
                                    size = 22.dp,
                                    borderColor = AramColors.tierColor(partner.tier)
                                )
                                Text(
                                    text = "+ ${repository.cardName(partner, langMode)}",
                                    color = AramColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (regularIds.isNotEmpty() || kejinIds.isNotEmpty()) {
                EquipmentBuildStrip(
                    equipment = ComboEquipment(items = regularIds, kejin = kejinIds),
                    repository = repository,
                    langMode = langMode,
                    onOpenItem = onOpenItem,
                    title = "Trang bị đề xuất cho thẻ này",
                    subtitle = "Các món ưu tiên theo hướng dẫn của web",
                    accent = AramColors.Gold
                )
            }

            if (relatedCombo != null) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = AramColors.CyanSoft,
                    border = BorderStroke(1.dp, AramColors.Cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onOpenCombo(relatedCombo.id) }
                ) {
                    Text(
                        text = "Xem combo liên quan: ${repository.comboName(relatedCombo, langMode)}",
                        color = AramColors.Cyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
