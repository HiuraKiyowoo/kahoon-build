package com.kahoon.app.ui.library

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.CollectionListRepository
import com.kahoon.app.data.DownloadItem
import com.kahoon.app.data.DownloadRepository
import com.kahoon.app.data.DownloadState
import com.kahoon.app.data.LibraryRepository
import com.kahoon.app.data.ProfileUi
import com.kahoon.app.data.local.CollectionItemEntity
import com.kahoon.app.data.local.CollectionListEntity
import com.kahoon.app.data.local.CollectionStatus
import com.kahoon.app.data.local.ContentPreferenceEntity
import com.kahoon.app.data.local.DownloadEntity
import com.kahoon.app.data.local.FavoriteEntity
import com.kahoon.app.data.local.FavoriteSort
import com.kahoon.app.data.local.MangaFavoriteEntity
import com.kahoon.app.data.local.MangaHistoryEntity
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.local.WatchHistoryEntity
import com.kahoon.app.data.manga.MangaLibrary
import com.kahoon.app.data.novel.Novel
import com.kahoon.app.data.novel.NovelProgress
import com.kahoon.app.data.novel.NovelRepository
import com.kahoon.app.ui.components.AddToListDialog
import com.kahoon.app.ui.components.CoachMarks
import com.kahoon.app.ui.components.CoachStep
import com.kahoon.app.ui.components.CoachTargets
import com.kahoon.app.ui.components.IconWithTooltip
import com.kahoon.app.ui.components.ImageScrim
import com.kahoon.app.ui.components.ListNameDialog
import com.kahoon.app.ui.components.LocalCoachTargets
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.MessageState
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.PosterCard
import com.kahoon.app.ui.components.TagChip
import com.kahoon.app.ui.components.coachTarget
import com.kahoon.app.ui.components.rememberTour
import com.kahoon.app.ui.motion.OpenAnime
import com.kahoon.app.ui.motion.sharedEpisodeKey
import com.kahoon.app.ui.motion.sharedKey
import com.kahoon.app.ui.navigation.sourceParts
import com.kahoon.app.ui.profile.ProfileViewModel
import com.kahoon.app.ui.stats.WeekSummary
import com.kahoon.app.ui.stats.watchTimeLabel
import com.kahoon.app.ui.stats.weekSummary
import com.kahoon.app.util.epochDay
import com.kahoon.app.util.formatBytes
import com.kahoon.app.util.historyDayLabel
import com.kahoon.app.util.kahoonViewModel
import com.kahoon.app.util.remainingLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEY_WATCH = "w:"
private const val KEY_MANGA = "m:"
private const val KEY_NOVEL = "n:"

