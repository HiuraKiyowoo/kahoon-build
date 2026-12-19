package com.kahoon.app.ui.novel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import com.kahoon.app.R
import com.kahoon.app.data.CollectionListRepository
import com.kahoon.app.data.local.CollectionListEntity
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.novel.Novel
import com.kahoon.app.data.novel.NovelArt
import com.kahoon.app.data.novel.NovelBook
import com.kahoon.app.data.novel.NovelChapterMeta
import com.kahoon.app.data.novel.NovelEnrichment
import com.kahoon.app.data.novel.NovelProgress
import com.kahoon.app.data.novel.NovelRepository
import com.kahoon.app.data.novel.NovelTranslator
import com.kahoon.app.data.novel.NovelVolume
import com.kahoon.app.data.novel.novelChapterPreview
import com.kahoon.app.data.novel.novelPreviewIndices
import com.kahoon.app.data.novel.novelChaptersBefore
import com.kahoon.app.data.novel.novelReadSet
import com.kahoon.app.ui.components.AddToListDialog
import com.kahoon.app.ui.components.ErrorState
import com.kahoon.app.ui.components.IconWithTooltip
import com.kahoon.app.ui.components.MessageState
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.components.SkeletonBox
import com.kahoon.app.ui.components.fadeToBackground
import com.kahoon.app.ui.components.liquidGlass
import com.kahoon.app.ui.components.readableWidth
import com.kahoon.app.ui.detail.lighten
import com.kahoon.app.ui.detail.posterTint
import com.kahoon.app.ui.detail.washAlpha
import com.kahoon.app.ui.glass.GlassSpec
import com.kahoon.app.ui.glass.GlassSurface
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.layerBackdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.kahoon.app.ui.glass.backdrop.isRenderEffectSupported
import com.kahoon.app.ui.motion.navEnter
import com.kahoon.app.ui.motion.rememberStaggerState
import com.kahoon.app.ui.motion.staggerIn
import com.kahoon.app.ui.theme.AnimeTheme
import com.kahoon.app.util.UiText
import com.kahoon.app.util.compactNumber
import com.kahoon.app.util.kahoonViewModel
import com.kahoon.app.util.loadBitmap
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NovelDetailState(
    val novel: Novel? = null,
    val enrichment: NovelEnrichment? = null,
    val book: NovelBook? = null,
    val loading: Boolean = true,
    val error: UiText? = null,
    val chaptersError: UiText? = null,
    val bookmarked: Boolean = false,
    val progress: NovelProgress? = null,
    /** Chapter yang benar-benar dibaca (bukan sekadar semua chapter sebelum progres terakhir). */
    val readChapters: Set<String> = emptySet(),
    val lists: List<CollectionListEntity> = emptyList(),
    val listMemberships: Set<Long> = emptySet(),
)

