package com.kahoon.app.ui.explore

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kahoon.app.KahoonApp
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.Episode
import com.kahoon.app.data.MATURE_ANIME_GENRES
import com.kahoon.app.data.SortOrder
import com.kahoon.app.data.TypeFilter
import com.kahoon.app.data.manga.Manga
import com.kahoon.app.data.source.SourceEpisode
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.data.source.SourceItem
import com.kahoon.app.data.source.SourcePack
import com.kahoon.app.data.source.SourceRegistry
import com.kahoon.app.ui.components.CoachMarks
import com.kahoon.app.ui.components.CoachStep
import com.kahoon.app.ui.components.CoachTargets
import com.kahoon.app.ui.components.ErrorState
import com.kahoon.app.ui.components.GenreChip
import com.kahoon.app.ui.components.GenreSheet
import com.kahoon.app.ui.components.LocalCoachTargets
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.MessageState
import com.kahoon.app.ui.components.PosterCard
import com.kahoon.app.ui.components.PosterSkeleton
import com.kahoon.app.ui.components.TagChip
import com.kahoon.app.ui.components.coachTarget
import com.kahoon.app.ui.components.rememberTour
import com.kahoon.app.ui.manga.MangaExploreViewModel
import com.kahoon.app.ui.manga.MangaFilterBar
import com.kahoon.app.ui.manga.MangaResultsGrid
import com.kahoon.app.ui.manga.mangaStatusLabel
import com.kahoon.app.ui.motion.Motion
import com.kahoon.app.ui.motion.OpenAnime
import com.kahoon.app.ui.motion.rememberStaggerState
import com.kahoon.app.ui.motion.staggerIn
import com.kahoon.app.ui.navigation.HideNavChrome
import com.kahoon.app.ui.novel.toPosterAnime
import com.kahoon.app.ui.source.Play
import com.kahoon.app.ui.source.SourceDetailScreen
import com.kahoon.app.ui.source.SourcePlayer
import com.kahoon.app.ui.source.keVarian
import com.kahoon.app.util.kahoonViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val GeneralAnimeGenres =
    listOf(
        "Action",
        "Adventure",
        "Comedy",
        "Drama",
        "Fantasy",
        "Isekai",
        "Romance",
        "School",
        "Slice of Life",
        "Supernatural",
        "Mystery",
        "Psychological",
        "Sci-Fi",
        "Mecha",
        "Sports",
        "Magic",
        "Super Power",
        "Martial Arts",
        "Historical",
        "Military",
        "Seinen",
        "Shounen",
        "Shoujo",
        "Harem",
        "Horror",
        "Thriller",
        "Game",
        "Parody",
        "Demons",
    )

fun availableAnimeGenres(matureContent: Boolean): List<String> = if (matureContent) GeneralAnimeGenres + MATURE_ANIME_GENRES else GeneralAnimeGenres

