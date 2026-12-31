package com.kahoon.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kahoon.app.data.OpMark
import com.kahoon.app.data.backup.SettingEntry
import com.kahoon.app.data.backup.isBackedUpSetting
import com.kahoon.app.data.backup.settingTypeAccepted
import com.kahoon.app.data.novel.NovelProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * App-wide accent palette. Each value maps to a seed colour in `ui/theme` and the whole Material 3
 * scheme is generated from it. Dynamic colour (Android 12+) overrides this when enabled.
 */
enum class ThemePreset { KAHOON, PURPLE, EMERALD, ORANGE, SAKURA, CYAN }

/** How the video fills its area: whole picture (letterboxed) or cropped to fill. */
enum class VideoResize { FIT, ZOOM }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themePreset: ThemePreset = ThemePreset.KAHOON,
    val dynamicColor: Boolean = false,
    val amoledBlack: Boolean = false,
    /** Preferred stream height (e.g. 720); the closest available source is picked. */
    val preferredQuality: Int = 720,
    /** Quality preset: "auto" (network-aware), "data_saver", "best", or "manual" ([preferredQuality]). */
    val qualityMode: String = "auto",
    val autoPlayNext: Boolean = true,
    val autoPip: Boolean = true,
    /** Keep streaming in the in-app floating bar when leaving the player. On by default. */
    val miniPlayer: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    /** Downloads default lower than streaming to save storage. */
    val downloadQuality: Int = 480,
    val downloadWifiOnly: Boolean = false,
    /** Folder (tree URI) finished episodes move into; null keeps them in the app's private folder. */
    val downloadFolder: String? = null,
    /** Ask "save where?" on every download until the user ticks "always use this". */
    val downloadAsk: Boolean = true,
    /** Periodic background check for new episodes of favorited, ongoing anime. */
    val notifyNewEpisodes: Boolean = true,
    /** Release notifications for any ongoing anime, not only favourites. */
    val notifyOngoingAnime: Boolean = true,
    /** Release notifications for any ongoing manga (Comix). */
    val notifyNewChapters: Boolean = true,
    /** Notify when a newer app version is published on GitHub Releases. */
    val notifyAppUpdates: Boolean = true,
    /** Playful "we miss you" nudge when the app stays unopened for days. */
    val notifyComeback: Boolean = true,
    /** Skip a marked opening without waiting for a tap. */
    val autoSkipOp: Boolean = false,
    /** Generic "+85 dtk" jump for anime whose opening is not marked yet. */
    val jumpAheadButton: Boolean = true,
    /** Stream height on metered networks; 0 follows [preferredQuality]. */
    val mobileDataQuality: Int = 0,
    /** Keep the sound playing when the screen is off or the app is left without PiP. */
    val backgroundAudio: Boolean = false,
    val videoResize: VideoResize = VideoResize.FIT,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

internal object Keys {
    val themeMode = stringPreferencesKey("theme_mode")
    val themePreset = stringPreferencesKey("theme_preset")
    val dynamicColor = booleanPreferencesKey("dynamic_color")
    val amoledBlack = booleanPreferencesKey("amoled_black")
    val preferredQuality = intPreferencesKey("preferred_quality")
    val qualityMode = stringPreferencesKey("quality_mode")
    val autoPlayNext = booleanPreferencesKey("auto_play_next")
    val autoPip = booleanPreferencesKey("auto_pip")
    val miniPlayer = booleanPreferencesKey("mini_player")
    val doubleTapSeekSeconds = intPreferencesKey("double_tap_seek_seconds")
    val downloadQuality = intPreferencesKey("download_quality")
    val downloadWifiOnly = booleanPreferencesKey("download_wifi_only")
    val downloadFolder = stringPreferencesKey("download_folder")
    val downloadAsk = booleanPreferencesKey("download_ask")
    val notifyNewEpisodes = booleanPreferencesKey("notify_new_episodes")
    val notifyOngoingAnime = booleanPreferencesKey("notify_ongoing_anime")
    val notifyNewChapters = booleanPreferencesKey("notify_new_chapters")
    val autoSkipOp = booleanPreferencesKey("auto_skip_op")
    val jumpAheadButton = booleanPreferencesKey("jump_ahead_button")
    val mobileDataQuality = intPreferencesKey("mobile_data_quality")
    val updateDismissedTag = stringPreferencesKey("update_dismissed_tag")
    val notifyAppUpdates = booleanPreferencesKey("notify_app_updates")
    val notifyComeback = booleanPreferencesKey("notify_comeback")

