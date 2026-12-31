package com.kahoon.app.ui.source

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.kahoon.app.KahoonApp
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.local.WatchHistoryEntity
import com.kahoon.app.data.source.SourceDetail
import com.kahoon.app.data.source.SourceEpisode
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.data.source.SourcePack
import com.kahoon.app.ui.components.AddToListDialog
import com.kahoon.app.ui.components.IconWithTooltip
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.Pill
import com.kahoon.app.ui.components.PosterRow
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.components.SkeletonBox
import com.kahoon.app.ui.components.liquidGlass
import com.kahoon.app.ui.detail.posterTint
import com.kahoon.app.ui.glass.GlassSpec
import com.kahoon.app.ui.glass.GlassSurface
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.layerBackdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.kahoon.app.ui.glass.backdrop.isRenderEffectSupported
import com.kahoon.app.ui.glass.rememberNeutralGlassBackdrop
import com.kahoon.app.ui.theme.AnimeTheme
import com.kahoon.app.ui.theme.LocalKahoonDark
import com.kahoon.app.util.compactNumber
import com.kahoon.app.util.loadBitmap
import com.kahoon.app.util.remainingLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Detail bergaya layar Anime: backdrop 280dp, poster 116dp (2:3) menumpuk, judul headline,
 * satu baris meta, sinopsis, lalu daftar episode 124x70. Untuk judul tunggal dipakai satu tombol.
 */