class NovelDetailViewModel(
    private val repo: NovelRepository,
    private val settings: SettingsStore,
    private val collections: CollectionListRepository,
    private val slug: String,
) : ViewModel() {
    private val base = MutableStateFlow(NovelDetailState())

    val state: StateFlow<NovelDetailState> = combine(
        base,
        settings.novelBookmarks,
        combine(settings.novelProgress, settings.novelRead, ::Pair),
        collections.lists,
        collections.memberships(MEDIA_TYPE, slug),
    ) { s, bookmarks, progressRead, lists, memberships ->
        val progress = progressRead.first[slug]
        s.copy(
            bookmarked = slug in bookmarks,
            progress = progress,
            // Data lama tanpa novel_read hanya menandai chapter terakhir yang dibuka, bukan yang dilewati.
            readChapters = novelReadSet(progressRead.second, slug, progress?.chapterSlug),
            lists = lists,
            listMemberships = memberships,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovelDetailState())

    init { load() }

    fun retry() = load()

    fun toggleBookmark() {
        viewModelScope.launch { settings.toggleNovelBookmark(slug) }
    }

    fun setChapterRead(chapterSlug: String, read: Boolean) {
        viewModelScope.launch { settings.setNovelChapterRead(slug, chapterSlug, read) }
    }

    /** Tandai semua chapter sebelum [chapterSlug] (urutan baca) sudah dibaca. */
    fun markBefore(chapterSlug: String) {
        val chapters = state.value.book?.allChapters ?: return
        val before = novelChaptersBefore(chapters, chapterSlug)
        if (before.isEmpty()) return
        viewModelScope.launch { settings.setNovelChaptersRead(slug, before) }
    }

    fun toggleList(listId: Long, add: Boolean) {
        val novel = state.value.novel ?: return
        viewModelScope.launch {
            if (add) collections.addItem(listId, MEDIA_TYPE, slug, novel.title, novel.coverUrl)
            else collections.removeItem(listId, MEDIA_TYPE, slug)
        }
    }

    fun createListAndAdd(name: String, emoji: String?) {
        val novel = state.value.novel ?: return
        viewModelScope.launch {
            val listId = collections.createList(name, emoji)
            if (listId > 0) collections.addItem(listId, MEDIA_TYPE, slug, novel.title, novel.coverUrl)
        }
    }

    private fun load() {
        viewModelScope.launch {
            base.value = base.value.copy(loading = true, error = null, chaptersError = null)
            val novel = try {
                repo.novelBySlug(slug)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                base.value = base.value.copy(loading = false, error = UiText(R.string.novel_error_load))
                return@launch
            }
            if (novel == null) {
                base.value = NovelDetailState(loading = false, error = UiText(R.string.novel_error_not_found))
                return@launch
            }
            // Show what the catalog already has, then fill chapters and origin details in parallel.
            base.value = base.value.copy(novel = novel, loading = false, error = null)
            coroutineScope {
                val bookJob = async {
                    try { repo.volumes(slug) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
                }
                val enrichmentJob = async { runCatching { repo.enrichment(slug, novel.source) }.getOrNull() }
                val book = bookJob.await()
                val enrichment = enrichmentJob.await()
                base.value = base.value.copy(
                    book = book,
                    enrichment = enrichment,
                    loading = false,
                    chaptersError = if (book == null) UiText(R.string.novel_error_chapters) else null,
                )
            }
        }
    }

    private companion object {
        const val MEDIA_TYPE = "NOVEL"
    }
}

@Composable
fun NovelDetailRoute(
    slug: String,
    onBack: () -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
) {
    val vm: NovelDetailViewModel = kahoonViewModel(key = "novel-$slug") { c, _ ->
        NovelDetailViewModel(c.novelRepository, c.settingsStore, c.collectionListRepository, slug)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    NovelDetailScreen(
        state = state,
        onBack = onBack,
        onRead = onRead,
        onToggleBookmark = vm::toggleBookmark,
        onToggleList = vm::toggleList,
        onCreateListAndAdd = vm::createListAndAdd,
        onSetChapterRead = vm::setChapterRead,
        onMarkBefore = vm::markBefore,
        onRetry = vm::retry,
    )
}

@Composable
private fun NovelDetailScreen(
    state: NovelDetailState,
    onBack: () -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleList: (Long, Boolean) -> Unit,
    onCreateListAndAdd: (String, String?) -> Unit,
    onSetChapterRead: (String, Boolean) -> Unit,
    onMarkBefore: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val novel = state.novel
    val error = state.error
    val listState = rememberLazyListState()
    val stagger = rememberStaggerState()
    var selectedArt by remember { mutableStateOf<NovelArt?>(null) }
    var addToListOpen by rememberSaveable { mutableStateOf(false) }
    // The page is recorded once; the top bar samples it, so it sits on real content.
    val glassBackdrop = rememberLayerBackdrop()
    val glassEnabled = isRenderEffectSupported()
    // A dark colour from the cover for the header wash and the CTA; null keeps the app's own colours.
    val context = LocalContext.current
    var seed by remember { mutableStateOf<Color?>(null) }
    val tint by produceState<Color?>(null, novel?.coverUrl) {
        val cover = novel?.coverUrl.orEmpty()
        if (cover.isBlank()) {
            seed = null
            value = null
        } else {
            loadBitmap(context, cover, 64)?.let { bitmap ->
                val palette = withContext(Dispatchers.Default) { Palette.from(bitmap).generate() }
                val vibrant = palette.vibrantSwatch?.rgb ?: palette.darkVibrantSwatch?.rgb ?: palette.dominantSwatch?.rgb
                seed = vibrant?.let { Color(it) }
                value = posterTint(palette.darkVibrantSwatch?.rgb, palette.vibrantSwatch?.rgb, palette.dominantSwatch?.rgb)?.let { Color(it) }
            }
        }
    }
    val headerTint by animateColorAsState(tint ?: Color.Transparent, label = "posterTint")
    val solid by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 520 }
    }

    AnimeTheme(seed) {
        Box(Modifier.fillMaxSize()) {
            when {
                novel == null && error != null -> Box(
                    Modifier.fillMaxSize().statusBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) { ErrorState(error, onRetry) }
                novel == null -> NovelDetailSkeleton()
                else -> {
                    val book = state.book
                    val enrichment = state.enrichment
                    val flat = remember(book) { book?.allChapters.orEmpty() }
                    val progress = state.progress
                    val progressChapter = progress?.chapterSlug?.let { s -> flat.firstOrNull { it.slug == s } }
                    val primaryChapter = progressChapter ?: flat.firstOrNull()
                    val synopsis = enrichment?.synopsisFull?.takeIf { it.isNotBlank() } ?: novel.synopsis
                    var newestFirst by rememberSaveable { mutableStateOf(false) }
                    val orderedVolumes = remember(book, newestFirst) {
                        val volumes = book?.volumes.orEmpty().filter { it.chapters.isNotEmpty() }
                        if (newestFirst) volumes.asReversed().map { v -> v.copy(chapters = v.chapters.asReversed()) } else volumes
                    }
                    val volumeKeys = remember(orderedVolumes) {
                        orderedVolumes.mapIndexed { i, v -> v.id.ifBlank { v.name }.ifBlank { "v$i" } }
                    }
                    val progressVolumeKey = remember(orderedVolumes, progressChapter?.slug) {
                        progressChapter?.slug?.let { slug ->
                            orderedVolumes.indexOfFirst { v -> v.chapters.any { it.slug == slug } }
                                .takeIf { it >= 0 }?.let { volumeKeys[it] }
                        }.orEmpty()
                    }
                    // Volume yang sedang terbuka di accordion; "" = ikut volume progres, "-" = semua tertutup.
                    var pickedVolumeKey by rememberSaveable(book?.slug) { mutableStateOf("") }
                    val activeVolumeKey = when {
                        pickedVolumeKey == "-" -> ""
                        pickedVolumeKey in volumeKeys -> pickedVolumeKey
                        else -> progressVolumeKey.takeIf { it in volumeKeys }.orEmpty()
                    }
                    // Preview 5 volume/chapter dulu; sisanya lewat "Lihat semua" (atau long-press untuk tandai baca).
                    var showAllVolumes by rememberSaveable(book?.slug) { mutableStateOf(false) }
                    var expandedChaptersKey by rememberSaveable(book?.slug) { mutableStateOf("") }
                    val readChapters = state.readChapters
                    val chaptersError = state.chaptersError

                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 32.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .readableWidth()
                            .then(if (glassEnabled) Modifier.layerBackdrop(glassBackdrop) else Modifier),
                    ) {
                        item(key = "header") { Header(novel, enrichment, headerTint) }

                        item(key = "stats") {
                            val res = LocalContext.current.resources
                            val viewsLabel = stringResource(R.string.novel_stat_views)
                            val bookmarksLabel = stringResource(R.string.novel_stat_bookmarks)
                            val ratingLabel = stringResource(R.string.novel_stat_rating)
                            val stats = listOfNotNull(
                                novel.rawViews.takeIf { it > 0 }?.let { compactNumber(res, it) to viewsLabel },
                                novel.bookmarkCount.takeIf { it > 0 }?.let { compactNumber(res, it) to bookmarksLabel },
                                novel.rating?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.1f", it) to ratingLabel },
                            )
                            if (stats.isNotEmpty()) {
                                Text(
                                    buildAnnotatedString {
                                        stats.forEachIndexed { i, (value, label) ->
                                            if (i > 0) append("      ")
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append(value) }
                                            append(" $label")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.navEnter().padding(start = 20.dp, end = 20.dp, top = 16.dp),
                                )
                            }
                        }

                        item(key = "actions") {
                            ActionRow(
                                tint = tint,
                                primaryChapter = primaryChapter,
                                progressLabel = progressChapter?.title?.takeIf { it.isNotBlank() } ?: progress?.chapterLabel.orEmpty(),
                                totalChapters = flat.size,
                                chaptersLoading = book == null && chaptersError == null,
                                bookmarked = state.bookmarked,
                                inAnyList = state.listMemberships.isNotEmpty(),
                                onRead = { primaryChapter?.let { onRead(novel.slug, it.slug) } },
                                onToggleBookmark = onToggleBookmark,
                                onAddToList = { addToListOpen = true },
                            )
                        }

                        if (novel.genres.isNotEmpty()) {
                            item(key = "genres") {
                                LazyRow(
                                    Modifier.navEnter(160),
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    itemsIndexed(novel.genres, key = { i, g -> "$i-$g" }) { _, g -> GenrePill(g) }
                                }
                            }
                        }

                        if (synopsis.isNotBlank()) {
                            item(key = "synopsis") { Box(Modifier.navEnter(180)) { Synopsis(synopsis) } }
                        }

                        item(key = "info") {
                            Box(Modifier.navEnter(200)) { InfoTable(novel, enrichment) }
                        }

                        val translators = enrichment?.translators.orEmpty()
                        if (translators.isNotEmpty()) {
                            item(key = "translators") { Translators(translators) }
                        }

                        val arts = book?.arts.orEmpty()
                        if (arts.isNotEmpty()) {
                            item(key = "arts") { ArtGallery(arts) { selectedArt = it } }
                        }

                        item(key = "chHeader") {
                            Box(Modifier.navEnter(220)) {
                                val title = stringResource(R.string.novel_chapters_title)
                                val count = if (flat.isNotEmpty()) pluralStringResource(R.plurals.novel_chapters_count, flat.size, flat.size) else ""
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        buildAnnotatedString {
                                            append(title)
                                            if (count.isNotBlank()) {
                                                withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)) {
                                                    append(" · $count")
                                                }
                                            }
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconWithTooltip(
                                        stringResource(if (newestFirst) R.string.watch_order_oldest else R.string.watch_order_newest),
                                        Icons.Rounded.SwapVert,
                                        { newestFirst = !newestFirst },
                                    )
                                }
                            }
                        }

                        when {
                            book == null && chaptersError != null -> item(key = "chError") {
                                ErrorState(chaptersError, onRetry)
                            }
                            book == null -> items(4) { ChapterSkeleton() }
                            flat.isEmpty() -> item(key = "chEmpty") {
                                MessageState(Icons.AutoMirrored.Rounded.MenuBook, stringResource(R.string.novel_chapters_empty))
                            }
                            orderedVolumes.size > 1 -> {
                                // Accordion: preview 5 volume dulu; klik satu volume untuk melihat chapternya (juga preview 5).
                                val progressVolumeIndex = volumeKeys.indexOf(progressVolumeKey)
                                val shownVolumeIndices = if (showAllVolumes) orderedVolumes.indices.toList()
                                    else novelPreviewIndices(orderedVolumes.size, progressVolumeIndex, PREVIEW_COUNT)
                                shownVolumeIndices.forEach { vi ->
                                    val vol = orderedVolumes[vi]
                                    val key = volumeKeys[vi]
                                    val open = key == activeVolumeKey
                                    item(key = "vol-$vi-$key") {
                                        VolumeAccordionRow(
                                            volume = vol,
                                            index = vi,
                                            expanded = open,
                                            onClick = {
                                                pickedVolumeKey = if (open) "-" else key
                                                if (expandedChaptersKey != key) expandedChaptersKey = ""
                                            },
                                        )
                                    }
                                    if (open) {
                                        val allChaptersOpen = expandedChaptersKey == key
                                        // Preview 5 chapter; kalau chapter yang terakhir dibaca ada di volume ini, jendelanya berakhir di situ.
                                        val volumeCurrent = progressChapter?.slug?.takeIf { slug -> vol.chapters.any { it.slug == slug } }
                                        val chapters = if (allChaptersOpen) vol.chapters else novelChapterPreview(vol.chapters, volumeCurrent, PREVIEW_COUNT)
                                        itemsIndexed(chapters, key = { _, ch -> "ch-${ch.slug}" }) { i, ch ->
                                            Box(Modifier.animateItem().staggerIn(stagger, ch.slug, i)) {
                                                ChapterRow(
                                                    ch = ch,
                                                    current = progressChapter?.slug == ch.slug,
                                                    read = ch.slug in readChapters,
                                                    onRead = { onRead(novel.slug, ch.slug) },
                                                    onSetRead = { onSetChapterRead(ch.slug, it) },
                                                    onMarkBefore = { onMarkBefore(ch.slug) },
                                                )
                                            }
                                        }
                                        if (vol.chapters.size > PREVIEW_COUNT) {
                                            item(key = "vol-more-$vi-$key") {
                                                PreviewMoreButton(
                                                    expanded = allChaptersOpen,
                                                    total = vol.chapters.size,
                                                    onToggle = { expandedChaptersKey = if (allChaptersOpen) "" else key },
                                                )
                                            }
                                        }
                                    }
                                }
                                if (orderedVolumes.size > PREVIEW_COUNT) {
                                    item(key = "vol-more-all") {
                                        PreviewMoreButton(
                                            expanded = showAllVolumes,
                                            total = orderedVolumes.size,
                                            volumes = true,
                                            onToggle = {
                                                showAllVolumes = !showAllVolumes
                                                // Tutup daftar penuh: volume yang terbuka di luar preview ikut disembunyikan.
                                                val visible = novelPreviewIndices(orderedVolumes.size, progressVolumeIndex, PREVIEW_COUNT).map { volumeKeys[it] }
                                                if (!showAllVolumes && pickedVolumeKey !in visible) pickedVolumeKey = "-"
                                            },
                                        )
                                    }
                                }
                            }
                            else -> {
                                val vol = orderedVolumes.firstOrNull()
                                if (vol != null) {
                                    if (vol.name.isNotBlank()) {
                                        item(key = "vol-head") { VolumeHeader(vol, vol.chapters.size) }
                                    }
                                    val singleKey = volumeKeys.firstOrNull().orEmpty()
                                    val allChaptersOpen = expandedChaptersKey == singleKey
                                    val chapters = if (allChaptersOpen) vol.chapters else novelChapterPreview(vol.chapters, progressChapter?.slug, PREVIEW_COUNT)
                                    itemsIndexed(chapters, key = { _, ch -> "ch-${ch.slug}" }) { i, ch ->
                                        Box(Modifier.animateItem().staggerIn(stagger, ch.slug, i)) {
                                            ChapterRow(
                                                ch = ch,
                                                current = progressChapter?.slug == ch.slug,
                                                read = ch.slug in readChapters,
                                                onRead = { onRead(novel.slug, ch.slug) },
                                                onSetRead = { onSetChapterRead(ch.slug, it) },
                                                onMarkBefore = { onMarkBefore(ch.slug) },
                                            )
                                        }
                                    }
                                    if (vol.chapters.size > PREVIEW_COUNT) {
                                        item(key = "ch-more") {
                                            PreviewMoreButton(
                                                expanded = allChaptersOpen,
                                                total = vol.chapters.size,
                                                onToggle = { expandedChaptersKey = if (allChaptersOpen) "" else singleKey },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "credit") {
                            Text(
                                stringResource(R.string.novel_credit),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).navigationBarsPadding(),
                            )
                        }
                    }
                }
            }

            NovelDetailTopBar(
                solid = solid && novel != null,
                title = novel?.title.orEmpty(),
                onBack = onBack,
                backdrop = glassBackdrop.takeIf { glassEnabled && novel != null },
            )
        }

        if (addToListOpen) {
            AddToListDialog(
                lists = state.lists,
                checkedIds = state.listMemberships,
                onToggle = onToggleList,
                onCreate = onCreateListAndAdd,
                onDismiss = { addToListOpen = false },
            )
        }

        selectedArt?.let { art ->
            Dialog(onDismissRequest = { selectedArt = null }) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(10.dp),
                ) {
                    NetImage(
                        art.imageUrl,
                        Modifier.fillMaxWidth().aspectRatio(0.7f).clip(RoundedCornerShape(12.dp)),
                        contentDescription = art.title.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_art_cd, it) },
                        contentScale = ContentScale.Fit,
                    )
                    val caption = listOf(art.title, art.caption, art.uploaderName).filter { it.isNotBlank() }.joinToString(" · ")
                    if (caption.isNotBlank()) {
                        Text(
                            caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
                        )
                    }
                    TextButton(onClick = { selectedArt = null }, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.novel_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(novel: Novel?, enrichment: NovelEnrichment?, tint: Color) {
    val bg = MaterialTheme.colorScheme.background
    Box {
        if (novel == null) {
            SkeletonBox(Modifier.fillMaxWidth().height(280.dp), RoundedCornerShape(0.dp))
        } else {
            NetImage(
                novel.coverUrl,
                Modifier.navEnter(0, rise = false).fillMaxWidth().height(280.dp).fadeToBackground(bg),
                stringResource(R.string.watch_backdrop_cd, novel.title),
            )
        }
        // The cover's colour washes over the lower backdrop, behind the poster and title.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.6f to tint.copy(alpha = tint.alpha * washAlpha(MaterialTheme.colorScheme.background.luminance().toDouble())),
                    1f to Color.Transparent,
                ),
            ),
        )
        Row(Modifier.padding(top = 190.dp, start = 20.dp, end = 20.dp), verticalAlignment = Alignment.Bottom) {
            if (novel == null) {
                SkeletonBox(Modifier.width(116.dp).aspectRatio(2f / 3f))
            } else {
                NetImage(
                    novel.coverUrl,
                    Modifier
                        .width(116.dp)
                        .aspectRatio(2f / 3f)
                        .shadow(24.dp, MaterialTheme.shapes.medium)
                        .clip(MaterialTheme.shapes.medium),
                    novel.title,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).offset(y = (-4).dp).navEnter()) {
                if (novel == null) {
                    SkeletonBox(Modifier.fillMaxWidth().height(24.dp))
                    Spacer(Modifier.height(8.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.6f).height(14.dp))
                } else {
                    Text(
                        novel.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val alt = enrichment?.japaneseTitle.orEmpty()
                    if (alt.isNotBlank() && alt != novel.title) {
                        Text(
                            alt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    val status = novel.status.takeIf { it.isNotBlank() }?.let { novelStatusLabel(it) }.orEmpty()
                    Text(
                        listOf(novel.format, status, novel.releaseYear, novel.country)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    tint: Color?,
    primaryChapter: NovelChapterMeta?,
    progressLabel: String,
    totalChapters: Int,
    chaptersLoading: Boolean,
    bookmarked: Boolean,
    inAnyList: Boolean,
    onRead: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToList: () -> Unit,
) {
    Row(
        Modifier.navEnter().fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val actionShape = RoundedCornerShape(14.dp)
        val glassSurface = Modifier.liquidGlass(actionShape)
        val ctaBase = tint ?: MaterialTheme.colorScheme.primary
        val ctaFill = if (tint != null) Color(lighten(ctaBase.toArgb(), 0.35)) else ctaBase
        val ctaSurface = Modifier.liquidGlass(actionShape, tint = ctaFill, tintStrength = 0.34f)
        val chipColors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onRead,
            enabled = primaryChapter != null,
            shape = actionShape,
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color.White,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = Color.White.copy(alpha = 0.60f),
            ),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp).then(ctaSurface),
        ) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, null)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    stringResource(if (progressLabel.isNotBlank()) R.string.novel_read_continue else R.string.novel_read_start),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = when {
                    progressLabel.isNotBlank() -> progressLabel
                    totalChapters > 0 -> pluralStringResource(R.plurals.novel_chapters_count, totalChapters, totalChapters)
                    chaptersLoading -> stringResource(R.string.novel_read_loading)
                    else -> ""
                }
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alpha(0.75f),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        FilledTonalIconButton(
            onClick = onToggleBookmark,
            modifier = Modifier.size(52.dp).then(glassSurface),
            shape = actionShape,
            colors = chipColors,
        ) {
            Icon(
                if (bookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                stringResource(if (bookmarked) R.string.novel_bookmark_remove else R.string.novel_bookmark_add),
                tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalIconButton(
            onClick = onAddToList,
            modifier = Modifier.size(52.dp).then(glassSurface),
            shape = actionShape,
            colors = chipColors,
        ) {
            Icon(
                Icons.Rounded.PlaylistAdd,
                stringResource(R.string.ux_add_to_list),
                tint = if (inAnyList) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GenrePill(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurfaceVariant,
        border = BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.defaultMinSize(minHeight = 32.dp),
    ) {
        Box(Modifier.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun Synopsis(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by remember { mutableStateOf(false) }
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .animateContentSize(),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
        )
        if (overflows || expanded) {
            TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
                Text(
                    stringResource(if (expanded) R.string.watch_show_less else R.string.watch_read_more),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Author, illustrator, format, status, year, country, translation quality and translators in a framed table. */
@Composable
private fun InfoTable(novel: Novel, enrichment: NovelEnrichment?) {
    val rows = listOfNotNull(
        novel.author.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_author) to it },
        enrichment?.artist?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_artist) to it },
        novel.format.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_format) to it },
        novel.status.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_status) to novelStatusLabel(it) },
        novel.releaseYear.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_year) to it },
        novel.country.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_country) to it },
        novel.translationQuality?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_quality) to it },
        enrichment?.translators?.map { it.name }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
            ?.let { stringResource(R.string.novel_translators) to it.joinToString(", ") },
        enrichment?.japaneseTitle?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_info_original) to it },
    )
    if (rows.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp)),
    ) {
        rows.forEachIndexed { i, (label, value) ->
            if (i > 0) HorizontalDivider(color = colors.outlineVariant)
            Row(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(110.dp),
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Translators(translators: List<NovelTranslator>) {
    Column(Modifier.padding(top = 24.dp)) {
        SectionHeader(stringResource(R.string.novel_translators))
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            translators.forEach { t ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        NetImage(t.avatarUrl, Modifier.size(48.dp).clip(CircleShape), contentDescription = t.name)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                t.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (t.bio.isNotBlank()) {
                                Text(
                                    t.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtGallery(arts: List<NovelArt>, onOpen: (NovelArt) -> Unit) {
    Column(Modifier.padding(top = 24.dp)) {
        SectionHeader(stringResource(R.string.novel_art_title))
        Spacer(Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(arts, key = { i, a -> "${a.id}-$i" }) { _, art ->
                NetImage(
                    art.imageUrl,
                    Modifier
                        .height(170.dp)
                        .width(128.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpen(art) },
                    contentDescription = art.title.takeIf { it.isNotBlank() }?.let { stringResource(R.string.novel_art_cd, it) },
                )
            }
        }
    }
}

private const val PREVIEW_COUNT = 5

/** One collapsed volume in the accordion; tapping opens its chapters underneath. */
@Composable
private fun VolumeAccordionRow(
    volume: NovelVolume,
    index: Int,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "volumeArrow")
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (expanded) colors.primary.copy(alpha = 0.12f) else colors.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                volume.name.ifBlank { "Volume ${index + 1}" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (expanded) colors.primary else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                pluralStringResource(R.plurals.novel_chapters_count, volume.chapters.size, volume.chapters.size),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Rounded.ArrowDropDown,
            null,
            Modifier.rotate(arrow),
            tint = if (expanded) colors.primary else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewMoreButton(
    expanded: Boolean,
    total: Int,
    volumes: Boolean = false,
    onToggle: () -> Unit,
) {
    val label = when {
        volumes && expanded -> stringResource(R.string.novel_volumes_show_less)
        volumes -> stringResource(R.string.novel_volumes_show_all, total)
        expanded -> stringResource(R.string.novel_chapters_show_less)
        else -> stringResource(R.string.novel_chapters_show_all, total)
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        TextButton(onClick = onToggle) { Text(label) }
    }
}

@Composable
private fun VolumeHeader(volume: NovelVolume, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            volume.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            pluralStringResource(R.plurals.novel_chapters_count, count, count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChapterRow(
    ch: NovelChapterMeta,
    current: Boolean,
    read: Boolean,
    onRead: () -> Unit,
    onSetRead: (Boolean) -> Unit,
    onMarkBefore: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dates = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val date = remember(ch.releaseDate, ch.releasedAt) {
        parseReleaseDate(ch.releaseDate)?.let { dates.format(it) } ?: ch.releasedAt
    }
    val number = remember(ch.title) { chapterNumberLabel(ch) }
    var menu by remember { mutableStateOf(false) }
    val markLabel = stringResource(if (read) R.string.ux_mark_unread else R.string.ux_mark_read)
    val beforeLabel = stringResource(R.string.ux_mark_before_read)
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onRead, onLongClick = { menu = true })
                .background(if (current) colors.surfaceContainerLow else Color.Transparent)
                .padding(horizontal = 20.dp, vertical = 8.dp)
                // TalkBack gets both long-press actions too.
                .semantics(mergeDescendants = true) {
                    customActions = listOf(
                        CustomAccessibilityAction(markLabel) { onSetRead(!read); true },
                        CustomAccessibilityAction(beforeLabel) { onMarkBefore(); true },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (current) colors.primaryContainer else colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (number != null) {
                    Text(
                        number,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (current) colors.onPrimaryContainer else colors.onSurface,
                        maxLines = 1,
                    )
                } else {
                    Icon(
                        Icons.AutoMirrored.Rounded.MenuBook,
                        null,
                        Modifier.size(20.dp),
                        tint = if (current) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    ch.title.ifBlank { ch.subTitle }.ifBlank { ch.chapterNumber },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                    color = if (current) colors.primary else colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = listOfNotNull(
                    ch.subTitle.takeIf { it.isNotBlank() && it != ch.title },
                    date.takeIf { it.isNotBlank() },
                    if (!ch.isFree) stringResource(R.string.novel_chapter_paid) else null,
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (read) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Rounded.CheckCircle,
                    stringResource(R.string.novel_chapter_read),
                    Modifier.size(18.dp),
                    tint = colors.primary,
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (read) R.string.ux_mark_unread else R.string.ux_mark_read)) },
                onClick = { menu = false; onSetRead(!read) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ux_mark_before_read)) },
                onClick = { menu = false; onMarkBefore() },
            )
        }
    }
}

@Composable
private fun NovelDetailSkeleton() {
    LazyColumn(
        Modifier.fillMaxSize().readableWidth(),
        contentPadding = PaddingValues(bottom = 32.dp),
        userScrollEnabled = false,
    ) {
        item { Header(null, null, Color.Transparent) }
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(Modifier.fillMaxWidth().height(14.dp), RoundedCornerShape(4.dp))
                SkeletonBox(Modifier.fillMaxWidth().height(14.dp), RoundedCornerShape(4.dp))
                SkeletonBox(Modifier.fillMaxWidth(0.7f).height(14.dp), RoundedCornerShape(4.dp))
            }
        }
        item {
            SkeletonBox(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).height(52.dp),
                RoundedCornerShape(14.dp),
            )
        }
        item {
            SkeletonBox(
                Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp).width(140.dp).height(20.dp),
                RoundedCornerShape(6.dp),
            )
        }
        items(4) { ChapterSkeleton() }
    }
}

@Composable
private fun ChapterSkeleton() {
    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        SkeletonBox(Modifier.size(46.dp), RoundedCornerShape(10.dp))
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBox(Modifier.width(180.dp).height(14.dp))
            SkeletonBox(Modifier.width(90.dp).height(10.dp))
        }
    }
}

@Composable
private fun NovelDetailTopBar(solid: Boolean, title: String, onBack: () -> Unit, backdrop: Backdrop?) {
    Box(Modifier.fillMaxWidth()) {
        // Once the cover is gone the bar becomes a real glass strip over the chapter list. Before
        // that it stays clear and only the back button carries glass, so the artwork is never dulled.
        if (solid) {
            if (backdrop != null) {
                val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                GlassSurface(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    blur = 16.dp,
                    lensHeight = 20.dp,
                    lensAmount = 24.dp,
                    lift = if (dark) 0.40f else 0.66f,
                    modifier = Modifier.matchParentSize(),
                ) {}
            } else {
                // No effect engine: an opaque strip, so the back icon never floats over raw text.
                Box(
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (solid) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.watch_back))
                }
            } else if (backdrop != null) {
                NovelGlassBackButton(backdrop, onBack)
            } else {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.4f),
                        contentColor = Color.White,
                    ),
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.watch_back)) }
            }
            AnimatedVisibility(solid, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp, end = 16.dp),
                )
            }
        }
    }
}

