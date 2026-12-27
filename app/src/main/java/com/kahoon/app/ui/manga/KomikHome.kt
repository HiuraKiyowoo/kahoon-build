package com.kahoon.app.ui.manga

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.UpdateRepository
import com.kahoon.app.data.local.MangaFavoriteEntity
import com.kahoon.app.data.local.MangaHistoryEntity
import com.kahoon.app.data.manga.Manga
import com.kahoon.app.data.manga.MangaRelease
import com.kahoon.app.data.manga.MangaRepository
import com.kahoon.app.data.manga.MangaLibrary
import com.kahoon.app.data.manga.MangaStatus
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.PosterRow
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.home.HeroPager
import com.kahoon.app.ui.home.HomeQuickTile
import com.kahoon.app.ui.home.HomeTopBar
import com.kahoon.app.ui.home.HomeUpdates
import com.kahoon.app.ui.home.HomeViewModel
import com.kahoon.app.ui.home.PopularChart
import com.kahoon.app.ui.home.RestoreBanner
import com.kahoon.app.ui.home.StudioSpotlight
import com.kahoon.app.ui.home.TicketRow
import com.kahoon.app.ui.home.UpdateBanner
import com.kahoon.app.ui.home.UpdateSheet
import com.kahoon.app.ui.home.UpdatesSummary
import com.kahoon.app.ui.home.heroBleedHeightDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/** Feed state for the Komik category of Beranda. */
data class KomikHomeState(
    val hero: List<Manga> = emptyList(),
    val trending: List<Manga> = emptyList(),
    val latest: List<Manga> = emptyList(),
    val archive: List<Manga> = emptyList(),
    val continueReading: List<MangaHistoryEntity> = emptyList(),
    val favorites: List<MangaFavoriteEntity> = emptyList(),
    val releases: List<MangaRelease> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
) {
    val favoriteIds: Set<String> by lazy { favorites.mapTo(HashSet()) { it.mangaId } }

    /** Fresh chapters of bookmarked comics, one row per title. */
    val koleksiUpdates: List<MangaRelease> by lazy {
        releases.filter { it.mangaId in favoriteIds }.distinctBy { it.mangaId }
    }

    val updateCount: Int get() = koleksiUpdates.size

    /** New chapter count for the "since last open" summary card. */
    val releaseUpdateCount: Int by lazy { releases.count { it.mangaId in favoriteIds } }

    val catalog: List<Manga> by lazy {
        (hero + trending + latest + archive).filter { it.coverUrl != null }.distinctBy { it.id }
    }

    val catalogById: Map<String, Manga> by lazy { catalog.associateBy { it.id } }

    /** Titles with a chapter released today, matched against the loaded shelf covers. */
    val todayItems: List<Pair<Manga, MangaRelease>> by lazy {
        val start = startOfTodayMillis()
        releases.asSequence()
            .filter { it.publishAt >= start }
            .mapNotNull { release -> catalogById[release.mangaId]?.let { it to release } }
            .distinctBy { it.first.id }
            .take(12)
            .toList()
    }

    /** Ongoing titles from the loaded shelves; the comic analogue of "Sedang Tayang". */
    val seasonItems: List<Manga> by lazy {
        (archive + trending + latest).filter { it.status == MangaStatus.ONGOING }.distinctBy { it.id }.take(12)
    }

    val rekomendasi: List<Manga> by lazy {
        val seen = favoriteIds + continueReading.map { it.mangaId }
        (trending + archive).filter { it.id !in seen }.distinctBy { it.id }.take(12)
    }

    val terpopuler: List<Manga> get() = archive.take(10)

    /** Studio-spotlight analog: the tag with the most titles across the loaded shelves. */
    val pilihanGenre: Pair<String, List<Manga>>? by lazy {
        val all = catalog
        all.flatMap { m -> m.tags.map { it to m } }
            .groupBy({ it.first }, { it.second })
            .maxByOrNull { it.value.size }
            ?.let { (tag, list) -> tag to list.distinctBy { it.id }.take(12) }
    }

    /** Lookup map kartu; sekali per emisi state, bukan tiap baris di-scroll. */
    val continueById: Map<String, MangaHistoryEntity> by lazy { continueReading.associateBy { it.mangaId } }
    val favoriteById: Map<String, MangaFavoriteEntity> by lazy { favorites.associateBy { it.mangaId } }
    val koleksiById: Map<String, MangaRelease> by lazy { koleksiUpdates.associateBy { it.mangaId } }
    val todayById: Map<String, MangaRelease> by lazy { todayItems.associate { it.first.id to it.second } }
    val genreItemsById: Map<String, Manga> by lazy {
        pilihanGenre?.second?.associateBy { it.id } ?: emptyMap()
    }

    /** Hitung semua turunan sekarang; dipanggil di [Dispatchers.Default] oleh ViewModel. */
    fun warmUp(): KomikHomeState = also {
        favoriteIds; koleksiUpdates; updateCount; releaseUpdateCount; catalog; catalogById
        todayItems; seasonItems; rekomendasi; terpopuler; pilihanGenre
        continueById; favoriteById; koleksiById; todayById; genreItemsById
    }
}

