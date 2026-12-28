package com.kahoon.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.UpdateRepository
import com.kahoon.app.data.local.MangaHistoryEntity
import com.kahoon.app.data.local.WatchHistoryEntity
import com.kahoon.app.data.source.SourcePack
import com.kahoon.app.data.source.SourceRegistry
import com.kahoon.app.ui.components.CoachMarks
import com.kahoon.app.ui.components.CoachStep
import com.kahoon.app.ui.components.CoachTargets
import com.kahoon.app.ui.components.ContinueWatchingCard
import com.kahoon.app.ui.components.ErrorState
import com.kahoon.app.ui.components.IconWithTooltip
import com.kahoon.app.ui.components.ImageScrim
import com.kahoon.app.ui.components.KahoonSnackbarHost
import com.kahoon.app.ui.components.ListCardShape
import com.kahoon.app.ui.components.LocalCoachTargets
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.Pill
import com.kahoon.app.ui.components.PosterRow
import com.kahoon.app.ui.components.RefreshHairline
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.components.SkeletonBox
import com.kahoon.app.ui.components.coachTarget
import com.kahoon.app.ui.components.liquidGlass
import com.kahoon.app.ui.components.rememberTour
import com.kahoon.app.ui.glass.backdrop.backdrops.layerBackdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.kahoon.app.ui.glass.backdrop.isRenderEffectSupported
import com.kahoon.app.ui.manga.KomikHomeScreen
import com.kahoon.app.ui.manga.KomikHomeViewModel
import com.kahoon.app.ui.motion.Motion
import com.kahoon.app.ui.motion.OpenAnime
import com.kahoon.app.ui.motion.pressScale
import com.kahoon.app.ui.motion.sharedKey
import com.kahoon.app.ui.motion.sharedPosterKey
import com.kahoon.app.ui.novel.NovelHomeScreen
import com.kahoon.app.ui.novel.NovelHomeViewModel
import com.kahoon.app.ui.settings.rememberRestoreFlow
import com.kahoon.app.ui.source.SourceHomeScreen
import com.kahoon.app.ui.source.SourceSwitchSlot
import com.kahoon.app.ui.source.SourceSwitchState
import com.kahoon.app.ui.theme.PlusJakarta
import com.kahoon.app.util.airTime
import com.kahoon.app.util.compactNumber
import com.kahoon.app.util.episodeShortLabel
import com.kahoon.app.util.kahoonViewModel
import com.kahoon.app.util.relativeTime
import com.kahoon.app.util.typeLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlin.math.ceil

