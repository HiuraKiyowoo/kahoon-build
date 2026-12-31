package com.kahoon.app.ui.source

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kahoon.app.KahoonApp
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.Episode
import com.kahoon.app.data.source.SourceEpisode
import com.kahoon.app.data.source.SourceRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Detail + pemutar sumber (mis. Hentai) sebagai layar sendiri, supaya Simpan bisa membuka
 * judul Hentai dengan rute yang benar, termasuk melanjutkan episode terakhir dari Riwayat.
 */
@Suppress("FunctionNaming")
@Composable
fun SourceStandaloneRoute(
    packId: String,
    slug: String,
    autoPlayEpisodeId: String? = null,
    autoPlayEpisodeNumber: String? = null,
    onBack: () -> Unit,
    onSettings: () -> Unit = {},
    onSearch: () -> Unit = {},
) {
    val konteks = LocalContext.current
    val registry = remember { SourceRegistry(konteks) }
    val pack = remember(packId) { registry.pack(packId) }
    val gerbang = remember(pack?.id) { pack?.let { registry.gerbang(it) } }
    val perpustakaan = remember { (konteks.applicationContext as KahoonApp).container.libraryRepository }
    val scope = rememberCoroutineScope()
    var currentSlug by remember(slug) { mutableStateOf(slug) }
    var autoId by remember(slug, autoPlayEpisodeId) { mutableStateOf(autoPlayEpisodeId) }
    var autoNum by remember(slug, autoPlayEpisodeNumber) { mutableStateOf(autoPlayEpisodeNumber) }
    var play by remember { mutableStateOf<Play?>(null) }

    if (pack == null || gerbang == null) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.common_error_stream_unavailable), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text(stringResource(R.string.watch_back)) }
        }
        return
    }

    val putar: (SourceEpisode, String, String, String) -> Unit = { ep, judul, poster, slugSeri ->
        val kunci = ep.id.ifBlank { ep.slug }
        if (kunci.isNotBlank()) {
            scope.launch {
                play =
                    withContext(Dispatchers.IO) {
                        buildSourcePlay(gerbang, pack, ep, judul, poster, slugSeri, perpustakaan)
                    }
            }
        }
    }
    val pindah: (String) -> Unit = { id ->
        val sekarang = play
        if (sekarang != null) {
            val label = sekarang.daftarEp.firstOrNull { it.first == id }?.second ?: sekarang.episodeLabel
            putar(
                SourceEpisode(id = id, slug = id, label = label),
                sekarang.seriJudul.ifBlank { sekarang.judul },
                sekarang.poster,
                sekarang.seriId.removePrefix("src:${pack.id}:"),
            )
        }
    }

    val p = play
    if (p != null) {
        SourcePlayer(
            p,
            onBack = { play = null },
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
                    scope.launch { perpustakaan.saveProgress(a, e, pos, dur) }
                }
            },
            onPindah = pindah,
        )
    } else {
        SourceDetailScreen(
            engine = gerbang,
            pack = pack,
            slug = currentSlug,
            onBack = onBack,
            onPlay = { ep, judul, poster ->
                autoId = null
                autoNum = null
                putar(ep, judul, poster, currentSlug)
            },
            onOpen = { id ->
                autoId = null
                autoNum = null
                currentSlug = id
            },
            onSearch = onSearch,
            onSettings = onSettings,
            autoPlayEpisodeId = autoId,
            autoPlayEpisodeNumber = autoNum,
        )
    }
}
