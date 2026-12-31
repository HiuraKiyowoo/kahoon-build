package com.kahoon.app.ui.source

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.kahoon.app.R
import com.kahoon.app.data.source.SourceServer
import com.kahoon.app.ui.components.IconWithTooltip
import com.kahoon.app.ui.components.KahoonGlassSheet
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.TagChip
import com.kahoon.app.ui.components.liquidGlass
import com.kahoon.app.ui.glass.VideoFrameBackdropLayer
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.rememberPlayerFrameBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Pemutar: pengalaman sama dengan Anime — video di atas, info/kualitas/episode di bawah. */
@Composable
internal fun SourcePlayer(
    play: Play,
    onBack: () -> Unit,
    onProgress: (Long, Long) -> Unit = { _, _ -> },
    onPindah: (String) -> Unit = {},
) {
    var pakaiWeb by remember(play.url, play.web) { mutableStateOf(play.url == null) }
    var penuh by remember { mutableStateOf(false) }
    var varianAktif by remember(play.url, play.episodeId) { mutableStateOf(play.varian.firstOrNull()) }
    var reload by remember(play.url, play.episodeId) { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            pakaiWeb && play.web != null -> {
                WebPlayer(play.web)
                TextButton(
                    onClick = onBack,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).liquidGlass(RoundedCornerShape(50), dark = true),
                ) {
                    Text("‹ " + stringResource(R.string.watch_back), color = Color.White)
                }
            }

            play.url != null -> {
                // Satu slot yang sama untuk video di mode biasa maupun layar penuh, supaya
                // rotasi/keluar-masuk fullscreen tidak membuat ulang ExoPlayer (stream tidak mengulang).
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .then(if (penuh) Modifier.weight(1f) else Modifier.statusBarsPadding())
                            .background(Color.Black),
                    ) {
                        ExoPlayerBox(
                            play = play,
                            onBack = onBack,
                            onProgress = onProgress,
                            onPindah = onPindah,
                            onGagal = {
                                when {
                                    play.web != null -> {
                                        pakaiWeb = true
                                    }

                                    play.varian.size > 1 -> {
                                        val idx = play.varian.indexOfFirst { it.id == varianAktif?.id }
                                        varianAktif = play.varian[(idx + 1).mod(play.varian.size)]
                                    }

                                    else -> {
                                        reload++
                                    }
                                }
                            },
                            reload = reload,
                            penuh = penuh,
                            onTogglePenuh = { penuh = it },
                            varianAktif = varianAktif,
                            onPilihVarian = { varianAktif = it },
                            modifier = if (penuh) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                        )
                    }
                    if (!penuh) {
                        SourcePlayerInfo(
                            play = play,
                            varianAktif = varianAktif,
                            onPilihVarian = { varianAktif = it },
                            onPindah = onPindah,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                    }
                }
            }

            else -> {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.common_error_stream_unavailable), color = MaterialTheme.colorScheme.onBackground)
                    if (!play.catatan.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            play.catatan!!,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onBack) { Text(stringResource(R.string.watch_back)) }
                }
            }
        }
    }
}

/**
 * Kontrol pemutar yang mengikuti `Controls()` layar Anime: scrim 4 lapis, bar atas, transport

 * tengah (lingkaran 64dp), slider dengan buffer di bawah. Gestur: ketuk = kontrol, ketuk dua
 * kali = ±10 dtk, tahan = 2x, geser vertikal = kecerahan/suara.
 */
