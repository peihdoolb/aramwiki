package com.peihdoolb.aramwiki.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.peihdoolb.aramwiki.data.model.ComboPinKind
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.ui.theme.AramColors

@Composable
fun GameIcon(
    uri: String,
    fallbackText: String,
    size: Dp,
    modifier: Modifier = Modifier,
    isCircle: Boolean = false,
    borderColor: Color = AramColors.Border,
    borderWidth: Dp = 1.dp
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(10.dp)
    val context = LocalContext.current

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(uri)
            .crossfade(false)
            .build(),
        contentDescription = fallbackText,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(AramColors.SurfaceElevated, shape)
            .border(borderWidth, borderColor, shape),
        error = {
            FallbackMonogram(fallbackText = fallbackText, size = size, isCircle = isCircle)
        },
        loading = {
            FallbackMonogram(fallbackText = fallbackText, size = size, isCircle = isCircle)
        }
    )
}

@Composable
private fun FallbackMonogram(fallbackText: String, size: Dp, isCircle: Boolean) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(10.dp)
    val initial = fallbackText.trim().take(2).uppercase().ifBlank { "?" }
    Box(
        modifier = Modifier
            .size(size)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF283A6B), Color(0xFF1A2444))
                ),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = AramColors.Gold,
            fontSize = (size.value * 0.34f).coerceIn(9f, 22f).sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TierBadge(tier: String, modifier: Modifier = Modifier) {
    if (tier.isBlank()) return
    val color = AramColors.tierColor(tier)
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tier,
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp
        )
    }
}

@Composable
fun PinKindBadge(pinKind: ComboPinKind, modifier: Modifier = Modifier) {
    val (label, bg, fg, border) = when (pinKind) {
        ComboPinKind.COMMUNITY -> Quad("CỘNG ĐỒNG", Color(0x33F59E0B), Color(0xFFFCD34D), Color(0xFFF59E0B))
        ComboPinKind.PINNED_EX -> Quad("GHIM · EX", AramColors.RoseSoft, Color(0xFFFFB4C1), AramColors.Rose)
        ComboPinKind.CURATED -> Quad("GHIM WEB", AramColors.CyanSoft, AramColors.Cyan, AramColors.Cyan.copy(alpha = 0.7f))
        ComboPinKind.RECOMMENDED -> Quad("ĐỀ XUẤT", AramColors.EmeraldSoft, AramColors.Emerald, AramColors.Emerald.copy(alpha = 0.6f))
    }
    Row(
        modifier = modifier
            .background(bg, RoundedCornerShape(6.dp))
            .border(0.8.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (pinKind != ComboPinKind.RECOMMENDED) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(10.dp)
            )
        }
        Text(
            text = label,
            color = fg,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun SmallTagPill(
    text: String,
    color: Color = AramColors.Cyan,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .border(0.8.dp, color.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AramSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(AramColors.SurfaceElevated, RoundedCornerShape(14.dp))
            .border(1.dp, AramColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Tìm kiếm",
            tint = AramColors.Gold,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = AramColors.TextMuted,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = AramColors.TextPrimary, fontSize = 14.sp),
                cursorBrush = SolidColor(AramColors.Gold),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Xóa",
                    tint = AramColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun <T> FilterChipRow(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: (T) -> Color = { AramColors.Gold }
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            val accent = accentColor(item)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) accent.copy(alpha = 0.22f) else AramColors.Surface,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) accent else AramColors.Border
                ),
                modifier = Modifier.clickable { onSelect(item) }
            ) {
                Text(
                    text = label(item),
                    color = if (isSelected) accent else AramColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun LocalizedHeading(
    primary: String,
    englishOriginal: String,
    mode: LanguageMode,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    fontSize: Float = 14f
) {
    Column(modifier = modifier) {
        Text(
            text = primary,
            color = AramColors.TextPrimary,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            lineHeight = (fontSize + 4).sp
        )
        if (mode == LanguageMode.BILINGUAL && englishOriginal.isNotBlank() && !englishOriginal.equals(primary, ignoreCase = true)) {
            Text(
                text = englishOriginal,
                color = AramColors.TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (mode != LanguageMode.EN_ONLY && englishOriginal.isNotBlank() &&
            englishOriginal.trim().equals(primary.trim(), ignoreCase = true)
        ) {
            // A new patch may ship names not covered by the overlay yet.
            // Keep the English original visible and explicitly tag it.
            SmallTagPill("EN · chưa có bản dịch", AramColors.Amber)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    count: Int? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(16.dp)
                    .background(AramColors.Gold, RoundedCornerShape(2.dp))
            )
            Text(
                text = title,
                color = AramColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
            if (count != null) {
                Box(
                    modifier = Modifier
                        .background(AramColors.SurfaceElevated, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = count.toString(),
                        color = AramColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = AramColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
fun EmptyResultBox(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = AramColors.TextMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}
