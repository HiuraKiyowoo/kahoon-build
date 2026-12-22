package com.kahoon.app.ui.source

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kahoon.app.KahoonApp
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.Episode
import com.kahoon.app.data.local.WatchHistoryEntity
import com.kahoon.app.data.source.SourceEpisode
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.data.source.SourceHome
import com.kahoon.app.data.source.SourceItem
import com.kahoon.app.data.source.SourceNotice
import com.kahoon.app.data.source.SourcePack
import com.kahoon.app.data.source.SourceRegistry
import com.kahoon.app.data.source.SourceSection
import com.kahoon.app.ui.components.HeroCardShape
import com.kahoon.app.ui.components.ListCardShape
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.PosterRow
import com.kahoon.app.ui.components.SectionHeader
import com.kahoon.app.ui.components.SkeletonBox
import com.kahoon.app.ui.home.HeroPager
import com.kahoon.app.ui.home.HomeQuickTile
import com.kahoon.app.ui.home.HomeTopBar
import com.kahoon.app.ui.home.heroBleedHeightDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.TextButton as M3TextButton

/**
 * Beranda + detail + pemutar untuk sumber non-anime (mis. Hentai).
 *
 * Sengaja memakai komponen beranda/detail Anime ([HeroPager], [SectionHeader], [PosterRow],
 * [NetImage], header 280dp + poster 116dp, baris episode 124x70) supaya kategori lain mengikuti
 * standar visual yang sama; yang berbeda hanya nama section dan isi datanya.
 */
