package com.peihdoolb.aramwiki.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.imageLoader
import com.peihdoolb.aramwiki.BuildConfig
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.SearchUtils
import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.ui.components.AramSearchBar
import com.peihdoolb.aramwiki.ui.components.EmptyResultBox
import com.peihdoolb.aramwiki.ui.components.SmallTagPill
import com.peihdoolb.aramwiki.ui.components.TierBadge
import com.peihdoolb.aramwiki.ui.theme.AramColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TierGuide(val tier: String, val label: String, val description: String)

private val TIER_GUIDE = listOf(
    TierGuide("EX", "Bậc tối cao", "Lựa chọn áp đảo hoặc combo đặc biệt. Gần như luôn ưu tiên nếu lối chơi phù hợp với tướng."),
    TierGuide("S+", "Mạnh nhất", "Thẻ hoặc trang bị định hình build. Ưu tiên bốc và hoàn thành sớm."),
    TierGuide("S", "Rất mạnh", "Mạnh ổn định, ít điều kiện. Có thể ghép linh hoạt theo tình huống trận đấu."),
    TierGuide("A", "Tốt", "Hiệu quả khi đúng đội hình hoặc đúng lối chơi; không nên ép chọn nếu lệch hướng build."),
    TierGuide("B", "Trung bình", "Dùng khi thiếu lựa chọn tốt hơn hoặc cần khắc phục một tình huống cụ thể."),
    TierGuide("C", "Yếu", "Ít giá trị trong AAA ARAM, thường nên bỏ qua nếu còn phương án khác.")
)

private data class GlossaryEntry(val en: String, val vi: String, val note: String)

