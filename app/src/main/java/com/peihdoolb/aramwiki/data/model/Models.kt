package com.peihdoolb.aramwiki.data.model

import kotlinx.serialization.Serializable

enum class LanguageMode(val code: String, val labelVi: String) {
    BILINGUAL("bilingual", "Song ngữ (VI + EN)"),
    VI_ONLY("vi", "Thuần Tiếng Việt"),
    EN_ONLY("en", "English")
}

@Serializable
data class MetaInfo(
    val patch: String = "7.3h",
    val dateModified: String = "",
    val ddragonVersion: String = "",
    val source: String = "https://aramwiki.com"
)

@Serializable
data class CardsPayload(
    val patch: String = "",
    val dateModified: String = "",
    val cards: List<AugmentCard> = emptyList(),
    val combos: List<ComboEntry> = emptyList()
)

@Serializable
data class AugmentCard(
    val id: String,
    val slug: String = "",
    val en: String = "",
    val tier: String = "",
    val set: String = "",
    val descEn: String = "",
    val tags: List<String> = emptyList(),
    val bestRoles: List<String> = emptyList(),
    val poweredRunes: List<String> = emptyList(),
    val icon: String = "",
    val bonus: Boolean = false
)

@Serializable
data class ComboEntry(
    val id: String,
    val slug: String = "",
    val en: String = "",
    val tier: String = "",
    val category: String = "",
    val cards: List<String> = emptyList(),
    val optionalCards: List<String> = emptyList(),
    val champions: List<String> = emptyList(),
    val items: List<String> = emptyList(),
    val descEn: String = "",
    val community: Boolean = false,
    val verifiedPatch: String? = null
)

@Serializable
data class SetsPayload(
    val patch: String = "",
    val sets: List<AugmentSet> = emptyList()
)

@Serializable
data class AugmentSet(
    val id: String,
    val en: String = "",
    val patch: String = "",
    val summaryEn: String = "",
    val cardCount: Int = 0,
    val cardIds: List<String> = emptyList(),
    val cardSlugs: List<String> = emptyList()
)

@Serializable
data class ItemsPayload(
    val patch: String = "",
    val items: List<ShopItem> = emptyList()
)

@Serializable
data class ShopItem(
    val id: String,
    val equipId: Int = 0,
    val slug: String = "",
    val icon: String = "",
    val price: Int = 0,
    val category: String = "",
    val tier: String = "",
    val aaaOnly: Boolean = false,
    val name: String = "",
    val stats: String = "",
    val effect: String = "",
    val aramNote: String = "",
    val synergyCards: List<String> = emptyList(),
    val synergyCombos: List<String> = emptyList(),
    val usedByChampions: List<String> = emptyList(),
    val tag: String = "",
    val roles: List<String> = emptyList(),
    /** True for the 20 exclusive 4000g items unlocked by Big Spender. */
    val kejin: Boolean = false
)

@Serializable
data class RunesPayload(
    val patch: String = "",
    val runes: List<RuneEntry> = emptyList()
)

@Serializable
data class RuneCardRef(
    val id: String,
    val slug: String = "",
    val en: String = ""
)

@Serializable
data class RuneEntry(
    val id: String,
    val slug: String = "",
    val path: String = "",
    val slot: Int = 0,
    val flex: Boolean = false,
    val en: String = "",
    val icon: String = "",
    val aramTier: String = "",
    val descEn: String = "",
    val aramNoteEn: String = "",
    val usedByChampions: Int = 0,
    val poweredBy: List<String> = emptyList(),
    val poweredByCards: List<RuneCardRef> = emptyList()
)

@Serializable
data class SimBenchPayload(
    val patch: String = "",
    val cards: Map<String, SimBenchCard> = emptyMap()
)

@Serializable
data class SimBenchCard(
    val id: String = "",
    val mode: String = "",
    val metric: String = "",
    val unit: String = "",
    val src: String = "",
    val note: String = "",
    val champ: String = "",
    val items: List<String> = emptyList(),
    val base: Double? = null,
    val value: Double? = null,
    val liftPct: Double? = null,
    val burstLiftPct: Double? = null,
    val theoretical: SimTheoretical? = null,
    val partner: SimPartner? = null,
    val level: Int? = null,
    val target: String = "",
    val basis: String = "",
    val excludedItems: List<String> = emptyList(),
    val incomplete: List<String> = emptyList(),
    val unverified: List<String> = emptyList(),
    // Legacy field names kept so cached snapshots from earlier builds still parse.
    val dpsPct: Double? = null,
    val burstPct: Double? = null,
    val deltaDps: Double? = null,
    val avgUplift: Double? = null
)

@Serializable
data class SimTheoretical(
    val base: Double? = null,
    val value: Double? = null,
    val liftPct: Double? = null
)

@Serializable
data class SimPartner(
    val id: String = "",
    val lift: Double? = null,
    val liftPct: Double? = null,
    val combined: Double? = null
)

@Serializable
data class ChampionsPayload(
    val patch: String = "",
    val champions: List<ChampionSummary> = emptyList()
)

@Serializable
data class ChampionSummary(
    val id: String,
    val slug: String = "",
    val en: String = "",
    val role: String = "",
    val tier: String = "",
    val archetype: String = "",
    val tags: List<String> = emptyList(),
    val ddId: String? = null,
    val titleVi: String = "",
    val hiddenCount: Int = 0,
    val comboCount: Int = 0,
    val pinnedComboCount: Int = 0
)

@Serializable
data class ChampCardRec(
    val id: String,
    val en: String = "",
    val reasonEn: String = ""
)

@Serializable
data class ChampItemRef(
    val id: String,
    val en: String = ""
)

