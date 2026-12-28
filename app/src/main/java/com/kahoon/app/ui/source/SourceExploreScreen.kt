package com.kahoon.app.ui.source

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kahoon.app.R
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.ui.explore.HentaiExploreState
import com.kahoon.app.ui.explore.HentaiFilterBar
import com.kahoon.app.ui.explore.HentaiResultsGrid
import com.kahoon.app.ui.explore.HentaiResultsHeader
import com.kahoon.app.ui.explore.loadHentaiPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Jelajah untuk kategori sumber (Hentai): family Hentai/Komik Hentai/JAV, urutan, status,
 * genre sheet, dan grid 3 kolom yang memuat halaman berikutnya saat mendekati bawah.
 */
@Suppress("FunctionNaming")
@Composable
internal fun SourceExploreScreen(
    engine: SourceGateway,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
) {
    val state = remember { HentaiExploreState() }

    LaunchedEffect(engine) {
        if (!state.genresLoaded) {
            state.genres = withContext(Dispatchers.IO) { runCatching { engine.genres() }.getOrDefault(emptyList()) }
            state.genresLoaded = true
        }
    }

    val kunci = state.filterKey
    LaunchedEffect(engine, kunci, state.retryToken) {
        if (state.loadedKey == kunci && state.loadedRetry == state.retryToken) return@LaunchedEffect
        state.items = emptyList()
        state.page = 1
        state.endReached = false
        state.error = null
        loadHentaiPage(state, engine, 1, append = false)
        state.loadedKey = kunci
        state.loadedRetry = state.retryToken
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
        HentaiFilterBar(state)
        HentaiResultsHeader(state, onRandom = { onOpen(it.id.ifBlank { it.slug }) })
        Box(Modifier.weight(1f)) {
            HentaiResultsGrid(
                state = state,
                engine = engine,
                topPad = 0.dp,
                onOpen = { onOpen(it.id.ifBlank { it.slug }) },
            )
        }
    }
}
