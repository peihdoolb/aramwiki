package com.peihdoolb.aramwiki.data

import com.peihdoolb.aramwiki.data.model.LanguageMode
import com.peihdoolb.aramwiki.data.model.ComboEntry
import com.peihdoolb.aramwiki.data.model.ComboPinKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchUtilsTest {
    @Test
    fun normalize_removesVietnameseDiacriticsAndFoldsD() {
        assertEquals("diem so toc chien", SearchUtils.normalize("  Điểm số Tốc Chiến  "))
        assertEquals("dau si duong dan", SearchUtils.normalize("Đấu sĩ Đường dẫn"))
        assertEquals("", SearchUtils.normalize("   "))
    }

    @Test
    fun matches_acceptsAccentlessVietnameseAndMultipleTokens() {
        assertTrue(SearchUtils.matches("diem ho ky nang", "Điểm hồi kỹ năng"))
        assertTrue(SearchUtils.matches("diem haste", "Điểm hồi kỹ năng", "Ability Haste"))
        assertTrue(SearchUtils.matches("diem", "Điểm hồi kỹ năng"))
        assertFalse(SearchUtils.matches("diem nang luong", "Điểm hồi kỹ năng"))
    }

    @Test
    fun matches_combinesEnglishVietnameseAndPunctuation() {
        val fields = arrayOf("Hiệu ứng đòn đánh", "On-Hit", "Hiệu ứng cộng thêm vào mỗi đòn đánh thường")
        assertTrue(SearchUtils.matches("on hit", *fields))
        assertTrue(SearchUtils.matches("HIEU UNG don", *fields))
        assertTrue(SearchUtils.matches("", *fields))
        assertFalse(SearchUtils.matches("true damage", *fields))
    }

    @Test
    fun tierRank_ordersExclusiveThenStandardTiers() {
        assertEquals(0, SearchUtils.tierRank("EX"))
        assertEquals(0, SearchUtils.tierRank("T0"))
        assertEquals(1, SearchUtils.tierRank("S+"))
        assertEquals(1, SearchUtils.tierRank("T1"))
        assertTrue(SearchUtils.tierRank("S") < SearchUtils.tierRank("A"))
        assertTrue(SearchUtils.tierRank("A") < SearchUtils.tierRank("B"))
        assertTrue(SearchUtils.tierRank("B") < SearchUtils.tierRank("C"))
        assertEquals(9, SearchUtils.tierRank("không rõ"))
    }

    @Test
    fun glossaryLabels_coverGameTermsUsedByCards() {
        assertEquals("Sát thương chuẩn", SearchUtils.tagVi("true-damage"))
        assertEquals("Hiệu ứng đòn đánh", SearchUtils.tagVi("on-hit"))
        assertEquals("Sát thương theo thời gian", SearchUtils.tagVi("dot"))
        assertEquals("Điểm hồi kỹ năng", SearchUtils.tagVi("haste"))
        assertEquals("Hồi máu", SearchUtils.tagVi("healing"))
        assertEquals("Pháp sư", SearchUtils.roleVi("Mage"))
        assertEquals("Đỡ đòn", SearchUtils.roleVi("Tank"))
        assertEquals("Ngọc siêu cấp", SearchUtils.runePathVi("keystone"))
        assertEquals("Đại gia (Big Spender)", SearchUtils.categoryVi("kejin"))
    }

    @Test
    fun pickText_honoursLanguageModeAndFallsBackToEnglish() {
        assertEquals("Tiếng Việt", SearchUtils.pickText("Tiếng Việt", "English", LanguageMode.BILINGUAL))
        assertEquals("Tiếng Việt", SearchUtils.pickText("Tiếng Việt", "English", LanguageMode.VI_ONLY))
        assertEquals("English", SearchUtils.pickText("Tiếng Việt", "English", LanguageMode.EN_ONLY))
        assertEquals("English", SearchUtils.pickText("", "English", LanguageMode.BILINGUAL))
        assertEquals("English", SearchUtils.pickText("", "English", LanguageMode.VI_ONLY))
        assertEquals("Tiếng Việt", SearchUtils.pickText("Tiếng Việt", "", LanguageMode.EN_ONLY))
    }

    @Test
    fun comboSortPriority_putsBugExThenPinnedThenSPlusOnTop() {
        fun combo(tier: String = "", category: String = "", community: Boolean = false) =
            ComboEntry(id = "test", tier = tier, category = category, community = community)

        assertEquals(0, SearchUtils.comboSortPriority(combo(tier = "EX")))
        assertEquals(0, SearchUtils.comboSortPriority(combo(tier = "S", category = "bug")))
        assertEquals(1, SearchUtils.comboSortPriority(combo(tier = "S", community = true)))
        assertEquals(2, SearchUtils.comboSortPriority(combo(tier = "S+")))
        assertEquals(3, SearchUtils.comboSortPriority(combo(tier = "S")))
        assertTrue(
            listOf(
                combo(tier = "S", community = true),
                combo(tier = "A"),
                combo(tier = "EX"),
                combo(tier = "S+")
            ).sortedBy { SearchUtils.comboSortPriority(it) }.map { it.tier to it.community } ==
                listOf("EX" to false, "S" to true, "S+" to false, "A" to false)
        )
    }

    @Test
    fun championComboPriority_groupsBugExThenPinnedThenSPlus() {
        fun combo(tier: String, category: String = "") =
            ComboEntry(id = "test", tier = tier, category = category)

        assertEquals(0, SearchUtils.championComboPriority(combo("EX"), ComboPinKind.COMMUNITY))
        assertEquals(0, SearchUtils.championComboPriority(combo("S", "bug"), ComboPinKind.RECOMMENDED))
        assertEquals(1, SearchUtils.championComboPriority(combo("S"), ComboPinKind.CURATED))
        assertEquals(1, SearchUtils.championComboPriority(combo("A"), ComboPinKind.COMMUNITY))
        assertEquals(2, SearchUtils.championComboPriority(combo("S+"), ComboPinKind.RECOMMENDED))
        assertEquals(3, SearchUtils.championComboPriority(combo("S"), ComboPinKind.RECOMMENDED))
        assertTrue(
            SearchUtils.championComboPriority(combo("S+"), ComboPinKind.RECOMMENDED) <
                SearchUtils.championComboPriority(combo("S"), ComboPinKind.RECOMMENDED)
        )
    }
}