@Composable
fun SourceHomeScreen(
    pack: SourcePack,
    switch: SourceSwitchState,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
    /** "beranda" | "detail" | "putar" — dipakai induk untuk menyembunyikan switcher. */
    onLayar: (String) -> Unit = {},
    /** Label kategori di kanan atas bar beranda (mis. "Hentai"); null menyembunyikan switch. */
    categoryLabel: String? = null,
    onCategoryClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current
    val engine: SourceGateway = remember(pack.id) { SourceRegistry(konteks).gerbang(pack) }
    val scope = rememberCoroutineScope()

    var home by remember { mutableStateOf<SourceHome?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var bukaSlug by remember { mutableStateOf<String?>(null) }
    var lihatSemua by remember { mutableStateOf<SourceSection?>(null) }
    var play by remember { mutableStateOf<Play?>(null) }
    var jelajah by remember { mutableStateOf(false) }
    var notifikasi by remember { mutableStateOf<List<SourceNotice>>(emptyList()) }
    var dialogNotif by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val perpustakaan = remember { (konteks.applicationContext as KahoonApp).container.libraryRepository }
    val riwayat by remember(pack.id) {
        perpustakaan.continueWatching(30).map { daftar ->
            daftar.filter { it.animeId.startsWith("src:${pack.id}:") }
        }
    }.collectAsState(initial = emptyList())
    LaunchedEffect(pack.id) {
        notifikasi = withContext(Dispatchers.IO) { runCatching { engine.notifications() }.getOrDefault(emptyList()) }
    }

    LaunchedEffect(pack.id) {
        loading = true
        error = null
        runCatching { withContext(Dispatchers.IO) { engine.home() } }
            .onSuccess { home = it }
            .onFailure { error = it.message ?: konteks.getString(R.string.source_error_home) }
        loading = false
    }
    val muatUlang: () -> Unit = {
        scope.launch {
            refreshing = true
            error = null
            runCatching { withContext(Dispatchers.IO) { engine.home() } }
                .onSuccess { home = it }
                .onFailure { error = it.message ?: konteks.getString(R.string.source_error_home) }
            refreshing = false
        }
    }

    // Pemilih sumber: sembunyi saat menurun, muncul saat menaik, selalu muncul di posisi teratas.
    val nested =
        remember {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.UserInput) {
                        if (available.y < -6f) {
                            switch.visible = false
                        } else if (available.y > 6f) {
                            switch.visible = true
                        }
                    }
                    return Offset.Zero
                }
            }
        }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (i, o) -> if (i == 0 && o <= 4) switch.visible = true }
    }

    val putar: (SourceEpisode, String, String, String) -> Unit = { ep, judul, poster, slugSeri ->
        val kunci = ep.id.ifBlank { ep.slug }
        scope.launch {
            val hasil =
                withContext(Dispatchers.IO) {
                    val seriId = "src:" + pack.id + ":" + slugSeri
                    val pb = runCatching { engine.playback(kunci) }.getOrNull()
                    if (pb != null && pb.servers.isNotEmpty()) {
                        val utama = pb.servers.first()
                        Play(
                            utama.url,
                            engine.streamHeaders(),
                            judul = judul,
                            episodeId = kunci,
                            episodeLabel = ep.label,
                            seriId = seriId,
                            seriJudul = judul,
                            poster = poster,
                            serverLabel = utama.name.ifBlank { utama.url.substringAfter("://", utama.url).substringBefore('/') },
                            varian = pb.servers,
                            lanjutMs = pb.resumeMs,
                            prevId = pb.prevId,
                            nextId = pb.nextId,
                            daftarEp = pb.episodes,
                        )
                    } else {
                        val stream = runCatching { engine.streamUrl(kunci) }.getOrNull()
                        if (stream != null) {
                            Play(
                                stream.first,
                                stream.second,
                                judul = judul,
                                episodeId = kunci,
                                episodeLabel = ep.label,
                                seriId = seriId,
                                seriJudul = judul,
                                poster = poster,
                                serverLabel = stream.first.substringAfter("://", stream.first).substringBefore('/'),
                            )
                        } else {
                            Play(
                                url = null,
                                web = runCatching { engine.playPage(kunci) }.getOrNull(),
                                judul = judul,
                                catatan = engine.pesanGagal,
                                episodeId = kunci,
                                episodeLabel = ep.label,
                                seriId = seriId,
                                seriJudul = judul,
                                poster = poster,
                            )
                        }
                    }
                }
            play = hasil
        }
    }

    // Lompat episode dari dalam pemutar: id episode dari /playback, label dicari di daftar.
    val pindahEpisode: (String) -> Unit = { id ->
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

    // Tombol back: pemutar -> detail, detail -> beranda. Tidak keluar aplikasi.
    BackHandler(enabled = play != null || bukaSlug != null || lihatSemua != null || jelajah) {
        when {
            play != null -> play = null
            bukaSlug != null -> bukaSlug = null
            lihatSemua != null -> lihatSemua = null
            else -> jelajah = false
        }
    }

    val layar =
        when {
            play != null -> "putar"
            bukaSlug != null -> "detail"
            lihatSemua != null -> "semua"
            jelajah -> "jelajah"
            else -> "beranda"
        }

    LaunchedEffect(layar) { onLayar(layar) }

    // Sama seperti beranda Anime: bar baru jadi tonal setelah hero tergeser sekitar 60%.
    val kepadatan = LocalDensity.current
    val ambangPadat = with(kepadatan) { 260.dp.toPx() * 0.6f }
    val padat by remember(ambangPadat) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > ambangPadat
        }
    }

    Crossfade(targetState = layar, animationSpec = tween(220), label = "sumber") { tujuan ->
        Box(modifier.fillMaxSize()) {
            when (tujuan) {
                "putar" -> {
                    val p = play
                    if (p != null) {
                        val ctxP = LocalContext.current
                        val library = remember { (ctxP.applicationContext as KahoonApp).container.libraryRepository }
                        val simpanScope = rememberCoroutineScope()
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
                                    simpanScope.launch { library.saveProgress(a, e, pos, dur) }
                                }
                            },
                            onPindah = pindahEpisode,
                        )
                    }
                }

                "jelajah" -> {
                    SourceExploreScreen(
                        engine = engine,
                        onBack = { jelajah = false },
                        onOpen = { slug ->
                            jelajah = false
                            bukaSlug = slug
                        },
                        onSearch = onSearch,
                        onSettings = onSettings,
                    )
                }

                "semua" -> {
                    val bagian = lihatSemua
                    if (bagian != null) {
                        SectionListScreen(
                            judul = bagian.title,
                            items = bagian.items,
                            engine = engine,
                            seksi = bagian,
                            onBack = { lihatSemua = null },
                            onOpen = { bukaSlug = it },
                            onSearch = onSearch,
                            onSettings = onSettings,
                        )
                    }
                }

                "detail" -> {
                    val slug = bukaSlug
                    if (slug != null) {
                        val itemKartu =
                            (home?.hero.orEmpty() + home?.sections.orEmpty().flatMap { it.items })
                                .firstOrNull { it.id == slug || it.slug == slug || slug.startsWith(it.slug) }
                        SourceDetailScreen(
                            engine = engine,
                            pack = pack,
                            slug = slug,
                            onBack = { bukaSlug = null },
                            onPlay = { ep, judul, poster -> putar(ep, judul, poster, bukaSlug.orEmpty()) },
                            onOpen = { bukaSlug = it },
                            onSearch = onSearch,
                            onSettings = onSettings,
                            posterAwal = itemKartu?.poster.orEmpty(),
                            tagKartu = itemKartu?.tags.orEmpty(),
                        )
                    }
                }

                else -> {
                    Box(Modifier.fillMaxSize()) {
                        if (dialogNotif) {
                            AlertDialog(
                                onDismissRequest = { dialogNotif = false },
                                title = { Text(stringResource(R.string.source_notif_title)) },
                                text = {
                                    Column(Modifier.verticalScroll(rememberScrollState())) {
                                        notifikasi.forEach { n ->
                                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            if (n.body.isNotBlank()) {
                                                Text(
                                                    n.body,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                                                )
                                            }
                                        }
                                    }
                                },
                                confirmButton = { M3TextButton(onClick = { dialogNotif = false }) { Text(stringResource(R.string.watch_close)) } },
                            )
                        }
                        val res = LocalContext.current.resources
                        PullToRefreshBox(
                            isRefreshing = refreshing,
                            onRefresh = muatUlang,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize().nestedScroll(nested),
                                contentPadding = PaddingValues(bottom = 24.dp + LocalNavBarPadding.current),
                            ) {
                                val isi = home
                                item("hero") {
                                    val heroLoading = loading && isi == null
                                    Crossfade(heroLoading, animationSpec = tween(220), label = "source-hero") { tampil ->
                                        when {
                                            tampil -> {
                                                SkeletonBox(
                                                    Modifier.fillMaxWidth().height(
                                                        heroBleedHeightDp(
                                                            LocalDensity.current.fontScale,
                                                            LocalConfiguration.current.screenHeightDp,
                                                        ).dp,
                                                    ),
                                                    shape = RoundedCornerShape(0.dp),
                                                )
                                            }

                                            isi != null && isi.hero.isNotEmpty() -> {
                                                HeroPager(
                                                    items = isi.hero.map { it.asAnime() },
                                                    favoriteIds = emptySet(),
                                                    onToggleFavorite = {},
                                                    onOpen = { a -> bukaSlug = a.id },
                                                )
                                            }

                                            else -> {
                                                Spacer(
                                                    Modifier
                                                        .windowInsetsTopHeight(WindowInsets.statusBars)
                                                        .height(72.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                item("quick") {
                                    val fallback =
                                        isi?.hero?.firstOrNull() ?: isi
                                            ?.sections
                                            ?.firstOrNull()
                                            ?.items
                                            ?.firstOrNull()
                                    SourceQuickRow(
                                        lanjut = riwayat.firstOrNull(),
                                        fallback = fallback,
                                        notifikasi = notifikasi,
                                        onLanjut = { h ->
                                            val slug = h.animeId.removePrefix("src:${pack.id}:")
                                            putar(
                                                SourceEpisode(
                                                    id = h.episodeId,
                                                    slug = h.episodeId,
                                                    label = h.episodeNumber.ifBlank { h.episodeTitle },
                                                ),
                                                h.animeTitle,
                                                h.animePoster.ifBlank { h.animeCover },
                                                slug,
                                            )
                                        },
                                        onMulai = { item -> bukaSlug = item.id.ifBlank { item.slug } },
                                        onNotif = { dialogNotif = true },
                                        onJelajah = { jelajah = true },
                                    )
                                }
                                if (isi == null || (loading && isi.sections.isEmpty())) {
                                    repeat(2) { baris ->
                                        item("kerangka-judul-$baris") {
                                            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                                                SkeletonBox(Modifier.fillMaxWidth(0.4f).height(18.dp))
                                            }
                                        }
                                        item("kerangka-baris-$baris") {
                                            PosterRow(
                                                items = emptyList(),
                                                loading = true,
                                                onClick = {},
                                                origin = null,
                                            )
                                        }
                                    }
                                }
                                isi?.sections?.forEachIndexed { indeks, section ->
                                    // Ritme yang sama dengan Section() di beranda Anime:
                                    // 24dp dari section sebelumnya, header, 12dp, lalu baris kartu.
                                    val ket = section.items.associate { it.id.ifBlank { it.slug } to keterangan(res, it) }
                                    item("section-$indeks-${section.title}") {
                                        Column(Modifier.padding(top = 24.dp)) {
                                            SectionHeader(
                                                title = section.title,
                                                subtitle = jumlahKartu(res, section.items.size),
                                                onSeeAll = { lihatSemua = section },
                                            )
                                            androidx.compose.foundation.layout
                                                .Spacer(Modifier.height(12.dp))
                                            val badge = section.items.associate { it.id.ifBlank { it.slug } to labelBadge(it) }
                                            val baru =
                                                section.items
                                                    .filter { it.tags.any { t -> t.equals("BARU", true) } }
                                                    .map { it.id.ifBlank { it.slug } }
                                                    .toSet()
                                            PosterRow(
                                                items = section.items.map { it.asAnime() },
                                                loading = false,
                                                onClick = { a -> bukaSlug = a.id },
                                                caption = { a -> ket[a.id] },
                                                badge = { a -> badge[a.id] },
                                                isNew = { a -> a.id in baru },
                                                origin = "src-" + pack.id + "-" + section.title,
                                            )
                                        }
                                    }
                                }
                                if (error != null) {
                                    item("galat") {
                                        Column(
                                            Modifier.fillMaxWidth().padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(error ?: "", style = MaterialTheme.typography.bodyMedium)
                                            TextButton(onClick = muatUlang) { Text(stringResource(R.string.common_retry)) }
                                        }
                                    }
                                }
                                if (!loading && error == null && isi?.sections.isNullOrEmpty()) {
                                    item("kosong") {
                                        Text(
                                            stringResource(R.string.source_empty_home, pack.name),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                        // Bar atas menumpuk di atas daftar; HeroPager sudah punya jarak untuk status bar + bar ini.
                        HomeTopBar(
                            solid = padat,
                            syncing = refreshing,
                            onSearch = onSearch,
                            onSettings = onSettings,
                            overImage = true,
                            categoryLabel = categoryLabel,
                            onCategoryClick = onCategoryClick,
                        )
                    }
                }
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun SourceQuickRow(
    lanjut: WatchHistoryEntity?,
    fallback: SourceItem?,
    notifikasi: List<SourceNotice>,
    onLanjut: (WatchHistoryEntity) -> Unit,
    onMulai: (SourceItem) -> Unit,
    onNotif: () -> Unit,
    onJelajah: () -> Unit,
) {
    if (lanjut == null && fallback == null && notifikasi.isEmpty()) return
    val labelLanjut =
        if (lanjut != null) {
            val episode = lanjut.episodeNumber.ifBlank { lanjut.episodeTitle }
            stringResource(R.string.source_quick_continue, episode)
        } else {
            stringResource(R.string.source_quick_start)
        }
    val subLanjut =
        if (lanjut != null) {
            lanjut.episodeTitle.ifBlank { lanjut.episodeNumber }
        } else {
            fallback?.subtitle.orEmpty().ifBlank { fallback?.tags?.joinToString(" · ").orEmpty() }
        }
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HomeQuickTile(
            cover = lanjut?.let { it.animePoster.ifBlank { it.animeCover } } ?: fallback?.poster,
            label = labelLanjut,
            title = lanjut?.animeTitle ?: fallback?.title.orEmpty(),
            sub = subLanjut,
            onClick = { if (lanjut != null) onLanjut(lanjut) else fallback?.let(onMulai) },
            modifier = Modifier.weight(1f),
        )
        val teratas = notifikasi.firstOrNull()
        if (teratas != null) {
            HomeQuickTile(
                cover = null,
                label = stringResource(R.string.source_quick_notice),
                title = stringResource(R.string.source_notif_badge, notifikasi.size),
                sub = teratas.title,
                onClick = onNotif,
                modifier = Modifier.weight(1f),
            )
        } else {
            HomeQuickTile(
                cover = fallback?.poster,
                label = stringResource(R.string.source_quick_explore),
                title = stringResource(R.string.source_quick_explore_sub),
                sub = fallback?.title.orEmpty(),
                onClick = onJelajah,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Daftar penuh satu section ("Lihat semua"), tetap memakai bar atas & gaya Anime. */

@Composable
private fun SectionListScreen(
    judul: String,
    items: List<SourceItem>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    engine: SourceGateway? = null,
    seksi: SourceSection? = null,
) {
    // "Lihat semua" di app asli memakai see_all + see_all_list, mis. /anime?list=latest atau
    // /comic?list=popular — bukan cuma 10 kartu dari beranda. Kalau paket mendukung, halaman
    // berikutnya dimuat saat daftar hampir habis.
    val bisaHalaman = engine != null && seksi != null && seksi.seeAll.isNotBlank()
    var daftar by remember(items) { mutableStateOf(items) }
    var halaman by remember(items) { mutableIntStateOf(1) }
    var memuat by remember(items) { mutableStateOf(false) }
    var habis by remember(items) { mutableStateOf(!bisaHalaman || items.size < 24) }
    val listState = rememberLazyListState()
    LaunchedEffect(seksi?.id) {
        if (!bisaHalaman) return@LaunchedEffect
        memuat = true
        val hasil =
            withContext(Dispatchers.IO) {
                runCatching { engine!!.catalogList(seksi!!.seeAll, seksi.seeAllList, 1) }.getOrDefault(emptyList())
            }
        if (hasil.isNotEmpty()) {
            daftar = hasil
            habis = hasil.size < 24
        }
        memuat = false
    }
    val dekatAkhir by remember {
        derivedStateOf {
            val terakhir =
                listState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            daftar.isNotEmpty() && terakhir >= daftar.size - 6
        }
    }
    LaunchedEffect(dekatAkhir, daftar.size, habis, memuat) {
        if (!bisaHalaman || !dekatAkhir || memuat || habis) return@LaunchedEffect
        memuat = true
        val berikut = halaman + 1
        val hasil =
            withContext(Dispatchers.IO) {
                runCatching { engine!!.catalogList(seksi!!.seeAll, seksi.seeAllList, berikut) }.getOrDefault(emptyList())
            }
        if (hasil.isNotEmpty()) {
            daftar = (daftar + hasil).distinctBy { it.id.ifBlank { it.slug } }
            halaman = berikut
        }
        habis = hasil.size < 24
        memuat = false
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹") }
            Text(
                judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, stringResource(R.string.common_tab_search)) }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, stringResource(R.string.browse_settings)) }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    bottom =
                        androidx.compose.foundation.layout.WindowInsets.navigationBars
                            .asPaddingValues()
                            .calculateBottomPadding() + 24.dp,
                ),
        ) {
            itemsIndexed(daftar) { _, item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item.id.ifBlank { item.slug }) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(96.dp).height(144.dp).clip(ListCardShape)) {
                        if (item.poster.isNotBlank()) {
                            NetImage(item.poster, Modifier.fillMaxSize(), item.title, ContentScale.Crop)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val barisKet = listOfNotNull(keterangan(LocalContext.current.resources, item), sisaBadge(item)).joinToString(" · ")
                        if (barisKet.isNotBlank()) {
                            Text(
                                barisKet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        labelBadge(item)?.let { b ->
                            Text(
                                b,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier =
                                    Modifier
                                        .padding(top = 4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (item.tags.isNotEmpty()) {
                            Text(
                                item.tags.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
