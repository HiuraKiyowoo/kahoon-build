package com.kahoon.app.ui.novel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.novel.Novel
import com.kahoon.app.data.novel.NovelProgress
import com.kahoon.app.data.novel.NovelRepository
import com.kahoon.app.data.novel.NovelUpdate
import com.kahoon.app.data.novel.SOURCE_LITENOVEL
import com.kahoon.app.ui.components.PosterRow
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.home.PopularChart
import com.kahoon.app.ui.home.StudioSpotlight
import com.kahoon.app.ui.home.TicketRow
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Feed state for the Novel category of Beranda (one Home, per-category sections). */
data class NovelHomeState(
    val catalog: List<Novel> = emptyList(),
    val updates: List<NovelUpdate> = emptyList(),
    val weeklySlugs: List<String> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val bookmarks: Set<String> = emptySet(),
    val progress: Map<String, NovelProgress> = emptyMap(),
    val lastOpen: Long? = null,
) {
    // Semua turunan dihitung sekali per state, bukan tiap kartu membacanya lagi saat scroll.
    private val catalogBySlug: Map<String, Novel> by lazy { catalog.associateBy { it.slug } }
    private fun bySlug(slug: String): Novel? = catalogBySlug[slug]

    val heroNovels: List<Novel> by lazy {
        val weekly = weeklySlugs.mapNotNull { bySlug(it) }
        (weekly.ifEmpty { catalog.filter { it.isOngoing } }
            .sortedByDescending { it.rawViews }).distinctBy { it.slug }.take(8)
    }

    /**
     * Rank per source, then blend by percentile inside each source. LiteNovel has no views, so it
     * is scored by bookmarkCount; archtranslation keeps its own metric. Without this, views-based
     * rails are always 100% arch and the 61 LiteNovel titles never surface.
     */
    private fun blendedRank(metric: (Novel) -> Long): List<Novel> =
        catalog.groupBy { it.source }
            .flatMap { (_, list) ->
                val sorted = list.sortedByDescending(metric)
                val span = (sorted.size - 1).coerceAtLeast(1)
                sorted.mapIndexed { index, novel -> novel to (1.0 - index.toDouble() / span) }
            }
            .sortedByDescending { it.second }
            .map { it.first }

    /** Trending this week, blended across sources. */
    val hot: List<Novel> by lazy {
        blendedRank {
            if (it.source == SOURCE_LITENOVEL) it.bookmarkCount else it.weekViews.coerceAtLeast(it.rawViews)
        }.take(12)
    }

    /** Latest chapters from the merged index, one entry per novel. */
    val terbaru: List<NovelUpdate> by lazy { updates.distinctBy { it.novelSlug }.take(15) }

    /** Same index, only LiteNovel entries: archtranslation dominates recency, so give them their own rail. */
    val liteTerbaru: List<NovelUpdate> by lazy {
        updates.filter { it.source == SOURCE_LITENOVEL }.distinctBy { it.novelSlug }.take(12)
    }

    /** Updates in a window, deduped per novel with a new-chapter count. */
    private fun releasesWithin(days: Int): List<Pair<NovelUpdate, Int>> {
        val now = System.currentTimeMillis()
        val cutoff = now - days * 24L * 60L * 60L * 1000L
        val recent = updates.filter { novelInstant(it.releasedAtRaw) in cutoff..now }
        return recent.groupBy { it.novelSlug }.values
            .map { group -> group.first() to group.size }
            .sortedByDescending { novelInstant(it.first.releasedAtRaw) }
            .take(12)
    }

    /**
     * "Rilis Terbaru" widens its window until it has enough titles: 24h is often just two novels,
     * while old entries in the index are months old. 1 = 24 jam, 7/30 = hari.
     */
    private val rilisInfo: Pair<Int, List<Pair<NovelUpdate, Int>>> by lazy {
        for (days in listOf(1, 7, 30)) {
            val items = releasesWithin(days)
            if (items.size >= 6 || days == 30) return@lazy days to items
        }
        30 to emptyList()
    }

    val rilisWindowDays: Int get() = rilisInfo.first
    val rilisTerbaru: List<Pair<NovelUpdate, Int>> get() = rilisInfo.second

    /** LiteNovel has no views; bookmarkCount is its only popularity signal. */
    val pilihanLite: List<Novel> by lazy {
        catalog.filter { it.source == SOURCE_LITENOVEL }
            .sortedWith(compareByDescending<Novel> { it.bookmarkCount }.thenByDescending { it.rating })
            .take(12)
    }

    val berjalan: List<Novel> by lazy { catalog.filter { it.isOngoing }.sortedByDescending { it.rawViews }.take(12) }

    val populer: List<Novel> by lazy {
        blendedRank { if (it.source == SOURCE_LITENOVEL) it.bookmarkCount else it.rawViews }.take(10)
    }

    /** Bookmarked novels with fresh chapters, newest first. */
    val koleksi: List<NovelUpdate> by lazy {
        updates.filter { it.novelSlug in bookmarks }.distinctBy { it.novelSlug }.take(12)
    }

    /** New chapters in bookmarked novels since the previous Beranda visit. */
    val updateCount: Int by lazy {
        val last = lastOpen ?: return@lazy 0
        updates.count { it.novelSlug in bookmarks && novelInstant(it.releasedAtRaw) > last }
    }

    /** Genre-taste picks from bookmarks + reading progress; popularity fallback for new users. */
    val rekomendasi: List<Novel> by lazy {
        val taste = mutableMapOf<String, Int>()
        (bookmarks.mapNotNull { bySlug(it) } + progress.keys.mapNotNull { bySlug(it) })
            .forEach { n -> n.genres.forEach { g -> taste[g.lowercase()] = (taste[g.lowercase()] ?: 0) + 1 } }
        if (taste.isEmpty()) return@lazy populer
        val seen = bookmarks + progress.keys
        catalog.filter { it.slug !in seen }
            .sortedWith(
                compareByDescending<Novel> { n -> n.genres.sumOf { taste[it.lowercase()] ?: 0 } }
                    .thenByDescending { it.rawViews },
            )
            .take(10)
    }

    /** Continue-reading entries, newest activity first. */
    val continueItems: List<Pair<Novel, NovelProgress>> by lazy {
        progress.entries.sortedByDescending { it.value.updatedAt }
            .mapNotNull { (slug, p) -> bySlug(slug)?.let { it to p } }
            .take(15)
    }
}

