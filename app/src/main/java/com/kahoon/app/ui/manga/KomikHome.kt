package com.kahoon.app.ui.manga

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.kahoon.app.data.Anime
import com.kahoon.app.data.local.MangaFavoriteEntity
import com.kahoon.app.data.local.MangaHistoryEntity
import com.kahoon.app.data.manga.Manga
import com.kahoon.app.data.manga.MangaOrder
import com.kahoon.app.data.manga.MangaRelease
import com.kahoon.app.data.manga.MangaRepository
import com.kahoon.app.data.manga.MangaLibrary
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.PosterRow
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.home.HeroPager
import com.kahoon.app.ui.home.HomeTopBar
import com.kahoon.app.ui.home.PopularChart
import com.kahoon.app.ui.home.StudioSpotlight
import com.kahoon.app.ui.home.TicketRow
import com.kahoon.app.ui.home.heroBleedHeightDp
import kotlinx.coroutines.CancellationException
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

/** Feed state for the Komik category of Beranda. */
data class KomikHomeState(
    val hero: List<Manga> = emptyList(),
    val trending: List<Manga> = emptyList(),
    val latest: List<Manga> = emptyList(),
    val fresh: List<Manga> = emptyList(),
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

    val rekomendasi: List<Manga> by lazy {
        val seen = favoriteIds + continueReading.map { it.mangaId }
        (trending + archive).filter { it.id !in seen }.distinctBy { it.id }.take(12)
    }

    val terpopuler: List<Manga> get() = archive.take(10)

    /** Studio-spotlight analog: the tag with the most titles across the loaded shelves. */
    val pilihanGenre: Pair<String, List<Manga>>? by lazy {
        val all = (archive + trending + latest + fresh).distinctBy { it.id }
        all.flatMap { m -> m.tags.map { it to m } }
            .groupBy({ it.first }, { it.second })
            .maxByOrNull { it.value.size }
            ?.let { (tag, list) -> tag to list.distinctBy { it.id }.take(12) }
    }

    /** Lookup map kartu; sekali per emisi state, bukan tiap baris di-scroll. */
    val continueById: Map<String, MangaHistoryEntity> by lazy { continueReading.associateBy { it.mangaId } }
    val favoriteById: Map<String, MangaFavoriteEntity> by lazy { favorites.associateBy { it.mangaId } }
    val koleksiById: Map<String, MangaRelease> by lazy { koleksiUpdates.associateBy { it.mangaId } }
    val genreItemsById: Map<String, Manga> by lazy {
        pilihanGenre?.second?.associateBy { it.id } ?: emptyMap()
    }

    /** Hitung semua turunan sekarang; dipanggil di [Dispatchers.Default] oleh ViewModel. */
    fun warmUp(): KomikHomeState = also {
        favoriteIds; koleksiUpdates; updateCount; rekomendasi; terpopuler; pilihanGenre
        continueById; favoriteById; koleksiById; genreItemsById
    }
}

class KomikHomeViewModel(private val repo: MangaRepository, private val library: MangaLibrary) : ViewModel() {
    private data class Shelf(
        val hero: List<Manga> = emptyList(),
        val trending: List<Manga> = emptyList(),
        val latest: List<Manga> = emptyList(),
        val fresh: List<Manga> = emptyList(),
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
            fresh = s.fresh,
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
                    runCatching { repo.browse(MangaOrder.POPULAR).items }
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
                    runCatching { repo.komikuBrowse("date").items }
                        .onSuccess { list -> shelf.update { it.copy(fresh = list) } }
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

/** Beranda category "Komik": same shell as the anime/novel home, comic feed. */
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
) {
    val density = LocalDensity.current
    val solidThresholdPx = with(density) {
        (heroBleedHeightDp(density.fontScale, LocalConfiguration.current.screenHeightDp) * 0.55f).dp.toPx()
    }
    val solid by remember(solidThresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > solidThresholdPx }
    }
    val favoriteIds = remember(state.favorites) { state.favoriteIds }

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
                        )
                    } else {
                        Spacer(Modifier.statusBarsPadding().height(72.dp))
                    }
                }

                item(key = "komikQuick") {
                    KomikQuickRow(state, onMangaClick, onRead)
                }

                komikHomeItems(state, onMangaClick, onRead)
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
        QuickTile(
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
        QuickTile(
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

@Composable
private fun QuickTile(
    cover: String?,
    label: String,
    title: String,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.height(76.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        if (!cover.isNullOrBlank()) {
            AsyncImage(cover, null, Modifier.width(58.dp).height(76.dp), contentScale = ContentScale.Crop)
            Box(
                Modifier.width(74.dp).height(76.dp).background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, MaterialTheme.colorScheme.surfaceContainer),
                    ),
                ),
            )
        }
        Column(Modifier.padding(start = if (cover.isNullOrBlank()) 14.dp else 62.dp, end = 10.dp, top = 12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

fun LazyListScope.komikHomeItems(
    state: KomikHomeState,
    onMangaClick: (String) -> Unit,
    onRead: (mangaId: String, chapterId: String) -> Unit,
) {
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
    item(key = "kTrending") {
        KomikSection("Sedang Hangat", "Pilihan yang lagi ramai dibaca") {
            TicketRow(state.trending.map { it.toPoster() }) { onMangaClick(it.id) }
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
    mangaRow("kLatest", "Chapter Terbaru", "Baru diunggah di Komiku", state.latest, "komik-latest", onMangaClick, badge = { "Baru" }, metaInCard = true)
    mangaRow("kFresh", "Baru Masuk Katalog", "Judul baru di katalog Komiku", state.fresh, "komik-fresh", onMangaClick)
    mangaRow("kArchive", "Arsip Populer", "Arsip lengkap Komiku", state.archive, "komik-archive", onMangaClick)
    mangaRow("kRecommendation", "Rekomendasi", "Berdasarkan koleksi dan bacaanmu", state.rekomendasi, "komik-foryou", onMangaClick, metaInCard = true)
    if (state.terpopuler.isNotEmpty()) {
        item(key = "kPopular") {
            KomikSection("Terpopuler", "Sepanjang masa di katalog") {
                PopularChart(state.terpopuler.map { it.toPoster() }, onClick = { onMangaClick(it.id) }, origin = "komik-popular")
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
) {
    if (items.isEmpty()) return
    val byId = items.associateBy { it.id }
    item(key = key) {
        KomikSection(title, subtitle) {
            PosterRow(
                items = items.map { it.toPoster() },
                loading = false,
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
