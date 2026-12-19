package com.kahoon.app.ui.novel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.novel.NovelBlock
import com.kahoon.app.data.novel.NovelChapterContent
import com.kahoon.app.data.novel.NovelRepository
import com.kahoon.app.data.novel.SOURCE_ARCHTRANSLATION
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.util.kahoonViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NovelReaderState(
    val novelSlug: String = "",
    val novelTitle: String = "",
    val content: NovelChapterContent? = null,
    val prevSlug: String? = null,
    val nextSlug: String? = null,
    val loading: Boolean = true,
    val error: String? = null,
)

class NovelReaderViewModel(
    private val repo: NovelRepository,
    private val settings: SettingsStore,
    private val slug: String,
    private val chapterSlug: String,
) : ViewModel() {
    private val base = MutableStateFlow(NovelReaderState(novelSlug = slug))

    val state: StateFlow<NovelReaderState> =
        base.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovelReaderState(novelSlug = slug))

    init { load() }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            base.value = base.value.copy(loading = true, error = null)
            try {
                // Book metadata first (small JSON): it tells which origin the chapter body lives on.
                val book = runCatching { repo.volumes(slug) }.getOrNull()
                val content = repo.chapterContent(slug, chapterSlug, book?.source ?: SOURCE_ARCHTRANSLATION)
                val flat = book?.allChapters.orEmpty()
                val index = flat.indexOfFirst { it.slug == chapterSlug }
                base.value = NovelReaderState(
                    novelSlug = slug,
                    novelTitle = book?.title.orEmpty(),
                    content = content,
                    prevSlug = content.prevSlug ?: flat.getOrNull(index - 1)?.slug,
                    nextSlug = content.nextSlug ?: flat.getOrNull(index + 1)?.slug,
                    loading = false,
                )
                val label = chapterHeading(content.chapterNumber)
                    ?: content.title.ifBlank { chapterSlug }
                // Opening a chapter counts as reading it; skipped chapters are not ticked.
                settings.setNovelProgress(slug, chapterSlug, label, System.currentTimeMillis())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                base.value = base.value.copy(loading = false, error = "Chapter tidak bisa dimuat.")
            }
        }
    }
}

@Composable
fun NovelReaderRoute(
    slug: String,
    chapterSlug: String,
    onBack: () -> Unit,
    onChapter: (slug: String, chapterSlug: String) -> Unit,
) {
    val vm: NovelReaderViewModel = kahoonViewModel(key = "novel-reader-$slug-$chapterSlug") { c, _ ->
        NovelReaderViewModel(c.novelRepository, c.settingsStore, slug, chapterSlug)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    NovelReaderScreen(state, onBack, onChapter, vm::retry)
}

@Composable
private fun NovelReaderScreen(
    state: NovelReaderState,
    onBack: () -> Unit,
    onChapter: (slug: String, chapterSlug: String) -> Unit,
    onRetry: () -> Unit,
) {
    var fontSize by remember { mutableFloatStateOf(17f) }
    val content = state.content

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali") }
            Column(Modifier.weight(1f)) {
                Text(
                    state.novelTitle.ifBlank { "Novel" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val chapterLine = content?.let {
                    val heading = chapterHeading(it.chapterNumber)
                    listOfNotNull(heading, it.title.takeIf { t -> t.isNotBlank() && t != heading })
                        .joinToString(" · ")
                }.orEmpty()
                if (chapterLine.isNotBlank()) {
                    Text(
                        chapterLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(onClick = { fontSize = (fontSize - 2f).coerceAtLeast(13f) }, enabled = fontSize > 13f) {
                Text("A-")
            }
            TextButton(onClick = { fontSize = (fontSize + 2f).coerceAtMost(25f) }, enabled = fontSize < 25f) {
                Text("A+")
            }
        }
        HorizontalDivider()

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.loading && content == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null && content == null -> Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(state.error, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.size(12.dp))
                    Button(onClick = onRetry) { Text("Coba lagi") }
                }
                content != null -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (content.blocks.isEmpty()) {
                        item {
                            Text(
                                "Chapter ini tidak memiliki isi teks.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(content.blocks) { block ->
                        when (block) {
                            is NovelBlock.Text -> SelectionContainer {
                                Text(
                                    block.text,
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize * 1.6f).sp,
                                    modifier = Modifier.padding(bottom = 14.dp),
                                )
                            }
                            is NovelBlock.Image -> AsyncImage(
                                model = block.url,
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.FillWidth,
                            )
                        }
                    }
                    content.translatorName?.takeIf { it.isNotBlank() }?.let { translator ->
                        item {
                            Text(
                                "Diterjemahkan oleh $translator",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { state.prevSlug?.let { onChapter(state.novelSlug, it) } },
                enabled = state.prevSlug != null && state.novelSlug.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) { Text("Sebelumnya") }
            Button(
                onClick = { state.nextSlug?.let { onChapter(state.novelSlug, it) } },
                enabled = state.nextSlug != null && state.novelSlug.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) { Text("Berikutnya") }
        }
        Spacer(Modifier.size(LocalNavBarPadding.current))
    }
}

private val NUMERIC_CHAPTER_NUMBER = Regex("""[0-9]+(?:\.[0-9]+)?""")

/**
 * Reader-facing heading. Origins differ: litenovel gives a bare number ("12"), while
 * archtranslation often puts the full title in chapterNumber ("Bab 5: …" or "Epilog"),
 * so only prefix "Bab " when the value is actually numeric.
 */
private fun chapterHeading(number: String): String? {
    val n = number.trim()
    if (n.isBlank()) return null
    return if (NUMERIC_CHAPTER_NUMBER.matches(n)) "Bab $n" else n
}
