package com.kahoon.app.ui.explore

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.AnimeRepository
import com.kahoon.app.data.LibraryRepository
import com.kahoon.app.data.SortOrder
import com.kahoon.app.data.TypeFilter
import com.kahoon.app.data.isMatureAnimeGenre
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.manga.cleanGenreName
import com.kahoon.app.data.manga.dedupeGenreNames
import com.kahoon.app.data.novel.Novel
import com.kahoon.app.data.remote.AnimeApiService
import com.kahoon.app.util.UiText
import com.kahoon.app.util.friendlyText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StatusFilter(
    @StringRes val label: Int,
) {
    ALL(R.string.browse_all),
    ONGOING(R.string.common_status_airing),
    FINISHED(R.string.common_status_finished),
}

/** Which media category the Jelajah grid shows. ALL dipertahankan untuk kompatibilitas JSON lama. */
enum class ExploreCategory { ALL, ANIME, NOVEL, KOMIK }

/** Sub-kategori di bawah ANIME: anime biasa atau Hentai. */
enum class AnimeSub { ANIME, HENTAI }

data class ExploreFilters(
    val query: String = "",
    /** Every selected genre must match (AND). */
    val genres: Set<String> = emptySet(),
    val status: StatusFilter = StatusFilter.ALL,
    val type: TypeFilter = TypeFilter.ALL,
    val sort: SortOrder = SortOrder.POPULAR,
    /** Media category: keeps Anime, Novel and Komik results from mixing. */
    val category: ExploreCategory = ExploreCategory.ALL,
) {
    val activeCount: Int get() =
        genres.size +
            listOfNotNull(
                status.takeIf { it != StatusFilter.ALL },
                type.takeIf { it != TypeFilter.ALL },
            ).size
}

enum class NovelSort(
    val label: String,
) {
    POPULAR("Terpopuler"),
    RATING("Rating tertinggi"),
    LATEST("Terbaru"),
    TITLE("A–Z"),
}

data class NovelFilters(
    val query: String = "",
    val genres: Set<String> = emptySet(),
    /** "Ongoing" | "Completed" | "" (semua). */
    val status: String = "",
    /** Format dari katalog: Light Novel / Web Novel / Indonesia / kosong. */
    val format: String = "",
    /** Kode negara: JP / KR / ID / CN / EN / kosong. */
    val country: String = "",
    val sort: NovelSort = NovelSort.POPULAR,
) {
    val activeCount: Int get() =
        genres.size +
            listOfNotNull(
                status.takeIf { it.isNotBlank() },
                format.takeIf { it.isNotBlank() },
                country.takeIf { it.isNotBlank() },
                sort.takeIf { it != NovelSort.POPULAR },
            ).size

    val isFiltered: Boolean get() = query.isNotBlank() || activeCount > 0
}

data class ExploreUiState(
    // Anime (dan sub-kategori Hentai dikelola di layar yang sama).
    val filters: ExploreFilters = ExploreFilters(category = ExploreCategory.ANIME),
    val animeSub: AnimeSub = AnimeSub.ANIME,
    val results: List<Anime> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: UiText? = null,
    val animekompiLoading: Boolean = false,
    // Novel: katalog lokal difilter di perangkat, jadi hasil tidak pernah campur dengan anime/komik.
    val novelFilters: NovelFilters = NovelFilters(),
    val novelResults: List<Novel> = emptyList(),
    val novelGenres: List<String> = emptyList(),
    val novelFormats: List<String> = emptyList(),
    val novelCatalogSize: Int = 0,
    val novelLoading: Boolean = false,
    val novelError: UiText? = null,
)

