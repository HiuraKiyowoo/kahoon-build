package com.kahoon.app.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.data.source.SourceGenre
import com.kahoon.app.data.source.SourceItem
import com.kahoon.app.ui.components.ErrorState
import com.kahoon.app.ui.components.GenreChip
import com.kahoon.app.ui.components.GenreSheet
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.MessageState
import com.kahoon.app.ui.components.PosterCard
import com.kahoon.app.ui.components.PosterSkeleton
import com.kahoon.app.ui.components.TagChip
import com.kahoon.app.util.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** State Jelajah Hentai (sub-kategori di bawah ANIME): filter, halaman, dan hasil. */
internal class HentaiExploreState {
    var query by mutableStateOf("")
    /** Query yang sudah lewat debounce; dipakai untuk memicu muat ulang. */
    var appliedQuery by mutableStateOf("")
    /** "anime" (Hentai) | "comic" (Komik Hentai) | "jav". */
    var family by mutableStateOf("anime")
    /** "latest" | "popular". */
    var order by mutableStateOf("latest")
    /** "" | "ongoing" | "completed" (hanya untuk anime). */
    var status by mutableStateOf("")
    var genreSlug by mutableStateOf("")
    var genreName by mutableStateOf("")
    var genres by mutableStateOf<List<SourceGenre>>(emptyList())
    var genresLoaded by mutableStateOf(false)
    var items by mutableStateOf<List<SourceItem>>(emptyList())
    var page by mutableStateOf(1)
    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var endReached by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var retryToken by mutableStateOf(0)
    var loadedKey by mutableStateOf<String?>(null)
    var loadedRetry by mutableStateOf(-1)

    val filterKey: String get() = listOf(appliedQuery.trim(), family, order, status, genreSlug).joinToString("\u001F")
    val searching: Boolean get() = appliedQuery.trim().length >= 2
    val isFiltered: Boolean get() = query.isNotBlank() || family != "anime" || order != "latest" || status.isNotBlank() || genreSlug.isNotBlank()

    fun selectFamily(jenis: String) {
        family = jenis
        if (jenis != "anime") {
            status = ""
            genreSlug = ""
            genreName = ""
        }
    }

    fun clearFilters() {
        query = ""
        appliedQuery = ""
        family = "anime"
        order = "latest"
        status = ""
        genreSlug = ""
        genreName = ""
    }

    fun retry() {
        retryToken++
    }
}

private fun matchesHentaiFamily(item: SourceItem, family: String): Boolean =
    item.family.isBlank() || item.family.equals(family, ignoreCase = true)

/** Muat satu halaman katalog/search Hentai; [append] menambah ke daftar yang sudah tampil. */
internal suspend fun loadHentaiPage(
    state: HentaiExploreState,
    engine: SourceGateway,
    page: Int,
    append: Boolean,
) {
    val q = state.appliedQuery.trim()
    val family = state.family
    val order = state.order
    val status = state.status
    val genre = state.genreSlug
    if (append) {
        if (state.loading || state.loadingMore) return
        state.loadingMore = true
    } else {
        state.loading = true
        state.error = null
    }
    val hasil: Result<List<SourceItem>> = try {
        Result.success(
            withContext(Dispatchers.IO) {
                if (q.length >= 2) {
                    if (page > 1) {
                        emptyList()
                    } else {
                        engine.search(q)
                            .filter { matchesHentaiFamily(it, family) }
                    }
                } else {
                    engine.catalogFiltered(
                        jenis = family,
                        list = order,
                        status = if (family == "anime") status else "",
                        genreSlug = if (family == "anime") genre else "",
                        page = page,
                    )
                }
            },
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
    hasil.onSuccess { list ->
        if (append) {
            val seen = state.items.mapTo(HashSet()) { it.id.ifBlank { it.slug } }
            state.items = state.items + list.filter { seen.add(it.id.ifBlank { it.slug }) }
            state.page = page
            state.loadingMore = false
            state.endReached = q.length >= 2 || list.size < 24
        } else {
            state.items = list
            state.page = page
            state.loading = false
            state.loadingMore = false
            state.endReached = q.length >= 2 || list.size < 24
        }
    }.onFailure { err ->
        if (append) {
            state.loadingMore = false
            state.endReached = true
        } else {
            state.loading = false
            state.items = emptyList()
            state.error = err.message ?: "Gagal memuat"
        }
    }
}

internal fun SourceItem.toExplorePoster(): Anime = Anime(
    id = id.ifBlank { slug },
    title = title,
    poster = poster,
    cover = poster,
    year = "",
)

@Composable
internal fun HentaiFilterBar(state: HentaiExploreState) {
    var genresOpen by remember { mutableStateOf(false) }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "fam-anime") { TagChip("Hentai", onClick = { state.selectFamily("anime") }, selected = state.family == "anime") }
        item(key = "fam-comic") { TagChip("Komik Hentai", onClick = { state.selectFamily("comic") }, selected = state.family == "comic") }
        item(key = "fam-jav") { TagChip("JAV", onClick = { state.selectFamily("jav") }, selected = state.family == "jav") }
        if (state.family == "anime" && state.genres.isNotEmpty() && !state.searching) {
            item(key = "genre") {
                GenreChip(if (state.genreSlug.isNotBlank()) 1 else 0) { genresOpen = true }
            }
        }
    }
    if (genresOpen) {
        GenreSheet(
            genres = state.genres.map { it.slug to it.name },
            selected = setOfNotNull(state.genreSlug.takeIf { it.isNotBlank() }),
            onToggle = { slug ->
                if (state.genreSlug == slug) {
                    state.genreSlug = ""
                    state.genreName = ""
                } else {
                    state.genreSlug = slug
                    state.genreName = state.genres.firstOrNull { it.slug == slug }?.name.orEmpty()
                }
            },
            onClear = {
                state.genreSlug = ""
                state.genreName = ""
            },
            onDismiss = { genresOpen = false },
        )
    }
}