class NovelHomeViewModel(
    private val repo: NovelRepository,
    private val settings: SettingsStore,
) : ViewModel() {
    private val catalog = MutableStateFlow<List<Novel>>(emptyList())
    private val updates = MutableStateFlow<List<NovelUpdate>>(emptyList())
    private val weekly = MutableStateFlow<List<String>>(emptyList())
    private val loading = MutableStateFlow(true)
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val lastOpen = MutableStateFlow<Long?>(null)
    private var started = false

    init {
        viewModelScope.launch { lastOpen.value = settings.lastHomeOpen() }
    }

    val state: StateFlow<NovelHomeState> = combine(
        combine(catalog, updates, ::Pair),
        combine(weekly, error, ::Pair),
        combine(
            combine(loading, refreshing, ::Pair),
            combine(settings.novelBookmarks, settings.novelProgress, ::Pair),
            ::Pair,
        ),
        lastOpen,
    ) { catUpd, weeklyErr, loadBookmark, last ->
        NovelHomeState(
            catalog = catUpd.first,
            updates = catUpd.second,
            weeklySlugs = weeklyErr.first,
            loading = loadBookmark.first.first,
            refreshing = loadBookmark.first.second,
            error = weeklyErr.second,
            bookmarks = loadBookmark.second.first,
            progress = loadBookmark.second.second,
            lastOpen = last,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovelHomeState())

    fun start() {
        if (!started) refresh()
    }

    fun refresh() {
        if (refreshing.value) return
        started = true
        refreshing.value = true
        if (catalog.value.isEmpty()) loading.value = true
        viewModelScope.launch {
            // Cache-first seperti Beranda Anime: gambar dari disk dulu, jaringan menyusul di belakang.
            if (catalog.value.isEmpty()) {
                repo.cachedCatalog()?.let { catalog.value = it }
                repo.cachedLatest()?.let { updates.value = it }
                repo.cachedWeeklySlugs()?.let { weekly.value = it }
                if (catalog.value.isNotEmpty()) {
                    loading.value = false
                    error.value = null
                }
            }
            try {
                coroutineScope {
                    val c = async { repo.catalog(forceRefresh = true) }
                    val u = async { repo.latest(forceRefresh = true) }
                    val w = async { repo.weeklySlugs(forceRefresh = true) }
                    catalog.value = c.await()
                    updates.value = u.await()
                    weekly.value = w.await()
                }
                error.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (catalog.value.isEmpty()) {
                    error.value = "Gagal memuat novel. Tarik untuk coba lagi."
                }
            } finally {
                loading.value = false
                refreshing.value = false
            }
        }
    }

    fun toggleBookmark(slug: String) {
        viewModelScope.launch { settings.toggleNovelBookmark(slug) }
    }
}

/** Novel poster adapters: reuse the anime home components (poster rails, hero, tickets, chart). */
fun Novel.toPosterAnime(): Anime = Anime(
    id = id,
    title = title,
    synopsis = synopsis,
    poster = coverUrl,
    cover = coverUrl,
    type = format,
    year = releaseYear,
    status = status.uppercase(),
    views = rawViews,
    favorites = bookmarkCount,
    studio = author,
    genres = genres,
)

fun novelSlugOf(animeId: String): String = animeId.removePrefix("nv:")

fun novelInstant(raw: String): Long {
    if (raw.isBlank()) return 0L
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
    )
    for (pattern in patterns) {
        val format = SimpleDateFormat(pattern, Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        format.isLenient = false
        runCatching { return format.parse(raw)?.time ?: 0L }
    }
    return 0L
}

fun novelRelTime(raw: String): String {
    val t = novelInstant(raw)
    if (t <= 0L) return ""
    val delta = System.currentTimeMillis() - t
    val minutes = delta / 60_000
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        minutes < 60 * 24 -> "${minutes / 60} jam lalu"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} hari lalu"
        else -> "${minutes / (60 * 24 * 7)} mgg lalu"
    }
}