    /** Last time the app was opened; drives the comeback reminder ladder. */
    val lastSeenMs = longPreferencesKey("last_seen_ms")

    /** Highest comeback stage already announced (0 = none); reset on every app open. */
    val comebackStage = intPreferencesKey("comeback_stage")
    val updateNotifiedTag = stringPreferencesKey("update_notified_tag")

    /** Previous Beranda visit, used for the "since you last opened" release summary. */
    val homeLastOpenMs = longPreferencesKey("home_last_open_ms")

    /** Age confirmation is a consent record, kept when user data is wiped. */
    val ageConfirmed = booleanPreferencesKey("age_confirmed")
    val backgroundAudio = booleanPreferencesKey("background_audio")
    val videoResize = stringPreferencesKey("video_resize")
    val mangaTranslate = booleanPreferencesKey("manga_translate")
    val mangaAutoScroll = booleanPreferencesKey("manga_auto_scroll")
    val mangaKeepScreenOn = booleanPreferencesKey("manga_keep_screen_on")
    val mangaMature = booleanPreferencesKey("manga_mature")

    /** Kategori beranda terakhir: "anime" atau id paket sumber (mis. "hentaicop"). */
    val homeSource = stringPreferencesKey("home_source")

    /** Kategori utama beranda: "anime" atau "novel" (komik menyusul). Persist lintas sesi. */
    val homeCategory = stringPreferencesKey("home_category")

    /** Bookmark novel sebagai array slug JSON. */
    val novelBookmarks = stringPreferencesKey("novel_bookmarks")

    /** Progres baca novel sebagai objek JSON slug -> {c: chapterSlug, l: label, t: updatedAt}. */
    val novelProgress = stringPreferencesKey("novel_progress")

    /** Chapter yang benar-benar dibaca per novel: JSON slug -> array chapterSlug. */
    val novelRead = stringPreferencesKey("novel_read")
    val backupTreeUri = stringPreferencesKey("backup_tree_uri")
    val backupAuto = booleanPreferencesKey("backup_auto")
    val backupLastMs = longPreferencesKey("backup_last_ms")
    val backupError = stringPreferencesKey("backup_error")
    val backupPromptDismissed = booleanPreferencesKey("backup_prompt_dismissed")
    val backupFolderAdopted = booleanPreferencesKey("backup_folder_adopted")

    /** First-time player bookmark hint; per install, so a new phone shows it again (kept out of backups). */
    val bookmarkHintShown = booleanPreferencesKey("bookmark_hint_shown")
}

/** Where and how the backup file is written; all keys start with "backup_" so the backup itself skips them. */
data class BackupPrefs(
    val treeUri: String?,
    val auto: Boolean,
    val lastMs: Long?,
    val error: String?,
    val promptDismissed: Boolean,
    /** This install restored from, or wrote the first file into, the picked folder; see shouldWriteBackup. */
    val folderAdopted: Boolean = false,
)