class LibraryViewModel(
    private val library: LibraryRepository,
    private val downloadRepo: DownloadRepository,
    private val settings: SettingsStore,
    private val collections: CollectionListRepository,
    private val manga: MangaLibrary,
    private val novelRepo: NovelRepository,
    private val refreshHomeSurfaces: () -> Unit = {},
) : ViewModel() {
    val downloads: StateFlow<List<DownloadItem>?> =
        downloadRepo.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun deleteDownload(episodeId: String) = viewModelScope.launch { downloadRepo.delete(episodeId) }

    val history: StateFlow<List<WatchHistoryEntity>?> =
        library.continueWatching(500).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val favorites: StateFlow<List<FavoriteEntity>?> =
        library.favoriteList.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val mangaHistory: StateFlow<List<MangaHistoryEntity>?> =
        manga.continueReading.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val mangaFavorites: StateFlow<List<MangaFavoriteEntity>?> =
        manga.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val novelBookmarks: StateFlow<Set<String>?> =
        settings.novelBookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val novelProgress: StateFlow<Map<String, NovelProgress>?> =
        settings.novelProgress.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _novelCatalog = MutableStateFlow<Map<String, Novel>>(emptyMap())
    val novelCatalog: StateFlow<Map<String, Novel>> = _novelCatalog

    init {
        viewModelScope.launch {
            val catalog = runCatching { novelRepo.cachedCatalog() ?: novelRepo.catalog() }.getOrNull()
            if (catalog != null) _novelCatalog.value = catalog.associateBy { it.slug }
        }
    }

    val favoriteSort: StateFlow<FavoriteSort> =
        settings.favoriteSort.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoriteSort.ADDED)

    fun setFavoriteSort(sort: FavoriteSort) = viewModelScope.launch { settings.setFavoriteSort(sort) }

    /** Favourites in the chosen order, each with its count of new episodes (0 when nothing new). */
    val favoriteCards: StateFlow<List<Pair<FavoriteEntity, Int>>?> =
        combine(library.favoriteList, library.allHistory, settings.notifyBaselines, settings.favoriteSort) { favs, all, baselines, sort ->
            val byAnime = all.groupBy { it.animeId }
            val lastWatched = byAnime.mapValues { (_, rows) -> rows.maxOf { it.updatedAt } }
            sortFavorites(favs, lastWatched, sort).map { fav ->
                val watched = byAnime[fav.animeId].orEmpty().map { it.episodeNumber }
                fav to newEpisodeCount(baselines[fav.animeId], watched)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Finished downloads of episodes already watched to the end. */
    val week: StateFlow<WeekSummary?> =
        combine(library.allHistory, library.watchDaily) { h, d -> weekSummary(h, d, epochDay(System.currentTimeMillis())) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val watched: StateFlow<List<DownloadItem>> =
        combine(downloadRepo.downloads, library.allHistory) { dls, all -> watchedDownloads(dls, all.associateBy { it.episodeId }) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteWatched() = viewModelScope.launch { watched.value.forEach { downloadRepo.delete(it.entity.episodeId) } }

    private val _selection = MutableStateFlow<Set<String>>(emptySet())

    /** Unified keys picked in multi-select mode (Riwayat or Favorit); empty means not selecting. */
    val selection: StateFlow<Set<String>> = _selection

    fun toggleSelect(key: String) = _selection.update { if (key in it) it - key else it + key }

    fun clearSelection() {
        _selection.value = emptySet()
    }

    /** [page] 0 = Riwayat, 1 = Favorit. */
    fun deleteSelected(page: Int) =
        viewModelScope.launch {
            val keys = _selection.value
            when (page) {
                0 -> {
                    keys.forEach { key ->
                        when {
                            key.startsWith(KEY_WATCH) -> library.removeFromHistory(key.removePrefix(KEY_WATCH))
                            key.startsWith(KEY_MANGA) -> manga.removeManga(key.removePrefix(KEY_MANGA))
                            key.startsWith(KEY_NOVEL) -> settings.clearNovelProgress(key.removePrefix(KEY_NOVEL))
                        }
                    }
                }

                1 -> {
                    keys.forEach { key ->
                        when {
                            key.startsWith(KEY_WATCH) -> {
                                val id = key.removePrefix(KEY_WATCH)
                                val fav = favorites.value.orEmpty().firstOrNull { it.animeId == id }
                                if (fav != null) {
                                    library.setFavorite(fav.toAnime(), false)
                                } else {
                                    library.setFavorite(Anime(id = id, title = "", poster = "", cover = ""), false)
                                }
                            }

                            key.startsWith(KEY_MANGA) -> {
                                manga.removeFavorite(key.removePrefix(KEY_MANGA))
                            }

                            key.startsWith(KEY_NOVEL) -> {
                                settings.removeNovelBookmark(key.removePrefix(KEY_NOVEL))
                            }
                        }
                    }
                }
            }
            clearSelection()
            if (page == 0) refreshHomeSurfaces()
        }

    fun removeHistory(animeId: String) =
        viewModelScope.launch {
            library.removeFromHistory(animeId)
            refreshHomeSurfaces()
        }

    fun removeMangaHistory(mangaId: String) = viewModelScope.launch { manga.removeManga(mangaId) }

    fun removeNovelHistory(slug: String) = viewModelScope.launch { settings.clearNovelProgress(slug) }

    fun clearHistory() =
        viewModelScope.launch {
            library.clearHistory()
            manga.clearHistory()
            settings.clearNovelProgress(null)
            refreshHomeSurfaces()
        }

    /** Custom collection lists: the chips, their titles, and per-title personal ratings for the cards. */
    val lists: StateFlow<List<CollectionListEntity>> =
        collections.lists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val listItems: StateFlow<List<CollectionItemEntity>> =
        collections.items.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val animePreferences: StateFlow<Map<String, ContentPreferenceEntity>> =
        library
            .titlePreferences()
            .map { prefs -> prefs.filter { it.mediaType == "ANIME" }.associateBy { it.contentId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun createList(
        name: String,
        emoji: String?,
    ) = viewModelScope.launch { collections.createList(name, emoji) }

    fun renameList(
        id: Long,
        name: String,
        emoji: String?,
    ) = viewModelScope.launch { collections.renameList(id, name, emoji) }

    fun deleteList(id: Long) = viewModelScope.launch { collections.deleteList(id) }

    fun moveList(
        id: Long,
        up: Boolean,
    ) = viewModelScope.launch { collections.moveList(id, up) }

    fun removeFromList(item: CollectionItemEntity) = viewModelScope.launch { collections.removeItem(item.listId, item.mediaType, item.contentId) }

    /** Multi-select: every picked favourite goes into (or comes out of) the chosen list. */
    fun addSelectedToList(listId: Long) = viewModelScope.launch { addSelectionToList(listId) }

    fun removeSelectedFromList(listId: Long) =
        viewModelScope.launch {
            _selection.value.forEach { key ->
                val (mediaType, id) = selectionTarget(key)
                collections.removeItem(listId, mediaType, id)
            }
        }

    fun createListAndAddSelected(
        name: String,
        emoji: String?,
    ) = viewModelScope.launch {
        val id = collections.createList(name, emoji)
        if (id > 0) addSelectionToList(id)
    }

    fun targetOf(key: String): Pair<String, String> = selectionTarget(key)

    private fun selectionTarget(key: String): Pair<String, String> =
        when {
            key.startsWith(KEY_MANGA) -> {
                "MANGA" to key.removePrefix(KEY_MANGA)
            }

            key.startsWith(KEY_NOVEL) -> {
                "NOVEL" to key.removePrefix(KEY_NOVEL)
            }

            else -> {
                val id = key.removePrefix(KEY_WATCH)
                (if (sourceParts(id) != null) "anime" else "ANIME") to id
            }
        }

    private suspend fun addSelectionToList(listId: Long) {
        _selection.value.forEach { key ->
            when {
                key.startsWith(KEY_MANGA) -> {
                    val id = key.removePrefix(KEY_MANGA)
                    mangaFavorites.value.orEmpty().firstOrNull { it.mangaId == id }?.let {
                        collections.addItem(listId, "MANGA", id, it.title, it.coverUrl.orEmpty())
                    }
                }

                key.startsWith(KEY_NOVEL) -> {
                    val slug = key.removePrefix(KEY_NOVEL)
                    val novel = _novelCatalog.value[slug]
                    collections.addItem(listId, "NOVEL", slug, novel?.title ?: slug.replace('-', ' '), novel?.coverUrl.orEmpty())
                }

                key.startsWith(KEY_WATCH) -> {
                    val id = key.removePrefix(KEY_WATCH)
                    val fav = favorites.value.orEmpty().firstOrNull { it.animeId == id } ?: return@forEach
                    val (mediaType, contentId) = selectionTarget(key)
                    collections.addItem(listId, mediaType, contentId, fav.title, fav.poster.ifBlank { fav.cover })
                }
            }
        }
    }
}

fun FavoriteEntity.toAnime() =
    Anime(
        id = animeId,
        title = title,
        poster = poster,
        cover = cover,
        type = type,
        status = status,
        year = year,
        genres = genres.split(',').filter { it.isNotBlank() },
    )

@Suppress("FunctionNaming")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryRoute(
    onAnimeClick: OpenAnime,
    onResume: (WatchHistoryEntity) -> Unit,
    onPlayDownload: (DownloadEntity) -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onMangaClick: (String) -> Unit,
    onMangaRead: (String, String) -> Unit = { _, _ -> },
    onNovelClick: (String) -> Unit = {},
    onNovelRead: (String, String) -> Unit = { _, _ -> },
    onHentaiClick: (String, String) -> Unit = { _, _ -> },
    onHentaiResume: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onOpenManga: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onQrSend: () -> Unit = {},
    onQrReceive: () -> Unit = {},
) {
    val vm: LibraryViewModel =
        kahoonViewModel { c, _ ->
            LibraryViewModel(
                c.libraryRepository,
                c.downloadRepository,
                c.settingsStore,
                c.collectionListRepository,
                c.mangaLibrary,
                c.novelRepository,
                c::refreshHomeSurfaces,
            )
        }
    val profileVm: ProfileViewModel = kahoonViewModel { c, _ -> ProfileViewModel(c.profileRepository) }
    val profile by profileVm.ui.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favoriteCards by vm.favoriteCards.collectAsStateWithLifecycle()
    val favoriteSort by vm.favoriteSort.collectAsStateWithLifecycle()
    val mangaHistory by vm.mangaHistory.collectAsStateWithLifecycle()
    val mangaFavorites by vm.mangaFavorites.collectAsStateWithLifecycle()
    val novelBookmarks by vm.novelBookmarks.collectAsStateWithLifecycle()
    val novelProgress by vm.novelProgress.collectAsStateWithLifecycle()
    val novelCatalog by vm.novelCatalog.collectAsStateWithLifecycle()
    val watched by vm.watched.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val week by vm.week.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val listItems by vm.listItems.collectAsStateWithLifecycle()
    val animePreferences by vm.animePreferences.collectAsStateWithLifecycle()
    var mediaFilter by rememberSaveable { mutableStateOf(MediaFilter.ALL.name) }
    val pager = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    // Which Koleksi tab is open: Riwayat (permanent), Semua (favourites) or a custom list's id.
    var collectionTab by rememberSaveable { mutableStateOf(TAB_HISTORY) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var addToListOpen by remember { mutableStateOf(false) }
    var transferChooser by remember { mutableStateOf(false) }
    var createListOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CollectionListEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<CollectionListEntity?>(null) }
    val selecting = selection.isNotEmpty()
    // Multi-select deletes history entries on Riwayat and favourites on Semua.
    val selectionPage = if (collectionTab == TAB_HISTORY) 0 else 1

    // A deleted list cannot stay selected; fall back to Semua.
    LaunchedEffect(lists, collectionTab) {
        if (collectionTab > 0 && lists.none { it.id == collectionTab }) collectionTab = TAB_ALL
    }
    // Selection belongs to one tab; leaving it (or pressing back) ends multi-select without deleting anything.
    LaunchedEffect(pager.currentPage, collectionTab) { vm.clearSelection() }
    BackHandler(enabled = selecting) { vm.clearSelection() }

    val tourTargets = remember { CoachTargets() }
    val profileTour = rememberTour("profile")
    val tourSteps =
        listOf(
            CoachStep("profile-banner", stringResource(R.string.tour_profile_banner_title), stringResource(R.string.tour_profile_banner_text)),
            CoachStep("profile-actions", stringResource(R.string.tour_profile_actions_title), stringResource(R.string.tour_profile_actions_text)),
            CoachStep("profile-tabs", stringResource(R.string.tour_profile_tabs_title), stringResource(R.string.tour_profile_tabs_text)),
            CoachStep("profile-history", stringResource(R.string.tour_profile_history_title), stringResource(R.string.tour_profile_history_text)),
        )
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCoachTargets provides tourTargets) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (selecting) {
                        IconButton(onClick = { vm.clearSelection() }, modifier = Modifier.padding(end = 4.dp)) { Icon(Icons.Rounded.Close, stringResource(R.string.mine_cancel_select)) }
                        Text(stringResource(R.string.mine_selected_count, selection.size), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        // Adding to a list is a favourites action; the Riwayat tab only offers delete.
                        if (pager.currentPage == 0 && collectionTab == TAB_ALL) {
                            FilledTonalIconButton(onClick = { addToListOpen = true }) {
                                Icon(Icons.Rounded.PlaylistAdd, stringResource(R.string.mine_list_add_selected))
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        FilledTonalIconButton(
                            onClick = {
                                if (selection.size >= 2) confirmDeleteSelected = true else vm.deleteSelected(selectionPage)
                            },
                            colors =
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                        ) { Icon(Icons.Rounded.Delete, stringResource(R.string.mine_delete_selected)) }
                    } else {
                        Text(stringResource(R.string.common_tab_profile), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                        val hasAnyHistory = !history.isNullOrEmpty() || !mangaHistory.isNullOrEmpty() || !novelProgress.isNullOrEmpty()
                        if (pager.currentPage == 0 && collectionTab == TAB_HISTORY && hasAnyHistory) {
                            IconButton(onClick = { confirmClear = true }) { Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.mine_clear_history)) }
                        }
                        Row(Modifier.coachTarget("profile-actions"), verticalAlignment = Alignment.CenterVertically) {
                            IconWithTooltip(stringResource(R.string.mine_qr_transfer), Icons.Rounded.QrCode2, { transferChooser = true })
                            IconWithTooltip(stringResource(R.string.mine_settings), Icons.Rounded.Settings, onSettings)
                        }
                    }
                }
                ProfileBanner(
                    profile = profile,
                    historyCount = (history?.size ?: 0) + (mangaHistory?.size ?: 0) + (novelProgress?.size ?: 0),
                    favoriteCount = (favorites?.size ?: 0) + (mangaFavorites?.size ?: 0) + (novelBookmarks?.size ?: 0),
                    downloadCount = downloads?.size ?: 0,
                    onOpenProfile = onOpenProfile,
                    modifier = Modifier.padding(bottom = 10.dp).coachTarget("profile-banner"),
                )
                week?.takeIf { !selecting }?.let { WeekCard(it, onStats) }
                Box(Modifier.coachTarget("profile-tabs")) {
                    SegmentedTabs(
                        listOf(R.string.mine_tab_collection to favorites?.size, R.string.mine_tab_downloads to downloads?.size)
                            .map { (label, count) -> stringResource(label).let { if (count != null && count > 0) stringResource(R.string.mine_tab_with_count, it, count) else it } },
                        selected = pager.currentPage,
                        onSelect = { scope.launch { pager.animateScrollToPage(it) } },
                    )
                }
                HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
                    when (page) {
                        0 -> {
                            Column(Modifier.fillMaxSize()) {
                                CollectionTabs(lists, collectionTab, onSelect = { collectionTab = it }, onCreate = { createListOpen = true })
                                if (collectionTab == TAB_HISTORY || collectionTab == TAB_ALL) {
                                    MediaFilterRow(mediaFilter) { mediaFilter = it.name }
                                }
                                val openList = lists.firstOrNull { it.id == collectionTab }
                                // Manage affordance for the open custom list only; Riwayat and Semua have none.
                                if (openList != null) {
                                    ListManageRow(
                                        openList,
                                        count = listItems.count { it.listId == openList.id },
                                        canMoveUp = lists.indexOf(openList) > 0,
                                        canMoveDown = lists.indexOf(openList) < lists.lastIndex,
                                        onMove = { vm.moveList(openList.id, it) },
                                        onRename = { renameTarget = openList },
                                        onDelete = { deleteTarget = openList },
                                        modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                                    )
                                }
                                Box(Modifier.weight(1f).coachTarget("profile-history")) {
                                    when {
                                        collectionTab == TAB_HISTORY -> {
                                            UnifiedHistoryList(
                                                history = history,
                                                mangaHistory = mangaHistory,
                                                novelProgress = novelProgress,
                                                novelCatalog = novelCatalog,
                                                mediaFilter = mediaFilter,
                                                selection = selection,
                                                onToggleSelect = vm::toggleSelect,
                                                onResume = onResume,
                                                onAnimeClick = onAnimeClick,
                                                onMangaRead = onMangaRead,
                                                onNovelClick = onNovelClick,
                                                onNovelRead = onNovelRead,
                                                onHentaiResume = onHentaiResume,
                                                onRemoveWatch = { vm.removeHistory(it) },
                                                onRemoveManga = { vm.removeMangaHistory(it) },
                                                onRemoveNovel = { vm.removeNovelHistory(it) },
                                            )
                                        }

                                        collectionTab == TAB_ALL -> {
                                            UnifiedFavoriteGrid(
                                                favoriteCards = favoriteCards,
                                                mangaFavorites = mangaFavorites,
                                                novelBookmarks = novelBookmarks,
                                                novelCatalog = novelCatalog,
                                                history = history,
                                                mangaHistory = mangaHistory,
                                                novelProgress = novelProgress,
                                                sort = favoriteSort,
                                                onSort = vm::setFavoriteSort,
                                                mediaFilter = mediaFilter,
                                                selection = selection,
                                                onToggleSelect = vm::toggleSelect,
                                                onAnimeClick = onAnimeClick,
                                                onMangaClick = onMangaClick,
                                                onNovelClick = onNovelClick,
                                                onHentaiClick = onHentaiClick,
                                                preferences = animePreferences,
                                            )
                                        }

                                        openList != null -> {
                                            CollectionListGrid(
                                                items = listItems.filter { it.listId == openList.id },
                                                preferences = animePreferences,
                                                onOpenItem = { item ->
                                                    when {
                                                        item.mediaType == "MANGA" -> {
                                                            onMangaClick(item.contentId)
                                                        }

                                                        item.mediaType == "NOVEL" -> {
                                                            onNovelClick(item.contentId)
                                                        }

                                                        sourceParts(item.contentId) != null -> {
                                                            val (pack, slug) = sourceParts(item.contentId)!!
                                                            onHentaiClick(pack, slug)
                                                        }

                                                        else -> {
                                                            onAnimeClick(item.toAnime(), "library-list")
                                                        }
                                                    }
                                                },
                                                onRemoveItem = vm::removeFromList,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(Modifier.fillMaxSize()) {
                                Box(Modifier.weight(1f)) {
                                    DownloadList(downloads, watched, onPlayDownload, onDelete = { vm.deleteDownload(it) }, onDeleteWatched = { vm.deleteWatched() })
                                }
                            }
                        }
                    }
                }
            }
        }
        if (profileTour.pending && !selecting) {
            CoachMarks(steps = tourSteps, targets = tourTargets, onDone = { profileTour.dismiss() })
        }
    }

    if (confirmDeleteSelected) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text(pluralStringResource(R.plurals.mine_delete_items_title, selection.size, selection.size)) },
            text = {
                Text(stringResource(if (selectionPage == 0) R.string.mine_delete_history_selected else R.string.mine_delete_favorites_selected))
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteSelected(selectionPage)
                    confirmDeleteSelected = false
                }) { Text(stringResource(R.string.mine_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteSelected = false }) { Text(stringResource(R.string.mine_cancel)) } },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, null) },
            title = { Text(stringResource(R.string.mine_clear_history_title)) },
            text = { Text(stringResource(R.string.mine_clear_history_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearHistory()
                    confirmClear = false
                }) { Text(stringResource(R.string.mine_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.mine_cancel)) } },
        )
    }

    if (addToListOpen) {
        val selectedTargets = selection.map { vm.targetOf(it) }
        // Checked = the list already holds every selected title; toggling adds/removes all of them.
        val checkedIds =
            lists
                .filter { list ->
                    selectedTargets.isNotEmpty() &&
                        selectedTargets.all { (mediaType, contentId) ->
                            listItems.any { it.listId == list.id && it.mediaType == mediaType && it.contentId == contentId }
                        }
                }.mapTo(HashSet()) { it.id }
        AddToListDialog(
            lists = lists,
            checkedIds = checkedIds,
            onToggle = { listId, add -> if (add) vm.addSelectedToList(listId) else vm.removeSelectedFromList(listId) },
            onCreate = vm::createListAndAddSelected,
            onDismiss = { addToListOpen = false },
        )
    }

    if (createListOpen) {
        ListNameDialog(
            title = stringResource(R.string.mine_list_new_title),
            confirmLabel = stringResource(R.string.mine_list_create),
            onConfirm = { name, emoji ->
                vm.createList(name, emoji)
                createListOpen = false
            },
            onDismiss = { createListOpen = false },
        )
    }
    renameTarget?.let { list ->
        ListNameDialog(
            title = stringResource(R.string.mine_list_rename_title),
            confirmLabel = stringResource(R.string.mine_list_rename),
            initialName = list.name,
            initialEmoji = list.emoji,
            onConfirm = { name, emoji ->
                vm.renameList(list.id, name, emoji)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }
    deleteTarget?.let { list ->
        DeleteListDialog(
            list,
            onConfirm = {
                vm.deleteList(list.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }

    if (transferChooser) {
        AlertDialog(
            onDismissRequest = { transferChooser = false },
            icon = { Icon(Icons.Rounded.QrCode2, null) },
            title = { Text(stringResource(R.string.mine_qr_transfer)) },
            text = {
                Column {
                    Text(stringResource(R.string.mine_qr_transfer_desc), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                transferChooser = false
                                onQrSend()
                            }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.mine_qr_send), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.mine_qr_send_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                transferChooser = false
                                onQrReceive()
                            }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.mine_qr_receive), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.mine_qr_receive_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { transferChooser = false }) { Text(stringResource(R.string.mine_cancel)) } },
        )
    }
}

private enum class MediaFilter(
    @StringRes val label: Int,
) {
    ALL(R.string.mine_media_all),
    ANIME(R.string.mine_media_anime),
    NOVEL(R.string.mine_media_novel),
    KOMIK(R.string.mine_media_komik),
    HENTAI(R.string.mine_media_hentai),
}

private fun mediaOf(name: String): MediaFilter = MediaFilter.entries.firstOrNull { it.name == name } ?: MediaFilter.ALL

@Suppress("FunctionNaming")
@Composable
private fun MediaFilterRow(
    selected: String,
    onSelect: (MediaFilter) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaFilter.entries.forEach { filter ->
            TagChip(stringResource(filter.label), onClick = { onSelect(filter) }, selected = filter.name == selected)
        }
    }
}

private data class LibHistoryItem(
    val key: String,
    val media: MediaFilter,
    val title: String,
    val image: String,
    val badge: String?,
    val subtitle: String,
    val progress: Float?,
    val updatedAt: Long,
    val onClick: () -> Unit,
    val onTitleClick: () -> Unit,
    val onRemove: () -> Unit,
)

@Suppress("FunctionNaming")
@Composable
private fun UnifiedHistoryList(
    history: List<WatchHistoryEntity>?,
    mangaHistory: List<MangaHistoryEntity>?,
    novelProgress: Map<String, NovelProgress>?,
    novelCatalog: Map<String, Novel>,
    mediaFilter: String,
    selection: Set<String>,
    onToggleSelect: (String) -> Unit,
    onResume: (WatchHistoryEntity) -> Unit,
    onAnimeClick: OpenAnime,
    onMangaRead: (String, String) -> Unit,
    onNovelClick: (String) -> Unit,
    onNovelRead: (String, String) -> Unit,
    onHentaiResume: (String, String, String, String) -> Unit,
    onRemoveWatch: (String) -> Unit,
    onRemoveManga: (String) -> Unit,
    onRemoveNovel: (String) -> Unit,
) {
    if (history == null || mangaHistory == null || novelProgress == null) return
    val res = LocalContext.current.resources
    val filter = mediaOf(mediaFilter)
    val items =
        buildList {
            history.forEach { entry ->
                val src = sourceParts(entry.animeId)
                val media = if (src != null) MediaFilter.HENTAI else MediaFilter.ANIME
                if (filter == MediaFilter.ALL || filter == media) {
                    val subtitle =
                        when {
                            entry.isFinished -> res.getString(R.string.common_finished_watching)
                            else -> remainingLabel(res, entry.positionMs, entry.durationMs) ?: entry.episodeTitle
                        }
                    add(
                        LibHistoryItem(
                            key = KEY_WATCH + entry.animeId,
                            media = media,
                            title = entry.animeTitle,
                            image = entry.episodeThumbnail.ifBlank { entry.animeCover },
                            badge = res.getString(R.string.mine_ep_badge, entry.episodeNumber),
                            subtitle = subtitle,
                            progress = entry.progress,
                            updatedAt = entry.updatedAt,
                            onClick = {
                                if (src != null) {
                                    onHentaiResume(src.first, src.second, entry.episodeId, entry.episodeNumber)
                                } else {
                                    onResume(entry)
                                }
                            },
                            onTitleClick = {
                                onAnimeClick(
                                    Anime(entry.animeId, entry.animeTitle, poster = entry.animePoster, cover = entry.animeCover),
                                    "library-history",
                                )
                            },
                            onRemove = { onRemoveWatch(entry.animeId) },
                        ),
                    )
                }
            }
            mangaHistory.forEach { h ->
                if (filter == MediaFilter.ALL || filter == MediaFilter.KOMIK) {
                    add(
                        LibHistoryItem(
                            key = KEY_MANGA + h.mangaId,
                            media = MediaFilter.KOMIK,
                            title = h.mangaTitle,
                            image = h.coverUrl.orEmpty(),
                            badge = null,
                            subtitle = res.getString(R.string.manga_library_progress, h.chapterLabel, h.page + 1, h.pageCount),
                            progress = if (h.pageCount > 0) (h.page + 1).toFloat() / h.pageCount else null,
                            updatedAt = h.updatedAt,
                            onClick = { onMangaRead(h.mangaId, h.chapterId) },
                            onTitleClick = { onMangaRead(h.mangaId, h.chapterId) },
                            onRemove = { onRemoveManga(h.mangaId) },
                        ),
                    )
                }
            }
            novelProgress.forEach { (slug, p) ->
                if (filter == MediaFilter.ALL || filter == MediaFilter.NOVEL) {
                    val novel = novelCatalog[slug]
                    val title = novel?.title?.takeIf { it.isNotBlank() } ?: slug.replace('-', ' ')
                    val open = {
                        if (p.chapterSlug.isNotBlank()) onNovelRead(slug, p.chapterSlug) else onNovelClick(slug)
                    }
                    add(
                        LibHistoryItem(
                            key = KEY_NOVEL + slug,
                            media = MediaFilter.NOVEL,
                            title = title,
                            image = novel?.coverUrl.orEmpty(),
                            badge = null,
                            subtitle = p.chapterLabel.ifBlank { title },
                            progress = null,
                            updatedAt = p.updatedAt,
                            onClick = open,
                            onTitleClick = open,
                            onRemove = { onRemoveNovel(slug) },
                        ),
                    )
                }
            }
        }.sortedByDescending { it.updatedAt }

    if (items.isEmpty()) {
        MessageState(Icons.Rounded.History, stringResource(R.string.mine_history_empty_title), message = stringResource(R.string.mine_history_empty_body))
        return
    }
    val groups = items.groupBy { historyDayLabel(res, it.updatedAt) }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp + LocalNavBarPadding.current),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { (day, entries) ->
            item(key = "day-$day") {
                Text(
                    day,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.08.em,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }
            items(entries, key = { it.key }) { entry ->
                LibHistoryRow(
                    entry,
                    selected = entry.key in selection,
                    selecting = selection.isNotEmpty(),
                    onToggleSelect = { onToggleSelect(entry.key) },
                )
            }
        }
    }
}

