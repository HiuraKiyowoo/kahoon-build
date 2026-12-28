package com.kahoon.app.ui.explore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kahoon.app.data.source.SourceGenre
import com.kahoon.app.data.source.SourceItem

/** State Jelajah Hentai (sub-kategori di bawah ANIME): filter, halaman, dan hasil. */
internal class HentaiExploreState {
    var query by mutableStateOf("")

    /** Query yang sudah lewat debounce; dipakai untuk memicu muat ulang. */
    var appliedQuery by mutableStateOf("")

    /** "anime" (Hentai) | "comic" (Komik Hentai) | "jav". */
    var family by mutableStateOf("anime")

    /** "latest" | "popular". */
    var order by mutableStateOf("latest")

    /** "" | "ongoing" | "completed" (hanya untuk anime). */
    var status by mutableStateOf("")
    var genreSlug by mutableStateOf("")
    var genreName by mutableStateOf("")
    var genres by mutableStateOf<List<SourceGenre>>(emptyList())
    var genresLoaded by mutableStateOf(false)
    var items by mutableStateOf<List<SourceItem>>(emptyList())
    var page by mutableStateOf(1)
    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var endReached by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var retryToken by mutableStateOf(0)
    var loadedKey by mutableStateOf<String?>(null)
    var loadedRetry by mutableStateOf(-1)

    val filterKey: String get() = listOf(appliedQuery.trim(), family, order, status, genreSlug).joinToString("\u001F")
    val searching: Boolean get() = appliedQuery.trim().length >= 2
    val isFiltered: Boolean get() = query.isNotBlank() || family != "anime" || order != "latest" || status.isNotBlank() || genreSlug.isNotBlank()

    fun selectFamily(jenis: String) {
        family = jenis
        if (jenis != "anime") {
            status = ""
            genreSlug = ""
            genreName = ""
        }
    }

    fun clearFilters() {
        query = ""
        appliedQuery = ""
        family = "anime"
        order = "latest"
        status = ""
        genreSlug = ""
        genreName = ""
    }

    fun retry() {
        retryToken++
    }
}