@Composable
fun HomeRoute(
    onAnimeClick: OpenAnime,
    onContinue: (WatchHistoryEntity) -> Unit,
    onMangaContinue: (MangaHistoryEntity) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onSchedule: () -> Unit,
    onExplore: (genre: String?) -> Unit,
    onNovelClick: (slug: String) -> Unit,
    onNovelRead: (slug: String, chapterSlug: String) -> Unit,
    onKomikClick: (mangaId: String) -> Unit,
    onKomikRead: (mangaId: String, chapterId: String) -> Unit,
) {
    val vm: HomeViewModel =
        kahoonViewModel { c, _ ->
            HomeViewModel(
                c.animeRepository,
                c.libraryRepository,
                c.updateRepository,
                c.settingsStore,
                c.networkStatus,
                c.backupRepository,
                c.mangaLibrary,
                c.mangaRepository,
                c.appInstaller,
            )
        }
    val novelVm: NovelHomeViewModel =
        kahoonViewModel { c, _ ->
            NovelHomeViewModel(c.novelRepository, c.settingsStore)
        }
    val komikVm: KomikHomeViewModel =
        kahoonViewModel { c, _ ->
            KomikHomeViewModel(c.mangaRepository, c.mangaLibrary)
        }
    val novelState by novelVm.state.collectAsStateWithLifecycle()
    val komikState by komikVm.state.collectAsStateWithLifecycle()
    val category by vm.homeCategory.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val install by vm.install.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.onPermissionResult() }
    LaunchedEffect(install) {
        if (install is HomeViewModel.Install.NeedsPermission) vm.permissionIntent()?.let { permissionLauncher.launch(it) }
    }
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val showRestore by vm.showRestorePrompt.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.onOpened() }
    // Novel/Komik baru dimuat saat kategorinya dipilih — mode Anime tetap enteng tanpa fetch di latar.
    LaunchedEffect(category) {
        if (category == "novel") novelVm.start()
        if (category == "komik") komikVm.start()
    }
    val switch = remember { SourceSwitchState() }
    val mature by vm.matureContent.collectAsStateWithLifecycle()
    val sumberId by vm.homeSource.collectAsStateWithLifecycle()
    // Dua list state terpisah: posisi scroll Anime dan kategori lain tidak saling ganggu.
    val animeList = rememberLazyListState()
    val sourceList = rememberLazyListState()
    val novelList = rememberLazyListState()
    val komikList = rememberLazyListState()
    // Layar dalam sumber: switcher hanya tampil di beranda, bukan di detail/pemutar.
    var layarSumber by remember { mutableStateOf("beranda") }
    LaunchedEffect(sumberId, mature) {
        switch.hentai = mature && sumberId != "anime"
    }
    val context = LocalContext.current
    val packs = remember { SourceRegistry(context).bundled() }
    LaunchedEffect(switch.hentai) {
        if (switch.hentai != (sumberId != "anime")) {
            vm.setHomeSource(if (switch.hentai) (packs.firstOrNull()?.id ?: "anime") else "anime")
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val restore =
        rememberRestoreFlow(
            vm.backup,
            onRestored = { vm.dismissRestorePrompt() },
            onMessage = { message -> scope.launch { snackbar.showSnackbar(message) } },
        )
    val tourTargets = remember { CoachTargets() }
    val homeTour = rememberTour("home")
    val tourSteps =
        listOf(
            CoachStep("home-hero", stringResource(R.string.tour_home_hero_title), stringResource(R.string.tour_home_hero_text)),
            CoachStep("home-quick", stringResource(R.string.tour_home_quick_title), stringResource(R.string.tour_home_quick_text)),
            CoachStep("home-hot", stringResource(R.string.tour_home_hot_title), stringResource(R.string.tour_home_hot_text)),
        )
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCoachTargets provides tourTargets) {
            val paket = if (mature) packs.firstOrNull() else null
            val kategori =
                when {
                    category == "novel" -> "novel"
                    category == "komik" -> "komik"
                    switch.hentai && paket != null -> "sumber"
                    else -> "anime"
                }
            // Siklus kategori: Anime -> Novel -> Komik -> Anime.
            val nextCategory =
                when (category) {
                    "anime" -> "novel"
                    "novel" -> "komik"
                    else -> "anime"
                }
            val cycleCategory = { vm.setHomeCategory(nextCategory) }
            // Fade through: layar lama keluar cepat, layar baru masuk dengan fade + scale kecil.
            AnimatedContent(
                targetState = kategori,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (
                        fadeIn(tween(210, delayMillis = 90, easing = Motion.EmphasizedDecelerate)) +
                            scaleIn(
                                tween(210, delayMillis = 90, easing = Motion.EmphasizedDecelerate),
                                initialScale = 0.96f,
                            )
                    ).togetherWith(fadeOut(tween(90, easing = Motion.EmphasizedAccelerate)))
                },
                label = "kategori",
            ) { k ->
                if (k == "novel") {
                    NovelHomeScreen(
                        state = novelState,
                        onNovelClick = onNovelClick,
                        onRead = onNovelRead,
                        onToggleBookmark = novelVm::toggleBookmark,
                        onRefresh = novelVm::refresh,
                        onSearch = onSearch,
                        onSettings = onSettings,
                        listState = novelList,
                        categoryLabel = "Novel",
                        onCategoryClick = cycleCategory,
                    )
                } else if (k == "komik") {
                    KomikHomeScreen(
                        state = komikState,
                        onMangaClick = onKomikClick,
                        onRead = onKomikRead,
                        onToggleFavorite = komikVm::toggleFavorite,
                        onRefresh = komikVm::refresh,
                        onSearch = onSearch,
                        onSettings = onSettings,
                        listState = komikList,
                        categoryLabel = "Komik",
                        onCategoryClick = cycleCategory,
                        update = update,
                        install = install,
                        onInstallUpdate = vm::installUpdate,
                        onDismissUpdate = vm::dismissUpdate,
                        showRestore = showRestore,
                        onRestore = restore,
                        onDismissRestore = { vm.dismissRestorePrompt() },
                        mangaUpdates = state.updates.manga,
                    )
                } else if (k == "sumber" && paket != null) {
                    SourceHomeScreen(
                        pack = paket,
                        listState = sourceList,
                        onSearch = onSearch,
                        onSettings = onSettings,
                        onLayar = { layarSumber = it },
                        categoryLabel = paket.name,
                        onCategoryClick = cycleCategory,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    HomeScreen(
                        state = state,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = vm::toggleFavorite,
                        todayLabel = stringResource(vm.today.full),
                        onRefresh = vm::refresh,
                        update = update,
                        install = install,
                        onInstallUpdate = vm::installUpdate,
                        onDismissUpdate = vm::dismissUpdate,
                        showRestore = showRestore,
                        onRestore = restore,
                        onDismissRestore = { vm.dismissRestorePrompt() },
                        onAnimeClick = onAnimeClick,
                        onContinue = onContinue,
                        onMangaContinue = onMangaContinue,
                        onHideContinue = vm::hideFromContinue,
                        onSearch = onSearch,
                        onSettings = onSettings,
                        onSchedule = onSchedule,
                        onExplore = onExplore,
                        categoryLabel = "Anime",
                        onCategoryClick = cycleCategory,
                        listState = animeList,
                    )
                }
            }
            if (layarSumber == "beranda" && category == "anime") {
                SourceSwitchSlot(
                    state = switch,
                    packs = if (mature) packs else emptyList(),
                    onChange = { hentai ->
                        switch.hentai = hentai
                        vm.setHomeSource(if (hentai) (packs.firstOrNull()?.id ?: "anime") else "anime")
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = LocalNavBarPadding.current + 12.dp),
                )
            }
            KahoonSnackbarHost(
                snackbar,
                Modifier.align(Alignment.BottomCenter).padding(bottom = LocalNavBarPadding.current),
            )
            if (homeTour.pending && category == "anime") {
                CoachMarks(steps = tourSteps, targets = tourTargets, onDone = { homeTour.dismiss() })
            }
        }
    }
}