class SettingsStore(
    private val context: Context,
) {
    val backup: Flow<BackupPrefs> =
        context.dataStore.data.map {
            BackupPrefs(it[Keys.backupTreeUri], it[Keys.backupAuto] ?: true, it[Keys.backupLastMs], it[Keys.backupError], it[Keys.backupPromptDismissed] ?: false, it[Keys.backupFolderAdopted] ?: false)
        }

    suspend fun setBackupTree(uri: String?) =
        context.dataStore.edit {
            if (uri == null) {
                it.remove(Keys.backupTreeUri)
            } else {
                it[Keys.backupTreeUri] = uri
            }
            it.remove(Keys.backupError)
            it.remove(Keys.backupFolderAdopted)
        }

    suspend fun setBackupAuto(enabled: Boolean) = context.dataStore.edit { it[Keys.backupAuto] = enabled }

    /** A success clears the last error; a failure keeps the last successful time. */
    suspend fun setBackupResult(
        lastMs: Long?,
        error: String?,
    ) = context.dataStore.edit {
        if (lastMs != null) {
            it[Keys.backupLastMs] = lastMs
        }
        if (error == null) {
            it.remove(Keys.backupError)
        } else {
            it[Keys.backupError] = error
        }
    }

    suspend fun dismissBackupPrompt() = context.dataStore.edit { it[Keys.backupPromptDismissed] = true }

    suspend fun adoptBackupFolder() = context.dataStore.edit { it[Keys.backupFolderAdopted] = true }

    /** False until the player's one-line bookmark hint has been shown (or tapped away) once. */
    val bookmarkHintShown: Flow<Boolean> = context.dataStore.data.map { it[Keys.bookmarkHintShown] ?: false }

    suspend fun dismissBookmarkHint() = context.dataStore.edit { it[Keys.bookmarkHintShown] = true }

    /**
     * First-run coach marks, one flag per surface (`tour_home`, `tour_detail`, ...).
     * Kept out of backups so a fresh install on a new phone still introduces the UI.
     */
    fun tourShown(name: String): Flow<Boolean> =
        context.dataStore.data.map {
            it[booleanPreferencesKey("tour_$name")] ?: false
        }

    suspend fun dismissTour(name: String) =
        context.dataStore.edit {
            it[booleanPreferencesKey("tour_$name")] = true
        }

    /** Every user preference as typed strings, minus install bookkeeping (see isBackedUpSetting). */
    suspend fun exportSettings(): List<SettingEntry> =
        context.dataStore.data.first().asMap().mapNotNull { (key, value) ->
            if (!isBackedUpSetting(key.name)) return@mapNotNull null
            val type =
                when (value) {
                    is String -> "string"
                    is Boolean -> "boolean"
                    is Int -> "int"
                    is Long -> "long"
                    is Double -> "double"
                    else -> return@mapNotNull null
                }
            SettingEntry(key.name, type, value.toString())
        }

    /** Writes backed-up preferences; unknown types and unparseable values are skipped, not guessed. */
    suspend fun importSettings(entries: List<SettingEntry>) =
        context.dataStore.edit { prefs ->
            entries.filter { isBackedUpSetting(it.key) && settingTypeAccepted(it.key, it.type) }.forEach { e ->
                when (e.type) {
                    "string" -> {
                        prefs[stringPreferencesKey(e.key)] = e.value
                    }

                    "boolean" -> {
                        e.value.toBooleanStrictOrNull()?.let { prefs[booleanPreferencesKey(e.key)] = it }
                    }

                    "int" -> {
                        e.value.toIntOrNull()?.let { prefs[intPreferencesKey(e.key)] = it }
                    }

                    "long" -> {
                        e.value.toLongOrNull()?.let { prefs[longPreferencesKey(e.key)] = it }
                    }

                    "double" -> {
                        e.value.toDoubleOrNull()?.let { prefs[doublePreferencesKey(e.key)] = it }
                    }
                }
            }
        }

    val settings: Flow<AppSettings> = context.dataStore.data.map { it.toSettings() }

    /** Timestamp of the previous Beranda visit; null on a fresh install. */
    suspend fun lastHomeOpen(): Long? = context.dataStore.data.first()[Keys.homeLastOpenMs]

    suspend fun markHomeOpened(now: Long = System.currentTimeMillis()) = context.dataStore.edit { it[Keys.homeLastOpenMs] = now }

    /** Records an app opening and clears the comeback reminder ladder, so presence resets the count. */
    suspend fun markSeen(now: Long = System.currentTimeMillis()) =
        context.dataStore.edit {
            it[Keys.lastSeenMs] = now
            it[Keys.comebackStage] = 0
        }

    /** Last recorded app opening, or null before the first one. */
    suspend fun lastSeen(): Long? = context.dataStore.data.first()[Keys.lastSeenMs]

    /** Overwrites the last-open time; the debug comeback simulation uses it to fake elapsed days. */
    suspend fun setLastSeen(ms: Long) = context.dataStore.edit { it[Keys.lastSeenMs] = ms }

    /** Highest comeback stage already announced (0 = none). */
    suspend fun comebackStage(): Int = context.dataStore.data.first()[Keys.comebackStage] ?: 0

    suspend fun setComebackStage(stage: Int) = context.dataStore.edit { it[Keys.comebackStage] = stage }

    /** False until the user confirms they are 13+ on the first launch. */
    val ageConfirmed: Flow<Boolean> = context.dataStore.data.map { it[Keys.ageConfirmed] ?: false }

    suspend fun confirmAge() = context.dataStore.edit { it[Keys.ageConfirmed] = true }

    /**
     * Deletes every user-created preference (theme, qualities, OP marks, update bookkeeping).
     * The age confirmation is kept so the gate does not reappear after a data wipe.
     */
    suspend fun clearUserData() =
        context.dataStore.edit { prefs ->
            val age = prefs[Keys.ageConfirmed]
            prefs.clear()
            if (age != null) prefs[Keys.ageConfirmed] = age
        }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.themeMode] = mode.name }

    suspend fun setThemePreset(preset: ThemePreset) = context.dataStore.edit { it[Keys.themePreset] = preset.name }

    suspend fun setDynamicColor(enabled: Boolean) = context.dataStore.edit { it[Keys.dynamicColor] = enabled }

    suspend fun setAmoledBlack(enabled: Boolean) = context.dataStore.edit { it[Keys.amoledBlack] = enabled }

    suspend fun setPreferredQuality(height: Int) = context.dataStore.edit { it[Keys.preferredQuality] = height }

    suspend fun setQualityMode(mode: String) = context.dataStore.edit { it[Keys.qualityMode] = mode }

    suspend fun setAutoPlayNext(enabled: Boolean) = context.dataStore.edit { it[Keys.autoPlayNext] = enabled }

    suspend fun setAutoPip(enabled: Boolean) = context.dataStore.edit { it[Keys.autoPip] = enabled }

    suspend fun setMiniPlayer(enabled: Boolean) = context.dataStore.edit { it[Keys.miniPlayer] = enabled }

    suspend fun setDoubleTapSeekSeconds(seconds: Int) = context.dataStore.edit { it[Keys.doubleTapSeekSeconds] = seconds }

    suspend fun setDownloadQuality(height: Int) = context.dataStore.edit { it[Keys.downloadQuality] = height }

    suspend fun setDownloadWifiOnly(enabled: Boolean) = context.dataStore.edit { it[Keys.downloadWifiOnly] = enabled }

    suspend fun setDownloadAsk(enabled: Boolean) = context.dataStore.edit { it[Keys.downloadAsk] = enabled }

    suspend fun setDownloadFolder(treeUri: String?) = context.dataStore.edit { if (treeUri == null) it.remove(Keys.downloadFolder) else it[Keys.downloadFolder] = treeUri }

    suspend fun setNotifyNewEpisodes(enabled: Boolean) = context.dataStore.edit { it[Keys.notifyNewEpisodes] = enabled }

    suspend fun setNotifyOngoingAnime(enabled: Boolean) = context.dataStore.edit { it[Keys.notifyOngoingAnime] = enabled }

    suspend fun setNotifyNewChapters(enabled: Boolean) = context.dataStore.edit { it[Keys.notifyNewChapters] = enabled }

    suspend fun setNotifyAppUpdates(enabled: Boolean) = context.dataStore.edit { it[Keys.notifyAppUpdates] = enabled }

    suspend fun setNotifyComeback(enabled: Boolean) = context.dataStore.edit { it[Keys.notifyComeback] = enabled }

    suspend fun setAutoSkipOp(enabled: Boolean) = context.dataStore.edit { it[Keys.autoSkipOp] = enabled }

    suspend fun setJumpAheadButton(enabled: Boolean) = context.dataStore.edit { it[Keys.jumpAheadButton] = enabled }

    suspend fun setMobileDataQuality(height: Int) = context.dataStore.edit { it[Keys.mobileDataQuality] = height }

    suspend fun setBackgroundAudio(enabled: Boolean) = context.dataStore.edit { it[Keys.backgroundAudio] = enabled }

    suspend fun setVideoResize(mode: VideoResize) = context.dataStore.edit { it[Keys.videoResize] = mode.name }

    /** English image chapters (Comix) are translated to Indonesian on-device once the reader opts in. */
    val mangaTranslate: Flow<Boolean> = context.dataStore.data.map { it[Keys.mangaTranslate] ?: false }

    suspend fun setMangaTranslate(enabled: Boolean) = context.dataStore.edit { it[Keys.mangaTranslate] = enabled }

    /** Continuously advances the vertical manga reader; off by default so existing reading behavior never changes. */
    val mangaAutoScroll: Flow<Boolean> = context.dataStore.data.map { it[Keys.mangaAutoScroll] ?: false }

    suspend fun setMangaAutoScroll(enabled: Boolean) = context.dataStore.edit { it[Keys.mangaAutoScroll] = enabled }

    /** Keep the screen awake while the manga reader is open. */
    val mangaKeepScreenOn: Flow<Boolean> = context.dataStore.data.map { it[Keys.mangaKeepScreenOn] ?: false }

    suspend fun setMangaKeepScreenOn(enabled: Boolean) = context.dataStore.edit { it[Keys.mangaKeepScreenOn] = enabled }

    /**
     * Global mature-content switch. The existing `manga_mature` storage key is retained so users and backups keep
     * their preference; it now also controls explicit anime genres (Ecchi/Erotica/Hentai).
     */
    val matureContent: Flow<Boolean> = context.dataStore.data.map { it[Keys.mangaMature] ?: false }

    /** Kategori beranda yang terakhir dipilih; "anime" = beranda bawaan. */
    val homeSource: Flow<String> = context.dataStore.data.map { it[Keys.homeSource] ?: "anime" }

    suspend fun setHomeSource(id: String) = context.dataStore.edit { it[Keys.homeSource] = id }

    /** Kategori utama beranda terakhir ("anime" default); novel membaca key terpisah dari [homeSource]. */
    val homeCategory: Flow<String> = context.dataStore.data.map { it[Keys.homeCategory] ?: "anime" }

    suspend fun setHomeCategory(category: String) = context.dataStore.edit { it[Keys.homeCategory] = category }

    val novelBookmarks: Flow<Set<String>> =
        context.dataStore.data.map { prefs ->
            runCatching {
                val arr = JSONArray(prefs[Keys.novelBookmarks].orEmpty())
                buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
            }.getOrDefault(emptySet())
        }

    suspend fun toggleNovelBookmark(slug: String) =
        context.dataStore.edit { prefs ->
            val current =
                runCatching {
                    val arr = JSONArray(prefs[Keys.novelBookmarks].orEmpty())
                    buildSet<String> { for (i in 0 until arr.length()) add(arr.optString(i)) }
                }.getOrDefault(emptySet()).toMutableSet()
            if (!current.add(slug)) current.remove(slug)
            prefs[Keys.novelBookmarks] = JSONArray(current.toList()).toString()
        }

    suspend fun removeNovelBookmark(slug: String) =
        context.dataStore.edit { prefs ->
            val current =
                runCatching {
                    val arr = JSONArray(prefs[Keys.novelBookmarks].orEmpty())
                    buildSet<String> { for (i in 0 until arr.length()) add(arr.optString(i)) }
                }.getOrDefault(emptySet()) - slug
            prefs[Keys.novelBookmarks] = JSONArray(current.toList()).toString()
        }

    val novelProgress: Flow<Map<String, NovelProgress>> =
        context.dataStore.data.map { prefs ->
            runCatching {
                val obj = JSONObject(prefs[Keys.novelProgress].orEmpty())
                buildMap {
                    for (key in obj.keys()) {
                        val o = obj.optJSONObject(key) ?: continue
                        put(key, NovelProgress(o.optString("c"), o.optString("l"), o.optLong("t", 0)))
                    }
                }
            }.getOrDefault(emptyMap())
        }

    suspend fun setNovelProgress(
        slug: String,
        chapterSlug: String,
        chapterLabel: String,
        updatedAt: Long,
    ) = context.dataStore.edit { prefs ->
        val obj = runCatching { JSONObject(prefs[Keys.novelProgress].orEmpty()) }.getOrDefault(JSONObject())
        // Sebelum novel_read ada, chapter terakhir yang dibuka adalah satu-satunya bukti chapter pernah dibaca.
        val previous = obj.optJSONObject(slug)?.optString("c").orEmpty()
        obj.put(slug, JSONObject().put("c", chapterSlug).put("l", chapterLabel).put("t", updatedAt))
        prefs[Keys.novelProgress] = obj.toString()
        // Membuka chapter yang berhasil dimuat berarti chapter itu sudah dibaca; chapter yang dilewati tidak.
        val read = parseNovelRead(prefs[Keys.novelRead].orEmpty()).toMutableMap()
        val known = read[slug]
        read[slug] =
            if (known == null) {
                // Pertama kali novel_read ditulis: chapter terakhir yang pernah dibuka memang pernah dibaca.
                setOfNotNull(chapterSlug.takeIf { it.isNotBlank() }, previous.takeIf { it.isNotBlank() })
            } else {
                known + listOfNotNull(chapterSlug.takeIf { it.isNotBlank() })
            }
        prefs[Keys.novelRead] = writeNovelRead(read)
    }

    suspend fun clearNovelProgress(slug: String? = null) =
        context.dataStore.edit { prefs ->
            if (slug == null) {
                prefs.remove(Keys.novelProgress)
            } else {
                val obj = runCatching { JSONObject(prefs[Keys.novelProgress].orEmpty()) }.getOrDefault(JSONObject())
                obj.remove(slug)
                prefs[Keys.novelProgress] = obj.toString()
            }
        }

    /** Chapter yang benar-benar dibaca per novel (slug -> chapter slug). */
    val novelRead: Flow<Map<String, Set<String>>> =
        context.dataStore.data.map { prefs ->
            parseNovelRead(prefs[Keys.novelRead].orEmpty())
        }

    suspend fun setNovelChapterRead(
        slug: String,
        chapterSlug: String,
        read: Boolean,
    ) = context.dataStore.edit { prefs ->
        val map = parseNovelRead(prefs[Keys.novelRead].orEmpty()).toMutableMap()
        val current = map.seedNovelRead(prefs, slug).toMutableSet()
        if (read) current.add(chapterSlug) else current.remove(chapterSlug)
        map[slug] = current
        prefs[Keys.novelRead] = writeNovelRead(map)
    }

    suspend fun setNovelChaptersRead(
        slug: String,
        chapterSlugs: Collection<String>,
    ) = context.dataStore.edit { prefs ->
        if (chapterSlugs.isEmpty()) return@edit
        val map = parseNovelRead(prefs[Keys.novelRead].orEmpty()).toMutableMap()
        map[slug] = map.seedNovelRead(prefs, slug) + chapterSlugs
        prefs[Keys.novelRead] = writeNovelRead(map)
    }

    /** Sebelum ada entri, chapter yang tercatat di progres memang pernah dibuka dan ikut ditandai. */
    private fun MutableMap<String, Set<String>>.seedNovelRead(
        prefs: Preferences,
        slug: String,
    ): Set<String> =
        this[slug] ?: runCatching {
            JSONObject(prefs[Keys.novelProgress].orEmpty()).optJSONObject(slug)?.optString("c").orEmpty()
        }.getOrDefault("").takeIf { it.isNotBlank() }?.let { setOf(it) }.orEmpty()

    suspend fun setMatureContent(enabled: Boolean) = context.dataStore.edit { it[Keys.mangaMature] = enabled }

    /** Compat alias used by existing manga UI. */
    val mangaMature: Flow<Boolean> get() = matureContent

    suspend fun setMangaMature(enabled: Boolean) = setMatureContent(enabled)

    /** Opening marked by the user for an anime; the same range applies to all its episodes. */
    fun opMark(animeId: String): Flow<OpMark?> =
        context.dataStore.data.map { prefs ->
            val start = prefs[longPreferencesKey("op_start_$animeId")]
            val end = prefs[longPreferencesKey("op_end_$animeId")]
            if (start != null && end != null) OpMark(start, end) else null
        }

    suspend fun setOpMark(
        animeId: String,
        mark: OpMark,
    ) = context.dataStore.edit {
        it[longPreferencesKey("op_start_$animeId")] = mark.startMs
        it[longPreferencesKey("op_end_$animeId")] = mark.endMs
    }

    suspend fun clearOpMark(animeId: String) =
        context.dataStore.edit {
            it.remove(longPreferencesKey("op_start_$animeId"))
            it.remove(longPreferencesKey("op_end_$animeId"))
        }

    /** Latest episode number already seen/notified for a favorited anime (per-anime key). */
    suspend fun notifyBaseline(animeId: String): Double? =
        context.dataStore.data
            .map { it[doublePreferencesKey("notify_baseline_$animeId")] }
            .firstOrNull()

    suspend fun setNotifyBaseline(
        animeId: String,
        episode: Double,
    ) {
        context.dataStore.edit { it[doublePreferencesKey("notify_baseline_$animeId")] = episode }
    }

    /** Newest episode already auto-downloaded for one anime, independent of the notification mode. */
    suspend fun episodeDownloadBaseline(animeId: String): Double? =
        context.dataStore.data
            .map { it[doublePreferencesKey("download_baseline_$animeId")] }
            .firstOrNull()

    suspend fun setEpisodeDownloadBaseline(
        animeId: String,
        episode: Double,
    ) {
        context.dataStore.edit { it[doublePreferencesKey("download_baseline_$animeId")] = episode }
    }

    /** Newest episode already notified from the global ongoing-anime feed (per-anime key). */
    suspend fun releaseBaseline(animeId: String): Double? =
        context.dataStore.data
            .map { it[doublePreferencesKey("notify_release_$animeId")] }
            .firstOrNull()

    suspend fun setReleaseBaseline(
        animeId: String,
        episode: Double,
    ) {
        context.dataStore.edit { it[doublePreferencesKey("notify_release_$animeId")] = episode }
    }

    /** Newest chapter already notified from the global ongoing-manga feed (per-manga key). */
    suspend fun mangaBaseline(mangaId: String): Double? =
        context.dataStore.data
            .map { it[doublePreferencesKey("notify_manga_$mangaId")] }
            .firstOrNull()

    suspend fun setMangaBaseline(
        mangaId: String,
        chapter: Double,
    ) {
        context.dataStore.edit { it[doublePreferencesKey("notify_manga_$mangaId")] = chapter }
    }

    /** Koleksi → Favorit order; unknown stored names fall back to [FavoriteSort.ADDED]. */
    val favoriteSort: Flow<FavoriteSort> =
        context.dataStore.data.map { prefs ->
            FavoriteSort.entries.firstOrNull { it.name == prefs[stringPreferencesKey("favorite_sort")] } ?: FavoriteSort.ADDED
        }

    suspend fun setFavoriteSort(sort: FavoriteSort) = context.dataStore.edit { it[stringPreferencesKey("favorite_sort")] = sort.name }

    /** Every notify baseline, keyed by animeId. */
    val notifyBaselines: Flow<Map<String, Double>> =
        context.dataStore.data.map { prefs ->
            prefs
                .asMap()
                .mapNotNull { (key, value) ->
                    val id = key.name.removePrefix("notify_baseline_")
                    if (id != key.name && value is Double) id to value else null
                }.toMap()
        }

    suspend fun dismissedUpdateTag(): String? =
        context.dataStore.data
            .map { it[Keys.updateDismissedTag] }
            .firstOrNull()

    suspend fun dismissUpdate(tag: String) = context.dataStore.edit { it[Keys.updateDismissedTag] = tag }

    suspend fun updateNotifiedTag(): String? =
        context.dataStore.data
            .map { it[Keys.updateNotifiedTag] }
            .firstOrNull()

    suspend fun setUpdateNotifiedTag(tag: String) = context.dataStore.edit { it[Keys.updateNotifiedTag] = tag }
}

