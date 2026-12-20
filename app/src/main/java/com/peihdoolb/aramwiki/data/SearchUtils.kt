package com.peihdoolb.aramwiki.data

import com.peihdoolb.aramwiki.data.model.ComboEntry
import com.peihdoolb.aramwiki.data.model.ComboPinKind
import java.text.Normalizer

object SearchUtils {
    private val diacritics = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val lower = input.lowercase().replace('đ', 'd')
        val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD)
        return diacritics.replace(decomposed, "").replace(Regex("\\s+"), " ").trim()
    }

    fun matches(query: String, vararg fields: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        val tokens = q.split(" ").filter { it.isNotBlank() }
        val combined = fields.joinToString(" ") { normalize(it) }
        return tokens.all { combined.contains(it) }
    }

    fun roleVi(role: String): String = when (role.lowercase()) {
        "mage" -> "Pháp sư"
        "marksman", "adc" -> "Xạ thủ"
        "fighter" -> "Đấu sĩ"
        "assassin" -> "Sát thủ"
        "tank" -> "Đỡ đòn"
        "support" -> "Hỗ trợ"
        else -> role
    }

    fun tagVi(tag: String): String = when (tag.lowercase()) {
        "ap" -> "SMPT (AP)"
        "ad" -> "SMCK (AD)"
        "on-hit", "onhit" -> "Hiệu ứng đòn đánh"
        "true-damage", "truedamage" -> "Sát thương chuẩn"
        "dot" -> "Sát thương theo thời gian"
        "poke" -> "Cấu rỉa"
        "burst" -> "Sốc sát thương"
        "damage" -> "Sát thương"
        "crit" -> "Chí mạng"
        "stealth" -> "Tàng hình"
        "cc" -> "Khống chế"
        "heal", "healing" -> "Hồi máu"
        "shield" -> "Tạo khiên"
        "tank" -> "Đỡ đòn"
        "speed", "haste" -> "Điểm hồi kỹ năng"
        "summon", "minion" -> "Triệu hồi"
        "dash", "mobility" -> "Cơ động"
        "range" -> "Tầm đánh"
        "burn" -> "Thiêu đốt"
        "drain" -> "Hút máu"
        "stack", "scaling" -> "Tích tầng"
        "ult", "ultimate" -> "Chiêu cuối"
        "mana" -> "Năng lượng"
        "attack-speed", "as" -> "Tốc độ đánh"
        "armor" -> "Giáp"
        "mr" -> "Kháng phép"
        "hp", "health" -> "Máu"
        "support" -> "Hỗ trợ"
        "utility" -> "Đa dụng"
        "execute" -> "Kết liễu"
        "spell" -> "Kỹ năng"
        "auto" -> "Đánh thường"
        "aoe" -> "Diện rộng"
        "item" -> "Trang bị"
        "rune" -> "Ngọc bổ trợ"
        "gold", "economy" -> "Vàng"
        else -> tag
    }

    fun categoryVi(cat: String): String = when (cat.lowercase()) {
        "physical" -> "Vật lý"
        "magic", "ap" -> "Phép thuật"
        "defense", "tank" -> "Phòng thủ"
        "support", "heal" -> "Hỗ trợ / Hồi phục"
        "boots" -> "Giày"
        "crit" -> "Chí mạng"
        "adc" -> "Xạ thủ"
        "fighter" -> "Đấu sĩ"
        "enchanter" -> "Hỗ trợ"
        "kejin" -> "Đại gia (Big Spender)"
        "wind" -> "Tốc đánh / Đòn đánh"
        "bug" -> "Lỗi / Cơ chế đặc biệt"
        "mage" -> "Pháp sư"
        "assassin" -> "Sát thủ"
        "poke" -> "Cấu rỉa"
        "dot" -> "Thiêu đốt / DoT"
        "burst" -> "Sốc sát thương"
        "enchant" -> "Phù phép"
        else -> cat.replaceFirstChar { it.uppercase() }
    }

    fun runePathVi(path: String): String = when (path.lowercase()) {
        "keystone" -> "Ngọc siêu cấp"
        "domination" -> "Áp Đảo"
        "precision" -> "Chuẩn Xác"
        "resolve" -> "Kiên Định"
        "inspiration" -> "Cảm Hứng"
        "sorcery" -> "Pháp Thuật"
        else -> path.replaceFirstChar { it.uppercase() }
    }

    fun archetypeVi(arch: String): String = when (arch.lowercase()) {
        "ap_poke" -> "Pháp sư cấu rỉa"
        "ap_burst" -> "Pháp sư sốc sát thương"
        "ap_dps" -> "Pháp sư sát thương duy trì"
        "ap_dot" -> "Pháp sư thiêu đốt (DoT)"
        "ap_battle" -> "Pháp sư giao tranh"
        "ap_assassin" -> "Sát thủ phép"
        "ad_assassin" -> "Sát thủ vật lý"
        "ad_crit", "adc_crit" -> "Xạ thủ chí mạng"
        "adc_onhit", "on_hit" -> "Xạ thủ hiệu ứng đòn đánh"
        "adc_poke" -> "Xạ thủ cấu rỉa"
        "adc_spell" -> "Xạ thủ kỹ năng"
        "fighter_bruiser" -> "Đấu sĩ càn lướt"
        "fighter_duelist" -> "Đấu sĩ tay đôi"
        "tank_engage" -> "Đỡ đòn mở giao tranh"
        "tank_peel" -> "Đỡ đòn bảo kê"
        "tank_juggernaut" -> "Dũng sĩ chống chịu"
        "support_enchanter" -> "Hỗ trợ hồi máu / tạo khiên"
        "support_engage" -> "Hỗ trợ mở giao tranh"
        "support_mage" -> "Hỗ trợ cấu rỉa"
        else -> arch.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun hiddenCategoryVi(cat: String): String = when (cat.lowercase()) {
        "synergy" -> "Cộng hưởng"
        "mechanic" -> "Cơ chế tướng"
        "warning", "trap" -> "Lưu ý / Tránh bẫy"
        "interaction" -> "Tương tác kỹ năng"
        "tip" -> "Mẹo chơi"
        "scaling" -> "Tăng tiến sức mạnh"
        else -> cat.replaceFirstChar { it.uppercase() }
    }

    fun tierRank(tier: String): Int = when (tier.uppercase()) {
        "EX" -> 0
        "T0" -> 0
        "S+" -> 1
        "T1" -> 1
        "S" -> 2
        "A+" -> 3
        "A" -> 4
        "B+" -> 5
        "B" -> 6
        "C" -> 7
        "ĐẶC BIỆT" -> 8
        else -> 9
    }

    /**
     * General Combo tab priority: BUG/EX first, then verified community pins
     * ("ghim"), then regular S+ and the remaining tiers in rank order.
     */
    fun comboSortPriority(combo: ComboEntry): Int = when {
        combo.category.equals("bug", ignoreCase = true) || combo.tier.equals("EX", ignoreCase = true) -> 0
        combo.community -> 1
        combo.tier.equals("S+", ignoreCase = true) -> 2
        else -> 3
    }

    /**
     * Champion-detail priority: BUG/EX (including community EX), then every
     * pinned/community combo, then regular S+, then lower tiers.
     */
    fun championComboPriority(combo: ComboEntry, pinKind: ComboPinKind): Int = when {
        combo.category.equals("bug", ignoreCase = true) || combo.tier.equals("EX", ignoreCase = true) -> 0
        pinKind == ComboPinKind.COMMUNITY || pinKind == ComboPinKind.CURATED || pinKind == ComboPinKind.PINNED_EX -> 1
        combo.tier.equals("S+", ignoreCase = true) -> 2
        else -> 3
    }

    fun pickText(vi: String, en: String, mode: com.peihdoolb.aramwiki.data.model.LanguageMode): String {
        return when (mode) {
            com.peihdoolb.aramwiki.data.model.LanguageMode.EN_ONLY -> en.ifBlank { vi }
            com.peihdoolb.aramwiki.data.model.LanguageMode.VI_ONLY -> vi.ifBlank { en }
            com.peihdoolb.aramwiki.data.model.LanguageMode.BILINGUAL -> vi.ifBlank { en }
        }
    }
}