fun novelCompactViews(v: Long): String = when {
    v >= 1_000_000 -> trimZero(v / 1_000_000.0) + " jt"
    v >= 1_000 -> trimZero(v / 1_000.0) + " rb"
    else -> v.toString()
}

private fun trimZero(v: Double): String {
    val s = String.format(java.util.Locale.US, "%.1f", v)
    return (if (s.endsWith(".0")) s.dropLast(2) else s).replace('.', ',')
}

/** Novel shelves of the shared Beranda list (mirrors mangaHomeItems for the comic category). */
fun LazyListScope.novelHomeItems(
    state: NovelHomeState,
    onNovelClick: (slug: String) -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
    onRefresh: () -> Unit,
) {
    // Satu lookup map per komposisi; sebelumnya tiap kartu memindai seluruh katalog (264 item).
    val catalogBySlug = state.catalog.associateBy { it.slug }
    val koleksiBySlug = state.koleksi.associateBy { it.novelSlug }
    val terbaruBySlug = state.terbaru.associateBy { it.novelSlug }
    val liteTerbaruBySlug = state.liteTerbaru.associateBy { it.novelSlug }
    val rilisBySlug = state.rilisTerbaru.associate { it.first.novelSlug to it }
    if (state.error != null && state.catalog.isEmpty()) {
        item(key = "novelError") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 32.dp)) {
                Text(state.error, color = androidx.compose.ui.graphics.Color.Red)
            }
        }
        return
    }

    if (state.continueItems.isNotEmpty()) {
        item(key = "novelContinue") {
            NovelSection("Lanjutkan Baca") {
                PosterRow(
                    state.continueItems.map { it.first.toPosterAnime() },
                    loading = false,
                    onClick = { a ->
                        val slug = novelSlugOf(a.id)
                        val p = state.progress[slug]
                        if (p != null && p.chapterSlug.isNotBlank()) onRead(slug, p.chapterSlug) else onNovelClick(slug)
                    },
                    origin = "novel-continue",
                    caption = { a -> state.progress[novelSlugOf(a.id)]?.chapterLabel },
                )
            }
        }
    }

    if (state.koleksi.isNotEmpty()) {
        item(key = "novelKoleksi") {
            NovelSection("Update dari Koleksimu") {
                PosterRow(
                    state.koleksi.mapNotNull { u -> catalogBySlug[u.novelSlug]?.toPosterAnime() },
                    loading = false,
                    onClick = { onNovelClick(novelSlugOf(it.id)) },
                    origin = "novel-koleksi",
                    badge = { "Baru" },
                    caption = { a ->
                        koleksiBySlug[novelSlugOf(a.id)]
                            ?.let { listOf(it.chapterTitle, novelRelTime(it.releasedAtRaw)).filter { s -> s.isNotBlank() }.joinToString(" · ") }
                    },
                )
            }
        }
    }

    item(key = "novelHot") {
        NovelSection("Sedang Hangat", "Pilihan yang lagi ramai dibaca") {
            TicketRow(state.hot.map { it.toPosterAnime() }) { onNovelClick(novelSlugOf(it.id)) }
        }
    }

    item(key = "novelTerbaru") {
        NovelSection("Chapter Terbaru") {
            PosterRow(
                state.terbaru.mapNotNull { u -> catalogBySlug[u.novelSlug]?.toPosterAnime() },
                state.loading,
                onClick = { onNovelClick(novelSlugOf(it.id)) },
                origin = "novel-latest",
                isNew = { true },
                metaInCard = true,
                caption = { a ->
                    terbaruBySlug[novelSlugOf(a.id)]
                        ?.let { listOf(it.chapterTitle, novelRelTime(it.releasedAtRaw)).filter { s -> s.isNotBlank() }.joinToString(" · ") }
                },
            )
        }
    }

    if (state.liteTerbaru.isNotEmpty()) {
        item(key = "novelLiteTerbaru") {
            NovelSection("Terbaru dari LiteNovel", "Sumber kedua katalog") {
                PosterRow(
                    state.liteTerbaru.mapNotNull { u -> catalogBySlug[u.novelSlug]?.toPosterAnime() },
                    loading = false,
                    onClick = { onNovelClick(novelSlugOf(it.id)) },
                    origin = "novel-lite-latest",
                    badge = { "LiteNovel" },
                    caption = { a ->
                        liteTerbaruBySlug[novelSlugOf(a.id)]
                            ?.let { listOf(it.chapterTitle, novelRelTime(it.releasedAtRaw)).filter { s -> s.isNotBlank() }.joinToString(" · ") }
                    },
                )
            }
        }
    }

    if (state.rilisTerbaru.isNotEmpty()) {
        item(key = "novelRilisTerbaru") {
            NovelSection(
                "Rilis Terbaru",
                "${if (state.rilisWindowDays == 1) "24 jam terakhir" else "${state.rilisWindowDays} hari terakhir"} · " +
                    "${state.rilisTerbaru.sumOf { it.second }} bab dari ${state.rilisTerbaru.size} novel",
            ) {
                PosterRow(
                    state.rilisTerbaru.mapNotNull { (u, _) -> catalogBySlug[u.novelSlug]?.toPosterAnime() },
                    loading = false,
                    onClick = { onNovelClick(novelSlugOf(it.id)) },
                    origin = "novel-latest-window",
                    badge = { a ->
                        rilisBySlug[novelSlugOf(a.id)]
                            ?.let { if (it.second > 1) "+${it.second} bab" else "Baru" }
                    },
                    caption = { a ->
                        rilisBySlug[novelSlugOf(a.id)]
                            ?.let { novelRelTime(it.first.releasedAtRaw) }
                    },
                )
            }
        }
    }

    // Penerjemah Pilihan menyusul setelah repo men-generate translators.json (butuh ekstrak detail).
    item(key = "novelRekomendasi") {
        NovelSection("Rekomendasi", "Berdasarkan koleksi dan bacaanmu") {
            PosterRow(
                state.rekomendasi.map { it.toPosterAnime() },
                state.loading,
                onClick = { onNovelClick(novelSlugOf(it.id)) },
                origin = "novel-foryou",
                metaInCard = true,
            )
        }
    }

    if (state.pilihanLite.isNotEmpty()) {
        item(key = "novelPilihanLite") {
            NovelSection("Pilihan LiteNovel", "Terpopuler di LiteNovel · berdasarkan bookmark") {
                StudioSpotlight(
                    items = state.pilihanLite.map { it.toPosterAnime() },
                    onClick = { onNovelClick(novelSlugOf(it.id)) },
                    badge = { a ->
                        state.pilihanLite.firstOrNull { it.slug == novelSlugOf(a.id) }
                            ?.let { "${it.bookmarkCount} bookmark" } ?: ""
                    },
                    actionLabel = "Baca",
                )
            }
        }
    }

    item(key = "novelBerjalan") {
        NovelSection("Sedang Berjalan", "Novel ongoing · paling banyak dibaca") {
            PosterRow(
                state.berjalan.map { it.toPosterAnime() },
                loading = false,
                onClick = { onNovelClick(novelSlugOf(it.id)) },
                origin = "novel-airing",
                metaInCard = true,
                caption = { "${novelCompactViews(it.views)} views" },
            )
        }
    }

    item(key = "novelPopuler") {
        NovelSection("Terpopuler", "Sepanjang masa di katalog") {
            PopularChart(
                state.populer.map { it.toPosterAnime() }.take(10),
                onClick = { onNovelClick(novelSlugOf(it.id)) },
                origin = "novel-popular",
            )
        }
    }
}

@Composable
private fun NovelSection(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 24.dp)) {
        SectionHeader(title, subtitle = subtitle)
        Spacer(Modifier.height(12.dp))
        content()
    }
}