@Serializable
data class ChampComboRef(
    val id: String,
    val en: String = "",
    val tier: String = "",
    val cards: List<String> = emptyList()
)

@Serializable
data class RuneBuild(
    val id: String = "",
    val labelEn: String = "",
    val noteEn: String = "",
    val keystone: String = "",
    val primaryPath: String = "",
    val primary: List<String> = emptyList(),
    val secondary: String = "",
    val cards: List<String> = emptyList(),
    val keystoneSlug: String = "",
    val primarySlugs: List<String> = emptyList(),
    val secondarySlug: String = ""
)

@Serializable
data class HiddenMechanic(
    val category: String = "",
    val titleEn: String = "",
    val bodyEn: String = "",
    val cardIds: List<String> = emptyList()
)

@Serializable
data class ChampionDetail(
    val id: String,
    val slug: String = "",
    val en: String = "",
    val role: String = "",
    val tier: String = "",
    val patch: String = "",
    val dateModified: String = "",
    val archetype: String = "",
    val tags: List<String> = emptyList(),
    val tipsEn: String = "",
    val balanceEn: String = "",
    val coreCards: List<ChampCardRec> = emptyList(),
    val flexCards: List<ChampCardRec> = emptyList(),
    val combos: List<ChampComboRef> = emptyList(),
    val coreItems: List<ChampItemRef> = emptyList(),
    val preferredBoot: ChampItemRef? = null,
    val bigSpenderItems: List<ChampItemRef> = emptyList(),
    val runeBuilds: List<RuneBuild> = emptyList(),
    val hiddenMechanics: List<HiddenMechanic> = emptyList(),
    val pinnedComboIds: List<String> = emptyList(),
    val allComboIds: List<String> = emptyList(),
    val ddId: String? = null,
    val titleVi: String = ""
)

/**
 * Resolved combo shown on a Champion detail screen, mirroring aramwiki.com's exact pin logic
 * while NEVER dropping any related combo.
 */
enum class ComboPinKind {
    COMMUNITY,   // cb.community == true (always shown first on aramwiki.com)
    PINNED_EX,   // tier == EX or category == bug or signature <= 2 champs
    CURATED,     // explicitly in champion detail's combos/pinnedComboIds
    RECOMMENDED  // cb.champions contains champion.id
}

data class ChampionComboItem(
    val combo: ComboEntry,
    val pinKind: ComboPinKind,
    val score: Int,
    /** Position in the live web guide for this champion; null for extra related combos. */
    val webOrder: Int? = null,
    /** Champion-specific 6-item build (+ optional 7th-slot Big Spender options). */
    val equipment: ComboEquipment? = null
)

// --- Web guide snapshot (computed by aramwiki for a specific champion) ---

@Serializable
data class ComboEquipment(
    val items: List<String> = emptyList(),
    val kejin: List<String> = emptyList()
)

@Serializable
data class GlobalComboBuild(
    val useHeroBuild: Boolean = false,
    val items: List<String> = emptyList(),
    val kejin: List<String> = emptyList()
)

@Serializable
data class QuickPickGuide(
    val id: String = "",
    val group: String = "",
    val rank: String = "",
    val guideTarget: String = "",
    val whyEn: String = "",
    val whyVi: String = ""
)

@Serializable
data class GuideItemRef(
    val id: String = "",
    val isKejin: Boolean = false
)

@Serializable
data class RemainingCardGuide(
    val cardId: String = "",
    val tierLabel: String = "",
    val whyEn: String = "",
    val whyVi: String = "",
    val loopEn: String = "",
    val loopVi: String = "",
    val partners: List<String> = emptyList(),
    val items: List<GuideItemRef> = emptyList(),
    val strategyId: String = ""
)

@Serializable
data class ChampionWebGuide(
    val quickPicks: List<QuickPickGuide> = emptyList(),
    val comboOrder: List<String> = emptyList(),
    val combos: Map<String, ComboEquipment> = emptyMap(),
    val extraGuides: List<RemainingCardGuide> = emptyList()
)

@Serializable
data class WebGuidesPayload(
    val patch: String = "",
    val source: String = "",
    val globalCombos: Map<String, GlobalComboBuild> = emptyMap(),
    val champions: Map<String, ChampionWebGuide> = emptyMap()
)

// --- Vietnamese Translation Overlay Models ---

@Serializable
data class CardVi(val nameVi: String = "", val descVi: String = "")

@Serializable
data class SetVi(val nameVi: String = "", val summaryVi: String = "")

@Serializable
data class ComboVi(val nameVi: String = "", val descVi: String = "")

@Serializable
data class ItemVi(val nameVi: String = "", val statsVi: String = "", val effectVi: String = "")

@Serializable
data class RuneVi(val nameVi: String = "", val descVi: String = "", val aramNoteVi: String = "")

@Serializable
data class RuneBuildVi(val labelVi: String = "", val noteVi: String = "")

@Serializable
data class HiddenMechanicVi(val titleVi: String = "", val bodyVi: String = "")

@Serializable
data class ChampVi(
    val tipsVi: String = "",
    val balanceVi: String = "",
    val coreReasonsVi: Map<String, String> = emptyMap(),
    val runeBuildsVi: Map<String, RuneBuildVi> = emptyMap(),
    val hiddenMechanicsVi: List<HiddenMechanicVi> = emptyList()
)

@Serializable
data class TranslationOverlay(
    val cards: Map<String, CardVi> = emptyMap(),
    val sets: Map<String, SetVi> = emptyMap(),
    val combos: Map<String, ComboVi> = emptyMap(),
    val items: Map<String, ItemVi> = emptyMap(),
    val runes: Map<String, RuneVi> = emptyMap(),
    val champions: Map<String, ChampVi> = emptyMap()
)