class ExploreViewModel(
    private val repo: AnimeRepository,
    private val library: LibraryRepository,
    private val novelRepository: com.kahoon.app.data.novel.NovelRepository,
    private val settingsStore: SettingsStore,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            ExploreUiState(
                filters =
                    ExploreFilters(
                        genres = setOfNotNull(savedState.get<String>("genre")?.takeIf { it.isNotBlank() }),
                        category = ExploreCategory.ANIME,
                    ),
            ),
        )
    val state: StateFlow<ExploreUiState> = _state.asStateFlow()

    val recentSearches: StateFlow<List<String>> =
        library.recentSearches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val matureContent: StateFlow<Boolean> =
        settingsStore.matureContent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val feed = ExploreFeed()
    private var nextPage = 0
    private var loadJob: Job? = null
    private var debounceJob: Job? = null
    private var animekompiJob: Job? = null
    private var novelJob: Job? = null
    private var novelDebounce: Job? = null
    private var novelCatalog: List<Novel>? = null
    private var novelCatalogLoaded = false

    init {
        reload()
        viewModelScope.launch {
            settingsStore.matureContent.distinctUntilChanged().drop(1).collect { enabled ->
                if (!enabled) {
                    _state.update { s ->
                        s.copy(
                            filters =
                                s.filters.copy(
                                    genres =
                                        s.filters.genres
                                            .filterNot(::isMatureAnimeGenre)
                                            .toSet(),
                                ),
                        )
                    }
                }
                reload()
                if (novelCatalogLoaded) loadNovelCatalog(force = true)
            }
        }
    }

    // ------------------------------------------------------------------ anime

    fun onQueryChange(query: String) {
        _state.update { it.copy(filters = it.filters.copy(query = query)) }
        debounceJob?.cancel()
        debounceJob =
            viewModelScope.launch {
                delay(450)
                reload()
            }
    }

    fun submitSearch(query: String = _state.value.filters.query) {
        debounceJob?.cancel()
        _state.update { it.copy(filters = it.filters.copy(query = query)) }
        addRecentSearch(query)
        reload()
    }

    fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.isNotEmpty()) viewModelScope.launch { library.addSearch(q) }
    }

    fun removeRecent(query: String) = viewModelScope.launch { library.removeSearch(query) }

    fun clearRecent() = viewModelScope.launch { library.clearSearches() }

    fun toggleGenre(genre: String) = updateFilters { it.copy(genres = if (genre in it.genres) it.genres - genre else it.genres + genre) }

    fun setStatus(status: StatusFilter) = updateFilters { it.copy(status = status) }

    fun setType(type: TypeFilter) = updateFilters { it.copy(type = type) }

    fun setSort(sort: SortOrder) = updateFilters { it.copy(sort = sort) }

    fun clearFilters() = updateFilters { it.copy(genres = emptySet(), status = StatusFilter.ALL, type = TypeFilter.ALL) }

    fun setCategory(category: ExploreCategory) {
        val before = _state.value.filters.category
        if (before == category) return
        _state.update { it.copy(filters = it.filters.copy(category = category)) }
        if (category == ExploreCategory.NOVEL) ensureNovel()
    }

    fun setAnimeSub(sub: AnimeSub) {
        if (_state.value.animeSub == sub) return
        _state.update { it.copy(animeSub = sub) }
    }

    private fun updateFilters(change: (ExploreFilters) -> ExploreFilters) {
        val before = _state.value.filters
        val after = change(before)
        if (after == before) return
        _state.update { it.copy(filters = after) }
        // Sort, query, type and genre affect the server query; status is filtered client-side.
        if (after.sort != before.sort || after.query != before.query || after.type != before.type || after.genres != before.genres) {
            reload()
        } else {
            refilter(fillPage = true)
        }
    }

    fun reload() {
        loadJob?.cancel()
        feed.clear()
        nextPage = 0
        _state.update { it.copy(results = emptyList(), loading = true, endReached = false, error = null) }
        loadMore()
        searchAnimekompi(_state.value.filters.query)
    }

    /**
     * Animekompi as an additive anime source: search when typing, popular browse when query is empty.
     * Its cards carry portrait covers that match Detail, unlike Kuramanime's landscape list banners.
     */
    private fun searchAnimekompi(query: String) {
        animekompiJob?.cancel()
        val q = query.trim()
        animekompiJob =
            viewModelScope.launch {
                _state.update { it.copy(animekompiLoading = true) }
                val result =
                    try {
                        if (q.length >= 2) {
                            repo.animekompiSearch(q)
                        } else {
                            coroutineScope {
                                (1..3)
                                    .map { page -> async { repo.animekompiBrowse("popular", page).getOrDefault(emptyList()) } }
                                    .awaitAll()
                                    .flatten()
                                    .let { Result.success(it) }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                feed.append(result.getOrDefault(emptyList()).take(if (q.length >= 2) 50 else 60))
                _state.update { it.copy(animekompiLoading = false) }
                refilter(fillPage = false)
            }
    }

    fun loadMore() {
        val s = _state.value
        if (s.endReached || (loadJob?.isActive == true)) return
        loadJob =
            viewModelScope.launch {
                _state.update { it.copy(loadingMore = !it.loading, error = null) }
                val startCount = _state.value.results.size
                // Genre/status filtering can be client-side, so keep fetching until enough new matches show up.
                repeat(MAX_PAGES_PER_BATCH) {
                    val f = _state.value.filters
                    val page =
                        try {
                            repo.explore(nextPage, f.sort, f.query, f.type.apiType, f.genres.sorted().firstOrNull()).getOrThrow()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            _state.update { it.copy(loading = false, loadingMore = false, error = e.friendlyText()) }
                            return@launch
                        }
                    nextPage++
                    feed.append(page)
                    val end = page.size < AnimeApiService.EXPLORE_PAGE_SIZE
                    if (end) _state.update { it.copy(endReached = true) }
                    val matches = refilter(fillPage = false)
                    if (end || matches - startCount >= MIN_BATCH) {
                        _state.update { it.copy(loading = false, loadingMore = false) }
                        return@launch
                    }
                }
                _state.update { it.copy(loading = false, loadingMore = false) }
            }
    }

    private fun refilter(fillPage: Boolean): Int {
        val f = _state.value.filters
        val filtered =
            feed.list.filter { a ->
                matchesGenres(a, f.genres) &&
                    when (f.status) {
                        StatusFilter.ALL -> true
                        StatusFilter.ONGOING -> a.isOngoing
                        StatusFilter.FINISHED -> !a.isOngoing && !a.isUpcoming
                    } &&
                    // Server-filtered pages already match; keyword searches are type-filtered here.
                    f.type.matches(a.type)
            }
        // "Terbaru" has no server support: each page arrives in popular order, so sort the whole list by release
        // date here. Stable, so ties keep the server's ranking.
        val merged = if (f.sort == SortOrder.LATEST) filtered.sortedByDescending { it.airedStart } else filtered
        _state.update { it.copy(results = merged) }
        if (fillPage) {
            if (merged.size < MIN_BATCH && !_state.value.endReached) loadMore()
        }
        return merged.size
    }

    // ------------------------------------------------------------------ novel

    fun onNovelQueryChange(query: String) {
        _state.update { it.copy(novelFilters = it.novelFilters.copy(query = query)) }
        novelDebounce?.cancel()
        novelDebounce =
            viewModelScope.launch {
                delay(if (query.isBlank()) 0L else 400L)
                applyNovel()
            }
    }

    fun submitNovelSearch(query: String = _state.value.novelFilters.query) {
        novelDebounce?.cancel()
        _state.update { it.copy(novelFilters = it.novelFilters.copy(query = query)) }
        addRecentSearch(query)
        applyNovel()
    }

    fun toggleNovelGenre(genre: String) =
        updateNovelFilters {
            it.copy(genres = if (genre in it.genres) it.genres - genre else it.genres + genre)
        }

    fun setNovelStatus(status: String) = updateNovelFilters { it.copy(status = status) }

    fun setNovelFormat(format: String) = updateNovelFilters { it.copy(format = if (it.format == format) "" else format) }

    fun setNovelCountry(country: String) = updateNovelFilters { it.copy(country = if (it.country == country) "" else country) }

    fun setNovelSort(sort: NovelSort) = updateNovelFilters { it.copy(sort = sort) }

    fun clearNovelFilters() = updateNovelFilters { NovelFilters() }

    fun reloadNovel() = loadNovelCatalog(force = true)

    private fun updateNovelFilters(change: (NovelFilters) -> NovelFilters) {
        val before = _state.value.novelFilters
        val after = change(before)
        if (after == before) return
        _state.update { it.copy(novelFilters = after) }
        applyNovel()
    }

    private fun ensureNovel() {
        if (novelCatalogLoaded) {
            applyNovel()
        } else {
            loadNovelCatalog(force = false)
        }
    }

    private fun applyNovel() {
        val catalog = novelCatalog
        if (catalog == null) {
            ensureNovel()
            return
        }
        val results = filterNovel(catalog, _state.value.novelFilters)
        _state.update { it.copy(novelResults = results, novelLoading = false, novelError = null) }
    }

    private fun loadNovelCatalog(force: Boolean) {
        novelJob?.cancel()
        novelJob =
            viewModelScope.launch {
                _state.update { it.copy(novelLoading = true, novelError = null) }
                try {
                    val catalog =
                        if (force) {
                            novelRepository.catalog(forceRefresh = true)
                        } else {
                            novelRepository.cachedCatalog() ?: novelRepository.catalog()
                        }
                    novelCatalog = catalog
                    novelCatalogLoaded = true
                    val genres = dedupeGenreNames(catalog.flatMap { it.genres }).sortedBy { it.lowercase() }
                    val formats =
                        catalog
                            .map { it.format }
                            .filter { it.isNotBlank() }
                            .distinct()
                            .sorted()
                    _state.update { s ->
                        s.copy(
                            novelGenres = genres,
                            novelFormats = formats,
                            novelCatalogSize = catalog.size,
                            novelResults = filterNovel(catalog, s.novelFilters),
                            novelLoading = false,
                            novelError = null,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(novelLoading = false, novelError = e.friendlyText(), novelResults = emptyList()) }
                }
            }
    }

    private fun filterNovel(
        catalog: List<Novel>,
        f: NovelFilters,
    ): List<Novel> {
        val q = f.query.trim()
        val filtered =
            catalog.filter { n ->
                (q.isBlank() || n.title.contains(q, true) || n.author.contains(q, true) || n.genres.any { it.contains(q, true) }) &&
                    (f.genres.isEmpty() || f.genres.all { g -> n.genres.any { cleanGenreName(it).equals(g, ignoreCase = true) } }) &&
                    (f.status.isBlank() || (n.status.ifBlank { n.storyStatus }).equals(f.status, true)) &&
                    (f.format.isBlank() || n.format.equals(f.format, true)) &&
                    (f.country.isBlank() || n.country.equals(f.country, true))
            }
        return when (f.sort) {
            NovelSort.POPULAR -> {
                filtered.sortedByDescending { it.rawViews }
            }

            NovelSort.RATING -> {
                filtered.sortedWith(
                    compareByDescending<Novel> { it.rating ?: 0.0 }.thenByDescending { it.rawViews },
                )
            }

            NovelSort.LATEST -> {
                filtered.sortedWith(
                    compareByDescending<Novel> { it.releaseYear.toIntOrNull() ?: 0 }.thenByDescending { it.rawViews },
                )
            }

            NovelSort.TITLE -> {
                filtered.sortedBy { it.title.lowercase() }
            }
        }
    }

    private companion object {
        const val MIN_BATCH = 18
        const val MAX_PAGES_PER_BATCH = 6
    }
}