@Composable
fun ExploreRoute(
    focusSearch: Boolean,
    onAnimeClick: OpenAnime,
    onMangaClick: (String) -> Unit,
    onNovelClick: (String) -> Unit,
) {
    val vm: ExploreViewModel =
        kahoonViewModel { c, h ->
            ExploreViewModel(c.animeRepository, c.libraryRepository, c.novelRepository, c.settingsStore, h)
        }
    val mangaVm: MangaExploreViewModel = kahoonViewModel { c, _ -> MangaExploreViewModel(c.mangaRepository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val mangaState by mangaVm.state.collectAsStateWithLifecycle()
    val recent by vm.recentSearches.collectAsStateWithLifecycle()
    val matureContent by vm.matureContent.collectAsStateWithLifecycle()

    // Sumber Hentai memakai gerbang paket sumber, bukan API Anime/Manga.
    val konteks = LocalContext.current
    val registry = remember { SourceRegistry(konteks) }
    val packSumber = remember(registry) { registry.pack("hentaicop") }
    val gerbang = remember(packSumber?.id) { packSumber?.let { registry.gerbang(it) } }

    ExploreScreen(
        state,
        mangaState,
        recent,
        matureContent,
        focusSearch,
        vm,
        mangaVm,
        onAnimeClick,
        onMangaClick,
        onNovelClick,
        gerbang = gerbang,
        packSumber = packSumber,
    )
}

@Suppress("FunctionNaming")
@Composable
private fun ExploreScreen(
    state: ExploreUiState,
    mangaState: com.kahoon.app.ui.manga.MangaExploreState,
    recent: List<String>,
    matureContent: Boolean,
    focusSearch: Boolean,
    vm: ExploreViewModel,
    mangaVm: MangaExploreViewModel,
    onAnimeClick: OpenAnime,
    onMangaClick: (String) -> Unit,
    onNovelClick: (String) -> Unit,
    gerbang: SourceGateway? = null,
    packSumber: SourcePack? = null,
) {
    val konteks = LocalContext.current
    val category = state.filters.category.takeIf { it != ExploreCategory.ALL } ?: ExploreCategory.ANIME
    val activeHentai = category == ExploreCategory.ANIME && state.animeSub == AnimeSub.HENTAI
    val hentai = remember { HentaiExploreState() }

    val activeQuery =
        when {
            category == ExploreCategory.KOMIK -> mangaState.query
            category == ExploreCategory.NOVEL -> state.novelFilters.query
            activeHentai -> hentai.query
            else -> state.filters.query
        }
    val onQueryChange: (String) -> Unit = { value ->
        when {
            category == ExploreCategory.KOMIK -> mangaVm.onQueryChange(value)
            category == ExploreCategory.NOVEL -> vm.onNovelQueryChange(value)
            activeHentai -> hentai.query = value
            else -> vm.onQueryChange(value)
        }
    }

    LaunchedEffect(category) {
        if (category == ExploreCategory.KOMIK) mangaVm.start()
    }
    // Query Hentai di-debounce supaya tidak memanggil /search tiap ketukan.
    LaunchedEffect(hentai.query) {
        delay(if (hentai.query.isBlank()) 0L else 400L)
        hentai.appliedQuery = hentai.query
    }
    LaunchedEffect(gerbang, activeHentai) {
        if (activeHentai && gerbang != null && !hentai.genresLoaded) {
            hentai.genres = withContext(Dispatchers.IO) { runCatching { gerbang.genres() }.getOrDefault(emptyList()) }
            hentai.genresLoaded = true
        }
    }
    val hentaiKey = hentai.filterKey
    LaunchedEffect(activeHentai, gerbang, hentaiKey, hentai.retryToken) {
        if (!activeHentai || gerbang == null) return@LaunchedEffect
        if (hentai.loadedKey == hentaiKey && hentai.loadedRetry == hentai.retryToken) return@LaunchedEffect
        hentai.items = emptyList()
        hentai.page = 1
        hentai.endReached = false
        hentai.error = null
        loadHentaiPage(hentai, gerbang, 1, append = false)
        hentai.loadedKey = hentaiKey
        hentai.loadedRetry = hentai.retryToken
    }

    // Detail + pemutar Hentai (overlay di dalam tab Jelajah).
    val library = remember { (konteks.applicationContext as KahoonApp).container.libraryRepository }
    var sumberSlug by remember { mutableStateOf<String?>(null) }
    var sumberAwal by remember { mutableStateOf<SourceItem?>(null) }
    var putarSumber by remember { mutableStateOf<Play?>(null) }
    HideNavChrome(putarSumber != null || sumberSlug != null)
    val scopeSumber = rememberCoroutineScope()

    val mulaiPutar: (SourceEpisode, String, String, String) -> Unit = { ep, judul, poster, slugSeri ->
        val g = gerbang
        val pack = packSumber
        val kunci = ep.id.ifBlank { ep.slug }
        if (g != null && pack != null && kunci.isNotBlank()) {
            scopeSumber.launch {
                val hasil =
                    withContext(Dispatchers.IO) {
                        val seriId = "src:${pack.id}:$slugSeri"
                        val pb = runCatching { g.playback(kunci) }.getOrNull()
                        if (pb != null && pb.servers.isNotEmpty()) {
                            val varian = pb.keVarian()
                            val utama = varian.firstOrNull() ?: pb.servers.first()
                            Play(
                                utama.url,
                                g.streamHeaders() + utama.headers,
                                judul = judul,
                                episodeId = kunci,
                                episodeLabel = ep.label,
                                seriId = seriId,
                                seriJudul = judul,
                                poster = poster,
                                serverLabel =
                                    utama.sourceName.ifBlank { utama.name }.ifBlank {
                                        utama.url.substringAfter("://", utama.url).substringBefore('/')
                                    },
                                varian = varian,
                                lanjutMs = pb.resumeMs,
                                prevId = pb.prevId,
                                nextId = pb.nextId,
                                daftarEp = pb.episodes,
                            )
                        } else {
                            val stream = runCatching { g.streamUrl(kunci) }.getOrNull()
                            if (stream != null) {
                                Play(
                                    stream.first,
                                    stream.second,
                                    judul = judul,
                                    episodeId = kunci,
                                    episodeLabel = ep.label,
                                    seriId = seriId,
                                    seriJudul = judul,
                                    poster = poster,
                                    serverLabel = stream.first.substringAfter("://", stream.first).substringBefore('/'),
                                )
                            } else {
                                Play(
                                    url = null,
                                    web = runCatching { g.playPage(kunci) }.getOrNull(),
                                    judul = judul,
                                    catatan = g.pesanGagal,
                                    episodeId = kunci,
                                    episodeLabel = ep.label,
                                    seriId = seriId,
                                    seriJudul = judul,
                                    poster = poster,
                                )
                            }
                        }
                    }
                putarSumber = hasil
            }
        }
    }
    val putarSumberEp: (SourceEpisode, String, String) -> Unit = { ep, judul, poster ->
        mulaiPutar(ep, judul, poster, sumberSlug.orEmpty())
    }
    val pindahSumber: (String) -> Unit = { id ->
        val sekarang = putarSumber
        val pack = packSumber
        if (sekarang != null && pack != null) {
            val label = sekarang.daftarEp.firstOrNull { it.first == id }?.second ?: sekarang.episodeLabel
            mulaiPutar(
                SourceEpisode(id = id, slug = id, label = label),
                sekarang.seriJudul.ifBlank { sekarang.judul },
                sekarang.poster,
                sekarang.seriId.removePrefix("src:${pack.id}:"),
            )
        }
    }
    val bukaSumber: (SourceItem) -> Unit = { item ->
        sumberAwal = item
        sumberSlug = item.id.ifBlank { item.slug }
    }

    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    LaunchedEffect(focusSearch) { if (focusSearch) focusRequester.requestFocus() }

    val showRecent = searchFocused && activeQuery.isBlank() && recent.isNotEmpty()
    // Header (judul, pencarian, pill kategori, filter) ikut tergulir ke atas dan kembali saat scroll naik.
    var headerPx by remember { mutableIntStateOf(0) }
    var headerOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.filters, state.novelFilters, mangaState.query, hentai.filterKey, category, state.animeSub, showRecent, searchFocused) {
        headerOffset = 0f
    }
    val pinned by rememberUpdatedState(showRecent)
    val collapse =
        remember {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (!pinned) headerOffset = headerOffsetAfterScroll(headerOffset, consumed.y, headerPx.toFloat())
                    return Offset.Zero
                }
            }
        }
    val headerDp = with(LocalDensity.current) { headerPx.toDp() }

    val submitActive: () -> Unit = {
        when {
            category == ExploreCategory.KOMIK -> {
                vm.addRecentSearch(mangaState.query)
                focusManager.clearFocus()
            }

            category == ExploreCategory.NOVEL -> {
                vm.submitNovelSearch()
                focusManager.clearFocus()
            }

            activeHentai -> {
                hentai.appliedQuery = hentai.query
                vm.addRecentSearch(hentai.query)
                focusManager.clearFocus()
            }

            else -> {
                vm.submitSearch()
                focusManager.clearFocus()
            }
        }
    }
    val pickRecent: (String) -> Unit = { q ->
        when {
            category == ExploreCategory.KOMIK -> {
                mangaVm.onQueryChange(q)
            }

            category == ExploreCategory.NOVEL -> {
                vm.submitNovelSearch(q)
            }

            activeHentai -> {
                hentai.query = q
                hentai.appliedQuery = q
            }

            else -> {
                vm.submitSearch(q)
            }
        }
        focusManager.clearFocus()
    }

    val tourTargets = remember { CoachTargets() }
    val exploreTour = rememberTour("explore")
    val tourSteps =
        listOf(
            CoachStep("explore-search", stringResource(R.string.tour_explore_search_title), stringResource(R.string.tour_explore_search_text)),
            CoachStep("explore-filter", stringResource(R.string.tour_explore_filter_title), stringResource(R.string.tour_explore_filter_text)),
            CoachStep("explore-random", stringResource(R.string.tour_explore_random_title), stringResource(R.string.tour_explore_random_text)),
        )
    val placeholder =
        when {
            category == ExploreCategory.KOMIK -> "Cari komik"
            category == ExploreCategory.NOVEL -> "Cari novel"
            activeHentai -> "Cari hentai"
            else -> "Cari anime"
        }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clipToBounds()
            .nestedScroll(collapse),
    ) {
        CompositionLocalProvider(LocalCoachTargets provides tourTargets) {
            if (showRecent) {
                RecentSearches(
                    recent,
                    topPad = headerDp,
                    onPick = pickRecent,
                    onRemove = { vm.removeRecent(it) },
                    onClear = { vm.clearRecent() },
                )
            } else {
                when {
                    category == ExploreCategory.NOVEL -> {
                        NovelResultsGrid(state, vm, onNovelClick, topPad = headerDp)
                    }

                    category == ExploreCategory.KOMIK -> {
                        MangaResultsGrid(mangaState, mangaVm, onMangaClick, topPad = headerDp)
                    }

                    activeHentai -> {
                        HentaiResultsGrid(hentai, gerbang, topPad = headerDp, onOpen = bukaSumber)
                    }

                    else -> {
                        AnimeResultsGrid(
                            state,
                            vm,
                            onAnimeClick,
                            topPad = headerDp,
                        )
                    }
                }
            }
            Column(
                Modifier
                    .offset { IntOffset(0, headerOffset.roundToInt()) }
                    .background(MaterialTheme.colorScheme.background)
                    .onSizeChanged { headerPx = it.height },
            ) {
                Text(
                    stringResource(R.string.common_tab_explore),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 12.dp),
                )
                TextField(
                    value = activeQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(placeholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (activeQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.browse_clear)) }
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors =
                        TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitActive() }),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .coachTarget("explore-search")
                            .focusRequester(focusRequester)
                            .onFocusChanged { searchFocused = it.isFocused },
                )

                Spacer(Modifier.height(12.dp))
                CategoryPill(
                    options = listOf("ANIME", "NOVEL", "KOMIK"),
                    selectedIndex =
                        when (category) {
                            ExploreCategory.NOVEL -> 1
                            ExploreCategory.KOMIK -> 2
                            else -> 0
                        },
                    onSelect = { i ->
                        vm.setCategory(
                            when (i) {
                                1 -> ExploreCategory.NOVEL
                                2 -> ExploreCategory.KOMIK
                                else -> ExploreCategory.ANIME
                            },
                        )
                    },
                )
                if (category == ExploreCategory.ANIME) {
                    Spacer(Modifier.height(8.dp))
                    CategoryPill(
                        options = listOf("Anime", "Hentai"),
                        selectedIndex = if (state.animeSub == AnimeSub.HENTAI) 1 else 0,
                        onSelect = { i -> vm.setAnimeSub(if (i == 1) AnimeSub.HENTAI else AnimeSub.ANIME) },
                        height = 36.dp,
                    )
                }

                if (!showRecent) {
                    Spacer(Modifier.height(8.dp))
                    when {
                        category == ExploreCategory.ANIME && state.animeSub == AnimeSub.ANIME -> {
                            Box(Modifier.coachTarget("explore-filter")) { FilterBar(state.filters, matureContent, vm) }
                            ResultsHeader(
                                state.filters,
                                vm,
                                onRandom =
                                    state.results.takeIf { it.isNotEmpty() }?.let { r ->
                                        { pickRandom(r)?.let { onAnimeClick(it, "explore") } }
                                    },
                            )
                        }

                        activeHentai -> {
                            Box(Modifier.coachTarget("explore-filter")) { HentaiFilterBar(hentai) }
                            HentaiResultsHeader(hentai, onRandom = bukaSumber)
                        }

                        category == ExploreCategory.NOVEL -> {
                            Box(Modifier.coachTarget("explore-filter")) {
                                NovelFilterBar(state.novelFilters, state.novelGenres, state.novelFormats, vm)
                            }
                            NovelResultsHeader(state.novelFilters, state.novelResults.size, vm)
                        }

                        else -> {
                            Box(Modifier.coachTarget("explore-filter")) { MangaFilterBar(mangaState, mangaVm) }
                            KomikResultsHeader(mangaState.results, onMangaClick)
                        }
                    }
                }
            }

            BackHandler(enabled = putarSumber != null || sumberSlug != null) {
                when {
                    putarSumber != null -> {
                        putarSumber = null
                    }

                    else -> {
                        sumberSlug = null
                        sumberAwal = null
                    }
                }
            }

            if (sumberSlug != null && gerbang != null && packSumber != null) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    SourceDetailScreen(
                        engine = gerbang,
                        pack = packSumber,
                        slug = sumberSlug!!,
                        onBack = {
                            sumberSlug = null
                            sumberAwal = null
                        },
                        onPlay = putarSumberEp,
                        onOpen = { id ->
                            sumberAwal = null
                            sumberSlug = id
                        },
                        posterAwal = sumberAwal?.poster.orEmpty(),
                        tagKartu = sumberAwal?.tags.orEmpty(),
                    )
                }
            }
            putarSumber?.let { p ->
                SourcePlayer(
                    p,
                    onBack = { putarSumber = null },
                    onProgress = { pos, dur ->
                        if (p.episodeId.isNotBlank() && dur > 0) {
                            val a =
                                Anime(
                                    id = p.seriId,
                                    title = p.seriJudul.ifBlank { p.judul },
                                    poster = p.poster,
                                    cover = p.poster,
                                )
                            val e =
                                Episode(
                                    id = p.episodeId,
                                    number = p.episodeLabel,
                                    title = p.episodeLabel,
                                    thumbnail = p.poster,
                                )
                            scopeSumber.launch { library.saveProgress(a, e, pos, dur) }
                        }
                    },
                    onPindah = pindahSumber,
                )
            }
            if (exploreTour.pending && !showRecent && sumberSlug == null && putarSumber == null &&
                category == ExploreCategory.ANIME && state.animeSub == AnimeSub.ANIME
            ) {
                CoachMarks(steps = tourSteps, targets = tourTargets, onDone = { exploreTour.dismiss() })
            }
        }
    }
}