@Suppress("FunctionNaming")
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibHistoryRow(
    entry: LibHistoryItem,
    selected: Boolean,
    selecting: Boolean,
    onToggleSelect: () -> Unit,
) {
    val selectLabel = stringResource(R.string.common_select)
    val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .combinedClickable(
                onLongClick = onToggleSelect,
                onClick = { if (selecting) onToggleSelect() else entry.onClick() },
            ).semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(selectLabel) {
                            onToggleSelect()
                            true
                        },
                    )
            }.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(132.dp).height(74.dp).clip(MaterialTheme.shapes.small)) {
            NetImage(
                entry.image,
                Modifier.fillMaxSize().clip(MaterialTheme.shapes.small),
                entry.title,
            )
            entry.badge?.let { badge ->
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ImageScrim.copy(alpha = 0.78f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            entry.progress?.let { p ->
                LinearProgressIndicator(
                    progress = { p.coerceIn(0f, 1f) },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                    trackColor = Color.White.copy(alpha = 0.2f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(enabled = !selecting) { entry.onTitleClick() },
            )
            Text(
                entry.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selecting) {
            Icon(
                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                stringResource(if (selected) R.string.common_selected_cd else R.string.mine_not_selected),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            FilledTonalIconButton(
                onClick = entry.onRemove,
                shape = RoundedCornerShape(50),
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                modifier = Modifier.size(40.dp),
            ) { Icon(Icons.Rounded.Close, stringResource(R.string.mine_remove_from_history), Modifier.size(18.dp)) }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun SegmentedTabs(
    titles: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        titles.forEachIndexed { i, title ->
            // Dividers only between two unselected segments, as in the M3 segmented button spec.
            if (i > 0 && i != selected && i - 1 != selected) {
                Box(Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.outlineVariant))
            }
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .background(if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    // Four tabs share a phone's width; a label that still doesn't fit ends in "…" instead of being cut mid-word.
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** The "Semua" tab: every favourite with its status/sort filters and multi-select. */
private data class LibFavItem(
    val key: String,
    val media: MediaFilter,
    val anime: Anime,
    val title: String,
    val addedAt: Long,
    val status: CollectionStatus?,
    val newCount: Int,
    val onClick: () -> Unit,
)

/** The "Semua" tab: every favourite (Anime, Novel, Komik, Hentai) with status/sort filters and multi-select. */
@Suppress("FunctionNaming")
@Composable
private fun UnifiedFavoriteGrid(
    favoriteCards: List<Pair<FavoriteEntity, Int>>?,
    mangaFavorites: List<MangaFavoriteEntity>?,
    novelBookmarks: Set<String>?,
    novelCatalog: Map<String, Novel>,
    history: List<WatchHistoryEntity>?,
    mangaHistory: List<MangaHistoryEntity>?,
    novelProgress: Map<String, NovelProgress>?,
    sort: FavoriteSort,
    onSort: (FavoriteSort) -> Unit,
    mediaFilter: String,
    selection: Set<String>,
    onToggleSelect: (String) -> Unit,
    onAnimeClick: OpenAnime,
    onMangaClick: (String) -> Unit,
    onNovelClick: (String) -> Unit,
    onHentaiClick: (String, String) -> Unit,
    preferences: Map<String, ContentPreferenceEntity>,
) {
    if (favoriteCards == null || mangaFavorites == null || novelBookmarks == null) return
    val res = LocalContext.current.resources
    val selecting = selection.isNotEmpty()
    var statusFilter by rememberSaveable { mutableStateOf<CollectionStatus?>(null) }
    val filter = mediaOf(mediaFilter)

    val allItems =
        buildList {
            favoriteCards.forEach { (fav, newCount) ->
                val src = sourceParts(fav.animeId)
                val media = if (src != null) MediaFilter.HENTAI else MediaFilter.ANIME
                if (filter == MediaFilter.ALL || filter == media) {
                    add(
                        LibFavItem(
                            key = KEY_WATCH + fav.animeId,
                            media = media,
                            anime = fav.toAnime(),
                            title = fav.title,
                            addedAt = fav.addedAt,
                            status = CollectionStatus.entries.firstOrNull { it.name == fav.collectionStatus },
                            newCount = newCount,
                            onClick = {
                                if (src != null) onHentaiClick(src.first, src.second) else onAnimeClick(fav.toAnime(), "library-fav")
                            },
                        ),
                    )
                }
            }
            mangaFavorites.forEach { fav ->
                if (filter == MediaFilter.ALL || filter == MediaFilter.KOMIK) {
                    val cover = fav.coverUrl.orEmpty()
                    add(
                        LibFavItem(
                            key = KEY_MANGA + fav.mangaId,
                            media = MediaFilter.KOMIK,
                            anime = Anime(id = fav.mangaId, title = fav.title, poster = cover, cover = cover),
                            title = fav.title,
                            addedAt = fav.addedAt,
                            status = CollectionStatus.entries.firstOrNull { it.name == fav.collectionStatus },
                            newCount = 0,
                            onClick = { onMangaClick(fav.mangaId) },
                        ),
                    )
                }
            }
            novelBookmarks.forEach { slug ->
                if (filter == MediaFilter.ALL || filter == MediaFilter.NOVEL) {
                    val novel = novelCatalog[slug]
                    val title = novel?.title?.takeIf { it.isNotBlank() } ?: slug.replace('-', ' ')
                    val cover = novel?.coverUrl.orEmpty()
                    add(
                        LibFavItem(
                            key = KEY_NOVEL + slug,
                            media = MediaFilter.NOVEL,
                            anime = Anime(id = slug, title = title, poster = cover, cover = cover),
                            title = title,
                            addedAt = 0L,
                            status = null,
                            newCount = 0,
                            onClick = { onNovelClick(slug) },
                        ),
                    )
                }
            }
        }

    if (allItems.isEmpty()) {
        MessageState(Icons.Rounded.FavoriteBorder, stringResource(R.string.mine_favorites_empty_title), message = stringResource(R.string.mine_favorites_empty_body))
        return
    }

    val lastWatched =
        buildMap {
            history.orEmpty().forEach { entry ->
                val k = KEY_WATCH + entry.animeId
                put(k, maxOf(get(k) ?: 0L, entry.updatedAt))
            }
            mangaHistory.orEmpty().forEach { h ->
                val k = KEY_MANGA + h.mangaId
                put(k, maxOf(get(k) ?: 0L, h.updatedAt))
            }
            novelProgress.orEmpty().forEach { (slug, p) ->
                val k = KEY_NOVEL + slug
                put(k, maxOf(get(k) ?: 0L, p.updatedAt))
            }
        }
    val sorted =
        when (sort) {
            FavoriteSort.ADDED -> {
                allItems.sortedByDescending { it.addedAt }
            }

            FavoriteSort.TITLE -> {
                allItems.sortedBy { it.title.lowercase() }
            }

            FavoriteSort.LAST_WATCHED -> {
                allItems.sortedWith(
                    compareByDescending<LibFavItem> { lastWatched[it.key] ?: Long.MIN_VALUE }.thenByDescending { it.addedAt },
                )
            }
        }
    val shown = statusFilter?.let { s -> sorted.filter { it.media == MediaFilter.NOVEL || it.status == s } } ?: sorted

    LazyVerticalGrid(
        columns = GridCells.Adaptive(108.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp + LocalNavBarPadding.current),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "sort", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagChip(stringResource(R.string.ux_status_all), onClick = { statusFilter = null }, selected = statusFilter == null)
                    CollectionStatus.entries.forEach { option ->
                        TagChip(stringResource(option.collectionLabel()), onClick = { statusFilter = option }, selected = option == statusFilter)
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FavoriteSort.entries.forEach { option ->
                        TagChip(stringResource(option.label), onClick = { onSort(option) }, selected = option == sort)
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item(key = "emptyFilter", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(R.string.ux_collection_empty_filter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        items(shown, key = { it.key }) { item ->
            PosterCard(
                item.anime,
                onClick = { if (selecting) onToggleSelect(item.key) else item.onClick() },
                sharedOrigin = "library-fav",
                badge = newBadgeLabel(res, item.newCount),
                onLongClick = { onToggleSelect(item.key) },
                selected = item.key in selection,
                rating = preferences[item.anime.id]?.personalRating ?: 0,
            )
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun CollectionListGrid(
    items: List<CollectionItemEntity>,
    preferences: Map<String, ContentPreferenceEntity>,
    onOpenItem: (CollectionItemEntity) -> Unit,
    onRemoveItem: (CollectionItemEntity) -> Unit,
) {
    if (items.isEmpty()) {
        MessageState(Icons.Rounded.PlaylistAdd, stringResource(R.string.mine_list_empty_title), message = stringResource(R.string.mine_list_empty_body))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(108.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp + LocalNavBarPadding.current),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { "${it.listId}-${it.mediaType}-${it.contentId}" }) { item ->
            PosterCard(
                item.toAnime(),
                onClick = { onOpenItem(item) },
                sharedOrigin = "library-list",
                // Long-press lifts the title out of this list; favourites and status stay untouched.
                onLongClick = { onRemoveItem(item) },
                longClickLabel = stringResource(R.string.mine_list_remove),
                rating = preferences[item.contentId]?.personalRating ?: 0,
            )
        }
    }
}

private fun CollectionStatus.collectionLabel() =
    when (this) {
        CollectionStatus.PLANNED -> R.string.ux_status_planned
        CollectionStatus.IN_PROGRESS -> R.string.ux_status_in_progress
        CollectionStatus.WAITING -> R.string.ux_status_waiting
        CollectionStatus.PAUSED -> R.string.ux_status_paused
        CollectionStatus.COMPLETED -> R.string.ux_status_completed
        CollectionStatus.DROPPED -> R.string.ux_status_dropped
    }

@Composable
private fun DownloadList(
    items: List<DownloadItem>?,
    watched: List<DownloadItem>,
    onPlay: (DownloadEntity) -> Unit,
    onDelete: (String) -> Unit,
    onDeleteWatched: () -> Unit,
    showEmpty: Boolean = true,
) {
    if (items == null) return
    if (items.isEmpty()) {
        if (!showEmpty) return
        MessageState(
            Icons.Rounded.DownloadForOffline,
            stringResource(R.string.mine_downloads_empty_title),
            message = stringResource(R.string.mine_downloads_empty_body),
        )
        return
    }
    var pendingDelete by remember { mutableStateOf<DownloadItem?>(null) }
    var confirmWatched by remember { mutableStateOf(false) }
    val watchedBytes = watched.sumOf { it.totalBytes }
    val res = LocalContext.current.resources
    val doneCount = items.count { it.state == DownloadState.DONE }
    val stored = items.filter { it.state == DownloadState.DONE }.sumOf { it.totalBytes }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp + LocalNavBarPadding.current),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                pluralStringResource(R.plurals.mine_downloads_stored, doneCount, doneCount, formatBytes(res, stored)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
        if (watched.isNotEmpty()) {
            item(key = "watched") {
                FilledTonalButton(
                    onClick = { confirmWatched = true },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.mine_delete_watched, watched.size, formatBytes(res, watchedBytes)))
                }
            }
        }
        items(items, key = { it.entity.episodeId }) { d ->
            val e = d.entity
            val playable = d.state == DownloadState.DONE
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(enabled = playable) { onPlay(e) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(140.dp).aspectRatio(16f / 9f).clip(MaterialTheme.shapes.small)) {
                    NetImage(
                        e.episodeThumbnail.ifBlank { e.animePoster },
                        Modifier.fillMaxSize(),
                        stringResource(R.string.mine_episode_cd, e.animeTitle, e.episodeNumber),
                    )
                    if (playable) {
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .size(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ImageScrim.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayCircle, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(e.animeTitle, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.mine_episode_quality, e.episodeNumber, e.quality), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        when (d.state) {
                            DownloadState.DONE -> formatBytes(LocalContext.current.resources, d.totalBytes)
                            DownloadState.QUEUED -> stringResource(R.string.mine_download_queued)
                            DownloadState.PAUSED -> stringResource(R.string.mine_download_paused)
                            DownloadState.RUNNING -> stringResource(R.string.mine_download_running, (d.progress * 100).toInt(), formatBytes(res, d.downloadedBytes))
                            DownloadState.FAILED -> stringResource(R.string.mine_download_failed)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (d.state == DownloadState.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (d.inProgress) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { d.progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = { pendingDelete = d },
                    shape = RoundedCornerShape(50),
                    colors =
                        IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(if (d.inProgress) Icons.Rounded.Close else Icons.Rounded.Delete, stringResource(if (d.inProgress) R.string.mine_cancel_action else R.string.mine_delete), Modifier.size(18.dp))
                }
            }
        }
    }

    if (confirmWatched) {
        AlertDialog(
            onDismissRequest = { confirmWatched = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, null) },
            title = { Text(pluralStringResource(R.plurals.mine_delete_downloads_title, watched.size, watched.size)) },
            text = { Text(stringResource(R.string.mine_delete_downloads_body, formatBytes(res, watchedBytes))) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWatched()
                    confirmWatched = false
                }) { Text(stringResource(R.string.mine_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmWatched = false }) { Text(stringResource(R.string.mine_cancel)) } },
        )
    }

    pendingDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(if (d.inProgress) R.string.mine_cancel_download_title else R.string.mine_delete_download_title)) },
            text = { Text(stringResource(R.string.mine_download_item, d.entity.animeTitle, d.entity.episodeNumber)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(d.entity.episodeId)
                    pendingDelete = null
                }) { Text(stringResource(if (d.inProgress) R.string.mine_cancel_action else R.string.mine_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.mine_close)) } },
        )
    }
}

/**
 * Identity banner at the top of the Profil tab: avatar, name, level + XP bar and the three
 * collection counters. Tapping it opens the full profile (quests, borders, rename); everything
 * here comes from data the app already owns — no network fields.
 */
@Composable
private fun ProfileBanner(
    profile: ProfileUi?,
    historyCount: Int,
    favoriteCount: Int,
    downloadCount: Int,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = profile?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.profile_default_name)
    val level = profile?.level ?: 1
    val xp = profile?.xp ?: 0L
    val start = profile?.levelStartXp ?: 0L
    val next = profile?.nextLevelXp
    val progress = if (next != null && next > start) ((xp - start).toFloat() / (next - start)).coerceIn(0f, 1f) else 1f
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(20.dp)
    val levelText = stringResource(R.string.mine_profile_level, level)
    val bannerCd = stringResource(R.string.mine_profile_banner_cd, name, level)
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ).border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(onClick = onOpenProfile)
            .semantics(mergeDescendants = true) {
                contentDescription = bannerCd
            }.padding(16.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        name.take(1).uppercase(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        levelText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
                Icon(
                    Icons.Rounded.ArrowForward,
                    null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(13.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent, MaterialTheme.colorScheme.tertiary),
                            ),
                        ),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BannerStat(historyCount, stringResource(R.string.mine_tab_history), Modifier.weight(1f))
                BannerStat(favoriteCount, stringResource(R.string.mine_tab_favorites), Modifier.weight(1f))
                BannerStat(downloadCount, stringResource(R.string.mine_tab_downloads), Modifier.weight(1f))
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun BannerStat(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
    }
}

@Suppress("FunctionNaming")
@Composable
private fun WeekCard(
    week: WeekSummary,
    onClick: () -> Unit,
) {
    val watchedAny = week.watchedMs > 0 || week.episodes > 0
    val summary = pluralStringResource(R.plurals.mine_week_summary, week.episodes, watchTimeLabel(LocalContext.current.resources, week.watchedMs), week.episodes)
    val cd = if (watchedAny) stringResource(R.string.mine_week_cd_watched, summary) else stringResource(R.string.mine_week_cd_empty)
    // Tonal primaryContainer summary card; the bar chart and labels all pair with onPrimaryContainer.
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = cd
            }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.mine_this_week), style = MaterialTheme.typography.labelMedium, color = onContainer.copy(alpha = 0.8f))
            if (watchedAny) {
                Text(summary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = onContainer)
            } else {
                Text(stringResource(R.string.mine_week_start), style = MaterialTheme.typography.bodyMedium, color = onContainer)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val max = (week.days.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(1)
            Canvas(Modifier.width(84.dp).height(32.dp)) {
                val slot = size.width / week.days.size
                val w = slot * 0.6f
                week.days.forEachIndexed { i, d ->
                    val h = (size.height * d.minutes / max).coerceAtLeast(3.dp.toPx())
                    val color = if (i == week.days.lastIndex) onContainer else onContainer.copy(alpha = 0.4f)
                    drawRoundRect(color, Offset(slot * i + (slot - w) / 2, size.height - h), Size(w, h), CornerRadius(w / 2))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.mine_see_stats), style = MaterialTheme.typography.labelLarge, color = onContainer)
                Icon(Icons.Rounded.ArrowForward, null, Modifier.size(16.dp), tint = onContainer)
            }
        }
    }
}