private val GLOSSARY = listOf(
    GlossaryEntry("Attack Damage (AD)", "Sức mạnh công kích (SMCK)", "Chỉ số cộng vào đòn đánh thường và hệ số SMCK của kỹ năng."),
    GlossaryEntry("Ability Power (AP)", "Sức mạnh phép thuật (SMPT)", "Chỉ số nhân hệ số SMPT của kỹ năng và hiệu ứng."),
    GlossaryEntry("Adaptive Force", "Sức mạnh thích ứng", "Tự chuyển thành SMCK hoặc SMPT, tùy loại chỉ số tướng đang hưởng lợi nhiều hơn."),
    GlossaryEntry("Attack Speed", "Tốc độ đánh", "Số đòn đánh thường thực hiện trong một giây."),
    GlossaryEntry("Ability Haste", "Điểm hồi kỹ năng", "Giảm hồi chiêu theo công thức; càng nhiều càng giảm, nhưng không bao giờ về 0."),
    GlossaryEntry("Critical Strike Chance", "Tỉ lệ chí mạng", "Xác suất một đòn đánh hoặc hiệu ứng cho phép chí mạng gây sát thương chí mạng."),
    GlossaryEntry("Critical Strike Damage", "Sát thương chí mạng", "Hệ số nhân của đòn chí mạng; mặc định 200% nếu không có thay đổi khác."),
    GlossaryEntry("Armor", "Giáp", "Giảm sát thương vật lý nhận vào."),
    GlossaryEntry("Magic Resist", "Kháng phép", "Giảm sát thương phép nhận vào."),
    GlossaryEntry("Health", "Máu", "Lượng Máu tối đa; về 0 thì tướng bị hạ gục."),
    GlossaryEntry("Mana", "Năng lượng", "Tài nguyên dùng để tung phần lớn kỹ năng."),
    GlossaryEntry("On-Hit", "Hiệu ứng đòn đánh", "Hiệu ứng cộng thêm vào mỗi đòn đánh thường trúng mục tiêu."),
    GlossaryEntry("True Damage", "Sát thương chuẩn", "Sát thương bỏ qua Giáp và Kháng phép."),
    GlossaryEntry("Damage over Time (DoT)", "Sát thương theo thời gian", "Sát thương gây dần qua nhiều nhịp, thường từ thiêu đốt, độc hoặc chảy máu."),
    GlossaryEntry("Burst", "Sốc sát thương", "Dồn lượng lớn sát thương trong thời gian ngắn để hạ gục nhanh."),
    GlossaryEntry("Poke", "Cấu rỉa", "Tỉa Máu đối phương từ xa trước khi giao tranh chính thức."),
    GlossaryEntry("Damage per Second (DPS)", "Sát thương mỗi giây", "Tốc độ gây sát thương liên tục theo thời gian."),
    GlossaryEntry("Area of Effect (AoE)", "Diện rộng", "Kỹ năng hoặc hiệu ứng tác động lên nhiều mục tiêu trong một vùng."),
    GlossaryEntry("Crowd Control (CC)", "Khống chế", "Nhóm hiệu ứng hạn chế đối phương: choáng, làm chậm, bất động, hất tung..."),
    GlossaryEntry("Immobilize", "Bất động / khóa chân", "Không thể di chuyển trong thời gian hiệu ứng; gồm trói chân, choáng, hất tung, mê hoặc..."),
    GlossaryEntry("Tenacity", "Kháng hiệu ứng", "Giảm thời gian phần lớn hiệu ứng khống chế tác động lên bạn."),
    GlossaryEntry("Heal and Shield Power", "Sức mạnh hồi máu và lá chắn", "Tăng lượng hồi máu và giá trị lá chắn bạn tạo ra."),
    GlossaryEntry("Omnivamp", "Hút máu toàn phần", "Hồi Máu theo một phần sát thương gây ra từ mọi nguồn."),
    GlossaryEntry("Lifesteal", "Hút máu", "Hồi Máu theo một phần sát thương vật lý từ đòn đánh thường."),
    GlossaryEntry("Shield", "Lá chắn", "Lượng Máu tạm thời hấp thụ sát thương trước khi trừ vào Máu thật."),
    GlossaryEntry("Energize", "Tích điện", "Cơ chế tích năng lượng để cường hóa đòn đánh tiếp theo hoặc kích hoạt hiệu ứng."),
    GlossaryEntry("Cooldown (CD)", "Hồi chiêu", "Thời gian phải chờ trước khi dùng lại kỹ năng, trang bị hoặc hiệu ứng."),
    GlossaryEntry("Engage", "Mở giao tranh", "Chủ động lao vào hoặc khống chế để bắt đầu pha giao tranh."),
    GlossaryEntry("Peel", "Bảo kê đồng minh", "Dùng khống chế, khiên hoặc hồi máu để bảo vệ chủ lực khỏi bị áp sát."),
    GlossaryEntry("Kite", "Vừa đánh vừa lùi", "Di chuyển lùi và ra đòn liên tục để giữ khoảng cách an toàn."),
    GlossaryEntry("Proc", "Kích hoạt hiệu ứng", "Làm một hiệu ứng có điều kiện được kích hoạt; ví dụ dùng kỹ năng để kích hoạt hiệu ứng đòn đánh."),
    GlossaryEntry("Execute", "Kết liễu", "Gây thêm sát thương hoặc hạ gục ngay mục tiêu dưới ngưỡng Máu."),
    GlossaryEntry("Sustain", "Duy trì / hồi phục", "Khả năng giữ Máu ổn định để trụ lâu trong các pha giao tranh liên tục."),
    GlossaryEntry("Lethality / Armor Penetration", "Xuyên giáp", "Giảm Giáp hiệu dụng của mục tiêu để gây nhiều sát thương vật lý hơn."),
    GlossaryEntry("Magic Penetration", "Xuyên kháng phép", "Giảm Kháng phép hiệu dụng của mục tiêu để gây nhiều sát thương phép hơn."),
    GlossaryEntry("Augment / Card", "Thẻ cường hóa", "Lựa chọn nâng cấp sức mạnh trong chế độ AAA ARAM; gọi tắt là thẻ."),
    GlossaryEntry("Rune", "Ngọc bổ trợ", "Ngọc chính, ngọc phụ và ngọc siêu cấp cung cấp chỉ số hoặc hiệu ứng."),
    GlossaryEntry("Keystone", "Ngọc siêu cấp", "Ngọc chủ lực định hình lối chơi của bảng ngọc."),
    GlossaryEntry("Tier", "Bậc sức mạnh", "Xếp hạng tương đối của thẻ, trang bị, ngọc hoặc combo trong bản hiện tại."),
    GlossaryEntry("Big Spender", "Đại Gia Chi Tiêu", "Thẻ mở ô trang bị độc quyền và các món 4000 vàng chỉ bán trong AAA ARAM."),
    GlossaryEntry("Auto Attack (AA)", "Đánh thường", "Đòn đánh cơ bản bằng nút tấn công, không tốn năng lượng.")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuideSettingsScreen(
    repository: AramRepository,
    langMode: LanguageMode,
    onLanguageChange: (LanguageMode) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var isClearing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var showAllSets by remember { mutableStateOf(false) }
    var glossaryQuery by remember { mutableStateOf("") }
    val busy = isRefreshing || isClearing
    val filteredGlossary = remember(glossaryQuery) {
        GLOSSARY.filter { SearchUtils.matches(glossaryQuery, it.en, it.vi, it.note) }
    }

    fun refreshData() {
        if (busy) return
        isRefreshing = true
        statusMessage = null
        scope.launch {
            val result = repository.refreshFromOnline()
            isRefreshing = false
            result.onSuccess {
                statusIsError = false
                statusMessage = "$it Dữ liệu build chi tiết vẫn dùng bản đóng gói trong APK."
            }.onFailure {
                statusIsError = true
                statusMessage = "Không thể cập nhật: ${it.message ?: "lỗi không xác định"}. Đang giữ nguyên dữ liệu offline."
            }
        }
    }

    fun clearCache() {
        if (busy) return
        isClearing = true
        statusMessage = null
        scope.launch {
            val result = runCatching {
                val loader = context.imageLoader
                loader.memoryCache?.clear()
                withContext(Dispatchers.IO) { loader.diskCache?.clear() }
                repository.clearOnlineCache()
            }
            isClearing = false
            result.onSuccess {
                statusIsError = false
                statusMessage = "Đã xóa cache ảnh và dữ liệu tải về. Ứng dụng đang dùng snapshot offline đóng gói sẵn."
            }.onFailure {
                statusIsError = true
                statusMessage = "Không thể xóa cache: ${it.message ?: "lỗi không xác định"}."
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(AramColors.Background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Hướng dẫn & Cài đặt",
                    color = AramColors.Gold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Cẩm nang AAA ARAM tiếng Việt · Patch ${repository.meta.patch} · ${repository.champions.size} tướng",
                    color = AramColors.TextMuted,
                    fontSize = 11.5.sp
                )
            }
        }

        item { QuickThirtySecondCard() }
        item { TierSystemCard() }

        item {
            GuideCard(
                title = "Cách đọc & tận dụng ${repository.sets.size} bộ thẻ",
                subtitle = "Hiểu điều kiện cộng hưởng trước khi gom thẻ",
                accent = AramColors.Purple
            ) {
                Text(
                    "Mỗi thẻ thuộc một bộ thẻ. Bộ thẻ nhóm các thẻ có chung chủ đề hoặc cơ chế, và phần mô tả bộ cho biết cách chúng cộng hưởng. Không phải cứ gom đủ số thẻ là tự động kích hoạt hiệu ứng mạnh: hãy đọc điều kiện cụ thể của từng bộ.",
                    color = AramColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Text(
                    "Khi chọn thẻ: ưu tiên Tier cao nhưng vẫn giữ một hướng build rõ ràng. Một thẻ S+ lệch hoàn toàn với lối chơi có thể yếu hơn thẻ A giúp bạn hoàn tất bộ hoặc combo cốt lõi. Bạn có thể mở tab “Thẻ & Bộ Thẻ” để xem từng bộ và toàn bộ thẻ bên trong.",
                    color = AramColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repository.sets.forEach { set ->
                        SmallTagPill(repository.setName(set, LanguageMode.VI_ONLY), AramColors.Purple)
                    }
                }
                GuideSmallButton(
                    text = if (showAllSets) "Thu gọn tóm tắt bộ thẻ" else "Xem tóm tắt ${repository.sets.size} bộ thẻ",
                    accent = AramColors.Purple
                ) { showAllSets = !showAllSets }
                if (showAllSets) {
                    repository.sets.forEach { set ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                                .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    repository.setName(set, LanguageMode.VI_ONLY),
                                    color = AramColors.Purple,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                SmallTagPill("${set.cardCount} thẻ", AramColors.Gold)
                            }
                            Text(
                                repository.setSummary(set, LanguageMode.VI_ONLY),
                                color = AramColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            GuideCard(
                title = "Thuật ngữ Anh ↔ Việt",
                subtitle = "Tra nhanh khi đọc mô tả thẻ, trang bị và ngọc",
                accent = AramColors.Cyan
            ) {
                AramSearchBar(
                    query = glossaryQuery,
                    onQueryChange = { glossaryQuery = it },
                    placeholder = "Gõ thuật ngữ EN hoặc nghĩa tiếng Việt..."
                )
                if (filteredGlossary.isEmpty()) {
                    EmptyResultBox("Không tìm thấy thuật ngữ phù hợp với \"$glossaryQuery\".")
                } else {
                    filteredGlossary.forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AramColors.SurfaceElevated, RoundedCornerShape(10.dp))
                                .border(1.dp, AramColors.Border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                entry.en,
                                color = AramColors.Gold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                entry.vi,
                                color = AramColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (entry.note.isNotBlank()) {
                                Text(
                                    entry.note,
                                    color = AramColors.TextMuted,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            GuideCard(
                title = "Cài đặt",
                subtitle = "Ngôn ngữ, cập nhật dữ liệu và bộ nhớ đệm",
                accent = AramColors.Gold
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Language, null, tint = AramColors.Gold, modifier = Modifier.size(17.dp))
                    Text("Chế độ ngôn ngữ", color = AramColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                LanguageMode.values().forEach { option ->
                    val selected = option == langMode
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) AramColors.GoldSoft else AramColors.SurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) AramColors.Gold else AramColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { onLanguageChange(option) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AramColors.Gold,
                                    unselectedColor = AramColors.BorderLight
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    option.labelVi,
                                    color = if (selected) AramColors.Gold else AramColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    languageDescription(option),
                                    color = AramColors.TextMuted,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = AramColors.Border, modifier = Modifier.padding(vertical = 2.dp))
                GuideActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = if (isRefreshing) "Đang tải dữ liệu từ aramwiki.com..." else "Cập nhật dữ liệu mới từ aramwiki.com",
                    accent = AramColors.Cyan,
                    enabled = !busy,
                    loading = isRefreshing,
                    onClick = { refreshData() }
                )
                Text(
                    "Tải mới thẻ, bộ thẻ, trang bị, ngọc, danh sách tướng và mô phỏng. Bản build chi tiết 144 tướng vẫn dùng snapshot trong APK; nội dung chưa có bản dịch sẽ tự hiện tiếng Anh kèm nhãn EN.",
                    color = AramColors.TextMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                GuideActionButton(
                    icon = Icons.Rounded.Delete,
                    label = if (isClearing) "Đang xóa cache..." else "Xóa cache ảnh & dữ liệu tải về",
                    accent = AramColors.Rose,
                    enabled = !busy,
                    loading = isClearing,
                    onClick = { clearCache() }
                )
                Text(
                    "Xóa ảnh đã cache, JSON tải về và bộ nhớ đệm ảnh. Dữ liệu offline đóng gói sẵn trong APK không bị ảnh hưởng.",
                    color = AramColors.TextMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                statusMessage?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (statusIsError) AramColors.RoseSoft else AramColors.EmeraldSoft,
                        border = BorderStroke(1.dp, if (statusIsError) AramColors.Rose.copy(alpha = 0.6f) else AramColors.Emerald.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = if (statusIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (statusIsError) AramColors.Rose else AramColors.Emerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                message,
                                color = AramColors.TextPrimary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            GuideCard(
                title = "Giới thiệu & Ghi nguồn",
                subtitle = "Dữ liệu cộng đồng, miễn phí và có ghi nguồn rõ ràng",
                accent = AramColors.Emerald
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AramColors.CyanSoft, RoundedCornerShape(11.dp))
                        .border(1.dp, AramColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable { uriHandler.openUri("https://aramwiki.com/") }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Info, null, tint = AramColors.Cyan, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nguồn dữ liệu: aramwiki.com", color = AramColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "https://aramwiki.com/",
                            color = AramColors.TextPrimary,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }
                Text(
                    "Dữ liệu thẻ cường hóa, bộ thẻ, combo, trang bị, ngọc và công thức build được tổng hợp từ aramwiki.com rồi đóng gói để tra cứu ngoại tuyến. Ảnh tướng và danh hiệu tiếng Việt tham khảo Riot Data Dragon (phiên bản ${repository.meta.ddragonVersion.ifBlank { "không xác định" }}); riêng Norra dùng avatar chữ cái dự phòng.",
                    color = AramColors.TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Text(
                    "Bản dịch tiếng Việt do dự án cộng đồng thực hiện, giữ nguyên số liệu và ID gốc. Khi aramwiki.com ra bản mới, một số nội dung có thể chưa kịp dịch và sẽ hiển thị nguyên bản tiếng Anh.",
                    color = AramColors.TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AramColors.AmberSoft,
                    border = BorderStroke(1.dp, AramColors.Amber.copy(alpha = 0.35f))
                ) {
                    Text(
                        "AAA ARAM Wiki VN là dự án tra cứu cộng đồng, không liên kết chính thức với Riot Games hay aramwiki.com. Liên Minh Huyền Thoại: Tốc Chiến và các tài sản liên quan thuộc về Riot Games.",
                        color = AramColors.TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    "Phiên bản ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Snapshot Patch ${repository.meta.patch} · Cập nhật ${repository.meta.dateModified.ifBlank { "—" }}",
                    color = AramColors.TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun QuickThirtySecondCard() {
    GuideCard(
        title = "Chọn build nhanh trong 30 giây đầu trận",
        subtitle = "Quy trình 3 bước khi vừa vào trận",
        accent = AramColors.Gold
    ) {
        QuickStep(
            number = "01",
            title = "0–10 giây · Nhìn đội hình",
            body = "Đội bạn thiếu sát thương vật lý, phép, mở giao tranh hay bảo kê? Chọn tướng theo vai trò còn thiếu, mở tab Tướng, ghim tướng tổ tiên rồi chọn bảng ngọc ở đầu trang chi tiết."
        )
        QuickStep(
            number = "02",
            title = "10–20 giây · Chọn hướng thẻ và combo",
            body = "Thẻ cường hóa và combo được xếp Tier cao trước, ưu tiên BUG/EX và thẻ đã ghim. Xác định bạn đang cấu rỉa, sốc sát thương, đánh hiệu ứng đòn đánh hay đỡ đòn; chỉ chọn thẻ linh hoạt khi nó bổ khuyết tình huống. Mỗi combo đã kèm sẵn bản dựng 6 trang bị riêng cho tướng."
        )
        QuickStep(
            number = "03",
            title = "20–30 giây · Chốt trang bị sau cùng",
            body = "Theo bản dựng của combo đã chọn, mua đúng thứ tự: giày ưu tiên → trang bị cốt lõi → lựa chọn tình huống. Nếu không theo combo riêng, dùng lộ trình mặc định ở cuối trang tướng. Chỉ mua món Đại Gia 4000 vàng khi đã có thẻ Đại Gia và hoàn thành trang bị lõi thường."
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AramColors.GoldSoft,
            border = BorderStroke(1.dp, AramColors.Gold.copy(alpha = 0.35f))
        ) {
            Text(
                "Mẹo: Ghim các tướng bạn hay chơi để mở lại build chỉ bằng một chạm. Khi đang chơi, hãy ưu tiên thẻ cốt lõi và combo khớp với đội hình hiện tại thay vì chạy theo xếp hạng chung.",
                color = AramColors.TextPrimary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun QuickStep(number: String, title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(AramColors.GoldSoft, RoundedCornerShape(9.dp))
                .border(1.dp, AramColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = AramColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = AramColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(body, color = AramColors.TextSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun TierSystemCard() {
    GuideCard(
        title = "Hệ thống Tier trong AAA ARAM",
        subtitle = "Đọc đúng thứ hạng để không bỏ lỡ lựa chọn mạnh",
        accent = AramColors.Rose
    ) {
        Text(
            "Tier là xếp hạng tương đối theo bản patch hiện tại, không phải chỉ số cố định. Một lựa chọn Tier thấp vẫn có thể đúng khi đội hình hoặc tình huống cần nó; hãy dùng tier làm kim chỉ nam, không phải luật tuyệt đối.",
            color = AramColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        TIER_GUIDE.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                TierBadge(row.tier)
                Column(modifier = Modifier.weight(1f)) {
                    Text(row.label, color = AramColors.tierColor(row.tier), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Text(row.description, color = AramColors.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AramColors.AmberSoft,
            border = BorderStroke(1.dp, AramColors.Amber.copy(alpha = 0.4f))
        ) {
            Text(
                "Lưu ý Patch 7.3: hệ thống xếp hạng hiện dùng các bậc EX / S+ / S / A / B / C; không còn các bậc Silver / Gold / Prismatic như mô tả cũ. Trong tab Combo còn có nhãn “Cộng đồng” cho combo do cộng đồng đóng góp.",
                color = AramColors.TextPrimary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun GuideCard(
    title: String,
    subtitle: String? = null,
    accent: Color = AramColors.Gold,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AramColors.Surface,
        border = BorderStroke(1.dp, AramColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .width(4.dp)
                        .height(20.dp)
                        .background(accent, RoundedCornerShape(2.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = AramColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, color = AramColors.TextMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun GuideSmallButton(text: String, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun GuideActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (enabled) accent else AramColors.TextMuted
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = if (enabled) 0.16f else 0.06f),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.75f) else AramColors.Border),
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
            } else {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(19.dp))
            }
            Text(
                text = label,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun languageDescription(mode: LanguageMode): String = when (mode) {
    LanguageMode.BILINGUAL -> "Mặc định · nội dung tiếng Việt, tên gốc tiếng Anh hiển thị nhỏ bên dưới."
    LanguageMode.VI_ONLY -> "Ưu tiên tiếng Việt hoàn toàn; vẫn tìm kiếm được bằng tên tiếng Anh không dấu."
    LanguageMode.EN_ONLY -> "Hiển thị nội dung gốc tiếng Anh từ aramwiki.com."
}