@Suppress("FunctionNaming")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeScreen(
    state: HomeUiState,
    favoriteIds: Set<String>,
    onToggleFavorite: (Anime) -> Unit,
    todayLabel: String,
    onRefresh: () -> Unit,
    update: UpdateRepository.UpdateInfo?,
    install: HomeViewModel.Install,
    onInstallUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    showRestore: Boolean,
    onRestore: () -> Unit,
    onDismissRestore: () -> Unit,
    onAnimeClick: OpenAnime,
    onContinue: (WatchHistoryEntity) -> Unit,
    onMangaContinue: (MangaHistoryEntity) -> Unit,
    onHideContinue: (HomeContinue) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onSchedule: () -> Unit,
    onExplore: (String?) -> Unit,
    categoryLabel: String? = null,
    onCategoryClick: () -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    // listState dioper dari HomeRoute supaya posisi scroll tiap kategori terpisah dan bertahan.
    val feed = state.feed

    var showUpdateSheet by remember { mutableStateOf(false) }

    // The bar turns tonal once the hero card has mostly slid underneath it.
    val density = LocalDensity.current
    val solidThresholdPx =
        with(density) {
            (heroBleedHeightDp(density.fontScale, LocalConfiguration.current.screenHeightDp) * 0.55f).dp.toPx()
        }
    val solid by remember(solidThresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > solidThresholdPx }
    }

    // Lanjutkan per kategori: mode Anime hanya episode anime (komik punya rak sendiri di tab Manga).
    val animeContinue = state.continueItems.filterIsInstance<HomeContinue.Anime>()

    PullToRefreshBox(isRefreshing = feed.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp + LocalNavBarPadding.current), modifier = Modifier.fillMaxSize()) {
            item(key = "hero") {
                val heroLoading = feed.loading && state.hero.isEmpty()
                Crossfade(heroLoading, animationSpec = tween(Motion.Medium), label = "hero") { loading ->
                    if (loading) {
                        SkeletonBox(
                            Modifier.fillMaxWidth().height(
                                heroBleedHeightDp(LocalDensity.current.fontScale, LocalConfiguration.current.screenHeightDp).dp,
                            ),
                            shape = RoundedCornerShape(0.dp),
                        )
                    } else if (state.hero.isNotEmpty()) {
                        HeroPager(state.hero, favoriteIds, onToggleFavorite, Modifier.coachTarget("home-hero"), onOpen = { onAnimeClick(it, "home-hero") })
                    } else {
                        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars).height(72.dp))
                    }
                }
            }

            // Quick Summary (Omnime-style): two compact cards right under the hero. Left jumps back into
            // the episode in progress, right into today's schedule. Only real fields — the continue row
            // carries its own progress, the schedule card counts feed.today.
            val quickContinue = animeContinue.firstOrNull()
            val quickFallback = state.hero.firstOrNull()
            if (quickContinue != null || quickFallback != null || feed.today.isNotEmpty()) {
                item(key = "quickSummary") {
                    QuickSummaryRow(
                        modifier = Modifier.coachTarget("home-quick"),
                        entry = quickContinue?.entry,
                        fallback = quickFallback,
                        today = feed.today,
                        todayLabel = todayLabel,
                        onContinue = { quickContinue?.let { onContinue(it.entry) } },
                        onStart = { quickFallback?.let { onAnimeClick(it, "home-quick") } },
                        onSchedule = onSchedule,
                    )
                }
            }

            // Below the hero, not under the status bar where the edge-to-edge hero starts.
            if (update != null) {
                item(key = "updateBanner") {
                    UpdateBanner(update, onClick = { showUpdateSheet = true }, onDismiss = onDismissUpdate)
                }
            }

            if (showRestore) {
                item(key = "restoreBanner") { RestoreBanner(onRestore, onDismissRestore) }
            }

            if (state.updates.total > 0) {
                item(key = "updatesSummary") { UpdatesSummary(state.updates) }
            }

            if (feed.error != null && feed.popular.isEmpty()) {
                item { ErrorState(feed.error, onRefresh) }
            }

            if (animeContinue.isNotEmpty()) {
                item(key = "cw") {
                    Section(stringResource(R.string.browse_home_continue)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                animeContinue,
                                key = { "a-" + it.entry.episodeId },
                            ) { item ->
                                ContinueWatchingCard(
                                    item.entry,
                                    onClick = { onContinue(item.entry) },
                                    sharedOrigin = "home-cw",
                                    onHide = { onHideContinue(item) },
                                )
                            }
                        }
                    }
                }
            }

            if (state.collectionLatest.isNotEmpty()) {
                item(key = "collectionLatest") {
                    Section(stringResource(R.string.ux_collection_updates)) {
                        PosterRow(
                            state.collectionLatest.map { it.anime },
                            loading = false,
                            onClick = { onAnimeClick(it, "home-collection") },
                            origin = "home-collection",
                            caption = { a -> state.collectionLatest.firstOrNull { it.anime.id == a.id }?.episodeLabel },
                        )
                    }
                }
            }

            // Sedang Hangat sits directly under Quick Summary — the first thing to browse — and the
            // latest-episode rail follows it.
            if (feed.hot.isNotEmpty()) {
                item(key = "hot") {
                    Section(
                        stringResource(R.string.browse_home_hot),
                        subtitle = stringResource(R.string.browse_home_hot_subtitle),
                    ) {
                        TicketRow(feed.hot, Modifier.coachTarget("home-hot")) { onAnimeClick(it, "home-hot") }
                    }
                }
            }

            if (feed.loading || feed.latest.isNotEmpty()) {
                item(key = "latest") {
                    Section(stringResource(R.string.browse_home_latest)) {
                        val releases = remember(feed.latest) { feed.latest.associateBy { it.anime.id } }
                        val res = LocalContext.current.resources
                        PosterRow(feed.latest.map { it.anime }, feed.loading, { onAnimeClick(it, "home-latest") }, origin = "home-latest", isNew = { true }, metaInCard = true, caption = { a ->
                            releases[a.id]?.let { r ->
                                listOf(r.episodeLabel.trim(), relativeTime(res, r.updatedAt))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                    .ifBlank { null }
                            }
                        })
                    }
                }
            }

            if (feed.loading || feed.today.isNotEmpty()) {
                item(key = "today") {
                    Section(stringResource(R.string.browse_home_today), subtitle = todayLabel, onSeeAll = onSchedule) {
                        val releaseFmt = stringResource(R.string.browse_release_at, "%1\$s")
                        PosterRow(feed.today, feed.loading, { onAnimeClick(it, "home-today") }, origin = "home-today", metaInCard = true, caption = { a ->
                            a.nextAirTime.takeIf { it.isNotBlank() }?.let { releaseFmt.format(airTime(it)) }
                        })
                    }
                }
            }

            // "Studio Pilihan": one studio's catalogue — a featured cover card, then a scrollable poster rail.
            if (feed.studio.isNotEmpty()) {
                item(key = "studio") {
                    Section(
                        stringResource(R.string.browse_home_studio),
                        subtitle = stringResource(R.string.browse_home_studio_subtitle),
                    ) {
                        StudioSpotlight(feed.studio, { onAnimeClick(it, "home-studio") })
                    }
                }
            }

            if (feed.forYou.isNotEmpty()) {
                item(key = "forYou") {
                    Section(
                        stringResource(R.string.browse_home_for_you),
                        subtitle = stringResource(R.string.browse_home_for_you_subtitle),
                    ) {
                        PosterRow(feed.forYou, false, { onAnimeClick(it, "home-for-you") }, origin = "home-for-you", metaInCard = true)
                    }
                }
            }

            // "Sedang Tayang": ongoing titles of this season (airingThisYear), the same source the hero draws from.
            if (feed.loading || feed.thisSeason.isNotEmpty()) {
                item(key = "season") {
                    Section(stringResource(R.string.browse_home_airing), subtitle = stringResource(R.string.browse_home_airing_subtitle)) {
                        val seasonRes = LocalContext.current.resources
                        val viewsFmt = stringResource(R.string.browse_views, "%1\$s")
                        PosterRow(
                            feed.thisSeason,
                            feed.loading,
                            { onAnimeClick(it, "home-season") },
                            origin = "home-season",
                            metaInCard = true,
                            caption = { viewsFmt.format(compactNumber(seasonRes, it.views)) },
                        )
                    }
                }
            }

            item(key = "popular") {
                Section(stringResource(R.string.common_sort_popular), subtitle = stringResource(R.string.browse_home_popular_subtitle), onSeeAll = { onExplore(null) }) {
                    val top = feed.popular.take(10)
                    if (top.isEmpty()) {
                        PosterRow(top, feed.loading, { onAnimeClick(it, "home-popular") })
                    } else {
                        PopularChart(top, { onAnimeClick(it, "home-popular") }, origin = "home-popular")
                    }
                }
            }
        }

        HomeTopBar(
            solid = solid,
            syncing = feed.syncing,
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

/** Tonal update banner: a primaryContainer card, whole card taps through to the release notes. */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionNaming")
@Composable
internal fun UpdateBanner(
    info: UpdateRepository.UpdateInfo,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SystemUpdateAlt, null, modifier = Modifier.size(24.dp))
            Text(
                stringResource(R.string.browse_update_banner, info.tag.removePrefix("v")),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, stringResource(R.string.browse_update_dismiss_cd), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Tonal "since last visit" summary card in the secondary container role. */
@Suppress("FunctionNaming")
@Composable
internal fun UpdatesSummary(updates: HomeUpdates) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Notifications, null, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(R.string.ux_since_last), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.ux_updates_summary, updates.total), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Manga half of the Lanjutkan shelf: a tonal surfaceContainer card mirroring ContinueWatchingCard. */
@Suppress("FunctionNaming", "UnusedPrivateMember")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MangaContinueCard(
    entry: MangaHistoryEntity,
    onClick: () -> Unit,
    onHide: () -> Unit,
) {
    val progress = if (entry.pageCount > 0) ((entry.page + 1f) / entry.pageCount).coerceIn(0f, 1f) else 0f
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier.width(240.dp).pressScale(press),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = press,
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(ListCardShape)) {
                NetImage(
                    entry.coverUrl.orEmpty(),
                    Modifier.fillMaxSize(),
                    "${entry.mangaTitle} — ${entry.chapterLabel}",
                    contentScale = ContentScale.Crop,
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to ImageScrim.copy(alpha = 0.75f))))
                Text(
                    entry.chapterLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 10.dp),
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                IconButton(
                    onClick = onHide,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .background(ImageScrim.copy(alpha = 0.55f), CircleShape)
                            .size(28.dp),
                ) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ux_hide_continue), tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                entry.mangaTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )
            Text(
                stringResource(R.string.manga_library_progress, entry.chapterLabel, entry.page + 1, entry.pageCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

/** Tonal restore banner: tertiaryContainer card with a fully rounded filled-tonal action. */
@Suppress("FunctionNaming")
@Composable
internal fun RestoreBanner(
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(R.string.browse_restore_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.browse_restore_dismiss_cd), modifier = Modifier.size(18.dp))
                }
                FilledTonalButton(onClick = onRestore, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.browse_restore), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionNaming")
@Composable
internal fun UpdateSheet(
    info: UpdateRepository.UpdateInfo,
    install: HomeViewModel.Install,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdateAlt, null, tint = MaterialTheme.colorScheme.primary)
                Text(info.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 10.dp))
            }
            Text(info.tag.removePrefix("v"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                if (info.notes.isBlank()) AnnotatedString(stringResource(R.string.browse_update_no_notes)) else releaseNotesText(info.notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
            )
            when (install) {
                is HomeViewModel.Install.Downloading -> {
                    Text(stringResource(R.string.browse_update_downloading), style = MaterialTheme.typography.labelLarge)
                    if (install.progress >= 0f) {
                        LinearProgressIndicator(progress = { install.progress }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }

                else -> {
                    if (install == HomeViewModel.Install.Failed) {
                        Text(stringResource(R.string.browse_update_failed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = onInstall,
                        enabled = info.apkUrl != null,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdateAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.browse_update_install))
                    }
                    Text(
                        stringResource(R.string.browse_update_install_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Omnime-style Quick Summary: two compact cards just under the hero — resume the episode in progress,
 * or open today's schedule. The left card falls back to the first hero title when nothing is in
 * progress. Layout mirrors the reference: 76dp card, 58dp flush poster with a 64dp gradient veil,
 * overline 9.5sp, one-line title.
 */
@Composable
private fun QuickSummaryRow(
    modifier: Modifier = Modifier,
    entry: WatchHistoryEntity?,
    fallback: Anime?,
    today: List<Anime>,
    todayLabel: String,
    onContinue: () -> Unit,
    onStart: () -> Unit,
    onSchedule: () -> Unit,
) {
    val res = LocalContext.current.resources
    val firstSched = today.firstOrNull()

    val leftPoster = entry?.let { it.animePoster.ifBlank { it.animeCover } } ?: fallback?.poster.orEmpty()
    val leftOverline =
        if (entry != null) {
            res.getString(R.string.browse_quick_continue, episodeShortLabel(entry.episodeNumber))
        } else {
            res.getString(R.string.browse_quick_start)
        }
    val leftTitle = entry?.animeTitle ?: fallback?.title ?: res.getString(R.string.browse_quick_start_title)

    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickSummaryCard(
            poster = leftPoster,
            overline = leftOverline,
            title = leftTitle,
            onClick = if (entry != null) onContinue else onStart,
            modifier = Modifier.weight(1f),
        ) {
            if (entry != null && entry.durationMs > 0) {
                val remainingMin = ceil((entry.durationMs - entry.positionMs).coerceAtLeast(0L) / 60_000.0).toInt()
                val timeText =
                    when {
                        remainingMin > 0 -> res.getString(R.string.browse_quick_remaining, remainingMin)
                        else -> res.getString(R.string.browse_quick_finished)
                    }
                QuickProgressFooter(entry.progress, timeText)
            } else {
                Text(
                    if (entry != null) {
                        res.getString(R.string.browse_quick_resume)
                    } else {
                        fallback?.let { res.getString(R.string.browse_quick_start_hint, typeLabel(res, it.type)) }
                            ?: res.getString(R.string.browse_quick_no_history)
                    },
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        QuickSummaryCard(
            poster = firstSched?.poster.orEmpty(),
            overline = res.getString(R.string.browse_quick_schedule_overline, todayLabel, today.size),
            title = res.getString(R.string.browse_quick_jadwal),
            onClick = onSchedule,
            modifier = Modifier.weight(1f),
        ) {
            val sub =
                firstSched?.let { a ->
                    listOfNotNull(
                        a.title,
                        a.nextAirTime.takeIf { it.isNotBlank() }?.let { airTime(it) },
                    ).joinToString(" · ") + " ›"
                } ?: res.getString(R.string.browse_quick_schedule_more)
            Text(
                sub,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickSummaryCard(
    poster: String,
    overline: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        modifier
            .height(76.dp)
            .clip(shape)
            .background(card)
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = title },
    ) {
        if (poster.isNotBlank()) {
            NetImage(poster, Modifier.fillMaxHeight().width(58.dp), null)
        }
        // Veil so the text never sits on a busy poster edge (reference fades over 64dp to the card colour).
        Box(
            Modifier.fillMaxHeight().width(64.dp).background(
                Brush.horizontalGradient(
                    0f to card.copy(alpha = 0f),
                    0.45f to card.copy(alpha = 0.52f),
                    0.80f to card.copy(alpha = 0.94f),
                    1f to card,
                ),
            ),
        )
        Column(
            Modifier.fillMaxSize().padding(start = 56.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                overline,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.25.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            footer()
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun QuickProgressFooter(
    progress: Float,
    timeText: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color(0xFF22283C)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            timeText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * "Sedang Hangat" as cinema tickets (Omnime's trending rail): a card notched at the poster seam, a
 * rank badge, title/meta/synopsis, a "Trending #n" watermark and a metrics strip. Metrics use only
 * fields the backend ships — Penonton = views, Favorit = favorites, Rilis = premiere year (the
 * reference's Skor needs a rating field Kahoon's API does not have).
 */
@Suppress("FunctionNaming")
@Composable
fun TicketRow(
    items: List<Anime>,
    modifier: Modifier = Modifier,
    onClick: (Anime) -> Unit,
) {
    val screenW = LocalConfiguration.current.screenWidthDp
    val width = (screenW - 52).coerceIn(266, 322).dp
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items, key = { _, a -> a.id }) { index, anime ->
            TicketCard(anime, index + 1, width, onClick)
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun TicketCard(
    anime: Anime,
    rank: Int,
    width: Dp,
    onClick: (Anime) -> Unit,
) {
    val res = LocalContext.current.resources
    val posterW = width * 0.38f
    val shape = remember(width) { TicketShape(20.dp, posterW, 10.dp) }
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        Modifier
            .width(width)
            .height(196.dp)
            .clip(shape)
            .background(card)
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .clickable { onClick(anime) }
            .semantics(mergeDescendants = true) { contentDescription = anime.title },
    ) {
        NetImage(anime.poster.ifBlank { anime.cover }, Modifier.fillMaxHeight().width(posterW), null)

        // Perforation at the seam: a dark backing line with a white dashed line on top.
        Canvas(Modifier.fillMaxSize()) {
            val x = posterW.toPx()
            val top = 13.dp.toPx()
            val bottom = size.height - 13.dp.toPx()
            drawLine(Color(0xFF080A10).copy(alpha = 0.32f), Offset(x, top), Offset(x, bottom), strokeWidth = 2.dp.toPx())
            drawLine(
                Color.White.copy(alpha = 0.32f),
                Offset(x, top),
                Offset(x, bottom),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5.dp.toPx(), 4.dp.toPx())),
            )
        }

        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(if (rank == 1) Color(0xFFFBBF24) else Color(0xFFE6EEFA)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$rank", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF090B11))
        }

        Column(
            Modifier.fillMaxSize().padding(start = posterW + 15.dp, end = 14.dp, top = 13.dp, bottom = 12.dp),
        ) {
            Text(
                anime.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                listOfNotNull(
                    typeLabel(res, anime.type).takeIf { it.isNotBlank() },
                    anime.genres
                        .take(2)
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(" · "),
                ).joinToString(" · "),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                anime.synopsis,
                fontSize = 11.5.sp,
                lineHeight = 15.4.sp,
                color = Color(0xFFB8C0D0),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Text(
                res.getString(R.string.browse_hot_rank, rank),
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = Color(0xFF384055),
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.fillMaxWidth().height(1.dp)) {
                drawLine(
                    Color.White.copy(alpha = 0.22f),
                    Offset(0f, 0f),
                    Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                TicketMetric(
                    res.getString(R.string.browse_hot_audience),
                    compactNumber(res, anime.views),
                    MaterialTheme.colorScheme.onSurface,
                    Modifier.weight(38f),
                )
                TicketMetric(
                    res.getString(R.string.browse_hot_favorite),
                    compactNumber(res, anime.favorites),
                    Color(0xFF38D39F),
                    Modifier.weight(34f),
                )
                TicketMetric(
                    res.getString(R.string.browse_hot_release),
                    anime.displayYear,
                    Color(0xFFFBBF24),
                    Modifier.weight(28f),
                )
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun TicketMetric(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier,
) {
    Column(modifier) {
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * "Studio Pilihan": one studio's catalogue — a 204dp featured card showing the 16:9 cover, then a horizontally
 * scrollable rail of 170dp poster cards, so more of the studio's titles are reachable than a fixed row would allow.
 * Items come sorted by views, so the featured title is the studio's most watched one. Cover falls back to the poster
 * when the API has no cover for a title.
 */
@Composable
internal fun StudioSpotlight(
    items: List<Anime>,
    onClick: (Anime) -> Unit,
    badge: ((Anime) -> String)? = null,
    actionLabel: String? = null,
) {
    val featured = items.first()
    val rest = items.drop(1)
    val res = LocalContext.current.resources
    val badgeOf: (Anime) -> String = badge ?: { compactNumber(res, it.views) }
    Column(Modifier.fillMaxWidth()) {
        FeaturedStudioCard(featured, onClick, Modifier.padding(horizontal = 20.dp), badgeOf(featured), actionLabel)
        if (rest.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                items(rest, key = { it.id }) { anime ->
                    PosterTrioCard(anime, Modifier.width(128.dp), onClick, badgeOf(anime))
                }
            }
        }
    }
}

@Composable
private fun FeaturedStudioCard(
    anime: Anime,
    onClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    actionLabel: String? = null,
) {
    val res = LocalContext.current.resources
    val shape = RoundedCornerShape(14.dp)
    val viewsFmt = stringResource(R.string.browse_home_studio_featured, "%1\$s")
    Box(
        modifier
            .fillMaxWidth()
            .height(204.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .clickable { onClick(anime) }
            .semantics(mergeDescendants = true) { contentDescription = anime.title },
    ) {
        // Landscape cover is the point of this card; the poster is only a fallback.
        NetImage(anime.cover.ifBlank { anime.poster }, Modifier.fillMaxSize(), null)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xFF080A10).copy(alpha = 0.14f),
                    0.48f to Color(0xFF080A10).copy(alpha = 0.62f),
                    1f to Color(0xFF080A10).copy(alpha = 0.96f),
                ),
            ),
        )
        Text(
            badgeText ?: viewsFmt.format(compactNumber(res, anime.views)),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF090B11),
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .background(Color(0xFFFBBF24), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    anime.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.4.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    listOfNotNull(
                        typeLabel(res, anime.type).takeIf { it.isNotBlank() },
                        // The API's `year` is wrong for older catalogue entries (every Ghibli title reports 2024 while
                        // `aired_start` holds the real date), so use displayYear, which prefers the date.
                        anime.displayYear.takeIf { it.isNotBlank() },
                        anime.genres
                            .take(2)
                            .takeIf { it.isNotEmpty() }
                            ?.joinToString(" · "),
                    ).joinToString(" · "),
                    fontSize = 11.5.sp,
                    color = Color(0xFFB8C0D0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(
                Modifier
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp), tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text(
                    actionLabel ?: stringResource(R.string.browse_watch),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun PosterTrioCard(
    anime: Anime,
    modifier: Modifier,
    onClick: (Anime) -> Unit,
    badgeText: String? = null,
) {
    val res = LocalContext.current.resources
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(170.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .clickable { onClick(anime) }
            .semantics(mergeDescendants = true) { contentDescription = anime.title },
    ) {
        NetImage(anime.poster.ifBlank { anime.cover }, Modifier.fillMaxSize(), null)
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(94.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF080A10).copy(alpha = 0f),
                        0.55f to Color(0xFF080A10).copy(alpha = 0.80f),
                        1f to Color(0xFF080A10).copy(alpha = 0.96f),
                    ),
                ),
        )
        Text(
            badgeText ?: compactNumber(res, anime.views),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFBBF24),
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(Color(0xFF080A10).copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
        )
        Text(
            anime.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 14.4.sp,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 9.dp, end = 9.dp, bottom = 10.dp),
        )
    }
}

/**
 * Cinema-ticket outline: a rounded rectangle with a semicircular notch cut into the top and bottom
 * edges at [notchX] (the poster seam), matching the reference's `_buildCinemaTicketPath`.
 */
private class TicketShape(
    private val corner: Dp,
    private val notchX: Dp,
    private val notchRadius: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = with(density) { corner.toPx() }.coerceAtMost(size.minDimension / 2f)
        val nr = with(density) { notchRadius.toPx() }
        // Compose may request the outline at Size.Zero before the node is measured. The notch clamp
        // range would then be empty (min > max) and coerceIn would throw; fall back to a plain
        // rounded rectangle whenever the surface is too narrow to hold the notch.
        val min = r + nr + 2f
        val max = size.width - r - nr - 2f
        val w = size.width
        val h = size.height
        if (max <= min) {
            return Outline.Rounded(RoundRect(Rect(0f, 0f, w, h), CornerRadius(r, r)))
        }
        val nx = with(density) { notchX.toPx() }.coerceIn(min, max)
        val path =
            Path().apply {
                moveTo(r, 0f)
                lineTo(nx - nr, 0f)
                arcTo(Rect(nx - nr, -nr, nx + nr, nr), 180f, -180f, false)
                lineTo(w - r, 0f)
                arcTo(Rect(w - 2 * r, 0f, w, 2 * r), -90f, 90f, false)
                lineTo(w, h - r)
                arcTo(Rect(w - 2 * r, h - 2 * r, w, h), 0f, 90f, false)
                lineTo(nx + nr, h)
                arcTo(Rect(nx - nr, h - nr, nx + nr, h + nr), 0f, -180f, false)
                lineTo(r, h)
                arcTo(Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
                lineTo(0f, r)
                arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
                close()
            }
        return Outline.Generic(path)
    }
}

/** One feed section: emphasized shared header, 20dp rhythm between sections, 12dp down to the row. */
@Composable
private fun Section(
    title: String,
    subtitle: String? = null,
    onSeeAll: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(top = 20.dp)) {
        SectionHeader(title, subtitle = subtitle, onSeeAll = onSeeAll)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** Floating M3 top bar: transparent over the surface at rest, tonal surfaceContainer once scrolled. */
@Composable
fun HomeTopBar(
    solid: Boolean,
    syncing: Boolean,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    /** True when a full-bleed hero sits behind the bar, so its glyphs must be light on the artwork. */
    overImage: Boolean = false,
    /** Label kategori beranda di kanan atas (mis. "Anime"/"Novel"); null menyembunyikan switch. */
    categoryLabel: String? = null,
    onCategoryClick: () -> Unit = {},
) {
    val bg by animateColorAsState(
        if (solid) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
        tween(Motion.Medium, easing = Motion.Emphasized),
        label = "topbarBg",
    )
    // Over artwork the wordmark goes white with the bar; once the bar solidifies it returns to the theme.
    val floating = overImage && !solid
    Column(Modifier.background(bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Search lives in the bottom bar and settings in Profil; the header keeps only the wordmark.
            Wordmark()
            Spacer(Modifier.weight(1f))
            if (categoryLabel != null) CategorySwitchButton(categoryLabel, floating, onCategoryClick)
        }
        RefreshHairline(syncing)
    }
}

/** Switch kategori di kanan atas top bar: teks kategori aktif + panah; ketuk untuk pindah kategori. */
@Suppress("FunctionNaming")
@Composable
private fun CategorySwitchButton(
    label: String,
    onDark: Boolean,
    onClick: () -> Unit,
) {
    val color = if (onDark) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.clickable { onClick() }.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (
                    fadeIn(
                        androidx.compose.animation.core
                            .tween(160),
                    ) +
                        slideInVertically(
                            androidx.compose.animation.core
                                .tween(160),
                        ) { it / 2 }
                ) togetherWith
                    (
                        fadeOut(
                            androidx.compose.animation.core
                                .tween(120),
                        ) +
                            slideOutVertically(
                                androidx.compose.animation.core
                                    .tween(120),
                            ) { -it / 2 }
                    )
            },
            label = "kategoriSwitch",
        ) { target ->
            Text(
                target,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = color,
            )
        }
        Icon(
            androidx.compose.material.icons.Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = color,
            modifier = Modifier.padding(start = 2.dp).size(18.dp),
        )
    }
}

@Composable
fun Wordmark() {
    Image(
        painter = painterResource(R.drawable.kahoon_wordmark),
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier.height(30.dp),
    )
}

/** The API's images are small: decode one tiny and blur it, so the stretched backdrop never shows its pixels. */
@Suppress("FunctionNaming", "UnusedPrivateMember")
@Composable
private fun AmbientBackdrop(
    url: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    AsyncImage(
        // Own cache key, so this tiny bitmap never stands in for the sharp poster. Below Android 12 blur is a no-op; the upscale still softens it.
        model =
            remember(url) {
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .size(64)
                    .memoryCacheKey("$url#ambient")
                    .crossfade(250)
                    .build()
            },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh).blur(36.dp, BlurredEdgeTreatment.Rectangle),
    )
}

/**
 * Featured hero: the artwork runs edge to edge behind the status bar, a scrim carries the
 * title and actions, and the page colour takes over at the bottom so it melts into the feed.
 * Auto-advances every 6s; the dots double as the position indicator.
 */
@Composable
fun HeroPager(
    items: List<Anime>,
    favoriteIds: Set<String>,
    onToggleFavorite: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (Anime) -> Unit,
    /** CTA label; defaults to "Tonton" for anime. Novel/Komik pass a reading label. */
    actionLabel: String? = null,
    /** Swaps the play glyph for a book glyph on Novel/Komik heroes. */
    reading: Boolean = false,
) {
    val resolvedActionLabel = actionLabel ?: stringResource(R.string.browse_watch)
    val actionIcon = if (reading) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.PlayArrow
    val pager = rememberPagerState { items.size }
    LaunchedEffect(pager, items.size) {
        while (items.size > 1) {
            delay(6_000)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % items.size)
        }
    }
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val height = heroBleedHeightDp(LocalDensity.current.fontScale, screenHeight).dp
    Box(modifier.fillMaxWidth().height(height)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { page ->
            HeroSlide(
                anime = items[page],
                page = page,
                pageCount = items.size,
                currentPage = pager.currentPage,
                favorite = items[page].id in favoriteIds,
                onToggleFavorite = onToggleFavorite,
                onOpen = onOpen,
                actionLabel = resolvedActionLabel,
                actionIcon = actionIcon,
            )
        }
    }
}

/**
 * One hero page. The artwork is the backdrop itself — no inset card, no separate poster — so the
 * top of Beranda reads as a poster wall rather than a carousel of tiles.
 */
@Composable
private fun HeroSlide(
    anime: Anime,
    page: Int,
    pageCount: Int,
    currentPage: Int,
    favorite: Boolean,
    onToggleFavorite: (Anime) -> Unit,
    onOpen: (Anime) -> Unit,
    actionLabel: String,
    actionIcon: ImageVector,
) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val res = LocalContext.current.resources
    // The hero box is tall (≈0.73), so the 2:3 portrait poster fills it almost exactly and keeps much
    // more of the artwork than the 16:9 cover, which the crop turns into a blurry close-up. The cover
    // is only the fallback for titles the backend ships without a portrait poster.
    val heroArt = anime.poster.ifBlank { anime.cover }
    // Record the raw artwork (not the scrim) so the glass save button refracts the poster itself.
    val heroBackdrop = rememberLayerBackdrop()
    val glassEnabled = isRenderEffectSupported()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (glassEnabled) Modifier.layerBackdrop(heroBackdrop) else Modifier),
        ) {
            NetImage(
                heroArt,
                Modifier
                    .fillMaxSize()
                    .pressScale(press)
                    // No shared key: the hero shows the portrait poster, the detail header shows the wide
                    // cover — morphing one into the other reads as the artwork changing, not moving.
                    .clickable(interactionSource = press, indication = null) { onOpen(anime) },
                anime.title,
            )
        }
        // Dark enough at the top for the status bar and the floating top bar, dark behind the
        // text in BOTH themes (white type over artwork), then the page colour at the very bottom.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.42f),
                    0.26f to Color.Transparent,
                    0.52f to ImageScrim.copy(alpha = 0.55f),
                    0.84f to ImageScrim.copy(alpha = 0.94f),
                    1f to colors.background,
                ),
            ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    stringResource(R.string.browse_hero_rank, page + 1),
                    container = colors.primary,
                    content = colors.onPrimary,
                )
                val kind =
                    listOf(
                        anime.type
                            .takeIf { it.isNotBlank() }
                            ?.let { typeLabel(res, it) }
                            .orEmpty(),
                        anime.displayYear,
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                if (kind.isNotBlank()) {
                    Pill(kind, container = Color.White.copy(alpha = 0.18f), content = Color.White)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                anime.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                anime.genres.take(3).joinToString(" · ").ifBlank {
                    stringResource(R.string.browse_views, compactNumber(res, anime.views))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { onOpen(anime) },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Icon(actionIcon, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.width(8.dp))
                // Kept from the old card: the hero is the fastest way to save a title. Dark glass over
                // the poster keeps the white glyph readable; the saved state fills with the accent.
                FilledTonalIconButton(
                    onClick = { onToggleFavorite(anime) },
                    modifier =
                        Modifier
                            .size(50.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                tint = if (favorite) colors.primary else Color(0xFF121521),
                                tintStrength = if (favorite) 0.72f else 0.26f,
                                dark = true,
                                backdrop = heroBackdrop.takeIf { glassEnabled },
                                blur = 5.5.dp,
                                lensHeight = 18.dp,
                                lensAmount = 20.dp,
                            ),
                    colors =
                        IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                        ),
                ) {
                    Icon(
                        if (favorite) Icons.Rounded.Check else Icons.Rounded.Add,
                        if (favorite) {
                            stringResource(R.string.browse_remove_from_library)
                        } else {
                            stringResource(R.string.browse_add_to_library)
                        },
                        tint = if (favorite) colors.onPrimary else Color.White,
                    )
                }
            }
            if (pageCount > 1) {
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(pageCount) { i ->
                        val selected = currentPage == i
                        val w by animateDpAsState(
                            if (selected) 20.dp else 6.dp,
                            spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
                            label = "dot",
                        )
                        Box(
                            Modifier
                                .height(6.dp)
                                .width(w)
                                .clip(CircleShape)
                                .background(
                                    if (selected) {
                                        colors.primary
                                    } else {
                                        Color.White.copy(alpha = 0.35f)
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Terpopuler: a vertical chart of gradient cards. The poster sits left, a rank-tinted wash bleeds to the right under
 * the title, and the rank numeral is drawn in that same gradient. Ranks 1–3 get gold / blue / violet, the rest slate.
 */
@Suppress("FunctionNaming")
@Composable
fun PopularChart(
    items: List<Anime>,
    onClick: (Anime) -> Unit,
    origin: String,
) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        items.forEachIndexed { index, anime ->
            PopularRow(anime, index + 1, origin, onClick)
        }
    }
}

/** Colour pair for a rank: 1 gold, 2 sky blue, 3 lavender; the rest neutral slate. */
private fun rankColors(rank: Int): Pair<Color, Color> =
    when (rank) {
        1 -> Color(0xFFFFCB57) to Color(0xFFFF7A2F)
        2 -> Color(0xFF7FB2FF) to Color(0xFF3B6BFF)
        3 -> Color(0xFFC99BFF) to Color(0xFF7B4DFF)
        else -> Color(0xFF93A0B8) to Color(0xFF5E6A82)
    }

@Suppress("FunctionNaming")
@Composable
private fun PopularRow(
    anime: Anime,
    rank: Int,
    origin: String,
    onClick: (Anime) -> Unit,
) {
    val res = LocalContext.current.resources
    val (c1, c2) = rankColors(rank)
    val shape = RoundedCornerShape(16.dp)
    val press = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .pressScale(press)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .clickable(interactionSource = press, indication = LocalIndication.current) { onClick(anime) }
            .semantics(mergeDescendants = true) { contentDescription = anime.title },
    ) {
        // Rank-tinted wash: strongest at the poster edge, fading out to the right.
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to c1.copy(alpha = 0.55f),
                    0.20f to c1.copy(alpha = 0.34f),
                    0.62f to c1.copy(alpha = 0.08f),
                    1f to Color.Transparent,
                ),
            ),
        )
        NetImage(
            anime.poster.ifBlank { anime.cover },
            Modifier.fillMaxHeight().width(72.dp).sharedKey(sharedPosterKey(anime.id, origin)),
            anime.title,
        )
        Column(Modifier.align(Alignment.CenterStart).padding(start = 86.dp, end = 78.dp)) {
            Text(
                anime.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta =
                listOf(
                    typeLabel(res, anime.type).takeIf { it.isNotBlank() },
                    anime.displayYear.takeIf { it.isNotBlank() },
                    anime.views.takeIf { it > 0 }?.let { compactNumber(res, it) + " ditonton" },
                ).filterNotNull().joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFC7D0E2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        Text(
            "$rank",
            style =
                TextStyle(
                    fontFamily = PlusJakarta,
                    fontSize = 52.sp,
                    lineHeight = 52.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.04).em,
                    brush = Brush.linearGradient(listOf(c1, c2)),
                ),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
        )
    }
}