@Suppress("FunctionNaming")
@Composable
fun SourceDetailScreen(
    engine: SourceGateway,
    pack: SourcePack,
    slug: String,
    onBack: () -> Unit,
    onPlay: (SourceEpisode, String, String) -> Unit,
    onOpen: (String) -> Unit,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
    /** Poster dari kartu beranda: sumber utama, halaman detail kerap hanya memberi favicon. */
    posterAwal: String = "",
    /** Label kategori dari kartu (Hentai / Sub / JAV / Ongoing). */
    tagKartu: List<String> = emptyList(),
    /** Dipakai saat dibuka dari Riwayat: langsung putar episode yang terakhir ditonton. */
    autoPlayEpisodeId: String? = null,
    autoPlayEpisodeNumber: String? = null,
) {
    var detail by remember(slug) { mutableStateOf<SourceDetail?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var ulang by remember(slug) { mutableIntStateOf(0) }
    var autoPlayDone by remember(slug, autoPlayEpisodeId, autoPlayEpisodeNumber) { mutableStateOf(false) }
    var cariBuka by remember(slug) { mutableStateOf(false) }
    var cari by remember(slug) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val glassBackdrop = rememberLayerBackdrop()
    val glassEnabled = isRenderEffectSupported()

    // Histori tonton dipakai untuk tombol "Lanjut ..." dan progress bar episode,
    // persis perilaku layar Anime.
    val konteks = LocalContext.current
    val library = remember { (konteks.applicationContext as KahoonApp).container.libraryRepository }
    val koleksiRepo = remember { (konteks.applicationContext as KahoonApp).container.collectionListRepository }
    val daftarKoleksi by koleksiRepo.lists.collectAsState(initial = emptyList())
    val idKoleksi = "src:" + pack.id + ":" + slug
    val keanggotaan by koleksiRepo.memberships("anime", idKoleksi).collectAsState(initial = emptySet())
    var dialogKoleksi by remember { mutableStateOf(false) }
    val scopeKoleksi = rememberCoroutineScope()
    var resumeId by remember(slug) { mutableStateOf<String?>(null) }
    var resumePosisi by remember(slug) { mutableStateOf(0L) }
    var resumeDurasi by remember(slug) { mutableStateOf(0L) }
    var riwayat by remember(slug) { mutableStateOf<Map<String, WatchHistoryEntity>>(emptyMap()) }
    val favorit by library.isFavorite(idKoleksi).collectAsState(initial = false)
    var terbaruDulu by rememberSaveable(slug) { mutableStateOf(false) }
    LaunchedEffect(slug, detail?.items?.size) {
        val items = detail?.items.orEmpty()
        if (items.isEmpty()) {
            riwayat = emptyMap()
            return@LaunchedEffect
        }
        val map = LinkedHashMap<String, WatchHistoryEntity>()
        for (ep in items) {
            val kunci = ep.id.ifBlank { ep.slug }
            runCatching { library.historyEntry(kunci) }.getOrNull()?.let { map[kunci] = it }
        }
        riwayat = map
        val terbaru = map.values.maxByOrNull { it.updatedAt }
        resumeId = terbaru?.episodeId
        resumePosisi = terbaru?.positionMs ?: 0L
        resumeDurasi = terbaru?.durationMs ?: 0L
    }

    LaunchedEffect(slug, ulang) {
        loading = true
        error = null
        runCatching { withContext(Dispatchers.IO) { engine.detail(slug) } }
            .onSuccess { detail = it }
            .onFailure { error = it.message ?: "Gagal memuat detail" }
        loading = false
    }

    LaunchedEffect(detail, autoPlayEpisodeId, autoPlayEpisodeNumber) {
        val d = detail ?: return@LaunchedEffect
        if (autoPlayDone) return@LaunchedEffect
        if (autoPlayEpisodeId.isNullOrBlank() && autoPlayEpisodeNumber.isNullOrBlank()) return@LaunchedEffect
        val target =
            d.items.firstOrNull { it.id.ifBlank { it.slug } == autoPlayEpisodeId || it.slug == autoPlayEpisodeId }
                ?: d.items.firstOrNull { ep ->
                    val num = autoPlayEpisodeNumber.orEmpty()
                    num.isNotBlank() &&
                        (
                            ep.label == num || ep.label.endsWith(" $num") ||
                                num.endsWith(" ${ep.label}") || ep.number.toString() == num
                        )
                }
        autoPlayDone = true
        if (target != null) onPlay(target, d.title, posterAwal.ifBlank { d.poster })
    }

    // Warna aksen dari poster, persis layar Anime: dipakai untuk wash header dan tombol utama.
    val posterUrl = posterAwal.ifBlank { detail?.poster.orEmpty() }
    val tint by produceState<Color?>(null, posterUrl) {
        value =
            if (posterUrl.isBlank()) {
                null
            } else {
                loadBitmap(konteks, posterUrl, 64)?.let { bmp ->
                    val p = withContext(Dispatchers.Default) { Palette.from(bmp).generate() }
                    posterTint(p.darkVibrantSwatch?.rgb, p.vibrantSwatch?.rgb, p.dominantSwatch?.rgb)?.let { Color(it) }
                }
            }
    }
    val headerTint by animateColorAsState(tint ?: Color.Transparent, label = "srcPosterTint")
    val padat by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 520 }
    }

    AnimeTheme(tint) {
        Box(Modifier.fillMaxSize()) {
            val d = detail
            when {
                loading -> {
                    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
                        SkeletonBox(Modifier.fillMaxWidth().height(280.dp), RoundedCornerShape(12.dp))
                        Row(Modifier.padding(top = 12.dp)) {
                            SkeletonBox(Modifier.width(116.dp).aspectRatio(2f / 3f))
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                SkeletonBox(Modifier.fillMaxWidth().height(24.dp))
                                Spacer(Modifier.height(8.dp))
                                SkeletonBox(Modifier.fillMaxWidth(0.6f).height(14.dp))
                            }
                        }
                        repeat(4) {
                            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                                SkeletonBox(Modifier.width(124.dp).height(70.dp), RoundedCornerShape(10.dp))
                                Spacer(Modifier.width(14.dp))
                                SkeletonBox(Modifier.fillMaxWidth(0.5f).height(16.dp))
                            }
                        }
                    }
                }

                d == null -> {
                    Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
                        Text(error ?: "Data tidak tersedia", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { ulang++ }) { Text(stringResource(R.string.common_retry)) }
                    }
                }

                else -> {
                    val episodeTampil =
                        remember(d.items, cari, terbaruDulu) {
                            val saring =
                                if (cari.isBlank()) {
                                    d.items
                                } else {
                                    d.items.filter { it.label.contains(cari, true) || it.title.contains(cari, true) }
                                }
                            val urut = saring.sortedBy { if (it.number > 0f) it.number else Float.MAX_VALUE }
                            if (terbaruDulu) urut.reversed() else urut
                        }
                    LazyColumn(
                        state = listState,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .then(if (glassEnabled) Modifier.layerBackdrop(glassBackdrop) else Modifier),
                        contentPadding =
                            PaddingValues(
                                bottom =
                                    androidx.compose.foundation.layout.WindowInsets.navigationBars
                                        .asPaddingValues()
                                        .calculateBottomPadding() + 88.dp,
                            ),
                    ) {
                        item("kepala") { DetailHeader(d, posterAwal.ifBlank { d.poster }, headerTint) }

                        // Tombol utama tepat di bawah header, mengikuti layar Anime: ikon putar,
                        // "Lanjut <episode>" kalau ada progres, plus sisa menit di baris kedua.
                        item("cta") {
                            val posterCta = posterAwal.ifBlank { d.poster }
                            val target =
                                d.items.firstOrNull { it.id.ifBlank { it.slug } == resumeId }
                                    ?: d.items.minByOrNull { if (it.number > 0f) it.number else Float.MAX_VALUE }
                                    ?: d.items.firstOrNull()
                            val lanjut = resumeId != null && resumeDurasi > 0 && resumePosisi > 0
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val bentukAksi = RoundedCornerShape(50)
                                val dark = LocalKahoonDark.current
                                val backdropCta = rememberNeutralGlassBackdrop(dark)
                                val permukaanKaca =
                                    Modifier.liquidGlass(
                                        shape = bentukAksi,
                                        tint = if (dark) Color(0xFF121521) else Color.White,
                                        tintStrength = 0.26f,
                                        dark = dark,
                                        backdrop = backdropCta,
                                        blur = 5.5.dp,
                                        lensHeight = 18.dp,
                                        lensAmount = 20.dp,
                                    )
                                val isiCta = tint ?: MaterialTheme.colorScheme.primary
                                val warnaChip =
                                    IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                Button(
                                    onClick = { target?.let { onPlay(it, d.title, posterCta) } },
                                    enabled = target != null,
                                    shape = bentukAksi,
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor = isiCta,
                                            contentColor = Color.White,
                                            disabledContainerColor = isiCta.copy(alpha = 0.45f),
                                            disabledContentColor = Color.White.copy(alpha = 0.6f),
                                        ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            when {
                                                lanjut -> "Lanjut ${target?.label.orEmpty()}"
                                                target != null -> "Putar ${target.label}"
                                                else -> "Belum ada episode"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (lanjut) {
                                            remainingLabel(konteks.resources, resumePosisi, resumeDurasi)?.let { sisa ->
                                                Text(
                                                    sisa,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    modifier = Modifier.alpha(0.75f),
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                // Favorit: tombol koleksi utama di detail Anime.
                                FilledTonalIconButton(
                                    onClick = {
                                        val posterFav = posterAwal.ifBlank { d.poster }
                                        val tahun =
                                            d.chips
                                                .firstOrNull { it.label == "Rilis" }
                                                ?.value
                                                .orEmpty()
                                        val tipe =
                                            d.chips
                                                .firstOrNull { it.label == "Tipe" }
                                                ?.value
                                                .orEmpty()
                                        val status =
                                            d.chips
                                                .firstOrNull { it.label == "Status" }
                                                ?.value
                                                .orEmpty()
                                        val genreFav = d.chips.filter { it.label == "Genre" }.map { it.value }
                                        scopeKoleksi.launch {
                                            library.setFavorite(
                                                Anime(
                                                    id = idKoleksi,
                                                    title = d.title,
                                                    synopsis = d.synopsis,
                                                    alternativeTitles = d.alternativeTitle,
                                                    poster = posterFav,
                                                    cover = posterFav,
                                                    type = tipe,
                                                    year = tahun,
                                                    status = status,
                                                    views = d.views,
                                                    studio = d.studios.firstOrNull().orEmpty(),
                                                    genres = genreFav,
                                                ),
                                                !favorit,
                                            )
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).then(permukaanKaca),
                                    shape = bentukAksi,
                                    colors = warnaChip,
                                ) {
                                    Icon(
                                        if (favorit) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(R.string.watch_favorite),
                                        tint = if (favorit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                // Tambah ke daftar: sama seperti tombol "tambah ke daftar" di detail Anime.
                                FilledTonalIconButton(
                                    onClick = { dialogKoleksi = true },
                                    modifier = Modifier.size(48.dp).then(permukaanKaca),
                                    shape = bentukAksi,
                                    colors = warnaChip,
                                ) {
                                    Icon(
                                        Icons.Rounded.PlaylistAdd,
                                        contentDescription = "Tambah ke koleksi",
                                        tint = if (keanggotaan.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        val genre = genreList(d, tagKartu)
                        if (genre.isNotEmpty()) {
                            item("genre") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(genre) { g ->
                                        Pill(
                                            g,
                                            container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            content = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        if (d.synopsis.isNotBlank()) {
                            item("sinopsis") { SourceSynopsis(d.synopsis) }
                        }

                        // Panel info bergaya InfoGrid Anime: Surface tonal + baris label/nilai.
                        item("info") { InfoGridSource(d) }

                        if (d.related.isNotEmpty()) {
                            item("terkait-judul") { SectionHeader(title = "Series terkait") }
                            item("terkait-baris") {
                                PosterRow(
                                    items = d.related.map { it.asAnime() },
                                    loading = false,
                                    onClick = { a -> onOpen(a.id) },
                                    origin = "src-" + pack.id + "-terkait",
                                )
                            }
                        }

                        item("epheader") {
                            SourceEpisodeHeader(
                                label = pack.itemLabel,
                                jumlah = d.items.size,
                                cariBuka = cariBuka,
                                cari = cari,
                                terbaruDulu = terbaruDulu,
                                onCariBuka = {
                                    cariBuka = !cariBuka
                                    if (!cariBuka) cari = ""
                                },
                                onCari = { cari = it },
                                onToggleOrder = { terbaruDulu = !terbaruDulu },
                            )
                        }
                        itemsIndexed(episodeTampil) { _, ep ->
                            val kunci = ep.id.ifBlank { ep.slug }
                            EpisodeRowSource(
                                poster = ep.thumbnail.ifBlank { posterAwal.ifBlank { d.poster } },
                                ep = ep,
                                judulSeri = d.title,
                                progress = riwayat[kunci],
                                isResume = kunci == resumeId,
                                onClick = { onPlay(ep, d.title, posterAwal.ifBlank { d.poster }) },
                            )
                        }
                        if (episodeTampil.isEmpty()) {
                            item("epkosong") {
                                Text(
                                    if (cari.isBlank()) "Belum ada episode" else "Episode \"$cari\" tidak ditemukan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        }
                    }
                    if (dialogKoleksi) {
                        AddToListDialog(
                            lists = daftarKoleksi,
                            checkedIds = keanggotaan,
                            onToggle = { listId, add ->
                                scopeKoleksi.launch {
                                    if (add) {
                                        koleksiRepo.addItem(listId, "anime", idKoleksi, d.title, posterAwal.ifBlank { d.poster })
                                    } else {
                                        koleksiRepo.removeItem(listId, "anime", idKoleksi)
                                    }
                                }
                            },
                            onCreate = { nama, emoji ->
                                scopeKoleksi.launch {
                                    val id = koleksiRepo.createList(nama, emoji)
                                    if (id > 0) koleksiRepo.addItem(id, "anime", idKoleksi, d.title, posterAwal.ifBlank { d.poster })
                                }
                            },
                            onDismiss = { dialogKoleksi = false },
                        )
                    }
                }
            }
            SourceDetailTopBar(
                solid = padat,
                title = detail?.title.orEmpty(),
                onBack = onBack,
                onSearch = onSearch,
                onSettings = onSettings,
                backdrop = glassBackdrop.takeIf { glassEnabled },
            )
        }
    }
}

/** Kepala detail: sama seperti layar Anime (backdrop + poster menumpuk + judul + meta). */
@Suppress("FunctionNaming")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHeader(
    d: SourceDetail,
    poster: String = d.poster,
    tint: Color = Color.Transparent,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxWidth()) {
        if (poster.isNotBlank()) {
            NetImage(
                poster,
                Modifier.fillMaxWidth().height(280.dp),
                d.title,
                ContentScale.Crop,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.44f to Color.Transparent,
                            0.62f to tint.copy(alpha = 0.5f),
                            0.82f to bg,
                            1f to bg,
                        ),
                    ),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 190.dp, start = 20.dp, end = 20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (poster.isNotBlank()) {
                NetImage(
                    poster,
                    Modifier
                        .width(116.dp)
                        .aspectRatio(2f / 3f)
                        .shadow(24.dp, MaterialTheme.shapes.medium)
                        .clip(MaterialTheme.shapes.medium),
                    d.title,
                    ContentScale.Crop,
                )
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    d.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (d.alternativeTitle.isNotBlank() && !d.alternativeTitle.equals(d.title, true)) {
                    Text(
                        d.alternativeTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    metaBaris(LocalContext.current.resources, d),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
                // Baris statistik seperti detail Anime: "113 rb ditonton · 16,3 rb favorit".
                val statistik =
                    listOfNotNull(
                        d.views.takeIf { it > 0 }?.let { compactNumber(LocalContext.current.resources, it) + " " + stringResource(R.string.watch_stat_views) },
                        d.favorites.takeIf { it > 0 }?.let { compactNumber(LocalContext.current.resources, it) + " " + stringResource(R.string.watch_stat_favorites) },
                    ).joinToString(" · ")
                if (statistik.isNotBlank()) {
                    Text(
                        statistik,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** Satu baris episode: thumbnail poster beranda (124x70) + progress + judul, seperti EpisodeRow Anime. */
@Composable
private fun EpisodeRowSource(
    poster: String,
    ep: SourceEpisode,
    judulSeri: String,
    progress: WatchHistoryEntity?,
    isResume: Boolean,
    onClick: () -> Unit,
) {
    val selesai = progress?.isFinished == true
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (isResume) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(124.dp).height(70.dp).clip(RoundedCornerShape(10.dp))) {
            if (poster.isNotBlank()) {
                NetImage(
                    poster,
                    Modifier.fillMaxSize().alpha(if (selesai) 0.4f else 1f),
                    null,
                    ContentScale.Crop,
                )
            }
            // Thumbnail melebur ke kanan supaya tidak berakhir sebagai kotak keras.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.30f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.60f),
                        1f to Color.Black.copy(alpha = 0.95f),
                    ),
                ),
            )
            if (selesai) {
                Icon(
                    Icons.Rounded.Check,
                    "Sudah ditonton",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center).size(22.dp),
                )
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { if (selesai) 1f else progress.progress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    trackColor = Color.White.copy(alpha = 0.3f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ep.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isResume) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isResume) {
                    Spacer(Modifier.width(6.dp))
                    Pill(
                        "Lanjut",
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            val barisDua =
                when {
                    ep.title.isNotBlank() &&
                        !ep.title.equals(judulSeri, true) &&
                        !ep.title.equals("$judulSeri ${ep.label}", true) -> ep.title

                    judulSeri.isNotBlank() -> judulSeri

                    else -> ""
                }
            if (barisDua.isNotBlank()) {
                Text(
                    barisDua,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val barisTiga =
                listOfNotNull(
                    ep.releaseDate.takeIf { it.isNotBlank() },
                    progress?.takeIf { !selesai && it.durationMs > 0 }?.let { "${waktu(it.positionMs)} / ${waktu(it.durationMs)}" },
                ).joinToString(" • ")
            if (barisTiga.isNotBlank()) {
                Text(
                    barisTiga,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp).size(22.dp),
        )
    }
}

/** Panel info ringkas bergaya InfoGrid Anime. */
@Composable
private fun InfoGridSource(d: SourceDetail) {
    val rilis =
        d.chips
            .firstOrNull { it.label == "Rilis" }
            ?.value
            .orEmpty()
    val tahun =
        rilis.takeIf { it.length == 4 } ?: d.released
            .take(4)
            .takeIf { it.length == 4 }
            .orEmpty()
    val mulaiTayang =
        when {
            d.released.isNotBlank() && d.released.length > 4 -> d.released
            rilis.length > 4 -> rilis
            else -> ""
        }
    val tipe =
        d.chips
            .firstOrNull { it.label == "Tipe" }
            ?.value
            .orEmpty()
            .ifBlank {
                d.tags
                    .firstOrNull { t ->
                        t.equals("TV", true) || t.equals("JAV", true) || t.equals("OVA", true) ||
                            t.equals("Movie", true) || t.equals("Manga", true) || t.equals("Manhwa", true)
                    }.orEmpty()
            }
    val status =
        d.chips
            .firstOrNull { it.label == "Status" }
            ?.value
            .orEmpty()
    val total =
        d.totalEpisodes.takeIf { it > 0 } ?: d.chips
            .firstOrNull { it.label == "Episode" }
            ?.value
            ?.toIntOrNull() ?: 0
    val musim =
        d.season.ifBlank {
            d.chips
                .firstOrNull { it.label == "Musim" }
                ?.value
                .orEmpty()
        }
    val sensor =
        d.censorship.ifBlank {
            d.chips
                .firstOrNull { it.label == "Sensor" }
                ?.value
                .orEmpty()
        }
    val baris = ArrayList<Pair<String, String>>()
    d.studios.takeIf { it.isNotEmpty() }?.let { baris += "Studio" to it.joinToString(", ") }
    mulaiTayang.takeIf { it.isNotBlank() }?.let { baris += "Mulai tayang" to it }
    tahun.takeIf { it.isNotBlank() }?.let { baris += "Tahun" to it }
    tipe.takeIf { it.isNotBlank() }?.let { baris += "Tipe" to it }
    status.takeIf { it.isNotBlank() }?.let { baris += "Status" to it }
    total.takeIf { it > 0 }?.let { baris += "Total episode" to "$it EP" }
    musim.takeIf { it.isNotBlank() }?.let { baris += "Musim" to it }
    if (d.cast.isNotEmpty()) baris += "Pemain" to d.cast.take(3).joinToString(", ")
    if (d.code.isNotBlank()) baris += "Kode" to d.code
    sensor.takeIf { it.isNotBlank() }?.let { baris += "Sensor" to it }
    if (d.durationMin > 0) baris += "Durasi" to "${d.durationMin} mnt"
    if (baris.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            baris.forEach { (k, v) ->
                Row {
                    Text(
                        k,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(110.dp),
                    )
                    Text(v, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Sinopsis dengan lipat/buka, sama seperti layar Anime. */
@Composable
private fun SourceSynopsis(text: String) {
    var buka by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .animateContentSize(),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (buka) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = { buka = !buka }, contentPadding = PaddingValues(0.dp)) {
            Text(
                if (buka) "Ringkas" else "Selengkapnya",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Judul daftar episode + pencarian, mengikuti EpisodeHeader layar Anime. */
@Suppress("FunctionNaming")
@Composable
private fun SourceEpisodeHeader(
    label: String,
    jumlah: Int,
    cariBuka: Boolean,
    cari: String,
    terbaruDulu: Boolean,
    onCariBuka: () -> Unit,
    onCari: (String) -> Unit,
    onToggleOrder: () -> Unit,
) {
    Column(Modifier.padding(top = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "$jumlah",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp),
            )
            IconWithTooltip(
                stringResource(if (terbaruDulu) R.string.watch_order_newest_cd else R.string.watch_order_oldest_cd),
                Icons.Rounded.SwapVert,
                onToggleOrder,
            )
            IconButton(onClick = onCariBuka) {
                Icon(
                    if (cariBuka) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (cariBuka) "Tutup pencarian" else "Cari episode",
                )
            }
        }
        AnimatedVisibility(cariBuka) {
            OutlinedTextField(
                value = cari,
                onValueChange = onCari,
                placeholder = { Text(stringResource(R.string.watch_search_open)) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Bar atas detail: transparan di atas poster, jadi strip tonal setelah konten tergeser. */
@Composable
private fun SourceDetailTopBar(
    solid: Boolean,
    title: String,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    backdrop: Backdrop?,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(Modifier.fillMaxWidth()) {
        // Once the poster is gone the bar becomes a real glass strip over the list. Before that it
        // stays clear and only the round controls carry glass, so the artwork is never dulled.
        if (solid) {
            if (backdrop != null) {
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
                Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)))
            }
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (solid) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Kembali")
                }
            } else if (backdrop != null) {
                SourceGlassIconButton(backdrop, dark, onBack, Icons.Rounded.ArrowBack, "Kembali")
            } else {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.4f), contentColor = Color.White),
                ) { Icon(Icons.Rounded.ArrowBack, "Kembali") }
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
            Spacer(Modifier.weight(1f))
            val searchLabel = stringResource(R.string.common_tab_search)
            if (solid) {
                IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, searchLabel) }
            } else if (backdrop != null) {
                SourceGlassIconButton(backdrop, dark, onSearch, Icons.Rounded.Search, searchLabel)
            } else {
                IconButton(
                    onClick = onSearch,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.4f), contentColor = Color.White),
                ) { Icon(Icons.Rounded.Search, searchLabel) }
            }
            val settingsLabel = stringResource(R.string.browse_settings)
            if (solid) {
                IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, settingsLabel) }
            } else if (backdrop != null) {
                SourceGlassIconButton(backdrop, dark, onSettings, Icons.Rounded.Settings, settingsLabel)
            } else {
                IconButton(
                    onClick = onSettings,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.4f), contentColor = Color.White),
                ) { Icon(Icons.Rounded.Settings, settingsLabel) }
            }
        }
    }
}

/** Glass circle over the poster; the icon ink follows the theme so it never vanishes on light glass. */
@Composable
private fun SourceGlassIconButton(
    backdrop: Backdrop,
    dark: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    description: String,
) {
    val noRipple = remember { MutableInteractionSource() }
    // Clickable di lapisan luar supaya seluruh area 44dp selalu menerima ketukan, bukan
    // hanya Box di dalam GlassSurface yang bisa kalah oleh lapisan lain.
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(interactionSource = noRipple, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            backdrop = backdrop,
            shape = CircleShape,
            blur = GlassSpec.SmallBlur,
            lensHeight = GlassSpec.SmallLensHeight,
            lensAmount = GlassSpec.SmallLensAmount,
            lift = if (dark) 0.18f else 0.52f,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(icon, description, tint = if (dark) Color.White else Color(0xFF14171C))
            }
        }
    }
}