/** Pill chip kategori ala pemilih resolusi di detail: satu track, opsi aktif jadi kapsul primary. */
@Suppress("FunctionNaming")
@Composable
private fun CategoryPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { i, label ->
            val selected = i == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .height(height)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable(enabled = !selected) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Recent queries as fully rounded tonal chips: tap one to search it, trailing cross forgets it. */
@Suppress("FunctionNaming")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentSearches(
    items: List<String>,
    topPad: Dp,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(top = topPad + 8.dp, bottom = 16.dp + LocalNavBarPadding.current)) {
        item(key = "recent-header") {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.browse_recent_searches), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onClear) { Text(stringResource(R.string.browse_clear_all)) }
            }
        }
        item(key = "recent-chips") {
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { q ->
                    InputChip(
                        selected = false,
                        onClick = { onPick(q) },
                        label = { Text(q, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.History, null, Modifier.size(18.dp)) },
                        trailingIcon = {
                            IconButton(onClick = { onRemove(q) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.browse_clear), Modifier.size(16.dp))
                            }
                        },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors =
                            InputChipDefaults.inputChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                leadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                trailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                    )
                }
            }
        }
    }
}

private fun ExploreCategory.label(): String =
    when (this) {
        ExploreCategory.ALL -> "Semua"
        ExploreCategory.ANIME -> "Anime"
        ExploreCategory.NOVEL -> "Novel"
        ExploreCategory.KOMIK -> "Komik"
    }