@Suppress("FunctionNaming")
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ExoPlayerBox(
    play: Play,
    onBack: () -> Unit,
    onProgress: (Long, Long) -> Unit = { _, _ -> },
    onPindah: (String) -> Unit = {},
    onGagal: () -> Unit,
    penuh: Boolean,
    onTogglePenuh: (Boolean) -> Unit,
    varianAktif: SourceServer?,
    onPilihVarian: (SourceServer) -> Unit,
    reload: Int = 0,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val activity = remember(ctx) { ctx.findActivity() }
    val scope = rememberCoroutineScope()
    var gagal by remember(play.url, play.episodeId, varianAktif?.url, reload) { mutableStateOf(false) }
    var tampil by remember { mutableStateOf(true) }
    var posisi by remember { mutableStateOf(0L) }
    var durasi by remember { mutableStateOf(0L) }
    var buffered by remember { mutableStateOf(0L) }
    var sedangMain by remember { mutableStateOf(true) }
    var buffering by remember(play.url, play.episodeId, varianAktif?.url, reload) { mutableStateOf(true) }
    var seret by remember { mutableStateOf<Float?>(null) }
    // Pemilih kualitas: daftar server dari /playback; ganti varian tanpa menutup pemutar.
    var menuBawah by remember { mutableStateOf(false) }
    var kecepatan by remember { mutableStateOf(1f) }
    var terkunci by remember { mutableStateOf(false) }
    var tampilBuka by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    var gestureLevel by remember { mutableStateOf<Pair<ImageVector, Float>?>(null) }
    var sentuh by remember { mutableIntStateOf(0) }

    // Header dibaca ulang tiap sumber dibuat, jadi ganti server/kualitas ikut membawa header CDN-nya.
    val headerHolder = remember(play.url, play.episodeId) { arrayOf<Map<String, String>>(play.headers) }
    val player =
        remember(play.url, play.episodeId) {
            val ds =
                object : DataSource.Factory {
                    override fun createDataSource(): DataSource =
                        DefaultHttpDataSource
                            .Factory()
                            .setDefaultRequestProperties(headerHolder[0])
                            .setAllowCrossProtocolRedirects(true)
                            .createDataSource()
                }
            ExoPlayer
                .Builder(ctx)
                .setMediaSourceFactory(DefaultMediaSourceFactory(ds))
                .build()
        }
    // Posisi lanjut hanya dipakai sekali; ganti kualitas harus tetap di posisi sekarang.
    var resumeDipakai by remember(play.url, play.episodeId) { mutableStateOf(false) }
    var pendingSeek by remember(play.url, play.episodeId) { mutableStateOf(0L) }
    LaunchedEffect(play.url, play.episodeId, varianAktif?.url, reload) {
        val url = varianAktif?.url ?: play.url!!
        headerHolder[0] = play.headers + (varianAktif?.headers.orEmpty())
        val posSekarang = player.currentPosition
        val lanjut = if (resumeDipakai && posSekarang > 0) posSekarang else play.lanjutMs
        resumeDipakai = true
        pendingSeek = lanjut.coerceAtLeast(0L)
        gagal = false
        buffering = true
        val media =
            MediaItem
                .Builder()
                .setUri(url)
                .apply { varianAktif?.mime?.takeIf { it.isNotBlank() }?.let { setMimeType(it) } }
                .build()
        player.setMediaItem(media)
        player.prepare()
        player.setPlaybackSpeed(kecepatan)
        player.playWhenReady = true
    }

    fun terapkanPendingSeek() {
        val target = pendingSeek
        if (target <= 0) return
        val dur = player.duration
        pendingSeek = 0
        val aman =
            if (dur > 0 && target >= dur - 1_000L) {
                0L
            } else {
                target.coerceAtMost(if (dur > 0) dur else target)
            }
        if (aman > 0) player.seekTo(aman)
    }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    gagal = true
                }

                override fun onPlaybackStateChanged(state: Int) {
                    buffering = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY) {
                        gagal = false
                        terapkanPendingSeek()
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    sedangMain = playing
                }
            }
        player.addListener(listener)
        onDispose {
            val p = player.currentPosition
            val d = player.duration
            if (d > 0 && p > 0) onProgress(p, d)
            player.removeListener(listener)
            player.release()
        }
    }
    var simpanTerakhir by remember { mutableStateOf(-1L) }
    LaunchedEffect(player) {
        while (true) {
            if (pendingSeek > 0 && player.playbackState == Player.STATE_READY) terapkanPendingSeek()
            posisi = player.currentPosition.coerceAtLeast(0L)
            durasi = player.duration.coerceAtLeast(0L)
            buffered = player.bufferedPosition.coerceAtLeast(0L)
            sedangMain = player.isPlaying
            // Tiap ~5 detik, sama seperti pemutar Anime: cukup rapat untuk "Lanjut", cukup jarang
            // untuk tidak menulis DB tiap 250 ms.
            if (durasi > 0 && abs(posisi - simpanTerakhir) >= 5_000L) {
                simpanTerakhir = posisi
                onProgress(posisi, durasi)
            }
            delay(250)
        }
    }

    fun ganggu() {
        tampil = true
        sentuh++
    }

    // Kontrol sembunyi sendiri saat video berjalan; tetap terbuka saat jeda atau buffering.
    LaunchedEffect(tampil, sentuh, sedangMain) {
        if (tampil && sedangMain) {
            delay(3_500)
            tampil = false
        }
    }
    LaunchedEffect(seekFeedback) {
        val s = seekFeedback ?: return@LaunchedEffect
        delay(700)
        if (seekFeedback == s) seekFeedback = null
    }
    LaunchedEffect(gestureLevel) {
        if (gestureLevel != null) {
            delay(800)
            gestureLevel = null
        }
    }

    // Layar selalu menyala; sistem bar hanya disembunyikan saat layar penuh (seperti layar Anime).
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            activity?.window?.let { WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars()) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            view.keepScreenOn = false
        }
    }
    DisposableEffect(penuh) {
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        if (penuh) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            if (penuh) controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler {
        when {
            terkunci -> tampilBuka = true
            penuh -> onTogglePenuh(false)
            else -> onBack()
        }
    }

    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    val glassActive = tampil || terkunci || seekFeedback != null || gestureLevel != null
    val frameBackdrop = rememberPlayerFrameBackdrop(playerView, glassActive)
    val glassBackdrop = frameBackdrop.backdrop.takeIf { frameBackdrop.hasFrame }

    Box(modifier.background(Color.Black)) {
        AndroidView(
            factory = { v ->
                PlayerView(v).apply {
                    this.player = player
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { playerView = it },
            modifier = Modifier.fillMaxSize(),
        )
        VideoFrameBackdropLayer(frameBackdrop, Modifier.fillMaxSize())

        // Lapisan gestur: ketuk = kontrol, ketuk dua kali = ±10 dtk, tahan = 2x,
        // geser vertikal (layar penuh) = kecerahan di kiri, suara di kanan.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(play.url) {
                    detectTapGestures(
                        onPress = {
                            val boost =
                                scope.launch {
                                    delay(viewConfiguration.longPressTimeoutMillis)
                                    player.setPlaybackSpeed(2f)
                                }
                            try {
                                tryAwaitRelease()
                            } finally {
                                // Juga jalan saat gestur dibatalkan (rotasi), jadi 2x tidak pernah nyangkut.
                                boost.cancel()
                                player.setPlaybackSpeed(kecepatan)
                            }
                        },
                        // Ditangani di onPress; deklarasi ini mencegah lepasnya dihitung sebagai ketuk.
                        onLongPress = {},
                        onTap = {
                            tampil = !tampil
                            sentuh++
                        },
                        onDoubleTap = { offset ->
                            val maju = offset.x > size.width / 2
                            player.seekTo((player.currentPosition + if (maju) 10_000 else -10_000).coerceAtLeast(0))
                            val sebelumnya = seekFeedback
                            val detik = if (sebelumnya != null && sebelumnya.first == maju) sebelumnya.second + 10 else 10
                            seekFeedback = maju to detik
                            ganggu()
                        },
                    )
                }.pointerInput(penuh, terkunci) {
                    if (!penuh || terkunci) return@pointerInput
                    val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val maks = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
                    var kiri = false
                    var level = 0f
                    detectVerticalDragGestures(
                        onDragStart = { start ->
                            kiri = start.x < size.width / 2
                            level =
                                if (kiri) {
                                    activity
                                        ?.window
                                        ?.attributes
                                        ?.screenBrightness
                                        ?.takeIf { it >= 0 } ?: 0.5f
                                } else {
                                    audio.getStreamVolume(AudioManager.STREAM_MUSIC) / maks
                                }
                        },
                        onDragEnd = { gestureLevel = null },
                        onDragCancel = { gestureLevel = null },
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            level = (level - dy / (size.height * 0.8f)).coerceIn(0f, 1f)
                            if (kiri) {
                                activity?.window?.let { w ->
                                    w.attributes = w.attributes.apply { screenBrightness = level.coerceAtLeast(0.01f) }
                                }
                                gestureLevel = Icons.Rounded.BrightnessMedium to level
                            } else {
                                audio.setStreamVolume(AudioManager.STREAM_MUSIC, (level * maks).toInt(), 0)
                                gestureLevel = Icons.Rounded.VolumeUp to level
                            }
                        },
                    )
                },
        )

        seekFeedback?.let { (maju, detik) ->
            SeekBubbleSource(maju, detik, Modifier.align(if (maju) Alignment.CenterEnd else Alignment.CenterStart))
        }
        gestureLevel?.let { (ikon, level) ->
            LevelIndikator(ikon, level, Modifier.align(Alignment.Center).padding(top = 84.dp), glassBackdrop)
        }
        if (buffering && !gagal) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        }

        if (terkunci) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures(onTap = { tampilBuka = !tampilBuka })
                },
            ) {
                if (tampilBuka) {
                    Button(
                        onClick = {
                            terkunci = false
                            tampilBuka = false
                            ganggu()
                        },
                        shape = RoundedCornerShape(50),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                            ),
                        modifier = Modifier.align(Alignment.Center).liquidGlass(RoundedCornerShape(50), dark = true, backdrop = glassBackdrop),
                    ) {
                        Icon(Icons.Rounded.LockOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.watch_unlock))
                    }
                }
            }
        } else if (tampil) {
            // Scrim yang sama dengan pemutar Anime: gelap di atas dan bawah, tipis di tengah.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.7f),
                        0.3f to Color.Black.copy(alpha = 0.25f),
                        0.7f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.75f),
                    ),
                ),
            )

            // Bar atas: sama seperti pemutar Anime — kembali, judul + episode/server, kunci saat
            // layar penuh, lalu setelan. Tombol layar penuh ada di baris waktu bawah.
            Row(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .then(if (penuh) Modifier.statusBarsPadding() else Modifier)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (penuh) onTogglePenuh(false) else onBack() }) {
                    Icon(Icons.Rounded.ArrowBack, stringResource(R.string.watch_back), tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        play.seriJudul.ifBlank { play.judul },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val serverSekarang =
                        varianAktif?.sourceName?.takeIf { it.isNotBlank() }
                            ?: play.serverLabel
                    val sub =
                        listOfNotNull(
                            play.episodeLabel.takeIf { it.isNotBlank() },
                            serverSekarang.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                    if (sub.isNotBlank()) {
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (penuh) {
                    IconWithTooltip(
                        stringResource(R.string.watch_lock_screen),
                        Icons.Rounded.Lock,
                        onClick = {
                            terkunci = true
                            tampil = false
                        },
                        tint = Color.White,
                    )
                }
                IconWithTooltip(
                    stringResource(R.string.watch_video_settings),
                    Icons.Rounded.Settings,
                    onClick = { menuBawah = true },
                    tint = Color.White,
                )
            }

            // Transport tengah: sama seperti Anime, tombol utama lingkaran 64dp.
            Row(
                Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (penuh) 36.dp else 20.dp),
            ) {
                TransportButton(
                    Icons.Rounded.SkipPrevious,
                    stringResource(R.string.watch_prev_episode),
                    enabled = play.prevId != null,
                    backdrop = glassBackdrop,
                ) {
                    play.prevId?.let(onPindah)
                    ganggu()
                }
                TransportButton(Icons.Rounded.FastRewind, stringResource(R.string.watch_rewind_10), backdrop = glassBackdrop) {
                    player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0))
                    ganggu()
                }
                Box(
                    Modifier
                        .size(64.dp)
                        .liquidGlass(CircleShape, dark = true, backdrop = glassBackdrop)
                        .clickable {
                            if (player.isPlaying) {
                                player.pause()
                            } else {
                                if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                                player.play()
                            }
                            ganggu()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (sedangMain) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (sedangMain) R.string.watch_pause else R.string.watch_play),
                        tint = Color.White,
                        modifier = Modifier.size(38.dp),
                    )
                }
                TransportButton(Icons.Rounded.FastForward, stringResource(R.string.watch_forward_10), backdrop = glassBackdrop) {
                    player.seekTo(player.currentPosition + 10_000)
                    ganggu()
                }
                TransportButton(
                    Icons.Rounded.SkipNext,
                    stringResource(R.string.watch_next_episode),
                    enabled = play.nextId != null,
                    backdrop = glassBackdrop,
                ) {
                    play.nextId?.let(onPindah)
                    ganggu()
                }
            }

            // Bawah: waktu + tombol layar penuh, lalu buffer + slider, sama seperti Anime.
            Column(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .then(if (penuh) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = if (penuh) 32.dp else 12.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${waktu(seret?.let { (it * durasi).toLong() } ?: posisi)} / ${waktu(durasi)}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f).padding(start = 4.dp),
                    )
                    IconWithTooltip(
                        stringResource(if (penuh) R.string.watch_exit_fullscreen else R.string.watch_fullscreen),
                        if (penuh) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        onClick = { onTogglePenuh(!penuh) },
                        tint = Color.White,
                    )
                }
                Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                    LinearProgressIndicator(
                        progress = { if (durasi > 0) (buffered.toFloat() / durasi).coerceIn(0f, 1f) else 0f },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .height(3.dp)
                                .clip(CircleShape),
                        color = Color.White.copy(alpha = 0.35f),
                        trackColor = Color.White.copy(alpha = 0.15f),
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                    )
                    Slider(
                        value = seret ?: if (durasi > 0) (posisi.toFloat() / durasi).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac ->
                            seret = frac
                            ganggu()
                        },
                        onValueChangeFinished = {
                            val frac = seret
                            if (frac != null && durasi > 0) player.seekTo((frac * durasi).toLong())
                            seret = null
                            ganggu()
                        },
                        colors =
                            SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.Transparent,
                            ),
                        modifier = Modifier.fillMaxWidth().height(24.dp),
                    )
                }
            }
        }

        if (gagal) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(24.dp), dark = true, backdrop = glassBackdrop)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.source_player_rejected), color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onGagal) {
                        Text(stringResource(if (play.web != null) R.string.source_player_use_web else R.string.common_retry))
                    }
                }
            }
        }
    }

    if (menuBawah) {
        KahoonGlassSheet(onDismissRequest = { menuBawah = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
            ) {
                if (play.varian.size > 1) {
                    Text(
                        stringResource(R.string.watch_quality),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                    play.varian.forEach { k ->
                        val aktif = k.id == varianAktif?.id
                        ListItem(
                            headlineContent = {
                                Text(
                                    k.name.ifBlank { k.kind.uppercase() },
                                    fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            supportingContent = {
                                val server = k.sourceName.takeIf { it.isNotBlank() } ?: play.serverLabel
                                if (server.isNotBlank()) Text(stringResource(R.string.watch_server, server))
                            },
                            trailingContent =
                                if (aktif) {
                                    { Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary) }
                                } else {
                                    null
                                },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier =
                                Modifier.clickable {
                                    onPilihVarian(k)
                                    ganggu()
                                },
                        )
                    }
                }
                Text(
                    stringResource(R.string.watch_speed),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)) { k ->
                        FilterChip(
                            selected = kecepatan == k,
                            onClick = {
                                kecepatan = k
                                player.setPlaybackSpeed(k)
                            },
                            label = { Text("${k}x".replace(".0x", "x")) },
                        )
                    }
                }
                if (play.daftarEp.size > 1) {
                    Text(
                        stringResource(R.string.watch_episodes_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(play.daftarEp) { (id, label) ->
                            TagChip(
                                label,
                                onClick = {
                                    menuBawah = false
                                    if (id != play.episodeId) onPindah(id)
                                },
                                selected = id == play.episodeId,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Info di bawah video: judul, episode sebelumnya/berikutnya, kualitas, dan daftar episode. */
@OptIn(ExperimentalLayoutApi::class)
@Suppress("FunctionNaming")
@Composable
private fun SourcePlayerInfo(
    play: Play,
    varianAktif: SourceServer?,
    onPilihVarian: (SourceServer) -> Unit,
    onPindah: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val judul = play.seriJudul.ifBlank { play.judul }
    val labelEp = { id: String? -> play.daftarEp.firstOrNull { it.first == id }?.second }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
    ) {
        item {
            Text(
                judul.ifBlank { play.episodeLabel },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (play.episodeLabel.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    play.episodeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (play.prevId != null || play.nextId != null) {
            item {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val prevLabel = labelEp(play.prevId)
                    FilledTonalButton(
                        onClick = { play.prevId?.let(onPindah) },
                        enabled = play.prevId != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            prevLabel?.let { "Ep $it" } ?: stringResource(R.string.watch_prev_episode),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val nextLabel = labelEp(play.nextId)
                    Button(
                        onClick = { play.nextId?.let(onPindah) },
                        enabled = play.nextId != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            nextLabel?.let { "Ep $it" } ?: stringResource(R.string.watch_next_episode),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.SkipNext, null, Modifier.size(18.dp))
                    }
                }
            }
        }
        if (play.varian.size > 1) {
            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    stringResource(R.string.watch_quality),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    play.varian.forEach { k ->
                        val server = k.sourceName.takeIf { it.isNotBlank() } ?: play.serverLabel
                        val kualitas = k.name.ifBlank { k.kind.uppercase() }
                        FilterChip(
                            selected = k.id == varianAktif?.id,
                            onClick = { onPilihVarian(k) },
                            label = {
                                Text(if (server.isNotBlank()) "$kualitas · $server" else kualitas)
                            },
                        )
                    }
                }
            }
        }
        if (play.daftarEp.size > 1) {
            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    stringResource(R.string.watch_episodes_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
            }
            items(play.daftarEp, key = { it.first }) { (id, label) ->
                val aktif = id == play.episodeId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (aktif) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        ).clickable { if (!aktif) onPindah(id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (play.poster.isNotBlank()) {
                        NetImage(
                            url = play.poster,
                            modifier = Modifier.width(92.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                            color = if (aktif) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (aktif) {
                            Text(
                                stringResource(R.string.watch_now_playing),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (aktif) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun TransportButton(
    icon: ImageVector,
    deskripsi: String,
    enabled: Boolean = true,
    backdrop: Backdrop? = null,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .size(48.dp)
                .alpha(if (enabled) 1f else 0.5f)
                .liquidGlass(CircleShape, dark = true, backdrop = backdrop),
    ) {
        Icon(
            icon,
            deskripsi,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(30.dp),
        )
    }
}

/** Gelembung feedback saat ketuk dua kali: +10 dtk / -10 dtk. */
@Composable
private fun SeekBubbleSource(
    forward: Boolean,
    seconds: Int,
    modifier: Modifier,
) {
    Box(
        modifier
            .fillMaxHeight()
            .fillMaxWidth(0.35f)
            .clip(
                if (forward) {
                    RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50)
                } else {
                    RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50)
                },
            ).background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(if (forward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind, null, tint = Color.White)
            Text(
                if (forward) "+$seconds dtk" else "-$seconds dtk",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** Indikator kecerahan/suara saat menggeser vertikal. */
@Composable
private fun LevelIndikator(
    icon: ImageVector,
    level: Float,
    modifier: Modifier,
    backdrop: Backdrop?,
) {
    Row(
        modifier
            .liquidGlass(RoundedCornerShape(50), dark = true, backdrop = backdrop)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .width(96.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(level.coerceIn(0f, 1f))
                    .background(Color.White),
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPlayer(url: String) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; SM-A536E) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                webViewClient = WebViewClient()
                loadUrl(url)
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}
