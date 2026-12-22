package com.kahoon.app.ui.source

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kahoon.app.R
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.data.source.SourceGenre
import com.kahoon.app.data.source.SourceItem
import com.kahoon.app.ui.components.ListCardShape
import com.kahoon.app.ui.components.NetImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.grid.items as gridItems

/**
 * Jelajah untuk kategori sumber (Hentai): daftar genre dari paket + katalog grid 3 kolom dengan
 * halaman berikutnya dimuat saat mendekati bawah. Komponen dan ritme mengikuti layar Jelajah Anime.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SourceExploreScreen(
    engine: SourceGateway,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
) {
    var genres by remember { mutableStateOf<List<SourceGenre>>(emptyList()) }
    var pilih by remember { mutableStateOf<SourceGenre?>(null) }
    var items by remember { mutableStateOf<List<SourceItem>>(emptyList()) }
    var halaman by remember { mutableStateOf(1) }
    var memuat by remember { mutableStateOf(false) }
    var habis by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    val konteks = LocalContext.current
    val gridState = rememberLazyGridState()

    LaunchedEffect(Unit) {
        val g = withContext(Dispatchers.IO) { runCatching { engine.genres() }.getOrDefault(emptyList()) }
        genres = g
        if (pilih == null) pilih = g.firstOrNull()
        if (g.isEmpty()) galat = konteks.getString(R.string.source_explore_no_genres)
    }

    suspend fun muat(
        genre: SourceGenre,
        page: Int,
    ) {
        memuat = true
        val hasil = withContext(Dispatchers.IO) { runCatching { engine.catalog(genre.slug, page) }.getOrDefault(emptyList()) }
        items = if (page == 1) hasil else items + hasil
        halaman = page
        habis = hasil.size < 24
        memuat = false
    }

    LaunchedEffect(pilih) {
        val g = pilih ?: return@LaunchedEffect
        galat = null
        items = emptyList()
        habis = false
        gridState.scrollToItem(0)
        muat(g, 1)
    }

    // Halaman berikutnya: dipicu saat 6 kartu terakhir sudah tampak.
    LaunchedEffect(gridState, items.size, habis, memuat, pilih) {
        snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo
                .lastOrNull()
                ?.index ?: 0
        }.collect { akhir ->
            val g = pilih ?: return@collect
            if (!memuat && !habis && items.isNotEmpty() && akhir >= items.size - 6) {
                muat(g, halaman + 1)
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹") }
            Text(
                stringResource(R.string.common_tab_explore),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, contentDescription = "Cari") }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Setelan") }
        }

        if (genres.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                genres.forEach { g ->
                    val aktif = g.slug == pilih?.slug
                    Text(
                        g.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (aktif) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (aktif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { pilih = g }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        when {
            galat != null && items.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(galat!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            items.isEmpty() && memuat -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    contentPadding =
                        PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 8.dp,
                            bottom =
                                androidx.compose.foundation.layout.WindowInsets.navigationBars
                                    .asPaddingValues()
                                    .calculateBottomPadding() + 24.dp,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    gridItems(items, key = { it.id.ifBlank { it.slug } }) { item ->
                        Column(Modifier.clickable { onOpen(item.id.ifBlank { item.slug }) }) {
                            Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(ListCardShape)) {
                                if (item.poster.isNotBlank()) {
                                    NetImage(item.poster, Modifier.fillMaxSize(), item.title, ContentScale.Crop)
                                }
                            }
                            Text(
                                item.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    if (memuat) {
                        item { Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                    }
                }
            }
        }
    }
}
