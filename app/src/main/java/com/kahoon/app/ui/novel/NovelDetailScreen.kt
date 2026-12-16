package com.kahoon.app.ui.novel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.novel.Novel
import com.kahoon.app.data.novel.NovelArt
import com.kahoon.app.data.novel.NovelBook
import com.kahoon.app.data.novel.NovelEnrichment
import com.kahoon.app.data.novel.NovelProgress
import com.kahoon.app.data.novel.NovelRepository
import com.kahoon.app.util.kahoonViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NovelDetailState(
    val novel: Novel? = null,
    val enrichment: NovelEnrichment? = null,
    val book: NovelBook? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val bookmarked: Boolean = false,
    val progress: NovelProgress? = null,
)

class NovelDetailViewModel(
    private val repo: NovelRepository,
    private val settings: SettingsStore,
    private val slug: String,
) : ViewModel() {
    private val base = MutableStateFlow(NovelDetailState())

    val state: StateFlow<NovelDetailState> = combine(
        base,
        combine(settings.novelBookmarks, settings.novelProgress, ::Pair),
    ) { s, bp ->
        s.copy(bookmarked = slug in bp.first, progress = bp.second[slug])
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovelDetailState())

    init { load() }

    fun retry() = load()

    fun toggleBookmark() {
        viewModelScope.launch { settings.toggleNovelBookmark(slug) }
    }

    private fun load() {
        viewModelScope.launch {
            base.value = base.value.copy(loading = true, error = null)
            try {
                val novel = repo.novelBySlug(slug)
                if (novel == null) {
                    base.value = base.value.copy(loading = false, error = "Novel tidak ditemukan.")
                    return@launch
                }
                val book = runCatching { repo.volumes(slug) }.getOrNull()
                val enrichment = repo.enrichment(slug)
                base.value = NovelDetailState(
                    novel = novel,
                    enrichment = enrichment,
                    book = book,
                    loading = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                base.value = base.value.copy(loading = false, error = "Gagal memuat detail novel.")
            }
        }
    }
}

@Composable
fun NovelDetailRoute(
    slug: String,
    onBack: () -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
) {
    val vm: NovelDetailViewModel = kahoonViewModel(key = "novel-$slug") { c, _ ->
        NovelDetailViewModel(c.novelRepository, c.settingsStore, slug)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    NovelDetailScreen(state, onBack, onRead, vm::toggleBookmark, vm::retry)
}

@Composable
private fun NovelDetailScreen(
    state: NovelDetailState,
    onBack: () -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
    onToggleBookmark: () -> Unit,
    onRetry: () -> Unit,
) {
    val novel = state.novel
    var synopsisExpanded by remember { mutableStateOf(false) }
    var selectedArt by remember { mutableStateOf<NovelArt?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (state.loading && novel == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else if (state.error != null && novel == null) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.error, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry) { Text("Coba lagi") }
            }
        } else if (novel != null) {
            val book = state.book
            val firstChapter = book?.allChapters?.firstOrNull()
            val progressChapter = state.progress?.chapterSlug
                ?.let { ps -> book?.allChapters?.firstOrNull { it.slug == ps } }
            val primaryChapter = progressChapter ?: firstChapter
            val synopsis = state.enrichment?.synopsisFull?.takeIf { it.isNotBlank() } ?: novel.synopsis

            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // Header: portrait cover backdrop with scrim, back + bookmark floating.
                Box(Modifier.fillMaxWidth().height(340.dp)) {
                    AsyncImage(novel.coverUrl, novel.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MaterialTheme.colorScheme.background),
                                startY = 340f,
                            ),
                        ),
                    )
                    Row(
                        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                        }
                        IconButton(onClick = onToggleBookmark, modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))) {
                            Icon(
                                if (state.bookmarked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Bookmark",
                                tint = if (state.bookmarked) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (novel.format.isNotBlank()) HeaderPill(novel.format)
                            if (novel.status.isNotBlank()) HeaderPill(novel.status)
                        }
                        Text(
                            novel.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        val meta = listOfNotNull(
                            novel.author.ifBlank { null },
                            novel.releaseYear.ifBlank { null },
                            novel.country.ifBlank { null },
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                        }
                        val jp = state.enrichment?.japaneseTitle.orEmpty()
                        if (jp.isNotBlank()) {
                            Text(jp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Column(Modifier.padding(horizontal = 20.dp)) {
                    // Stats — only fields the API actually sends.
                    val stats = buildList {
                        if (novel.rawViews > 0) add("Views" to (novel.viewsLabel.ifBlank { novelCompactViews(novel.rawViews) }))
                        if (novel.bookmarkCount > 0) add("Bookmark" to novelCompactViews(novel.bookmarkCount))
                        novel.rating?.let { add("Skor" to it.toString()) }
                    }
                    if (stats.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            stats.forEach { (label, value) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (novel.genres.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 14.dp),
                        ) {
                            items(novel.genres) { g ->
                                Box(
                                    Modifier.clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) { Text(g, style = MaterialTheme.typography.labelLarge) }
                            }
                        }
                    }

                    val artist = state.enrichment?.artist.orEmpty()
                    if (artist.isNotBlank()) {
                        Text(
                            "Ilustrator: $artist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }

                    Button(
                        onClick = { primaryChapter?.let { onRead(novel.slug, it.slug) } },
                        enabled = primaryChapter != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(50.dp),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            if (progressChapter != null) "Lanjutkan · ${state.progress?.chapterLabel.orEmpty()}" else "Baca dari Awal",
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (synopsis.isNotBlank()) {
                        Text("Sinopsis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 22.dp))
                        Text(
                            synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        TextButton(onClick = { synopsisExpanded = !synopsisExpanded }) {
                            Text(if (synopsisExpanded) "Tutup" else "Baca selengkapnya")
                        }
                    }

                    val translators = state.enrichment?.translators.orEmpty()
                    if (translators.isNotEmpty()) {
                        Text("Penerjemah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
                        translators.forEach { t ->
                            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(t.avatarUrl, null, Modifier.size(44.dp).clip(CircleShape))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(t.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (t.bio.isNotBlank()) {
                                        Text(t.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    val arts = book?.arts.orEmpty()
                    if (arts.isNotEmpty()) {
                        Text("Galeri Art", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 22.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 10.dp),
                        ) {
                            items(arts) { art ->
                                AsyncImage(
                                    art.imageUrl, art.title,
                                    Modifier.height(170.dp).width(128.dp).clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedArt = art },
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        }
                    }

                    if (book != null) {
                        Text("Daftar Chapter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 24.dp))
                        book.volumes.forEach { vol ->
                            if (vol.name.isNotBlank()) {
                                Text(
                                    vol.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                                )
                            }
                            vol.chapters.forEach { ch ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { onRead(novel.slug, ch.slug) }.padding(vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            ch.title.ifBlank { ch.subTitle }.ifBlank { ch.chapterNumber },
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = listOf(ch.chapterNumber, ch.releasedAt.ifBlank { ch.releaseDate })
                                            .filter { it.isNotBlank() }.joinToString(" · ")
                                        if (sub.isNotBlank()) {
                                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (!ch.isFree) {
                                        Text("Berbayar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(end = 6.dp))
                                    }
                                    Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                HorizontalDivider()
                            }
                        }
                    } else if (!state.loading) {
                        Text(
                            "Daftar chapter gagal dimuat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }

    selectedArt?.let { art ->
        Dialog(onDismissRequest = { selectedArt = null }) {
            Column {
                AsyncImage(art.imageUrl, art.title, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                if (art.title.isNotBlank() || art.uploaderName.isNotBlank()) {
                    Text(
                        listOf(art.title, art.uploaderName).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderPill(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
    }
}
