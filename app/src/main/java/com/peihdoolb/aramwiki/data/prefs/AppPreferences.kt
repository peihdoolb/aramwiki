package com.peihdoolb.aramwiki.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.peihdoolb.aramwiki.data.model.LanguageMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "aram_wiki_prefs")

class AppPreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("lang_mode")
    private val keyPinned = stringPreferencesKey("pinned_champions")
    private val keyRecent = stringPreferencesKey("recent_champions")

    val languageMode: Flow<LanguageMode> = context.dataStore.data.map { prefs ->
        when (prefs[keyLang]) {
            LanguageMode.VI_ONLY.code -> LanguageMode.VI_ONLY
            LanguageMode.EN_ONLY.code -> LanguageMode.EN_ONLY
            else -> LanguageMode.BILINGUAL
        }
    }

    val pinnedChampions: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[keyPinned]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
    }

    val recentChampions: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[keyRecent]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.dataStore.edit { it[keyLang] = mode.code }
    }

    suspend fun togglePinChampion(champId: String) {
        context.dataStore.edit { prefs ->
            val list = prefs[keyPinned]?.split(",")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
            if (list.contains(champId)) list.remove(champId) else list.add(0, champId)
            prefs[keyPinned] = list.joinToString(",")
        }
    }

    suspend fun addRecentChampion(champId: String) {
        context.dataStore.edit { prefs ->
            val list = prefs[keyRecent]?.split(",")?.filter { it.isNotBlank() && it != champId }?.toMutableList() ?: mutableListOf()
            list.add(0, champId)
            prefs[keyRecent] = list.take(10).joinToString(",")
        }
    }
}
