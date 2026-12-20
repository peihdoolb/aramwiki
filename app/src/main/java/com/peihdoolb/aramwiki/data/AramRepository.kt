package com.peihdoolb.aramwiki.data

import android.content.Context
import com.peihdoolb.aramwiki.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class AramRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val cacheDir: File by lazy {
        File(context.filesDir, "aram_cache").apply { mkdirs() }
    }

    var meta: MetaInfo = MetaInfo()
        private set
    var champions: List<ChampionSummary> = emptyList()
        private set
    var championDetails: Map<String, ChampionDetail> = emptyMap()
        private set
    var cards: List<AugmentCard> = emptyList()
        private set
    var combos: List<ComboEntry> = emptyList()
        private set
    var webGuides: WebGuidesPayload = WebGuidesPayload()
        private set
    var sets: List<AugmentSet> = emptyList()
        private set
    var items: List<ShopItem> = emptyList()
        private set
    var runes: List<RuneEntry> = emptyList()
        private set
    var simBench: Map<String, SimBenchCard> = emptyMap()
        private set
    var vi: TranslationOverlay = TranslationOverlay()
        private set

    // Fast lookup maps
    var cardById: Map<String, AugmentCard> = emptyMap()
        private set
    var comboById: Map<String, ComboEntry> = emptyMap()
        private set
    var setById: Map<String, AugmentSet> = emptyMap()
        private set
    var itemById: Map<String, ShopItem> = emptyMap()
        private set
    var runeById: Map<String, RuneEntry> = emptyMap()
        private set
    var champById: Map<String, ChampionSummary> = emptyMap()
        private set
    var combosByCardId: Map<String, List<ComboEntry>> = emptyMap()
        private set
    var combosByChampId: Map<String, List<ChampionComboItem>> = emptyMap()
        private set
    var isLoaded: Boolean = false
        private set

    private fun readAssetOrCache(fileName: String): String {
        val cached = File(cacheDir, fileName)
        if (cached.exists() && cached.length() > 10) {
            return cached.readText(Charsets.UTF_8)
        }
        return context.assets.open("data/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    /**
     * /api/items returns localized maps such as name:{en,zh,ko}; the bundled
     * snapshot and the Kotlin models use the flattened English strings. Flatten
     * before validation/caching so the in-app updater is lossless.
     */
    private fun normalizeRemoteItems(raw: String): String {
        val root = json.parseToJsonElement(raw) as? JsonObject ?: error("Gói trang bị không phải JSON object.")
        val source = root["items"] as? JsonArray ?: error("Gói trang bị thiếu mảng items.")
        val normalized = source.map { element ->
            val obj = element as? JsonObject ?: error("Phần tử trang bị không hợp lệ.")
            val map = obj.toMutableMap()
            for (field in listOf("name", "stats", "effect", "aramNote")) {
                val localized = map[field] as? JsonObject
                if (localized != null) {
                    map[field] = localized["en"] ?: JsonPrimitive("")
                }
            }
            if (map["equipId"] == JsonNull) map["equipId"] = JsonPrimitive(0)
            JsonObject(map)
        }
        val out = root.toMutableMap().apply { put("items", JsonArray(normalized)) }
        return json.encodeToString(JsonObject.serializer(), JsonObject(out))
    }

    /**
     * The public champions index is intentionally small. Enrich it with the
     * summary-only fields already bundled with the app (archetype, tags, VI
     * title, counts). Brand-new champions without details simply use defaults.
     */
    private fun normalizeRemoteChampions(raw: String, previous: Map<String, ChampionSummary>): String {
        val root = json.parseToJsonElement(raw) as? JsonObject ?: error("Gói tướng không phải JSON object.")
        val source = root["champions"] as? JsonArray ?: error("Gói tướng thiếu mảng champions.")
        val normalized = source.map { element ->
            val obj = element as? JsonObject ?: error("Phần tử tướng không hợp lệ.")
            val id = (obj["id"] as? JsonPrimitive)?.content.orEmpty()
            val old = previous[id]
            val map = obj.toMutableMap()
            if (old != null) {
                if (map["archetype"] == null) map["archetype"] = JsonPrimitive(old.archetype)
                if (map["tags"] == null) map["tags"] = JsonArray(old.tags.map { JsonPrimitive(it) })
                if (map["ddId"] == null) map["ddId"] = old.ddId?.let { JsonPrimitive(it) } ?: JsonNull
                if (map["titleVi"] == null) map["titleVi"] = JsonPrimitive(old.titleVi)
                if (map["hiddenCount"] == null) map["hiddenCount"] = JsonPrimitive(old.hiddenCount)
                if (map["comboCount"] == null) map["comboCount"] = JsonPrimitive(old.comboCount)
                if (map["pinnedComboCount"] == null) map["pinnedComboCount"] = JsonPrimitive(old.pinnedComboCount)
            }
            JsonObject(map)
        }
        val out = root.toMutableMap().apply { put("champions", JsonArray(normalized)) }
        return json.encodeToString(JsonObject.serializer(), JsonObject(out))
    }

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        meta = runCatching {
            json.decodeFromString<MetaInfo>(readAssetOrCache("meta.json"))
        }.getOrDefault(MetaInfo())

        val cardsPayload = json.decodeFromString<CardsPayload>(readAssetOrCache("cards.json"))
        cards = cardsPayload.cards.sortedWith(
            compareBy({ SearchUtils.tierRank(it.tier) }, { it.en.lowercase() })
        )
        combos = cardsPayload.combos.sortedWith(
            compareBy(
                { SearchUtils.comboSortPriority(it) },
                { SearchUtils.tierRank(it.tier) },
                { if (it.community) 0 else 1 },
                { it.en.lowercase() }
            )
        )

        val setsPayload = json.decodeFromString<SetsPayload>(readAssetOrCache("sets.json"))
        sets = setsPayload.sets

        val itemsPayload = json.decodeFromString<ItemsPayload>(readAssetOrCache("items.json"))
        val kejinPayload = runCatching {
            json.decodeFromString<ItemsPayload>(readAssetOrCache("kejin_items.json"))
        }.getOrDefault(ItemsPayload())
        items = (itemsPayload.items + kejinPayload.items)
            .distinctBy { it.id }
            .sortedWith(
            compareBy({ SearchUtils.tierRank(it.tier) }, { it.name.lowercase() })
        )

        val runesPayload = json.decodeFromString<RunesPayload>(readAssetOrCache("runes.json"))
        runes = runesPayload.runes.sortedWith(
            compareBy({ it.path != "keystone" }, { SearchUtils.tierRank(it.aramTier) }, { it.en.lowercase() })
        )

        simBench = runCatching {
            json.decodeFromString<SimBenchPayload>(readAssetOrCache("sim_bench.json")).cards
        }.getOrDefault(emptyMap())

        val champsPayload = json.decodeFromString<ChampionsPayload>(readAssetOrCache("champions.json"))
        champions = champsPayload.champions.sortedWith(
            compareBy({ SearchUtils.tierRank(it.tier) }, { it.en.lowercase() })
        )

        championDetails = runCatching {
            json.decodeFromString<Map<String, ChampionDetail>>(readAssetOrCache("champion_details.json"))
        }.getOrDefault(emptyMap())

        vi = runCatching {
            val raw = context.assets.open("vi/translations_vi.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString<TranslationOverlay>(raw)
        }.getOrDefault(TranslationOverlay())

        // Per-champion builds and guide texts are captured from aramwiki's
        // interactive app. They stay immutable until a new APK snapshot ships.
        webGuides = runCatching {
            val raw = context.assets.open("data/web_guides.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString<WebGuidesPayload>(raw)
        }.getOrDefault(WebGuidesPayload())

        rebuildIndexes()
        isLoaded = true
    }

    private fun rebuildIndexes() {
        cardById = cards.associateBy { it.id }
        comboById = combos.associateBy { it.id }
        setById = sets.associateBy { it.id }
        itemById = items.associateBy { it.id }
        runeById = runes.associateBy { it.id }
        champById = champions.associateBy { it.id }

        val cardCombos = mutableMapOf<String, MutableList<ComboEntry>>()
        combos.forEach { combo ->
            val allCardIds = (combo.cards + combo.optionalCards).distinct()
            allCardIds.forEach { cid ->
                cardCombos.getOrPut(cid) { mutableListOf() }.add(combo)
            }
        }
        combosByCardId = cardCombos

        // Mirror the live web guide order for each champion, keep its remaining
        // related combos below, and attach the champion-specific 6-item build.
        val champCombosMap = mutableMapOf<String, List<ChampionComboItem>>()
        champions.forEach { champ ->
            val det = championDetails[champ.id]
            val webGuide = webGuides.champions[champ.id]
            val webOrder = webGuide?.comboOrder?.withIndex()?.associate { it.value to it.index }.orEmpty()
            val curatedIds = buildSet {
                det?.pinnedComboIds?.forEach { add(it) }
                det?.combos?.forEach { add(it.id) }
            }
            val coreSet = det?.coreCards?.map { it.id }?.toSet() ?: emptySet()
            val flexSet = det?.flexCards?.map { it.id }?.toSet() ?: emptySet()

            val relatedIds = buildSet {
                addAll(curatedIds)
                det?.allComboIds?.forEach { add(it) }
                addAll(webOrder.keys)
                combos.forEach { cb ->
                    if (champ.id in cb.champions) add(cb.id)
                }
            }

            val resolved = relatedIds.mapNotNull { id -> comboById[id] }.map { cb ->
                val isBugOrEx = cb.category.equals("bug", ignoreCase = true) || cb.tier.equals("EX", ignoreCase = true)
                val isSignature = cb.champions.size in 1..2 && champ.id in cb.champions
                val isCurated = cb.id in curatedIds
                val idx = cb.champions.indexOf(champ.id)

                val coreHits = cb.cards.count { it in coreSet }
                val flexHits = cb.cards.count { it in flexSet }

                val pinKind = when {
                    cb.community -> ComboPinKind.COMMUNITY
                    isBugOrEx -> ComboPinKind.PINNED_EX
                    isCurated || isSignature -> ComboPinKind.CURATED
                    else -> ComboPinKind.RECOMMENDED
                }

                var score = 0
                if (cb.community) score += 1000
                if (isSignature) score += 220
                if (isBugOrEx && cb.tier.equals("EX", true)) score += 180
                else if (isBugOrEx) score += 130
                if (isCurated) score += 90
                score += coreHits * 35 + flexHits * 15
                score += (10 - SearchUtils.tierRank(cb.tier)) * 12
                if (idx >= 0) score += (20 - idx.coerceAtMost(20))

                ChampionComboItem(
                    combo = cb,
                    pinKind = pinKind,
                    score = score,
                    webOrder = webOrder[cb.id],
                    equipment = webGuide?.combos?.get(cb.id)
                )
            }.sortedWith(
                compareBy(
                    // Hard priority requested for the champion screen:
                    // BUG/EX -> pinned/community -> regular S+ -> lower tiers.
                    { SearchUtils.championComboPriority(it.combo, it.pinKind) },
                    { SearchUtils.tierRank(it.combo.tier) },
                    // Within the same priority group/tier, the live web order wins.
                    { it.webOrder == null },
                    { it.webOrder ?: Int.MAX_VALUE },
                    { -it.score },
                    { it.combo.en.lowercase() }
                )
            )
            champCombosMap[champ.id] = resolved
        }
        combosByChampId = champCombosMap
    }

    fun webGuideFor(champId: String): ChampionWebGuide? = webGuides.champions[champId]

    fun globalBuild(comboId: String): GlobalComboBuild? = webGuides.globalCombos[comboId]

    /**
     * Default six-item build shown on the web before any augment strategy is
     * selected: preferred boots first, followed by the champion's core items.
     * Big Spender options occupy the optional seventh slot.
     */
    fun defaultEquipment(detail: ChampionDetail): ComboEquipment {
        val regular = buildList {
            detail.preferredBoot?.id?.takeIf { it.isNotBlank() }?.let { add(it) }
            detail.coreItems.forEach { ref ->
                if (ref.id.isNotBlank() && ref.id !in this) add(ref.id)
            }
        }.distinct().take(6)
        return ComboEquipment(
            items = regular,
            kejin = detail.bigSpenderItems.map { it.id }.filter { it.isNotBlank() }.distinct().take(2)
        )
    }

    /** Returns updated count summary on success, or error message. */
    suspend fun refreshFromOnline(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = "https://aramwiki.com"
            fun fetch(url: String): String {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "AAA-ARAM-Wiki-VN-Android/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code} khi tải $url")
                    return resp.body?.string() ?: error("Phản hồi rỗng từ $url")
                }
            }

            val remoteCards = fetch("$base/data/cards.json")
            val remoteSets = fetch("$base/api/sets")
            val remoteItems = normalizeRemoteItems(fetch("$base/api/items"))
            val remoteRunes = fetch("$base/api/runes")
            val remoteChamps = normalizeRemoteChampions(fetch("$base/data/champions.json"), champById)
            val remoteSim = runCatching { fetch("$base/data/sim-card-bench.json") }.getOrNull()

            // Validate every payload before touching the cache. A partial or
            // broken download must never replace a working offline snapshot.
            val parsedCards = json.decodeFromString<CardsPayload>(remoteCards)
            val parsedSets = json.decodeFromString<SetsPayload>(remoteSets)
            val parsedItems = json.decodeFromString<ItemsPayload>(remoteItems)
            val parsedRunes = json.decodeFromString<RunesPayload>(remoteRunes)
            val parsedChamps = json.decodeFromString<ChampionsPayload>(remoteChamps)
            if (parsedCards.cards.isEmpty() || parsedItems.items.isEmpty() || parsedChamps.champions.isEmpty()) {
                error("Dữ liệu máy chủ rỗng hoặc không hợp lệ, đã giữ nguyên bản offline.")
            }
            val newPatch = parsedCards.patch.ifBlank { meta.patch }

            File(cacheDir, "cards.json").writeText(remoteCards, Charsets.UTF_8)
            File(cacheDir, "sets.json").writeText(remoteSets, Charsets.UTF_8)
            File(cacheDir, "items.json").writeText(remoteItems, Charsets.UTF_8)
            File(cacheDir, "runes.json").writeText(remoteRunes, Charsets.UTF_8)
            File(cacheDir, "champions.json").writeText(remoteChamps, Charsets.UTF_8)
            if (remoteSim != null && runCatching { json.decodeFromString<SimBenchPayload>(remoteSim) }.isSuccess) {
                File(cacheDir, "sim_bench.json").writeText(remoteSim, Charsets.UTF_8)
            }
            // Champion build details are a heavy 144-request snapshot; keep the
            // bundled details while updating all core datasets above.
            val updatedMeta = meta.copy(
                patch = newPatch,
                dateModified = parsedCards.dateModified.ifBlank { meta.dateModified }
            )
            File(cacheDir, "meta.json").writeText(json.encodeToString(MetaInfo.serializer(), updatedMeta), Charsets.UTF_8)

            loadAll()
            "Đã cập nhật dữ liệu lõi (Patch $newPatch · ${cards.size} thẻ · ${sets.size} bộ · ${combos.size} combo)."
        }
    }

    suspend fun clearOnlineCache(): Unit = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.forEach { it.delete() }
        loadAll()
    }

    // --- Localization Helpers ---

    fun cardName(card: AugmentCard, mode: LanguageMode): String =
        SearchUtils.pickText(vi.cards[card.id]?.nameVi.orEmpty(), card.en, mode)

    fun cardDesc(card: AugmentCard, mode: LanguageMode): String =
        SearchUtils.pickText(vi.cards[card.id]?.descVi.orEmpty(), card.descEn, mode)

    fun setName(set: AugmentSet, mode: LanguageMode): String =
        SearchUtils.pickText(vi.sets[set.id]?.nameVi.orEmpty(), set.en, mode)

    fun setSummary(set: AugmentSet, mode: LanguageMode): String =
        SearchUtils.pickText(vi.sets[set.id]?.summaryVi.orEmpty(), set.summaryEn, mode)

    fun comboName(combo: ComboEntry, mode: LanguageMode): String =
        SearchUtils.pickText(vi.combos[combo.id]?.nameVi.orEmpty(), combo.en, mode)

    fun comboDesc(combo: ComboEntry, mode: LanguageMode): String =
        SearchUtils.pickText(vi.combos[combo.id]?.descVi.orEmpty(), combo.descEn, mode)

    fun itemName(item: ShopItem, mode: LanguageMode): String =
        SearchUtils.pickText(vi.items[item.id]?.nameVi.orEmpty(), item.name, mode)

    fun itemStats(item: ShopItem, mode: LanguageMode): String =
        SearchUtils.pickText(vi.items[item.id]?.statsVi.orEmpty(), item.stats, mode)

    fun itemEffect(item: ShopItem, mode: LanguageMode): String =
        SearchUtils.pickText(vi.items[item.id]?.effectVi.orEmpty(), item.effect, mode)

    fun runeName(rune: RuneEntry, mode: LanguageMode): String =
        SearchUtils.pickText(vi.runes[rune.id]?.nameVi.orEmpty(), rune.en, mode)

    fun runeDesc(rune: RuneEntry, mode: LanguageMode): String =
        SearchUtils.pickText(vi.runes[rune.id]?.descVi.orEmpty(), rune.descEn, mode)

    fun runeAramNote(rune: RuneEntry, mode: LanguageMode): String =
        SearchUtils.pickText(vi.runes[rune.id]?.aramNoteVi.orEmpty(), rune.aramNoteEn, mode)

    fun champTips(det: ChampionDetail, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[det.id]?.tipsVi.orEmpty(), det.tipsEn, mode)

    fun champBalance(det: ChampionDetail, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[det.id]?.balanceVi.orEmpty(), det.balanceEn, mode)

    fun coreReason(champId: String, rec: ChampCardRec, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[champId]?.coreReasonsVi?.get(rec.id).orEmpty(), rec.reasonEn, mode)

    fun runeBuildLabel(champId: String, rb: RuneBuild, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[champId]?.runeBuildsVi?.get(rb.id)?.labelVi.orEmpty(), rb.labelEn, mode)

    fun runeBuildNote(champId: String, rb: RuneBuild, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[champId]?.runeBuildsVi?.get(rb.id)?.noteVi.orEmpty(), rb.noteEn, mode)

    fun hiddenTitle(champId: String, idx: Int, hm: HiddenMechanic, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[champId]?.hiddenMechanicsVi?.getOrNull(idx)?.titleVi.orEmpty(), hm.titleEn, mode)

    fun hiddenBody(champId: String, idx: Int, hm: HiddenMechanic, mode: LanguageMode): String =
        SearchUtils.pickText(vi.champions[champId]?.hiddenMechanicsVi?.getOrNull(idx)?.bodyVi.orEmpty(), hm.bodyEn, mode)

    fun getChampionCombos(champId: String): List<ChampionComboItem> =
        combosByChampId[champId].orEmpty()

    fun cardIconUri(id: String): String = "file:///android_asset/icons/cards/$id.webp"
    fun itemIconUri(id: String): String = "file:///android_asset/icons/items/$id.webp"
    fun runeIconUri(id: String): String = "file:///android_asset/icons/runes/$id.webp"
    fun champIconUri(id: String): String = "file:///android_asset/icons/champions/$id.png"
}