private fun parseNovelRead(raw: String): Map<String, Set<String>> =
    runCatching {
        val obj = JSONObject(raw)
        buildMap {
            for (slug in obj.keys()) {
                val arr = obj.optJSONArray(slug) ?: continue
                put(
                    slug,
                    buildSet {
                        for (i in 0 until arr.length()) {
                            val chapter = arr.optString(i)
                            if (chapter.isNotBlank()) add(chapter)
                        }
                    },
                )
            }
        }
    }.getOrDefault(emptyMap())

private fun writeNovelRead(map: Map<String, Set<String>>): String {
    val obj = JSONObject()
    map.forEach { (slug, chapters) -> obj.put(slug, JSONArray(chapters.toList())) }
    return obj.toString()
}

internal fun Preferences.toSettings(): AppSettings {
    val d = AppSettings()
    return AppSettings(
        themeMode = this[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
        themePreset = this[Keys.themePreset]?.let { runCatching { ThemePreset.valueOf(it) }.getOrNull() } ?: d.themePreset,
        dynamicColor = this[Keys.dynamicColor] ?: d.dynamicColor,
        amoledBlack = this[Keys.amoledBlack] ?: d.amoledBlack,
        preferredQuality = this[Keys.preferredQuality] ?: d.preferredQuality,
        qualityMode = this[Keys.qualityMode] ?: d.qualityMode,
        autoPlayNext = this[Keys.autoPlayNext] ?: d.autoPlayNext,
        autoPip = this[Keys.autoPip] ?: d.autoPip,
        miniPlayer = this[Keys.miniPlayer] ?: d.miniPlayer,
        doubleTapSeekSeconds = this[Keys.doubleTapSeekSeconds] ?: d.doubleTapSeekSeconds,
        downloadQuality = this[Keys.downloadQuality] ?: d.downloadQuality,
        downloadWifiOnly = this[Keys.downloadWifiOnly] ?: d.downloadWifiOnly,
        downloadFolder = this[Keys.downloadFolder],
        downloadAsk = this[Keys.downloadAsk] ?: d.downloadAsk,
        notifyNewEpisodes = this[Keys.notifyNewEpisodes] ?: d.notifyNewEpisodes,
        notifyOngoingAnime = this[Keys.notifyOngoingAnime] ?: d.notifyOngoingAnime,
        notifyNewChapters = this[Keys.notifyNewChapters] ?: d.notifyNewChapters,
        notifyAppUpdates = this[Keys.notifyAppUpdates] ?: d.notifyAppUpdates,
        notifyComeback = this[Keys.notifyComeback] ?: d.notifyComeback,
        autoSkipOp = this[Keys.autoSkipOp] ?: d.autoSkipOp,
        jumpAheadButton = this[Keys.jumpAheadButton] ?: d.jumpAheadButton,
        mobileDataQuality = this[Keys.mobileDataQuality] ?: d.mobileDataQuality,
        backgroundAudio = this[Keys.backgroundAudio] ?: d.backgroundAudio,
        videoResize = this[Keys.videoResize]?.let { runCatching { VideoResize.valueOf(it) }.getOrNull() } ?: d.videoResize,
    )
}