@Composable
internal fun HentaiResultsHeader(state: HentaiExploreState, onRandom: (SourceItem) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val familyLabel = when (state.family) {
        "comic" -> "Komik Hentai"
        "jav" -> "JAV"
        else -> "Hentai"
    }
    val title = state.appliedQuery.trim().takeIf { it.isNotEmpty() }?.let { "Hasil untuk “$it”" }
        ?: state.genreName.takeIf { it.isNotBlank() }
        ?: familyLabel
    val orderLabel = if (state.order == "popular") "Populer" else "Terbaru"
    val statusLabel = when (state.status) {
        "ongoing" -> "Berjalan"
        "completed" -> "Tamat"
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        AssistChip(
            onClick = { state.items.randomOrNull()?.let(onRandom) },
            enabled = state.items.isNotEmpty(),
            label = { Text(stringResource(R.string.browse_random)) },
            leadingIcon = { Icon(Icons.Rounded.Casino, null, Modifier.size(18.dp)) },
            shape = RoundedCornerShape(50),
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            modifier = Modifier.padding(end = 8.dp),
        )
        Box {
            FilledTonalButton(
                onClick = { menuOpen = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (statusLabel != null) "$orderLabel · $statusLabel" else orderLabel,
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
                HentaiMenuLabel("Urutan")
                listOf("latest" to "Terbaru", "popular" to "Populer").forEach { (value, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = { state.order = value; menuOpen = false },
                        trailingIcon = { if (state.order == value) Icon(Icons.Rounded.Check, null) },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                            trailingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
                if (state.family == "anime") {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    HentaiMenuLabel("Status")
                    listOf("" to "Semua", "ongoing" to "Berjalan", "completed" to "Tamat").forEach { (value, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { state.status = value; menuOpen = false },
                            trailingIcon = { if (state.status == value) Icon(Icons.Rounded.Check, null) },
                            colors = MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HentaiMenuLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
internal fun HentaiResultsGrid(
    state: HentaiExploreState,
    engine: SourceGateway?,
    topPad: Dp,
    onOpen: (SourceItem) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 7
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.endReached, state.page, state.loading, state.loadingMore) {
        if (engine != null && nearEnd && state.items.isNotEmpty() && !state.endReached && !state.loading && !state.loadingMore) {
            loadHentaiPage(state, engine, state.page + 1, append = true)
        }
    }
    val bottom = 16.dp + LocalNavBarPadding.current
    when {
        state.loading && state.items.isEmpty() -> LazyVerticalGrid(
            columns = GridCells.Adaptive(108.dp),
            contentPadding = PaddingValues(start = 16.dp, top = topPad + 16.dp, end = 16.dp, bottom = bottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false,
        ) { items(12) { PosterSkeleton() } }

        state.error != null && state.items.isEmpty() -> Box(Modifier.padding(top = topPad)) {
            ErrorState(UiText.raw(state.error.orEmpty()), onRetry = state::retry)
        }

        state.items.isEmpty() -> Box(Modifier.padding(top = topPad)) {
            MessageState(
                icon = Icons.Rounded.SearchOff,
                title = stringResource(R.string.browse_no_results),
                message = stringResource(R.string.browse_no_results_hint),
                actionLabel = if (state.isFiltered) stringResource(R.string.browse_clear_filters) else null,
                onAction = if (state.isFiltered) state::clearFilters else null,
            )
        }

        else -> LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(108.dp),
            contentPadding = PaddingValues(start = 16.dp, top = topPad + 12.dp, end = 16.dp, bottom = bottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.items, key = { it.id.ifBlank { it.slug } }) { item ->
                PosterCard(
                    item.toExplorePoster(),
                    onClick = { onOpen(item) },
                    modifier = Modifier.animateItem(),
                    caption = item.subtitle.takeIf { it.isNotBlank() }
                        ?: item.tags.take(2).joinToString(" · ").takeIf { it.isNotBlank() },
                )
            }
            if (state.loadingMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                    }
                }
            }
        }
    }
}