@Suppress("FunctionNaming")
@Composable
private fun FilterBar(
    filters: ExploreFilters,
    matureContent: Boolean,
    vm: ExploreViewModel,
) {
    // One row: the genre picker (a sheet) then the content types, instead of a second endless row of genres.
    var genresOpen by remember { mutableStateOf(false) }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "genre") { GenreChip(filters.genres.size) { genresOpen = true } }
        items(TypeFilter.entries, key = { it.name }) { t ->
            TagChip(stringResource(t.label), onClick = { vm.setType(t) }, selected = t == filters.type)
        }
    }
    if (genresOpen) {
        GenreSheet(
            genres = availableAnimeGenres(matureContent).map { it to it },
            selected = filters.genres,
            onToggle = vm::toggleGenre,
            onClear = { filters.genres.forEach(vm::toggleGenre) },
            onDismiss = { genresOpen = false },
        )
    }
}

@Suppress("FunctionNaming")
@Composable
private fun NovelFilterBar(
    filters: NovelFilters,
    genres: List<String>,
    formats: List<String>,
    vm: ExploreViewModel,
) {
    var genresOpen by remember { mutableStateOf(false) }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (genres.isNotEmpty()) {
            item(key = "novel-genre") { GenreChip(filters.genres.size) { genresOpen = true } }
        }
        item(key = "novel-status-all") { TagChip("Semua", onClick = { vm.setNovelStatus("") }, selected = filters.status.isBlank()) }
        item(key = "novel-status-ongoing") {
            TagChip("Berjalan", onClick = { vm.setNovelStatus("Ongoing") }, selected = filters.status.equals("Ongoing", true))
        }
        item(key = "novel-status-completed") {
            TagChip("Tamat", onClick = { vm.setNovelStatus("Completed") }, selected = filters.status.equals("Completed", true))
        }
        items(formats, key = { "novel-fmt-$it" }) { fmt ->
            TagChip(fmt, onClick = { vm.setNovelFormat(fmt) }, selected = filters.format.equals(fmt, true))
        }
    }
    if (genresOpen) {
        GenreSheet(
            genres = genres.map { it to it },
            selected = filters.genres,
            onToggle = vm::toggleNovelGenre,
            onClear = { filters.genres.forEach(vm::toggleNovelGenre) },
            onDismiss = { genresOpen = false },
        )
    }
}