private fun startOfTodayMillis(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

class KomikHomeViewModel(private val repo: MangaRepository, private val library: MangaLibrary) : ViewModel() {
    private data class Shelf(
        val hero: List<Manga> = emptyList(),
        val trending: List<Manga> = emptyList(),
        val latest: List<Manga> = emptyList(),
        val archive: List<Manga> = emptyList(),
        val releases: List<MangaRelease> = emptyList(),
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
    )

    private val shelf = MutableStateFlow(Shelf())
    private var started = false

    val state: StateFlow<KomikHomeState> = combine(shelf, library.continueReading, library.favorites) { s, cont, favs ->
        KomikHomeState(
            hero = s.hero,
            trending = s.trending,
            latest = s.latest,
            archive = s.archive,
            continueReading = cont,
            favorites = favs,
            releases = s.releases,
            loading = s.loading,
            refreshing = s.refreshing,
            error = s.error,
        )
    }
        .map { withContext(Dispatchers.Default) { it.warmUp() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KomikHomeState())

    /** Loads once, when the Komik category is first shown. */
    fun start() {
        if (!started) refresh()
    }

    fun refresh() {
        started = true
        shelf.update { it.copy(refreshing = true, loading = it.hero.isEmpty() && it.archive.isEmpty(), error = null) }
        viewModelScope.launch {
            var failure: String? = null
            coroutineScope {
                launch {
                    runCatching { repo.popularIndonesia().items }
                        .onSuccess { list ->
                            shelf.update {
                                it.copy(
                                    hero = list.filter { m -> !m.coverUrl.isNullOrBlank() }.take(8),
                                    trending = list.drop(8).take(12),
                                )
                            }
                        }
                        .onFailure { failure = it.message }
                }
                launch {
                    runCatching { repo.komikuBrowse("modified").items }
                        .onSuccess { list -> shelf.update { it.copy(latest = list) } }
                }
                launch {
                    runCatching { repo.popularKomiku(1).items }
                        .onSuccess { list -> shelf.update { it.copy(archive = list) } }
                }
                launch {
                    runCatching { repo.latestOngoingChapters(40) }
                        .onSuccess { list -> shelf.update { it.copy(releases = list) } }
                }
            }
            shelf.update { it.copy(loading = false, refreshing = false, error = failure) }
        }
    }

    fun toggleFavorite(manga: Manga) {
        viewModelScope.launch { library.setFavorite(manga, manga.id !in state.value.favoriteIds) }
    }
}

/** Beranda category "Komik": same shell and section count as the anime/novel home, comic feed. */
@Suppress("FunctionNaming")
@Composable
fun KomikHomeScreen(
    state: KomikHomeState,
    onMangaClick: (String) -> Unit,
    onRead: (mangaId: String, chapterId: String) -> Unit,
    onToggleFavorite: (Manga) -> Unit,
    onRefresh: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    listState: LazyListState,
    categoryLabel: String? = null,
    onCategoryClick: () -> Unit = {},
    update: UpdateRepository.UpdateInfo? = null,
    install: HomeViewModel.Install = HomeViewModel.Install.Idle,
    onInstallUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    showRestore: Boolean = false,
    onRestore: () -> Unit = {},
    onDismissRestore: () -> Unit = {},
    mangaUpdates: Int = state.releaseUpdateCount,
) {
    val density = LocalDensity.current
    val solidThresholdPx = with(density) {
        (heroBleedHeightDp(density.fontScale, LocalConfiguration.current.screenHeightDp) * 0.55f).dp.toPx()
    }
    val solid by remember(solidThresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > solidThresholdPx }
    }
    val favoriteIds = remember(state.favorites) { state.favoriteIds }
    var showUpdateSheet by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp + LocalNavBarPadding.current),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "komikHero") {
                    val heroById = remember(state.hero) { state.hero.associateBy { it.id } }
                    val heroItems = remember(state.hero) { state.hero.map { it.toPoster() } }
                    if (heroItems.isNotEmpty()) {
                        HeroPager(
                            items = heroItems,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { a -> heroById[a.id]?.let(onToggleFavorite) },
                            onOpen = { a -> onMangaClick(a.id) },
                            actionLabel = stringResource(R.string.manga_detail_start),
                            reading = true,
                        )
                    } else {
                        Spacer(Modifier.statusBarsPadding().height(72.dp))
                    }
                }

                item(key = "komikQuick") {
                    KomikQuickRow(state, onMangaClick, onRead)
                }

                if (update != null) {
                    item(key = "updateBanner") {
                        UpdateBanner(update, onClick = { showUpdateSheet = true }, onDismiss = onDismissUpdate)
                    }
                }

                if (showRestore) {
                    item(key = "restoreBanner") { RestoreBanner(onRestore, onDismissRestore) }
                }

                komikHomeItems(state, onMangaClick, onRead, mangaUpdates)
            }
        }

        HomeTopBar(
            solid = solid,
            syncing = state.refreshing,
            onSearch = onSearch,
            onSettings = onSettings,
            overImage = true,
            categoryLabel = categoryLabel,
            onCategoryClick = onCategoryClick,
        )
    }

    if (showUpdateSheet && update != null) {
        UpdateSheet(update, install, onInstall = onInstallUpdate, onDismiss = { showUpdateSheet = false })
    }
}