/** Glass circle over the cover: the one place on this screen with real content behind the lens. */
@Composable
private fun NovelGlassBackButton(backdrop: Backdrop, onBack: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    GlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        blur = GlassSpec.SmallBlur,
        lensHeight = GlassSpec.SmallLensHeight,
        lensAmount = GlassSpec.SmallLensAmount,
        lift = 0.18f,
        modifier = Modifier.size(44.dp),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(interactionSource = noRipple, indication = null, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.watch_back), tint = Color.White)
        }
    }
}

/** Statuses the origin sends (Ongoing / Completed / Dropped / New), localised. */
@Composable
private fun novelStatusLabel(status: String): String = when (status.trim().lowercase()) {
    "ongoing" -> stringResource(R.string.novel_status_ongoing)
    "completed", "complete" -> stringResource(R.string.novel_status_completed)
    "dropped" -> stringResource(R.string.novel_status_dropped)
    "new" -> stringResource(R.string.novel_status_new)
    else -> status
}

private val releaseDatePatterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd")

/** Origin `releaseDate` ("2026-12-14 13:23:42") as a Date; null when absent or malformed. */
private fun parseReleaseDate(raw: String): Date? {
    if (raw.isBlank()) return null
    for (pattern in releaseDatePatterns) {
        val format = SimpleDateFormat(pattern, Locale.US)
        format.isLenient = false
        val parsed = runCatching { format.parse(raw.trim()) }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

/** The numeric part of "Bab 12: …" / "Chapter 12.5: …" for the row badge; null for prologues, extras and illustrations. */
private fun chapterNumberLabel(ch: NovelChapterMeta): String? {
    val title = ch.title.ifBlank { ch.subTitle }.ifBlank { ch.chapterNumber }
    return Regex("""\b(?:Bab|Chapter|Ch\.?)\s*([0-9]+(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
        .find(title)?.groupValues?.getOrNull(1)
}