/**
 * Title of what is shown, plus one menu for sort order and airing status.
 * [onRandom] is null while there is nothing to pick from.
 */
@Suppress("FunctionNaming")
@Composable
private fun ResultsHeader(
    filters: ExploreFilters,
    vm: ExploreViewModel,
    onRandom: (() -> Unit)?,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val randomCd = stringResource(R.string.browse_random_cd)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            filters.query
                .trim()
                .takeIf { it.isNotEmpty() }
                ?.let { stringResource(R.string.browse_results_for, it) }
                ?: filters.genres.takeIf { it.isNotEmpty() }?.joinToString(" + ")
                ?: filters.type.takeIf { it != TypeFilter.ALL }?.let { stringResource(it.label) }
                ?: stringResource(R.string.browse_all_anime),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        AssistChip(
            onClick = { onRandom?.invoke() },
            enabled = onRandom != null,
            label = { Text(stringResource(R.string.browse_random)) },
            leadingIcon = { Icon(Icons.Rounded.Casino, null, Modifier.size(18.dp)) },
            shape = RoundedCornerShape(50),
            colors =
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            modifier = Modifier.padding(end = 8.dp).coachTarget("explore-random").semantics { contentDescription = randomCd },
        )
        Box {
            FilledTonalButton(
                onClick = { menuOpen = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
                colors =
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (filters.status == StatusFilter.ALL) stringResource(filters.sort.label) else "${stringResource(filters.sort.label)} · ${stringResource(filters.status.label)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(Icons.Rounded.ArrowDropDown, null)
            }
            DropdownMenu(
                menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                MenuLabel(stringResource(R.string.browse_sort_menu))
                SortOrder.entries.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(stringResource(s.label)) },
                        onClick = {
                            vm.setSort(s)
                            menuOpen = false
                        },
                        trailingIcon = { if (s == filters.sort) Icon(Icons.Rounded.Check, null) },
                        colors =
                            MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuLabel(stringResource(R.string.browse_status_menu))
                StatusFilter.entries.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(stringResource(st.label)) },
                        onClick = {
                            vm.setStatus(st)
                            menuOpen = false
                        },
                        trailingIcon = { if (st == filters.status) Icon(Icons.Rounded.Check, null) },
                        colors =
                            MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                    )
                }
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun NovelResultsHeader(
    filters: NovelFilters,
    count: Int,
    vm: ExploreViewModel,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val title =
        filters.query
            .trim()
            .takeIf { it.isNotEmpty() }
            ?.let { stringResource(R.string.browse_results_for, it) }
            ?: filters.genres.takeIf { it.isNotEmpty() }?.joinToString(" + ")
            ?: filters.format.takeIf { it.isNotBlank() }
            ?: "Semua novel"
    val countryLabel =
        when (filters.country) {
            "JP" -> "Jepang"
            "KR" -> "Korea"
            "ID" -> "Indonesia"
            "CN" -> "China"
            "EN" -> "Inggris"
            else -> null
        }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (count > 0) "$title · $count" else title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box {
            FilledTonalButton(
                onClick = { menuOpen = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
                colors =
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    listOfNotNull(filters.sort.label, countryLabel).joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(Icons.Rounded.ArrowDropDown, null)
            }
            DropdownMenu(
                menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                MenuLabel("Urutkan")
                NovelSort.entries.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(s.label) },
                        onClick = {
                            vm.setNovelSort(s)
                            menuOpen = false
                        },
                        trailingIcon = { if (s == filters.sort) Icon(Icons.Rounded.Check, null) },
                        colors =
                            MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuLabel("Negara")
                listOf(
                    "" to "Semua",
                    "JP" to "Jepang",
                    "KR" to "Korea",
                    "ID" to "Indonesia",
                    "CN" to "China",
                    "EN" to "Inggris",
                ).forEach { (code, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            vm.setNovelCountry(code)
                            menuOpen = false
                        },
                        trailingIcon = { if (filters.country == code) Icon(Icons.Rounded.Check, null) },
                        colors =
                            MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                    )
                }
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun KomikResultsHeader(
    results: List<Manga>,
    onMangaClick: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (results.isNotEmpty()) "Komik · ${results.size}" else "Komik",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        AssistChip(
            onClick = { results.randomOrNull()?.let { onMangaClick(it.id) } },
            enabled = results.isNotEmpty(),
            label = { Text(stringResource(R.string.browse_random)) },
            leadingIcon = { Icon(Icons.Rounded.Casino, null, Modifier.size(18.dp)) },
            shape = RoundedCornerShape(50),
            colors =
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
        )
    }
}

@Composable
private fun MenuLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Suppress("FunctionNaming")
@Composable
private fun AnimeResultsGrid(
    state: ExploreUiState,
    vm: ExploreViewModel,
    onAnimeClick: OpenAnime,
    topPad: Dp,
) {
    val stagger = rememberStaggerState()
    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val last =
                gridState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 9
        }
    }
    LaunchedEffect(nearEnd, state.results.size) {
        if (nearEnd && state.results.isNotEmpty() && !state.loading) vm.loadMore()
    }
    val anyVisible = state.results.isNotEmpty()
    val visibleLoading = state.loading || state.animekompiLoading
    val branch =
        when {
            !anyVisible && visibleLoading -> ResultsBranch.LOADING
            state.error != null && !anyVisible -> ResultsBranch.ERROR
            !anyVisible && !visibleLoading && !state.loadingMore -> ResultsBranch.EMPTY
            else -> ResultsBranch.RESULTS
        }
    val bottom = 16.dp + LocalNavBarPadding.current
    Crossfade(branch, animationSpec = tween(Motion.Medium), label = "exploreAnime") { shown ->
        when (shown) {
            ResultsBranch.LOADING -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(108.dp),
                    contentPadding = PaddingValues(start = 16.dp, top = topPad + 16.dp, end = 16.dp, bottom = bottom),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    userScrollEnabled = false,
                ) { items(12) { PosterSkeleton() } }
            }

            ResultsBranch.ERROR -> {
                Box(Modifier.padding(top = topPad)) { state.error?.let { ErrorState(it, vm::reload) } }
            }

            ResultsBranch.EMPTY -> {
                Box(Modifier.padding(top = topPad)) {
                    MessageState(
                        icon = Icons.Rounded.SearchOff,
                        title = stringResource(R.string.browse_no_results),
                        message = stringResource(R.string.browse_no_results_hint),
                        actionLabel = if (state.filters.activeCount > 0) stringResource(R.string.browse_clear_filters) else null,
                        onAction = if (state.filters.activeCount > 0) vm::clearFilters else null,
                    )
                }
            }

            ResultsBranch.RESULTS -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(108.dp),
                    contentPadding = PaddingValues(start = 16.dp, top = topPad + 12.dp, end = 16.dp, bottom = bottom),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(state.results, key = { _, a -> a.id }) { index, anime ->
                        PosterCard(
                            anime,
                            onClick = { onAnimeClick(anime, "explore") },
                            modifier = Modifier.animateItem().staggerIn(stagger, anime.id, index),
                            sharedOrigin = "explore",
                        )
                    }
                    if (visibleLoading || state.loadingMore || (!state.endReached && state.error == null)) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                        }
                    }
                    if (state.error != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                TextButton(onClick = vm::loadMore) { Text(stringResource(R.string.browse_load_failed_retry)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun NovelResultsGrid(
    state: ExploreUiState,
    vm: ExploreViewModel,
    onNovelClick: (String) -> Unit,
    topPad: Dp,
) {
    val bottom = 16.dp + LocalNavBarPadding.current
    when {
        state.novelLoading && state.novelResults.isEmpty() -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                contentPadding = PaddingValues(start = 16.dp, top = topPad + 16.dp, end = 16.dp, bottom = bottom),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false,
            ) { items(12) { PosterSkeleton() } }
        }

        state.novelError != null && state.novelResults.isEmpty() -> {
            Box(Modifier.padding(top = topPad)) {
                ErrorState(state.novelError, vm::reloadNovel)
            }
        }

        state.novelResults.isEmpty() -> {
            Box(Modifier.padding(top = topPad)) {
                MessageState(
                    icon = Icons.Rounded.SearchOff,
                    title = stringResource(R.string.browse_no_results),
                    message = stringResource(R.string.browse_no_results_hint),
                    actionLabel = if (state.novelFilters.isFiltered) stringResource(R.string.browse_clear_filters) else null,
                    onAction = if (state.novelFilters.isFiltered) vm::clearNovelFilters else null,
                )
            }
        }

        else -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                contentPadding = PaddingValues(start = 16.dp, top = topPad + 12.dp, end = 16.dp, bottom = bottom),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.novelResults, key = { "novel-" + it.slug }) { novel ->
                    PosterCard(
                        novel.toPosterAnime(),
                        onClick = { onNovelClick(novel.slug) },
                        modifier = Modifier.animateItem(),
                        caption =
                            listOf(novel.author, novel.status)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                                .takeIf { it.isNotBlank() },
                    )
                }
            }
        }
    }
}

private enum class ResultsBranch { LOADING, ERROR, EMPTY, RESULTS }