@Composable
private fun KomikQuickRow(
    state: KomikHomeState,
    onMangaClick: (String) -> Unit,
    onRead: (mangaId: String, chapterId: String) -> Unit,
) {
    val cont = state.continueReading.firstOrNull()
    val update = state.koleksiUpdates.firstOrNull()
    val fallback = state.hero.firstOrNull()
    if (cont == null && update == null && fallback == null) return
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HomeQuickTile(
            cover = cont?.coverUrl ?: fallback?.coverUrl,
            label = if (cont != null) "LANJUT · ${cont.chapterLabel}" else "MULAI BACA",
            title = cont?.mangaTitle ?: fallback?.title.orEmpty(),
            sub = cont?.let { "${it.page}/${it.pageCount} halaman" } ?: fallback?.type.orEmpty(),
            onClick = {
                if (cont != null) onRead(cont.mangaId, cont.chapterId)
                else fallback?.let { onMangaClick(it.id) }
            },
            modifier = Modifier.weight(1f),
        )
        HomeQuickTile(
            cover = update?.let { r -> state.favorites.firstOrNull { it.mangaId == r.mangaId }?.coverUrl }
                ?: fallback?.coverUrl,
            label = "UPDATE KOLEKSI",
            title = if (state.updateCount > 0) "${state.updateCount} Chapter Baru" else "Belum ada update",
            sub = update?.title ?: "Tandai komik untuk memantau bab baru",
            onClick = {
                if (update != null) onRead(update.mangaId, update.chapterId)
                else fallback?.let { onMangaClick(it.id) }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

fun LazyListScope.komikHomeItems(
    state: KomikHomeState,
    onMangaClick: (String) -> Unit,
    onRead: (mangaId: String, chapterId: String) -> Unit,
    mangaUpdates: Int = state.releaseUpdateCount,
) {
    if (mangaUpdates > 0) {
        item(key = "updatesSummary") { UpdatesSummary(HomeUpdates(manga = mangaUpdates)) }
    }
    if (state.error != null && state.catalog.isEmpty()) {
        item(key = "kError") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 32.dp)) {
                Text(state.error, color = Color.Red)
            }
        }
    }
    if (state.continueReading.isNotEmpty()) {
        val byId = state.continueById
        item(key = "kContinue") {
            KomikSection("Lanjutkan Baca") {
                PosterRow(
                    items = state.continueReading.map { Anime(id = it.mangaId, title = it.mangaTitle, poster = it.coverUrl.orEmpty()) },
                    loading = false,
                    onClick = { a -> byId[a.id]?.let { onRead(it.mangaId, it.chapterId) } ?: onMangaClick(a.id) },
                    origin = "komik-continue",
                    caption = { a -> byId[a.id]?.chapterLabel },
                )
            }
        }
    }
    if (state.koleksiUpdates.isNotEmpty()) {
        val favById = state.favoriteById
        val koleksiById = state.koleksiById
        val updates = state.koleksiUpdates
        item(key = "kUpdates") {
            KomikSection("Update dari Koleksimu") {
                PosterRow(
                    items = updates.mapNotNull { r ->
                        favById[r.mangaId]?.let { f -> Anime(id = f.mangaId, title = f.title, poster = f.coverUrl.orEmpty()) }
                    },
                    loading = false,
                    onClick = { a -> koleksiById[a.id]?.let { onRead(a.id, it.chapterId) } ?: onMangaClick(a.id) },
                    origin = "komik-koleksi",
                    badge = { "Baru" },
                    caption = { a -> koleksiById[a.id]?.chapter },
                )
            }
        }
    }
    if (state.trending.isNotEmpty()) {
        item(key = "kTrending") {
            KomikSection("Sedang Hangat", "Pilihan yang lagi ramai dibaca") {
                TicketRow(state.trending.map { it.toPoster() }) { onMangaClick(it.id) }
            }
        }
    }
    mangaRow("kLatest", "Chapter Terbaru", "Baru diunggah di Komiku", state.latest, "komik-latest", onMangaClick, badge = { "Baru" }, metaInCard = true, loading = state.loading)
    if (state.loading || state.todayItems.isNotEmpty()) {
        val todayById = state.todayById
        item(key = "kToday") {
            KomikSection("Rilis Hari Ini", "Chapter baru hari ini") {
                PosterRow(
                    items = state.todayItems.map { it.first.toPoster() },
                    loading = state.loading,
                    onClick = { a -> onMangaClick(a.id) },
                    origin = "komik-today",
                    badge = { "Baru" },
                    metaInCard = true,
                    caption = { a -> todayById[a.id]?.chapter },
                )
            }
        }
    }
    state.pilihanGenre?.let { (tag, items) ->
        val genreById = state.genreItemsById
        item(key = "kGenreSpotlight") {
            KomikSection("Pilihan Genre", "Genre $tag") {
                StudioSpotlight(
                    items = items.map { it.toPoster() },
                    onClick = { onMangaClick(it.id) },
                    badge = { a -> genreById[a.id]?.type ?: "Komik" },
                    actionLabel = "Baca",
                )
            }
        }
    }
    mangaRow("kRecommendation", "Rekomendasi", "Berdasarkan koleksi dan bacaanmu", state.rekomendasi, "komik-foryou", onMangaClick, metaInCard = true)
    if (state.loading || state.seasonItems.isNotEmpty()) {
        val seasonItems = state.seasonItems
        item(key = "kSeason") {
            KomikSection("Sedang Berjalan", "Komik ongoing pilihan") {
                val statusLabel = mangaStatusLabel()
                val statusById = seasonItems.associateBy { it.id }
                PosterRow(
                    items = seasonItems.map { it.toPoster() },
                    loading = state.loading,
                    onClick = { a -> onMangaClick(a.id) },
                    origin = "komik-airing",
                    metaInCard = true,
                    caption = { a -> statusById[a.id]?.let { statusLabel(it.status) } },
                )
            }
        }
    }
    item(key = "kPopular") {
        KomikSection("Terpopuler", "Sepanjang masa di katalog") {
            val top = state.terpopuler.map { it.toPoster() }
            if (top.isEmpty()) {
                PosterRow(top, state.loading, { a -> onMangaClick(a.id) }, origin = "komik-popular")
            } else {
                PopularChart(top, onClick = { onMangaClick(it.id) }, origin = "komik-popular")
            }
        }
    }
}

private fun LazyListScope.mangaRow(
    key: String,
    title: String,
    subtitle: String? = null,
    items: List<Manga>,
    origin: String,
    onClick: (String) -> Unit,
    badge: ((Manga) -> String?)? = null,
    metaInCard: Boolean = false,
    loading: Boolean = false,
) {
    if (!loading && items.isEmpty()) return
    val byId = items.associateBy { it.id }
    item(key = key) {
        KomikSection(title, subtitle) {
            PosterRow(
                items = items.map { it.toPoster() },
                loading = loading,
                onClick = { a -> onClick(a.id) },
                origin = origin,
                badge = badge?.let { b -> { a: Anime -> byId[a.id]?.let(b) } } ?: { null },
                metaInCard = metaInCard,
            )
        }
    }
}

@Composable
private fun KomikSection(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 24.dp)) {
        SectionHeader(title, subtitle = subtitle)
        Spacer(Modifier.height(12.dp))
        content()
    }
}
