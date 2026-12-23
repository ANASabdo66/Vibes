package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.SavedBookmark
import com.example.model.SavedPrompt
import com.example.model.VibesCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.vibesDataStore: DataStore<Preferences> by preferencesDataStore(name = "vibes_ai_prefs")

class VibesPreferencesRepository(private val context: Context) {

    private object Keys {
        val BOOKMARKS = stringPreferencesKey("bookmarks_json")
        val HISTORY = stringPreferencesKey("history_json")
        val PROMPTS = stringPreferencesKey("prompts_json")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val START_URL = stringPreferencesKey("start_url")
    }

    val bookmarks: Flow<List<SavedBookmark>> = context.vibesDataStore.data.map { prefs ->
        decodeBookmarks(prefs[Keys.BOOKMARKS])
    }

    val recentHistory: Flow<List<SavedBookmark>> = context.vibesDataStore.data.map { prefs ->
        decodeBookmarks(prefs[Keys.HISTORY])
    }

    val savedPrompts: Flow<List<SavedPrompt>> = context.vibesDataStore.data.map { prefs ->
        decodePrompts(prefs[Keys.PROMPTS])
    }

    // Default to true so vibes.ai loads its full creator workspace instead of a desktop-required notice
    val desktopMode: Flow<Boolean> = context.vibesDataStore.data.map { prefs ->
        prefs[Keys.DESKTOP_MODE] ?: true
    }

    val themeMode: Flow<AppThemeMode> = context.vibesDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.name
        AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.DARK
    }

    val startUrl: Flow<String> = context.vibesDataStore.data.map { prefs ->
        prefs[Keys.START_URL] ?: VibesCatalog.HOME_URL
    }

    suspend fun toggleBookmark(url: String, title: String): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return false
        var added = false
        context.vibesDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[Keys.BOOKMARKS]).toMutableList()
            val existingIndex = current.indexOfFirst { it.url == cleanUrl }
            if (existingIndex >= 0) {
                current.removeAt(existingIndex)
                added = false
            } else {
                current.add(
                    0,
                    SavedBookmark(
                        url = cleanUrl,
                        title = title.ifBlank { cleanUrl },
                        savedAtMillis = System.currentTimeMillis(),
                    ),
                )
                added = true
            }
            prefs[Keys.BOOKMARKS] = encodeBookmarks(current)
        }
        return added
    }

    suspend fun removeBookmark(url: String) {
        context.vibesDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[Keys.BOOKMARKS]).filterNot { it.url == url }
            prefs[Keys.BOOKMARKS] = encodeBookmarks(current)
        }
    }

    suspend fun savePrompt(title: String, promptText: String, styleLabel: String) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty()) return
        context.vibesDataStore.edit { prefs ->
            val current = decodePrompts(prefs[Keys.PROMPTS])
                .filterNot { it.promptText == cleanPrompt }
                .toMutableList()
            current.add(
                0,
                SavedPrompt(
                    id = "prompt_${System.currentTimeMillis()}",
                    title = title.ifBlank { "Custom Vibe Prompt" },
                    promptText = cleanPrompt,
                    styleLabel = styleLabel,
                    savedAtMillis = System.currentTimeMillis(),
                ),
            )
            prefs[Keys.PROMPTS] = encodePrompts(current.take(30))
        }
    }

    suspend fun removePrompt(id: String) {
        context.vibesDataStore.edit { prefs ->
            val current = decodePrompts(prefs[Keys.PROMPTS]).filterNot { it.id == id }
            prefs[Keys.PROMPTS] = encodePrompts(current)
        }
    }

    suspend fun recordVisit(url: String, title: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http")) return
        context.vibesDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[Keys.HISTORY])
                .filterNot { it.url == cleanUrl }
                .toMutableList()
            current.add(
                0,
                SavedBookmark(
                    url = cleanUrl,
                    title = title.ifBlank { cleanUrl },
                    savedAtMillis = System.currentTimeMillis(),
                ),
            )
            prefs[Keys.HISTORY] = encodeBookmarks(current.take(15))
        }
    }

    suspend fun clearHistory() {
        context.vibesDataStore.edit { prefs ->
            prefs[Keys.HISTORY] = "[]"
        }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.vibesDataStore.edit { prefs ->
            prefs[Keys.DESKTOP_MODE] = enabled
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.vibesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    private fun encodeBookmarks(items: List<SavedBookmark>): String {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("url", item.url)
            obj.put("title", item.title)
            obj.put("savedAtMillis", item.savedAtMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeBookmarks(raw: String?): List<SavedBookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            SavedBookmark(
                                url = url,
                                title = obj.optString("title", url),
                                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePrompts(items: List<SavedPrompt>): String {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("title", item.title)
            obj.put("promptText", item.promptText)
            obj.put("styleLabel", item.styleLabel)
            obj.put("savedAtMillis", item.savedAtMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodePrompts(raw: String?): List<SavedPrompt> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val text = obj.optString("promptText")
                    if (text.isNotBlank()) {
                        add(
                            SavedPrompt(
                                id = obj.optString("id", "p_$i"),
                                title = obj.optString("title", "Vibe Prompt"),
                                promptText = text,
                                styleLabel = obj.optString("styleLabel", "Cinematic"),
                                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
