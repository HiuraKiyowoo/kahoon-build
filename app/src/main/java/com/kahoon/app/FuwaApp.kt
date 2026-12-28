package com.kahoon.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.kahoon.app.data.AnimeRepository
import com.kahoon.app.data.AppInstaller
import com.kahoon.app.data.CollectionListRepository
import com.kahoon.app.data.DownloadRepository
import com.kahoon.app.data.LibraryRepository
import com.kahoon.app.data.ProfileRepository
import com.kahoon.app.data.UpdateRepository
import com.kahoon.app.data.backup.BackupRepository
import com.kahoon.app.data.backup.BackupWorker
import com.kahoon.app.data.local.KahoonDatabase
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.data.manga.KakaMangaSource
import com.kahoon.app.data.manga.KomikuSource
import com.kahoon.app.data.manga.LunesssApi
import com.kahoon.app.data.manga.LunesssSource
import com.kahoon.app.data.manga.MangaChapterTranslator
import com.kahoon.app.data.manga.MangaDns
import com.kahoon.app.data.manga.MangaDownloadRepository
import com.kahoon.app.data.manga.MangaLibrary
import com.kahoon.app.data.manga.MangaParkSource
import com.kahoon.app.data.manga.MangaRepository
import com.kahoon.app.data.manga.MangaTranslateV2ChapterTranslator
import com.kahoon.app.data.manga.RawkumaSource
import com.kahoon.app.data.manga.ShinigamiApi
import com.kahoon.app.data.manga.ShinigamiSource
import com.kahoon.app.data.manga.WebtoonSource
import com.kahoon.app.data.manga.mangaImageReferer
import com.kahoon.app.data.meta.AniListApi
import com.kahoon.app.data.meta.AniSkipApi
import com.kahoon.app.data.meta.AnimeLinkRepository
import com.kahoon.app.data.meta.SkipRepository
import com.kahoon.app.data.notify.AppUpdateWorker
import com.kahoon.app.data.notify.ComebackNotifyWorker
import com.kahoon.app.data.notify.EpisodeNotifyWorker
import com.kahoon.app.data.notify.ReleaseNotifyWorker
import com.kahoon.app.data.novel.NovelRepository
import com.kahoon.app.data.remote.AnimeApiService
import com.kahoon.app.data.remote.AnimekompiSource
import com.kahoon.app.data.remote.ForceCache
import com.kahoon.app.data.remote.KuramanimeSource
import com.kahoon.app.data.remote.NetworkStatus
import com.kahoon.app.data.remote.apiCacheClient
import com.kahoon.app.playback.PlaybackHolder
import com.kahoon.app.widget.HomeSurfaces
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit

// Code contributor: Andra

/** Manual DI: one instance of each dependency for the whole process. */
class AppContainer(
    private val app: Application,
) {
    // Everything here is built on first use. Application.onCreate runs on the main thread before the first frame,
    // so constructing the database, five OkHttp clients and the repositories up front delayed the launch for
    // dependencies that most sessions never touch (manga, downloads, backup).
    // MangaDns only changes blocked Indonesian manga hosts; everything derived from this client inherits it.
    val httpClient: OkHttpClient by lazy {
        AnimeApiService
            .createHttpClient()
            .newBuilder()
            .dns(MangaDns())
            .build()
    }

    /** Connectivity plus "showing cached data since"; drives the offline indicators. */
    val networkStatus by lazy { NetworkStatus().also { it.start(app) } }

    /** API-only client with the 50 MB disk cache; images keep [httpClient] and Coil's own cache. */
    private val apiHttpClient by lazy {
        apiCacheClient(
            httpClient,
            runCatching { Cache(app.cacheDir.resolve("api_cache"), 50L * 1024 * 1024) }.getOrNull(),
            networkStatus,
        )
    }
    private val database by lazy { KahoonDatabase.create(app) }
    val settingsStore by lazy { SettingsStore(app) }
    val libraryRepository by lazy { LibraryRepository(database) }
    val collectionListRepository by lazy { CollectionListRepository(database) }
    val profileRepository by lazy { ProfileRepository(database) }
    val mangaLibrary by lazy { MangaLibrary(database) }
    val animeRepository by lazy {
        AnimeRepository(
            AnimeApiService.create(apiHttpClient),
            AnimeApiService.create(apiHttpClient.newBuilder().addInterceptor(ForceCache).build()),
            kuramanime = KuramanimeSource(httpClient, mature = { settingsStore.matureContent.first() }),
            animekompi = AnimekompiSource(httpClient, mature = { settingsStore.matureContent.first() }),
            mature = { settingsStore.matureContent.first() },
        )
    }

    /** For writes that must outlive the screen that started them (e.g. saving progress on exit). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val downloadRepository by lazy { DownloadRepository(app, database.downloadDao(), animeRepository, appScope, settingsStore) }

    /** Re-renders the "Lanjutkan" shortcut and widget after history changes. */
    fun refreshHomeSurfaces() {
        appScope.launch { HomeSurfaces.refresh(app, libraryRepository) }
    }

    /** In-app update checker against GitHub Releases. */
    val updateRepository by lazy { UpdateRepository(settingsStore) }

    /** Video requests get the same UA as the API but none of its JSON headers. */
    val videoHttpClient: OkHttpClient by lazy {
        httpClient
            .newBuilder()
            .apply {
                interceptors().clear()
                // Animekompi's /api/episodes/stream proxy refuses requests that do not look like they come from its own page.
                addInterceptor { chain ->
                    val req = chain.request()
                    chain.proceed(
                        if (req.url.host.endsWith("animekompi.sbs")) {
                            req
                                .newBuilder()
                                .header("Referer", AnimekompiSource.BASE + "/")
                                .header("Origin", AnimekompiSource.BASE)
                                .build()
                        } else {
                            req
                        },
                    )
                }
            }.build()
    }

    /** Downloads a release APK and opens the system installer, so updating needs no browser. */
    val appInstaller by lazy { AppInstaller(app, videoHttpClient) }

    val playbackHolder by lazy { PlaybackHolder(app, videoHttpClient) }
    val miniPlayer by lazy {
        com.kahoon.app.playback
            .MiniPlayer()
    }

    /** AniList and AniSkip: no catalog User-Agent or JSON headers, and short timeouts so enrichment gives up fast. */
    val metaHttpClient: OkHttpClient by lazy {
        httpClient
            .newBuilder()
            .apply { interceptors().clear() }
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    val animeLinkRepository by lazy { AnimeLinkRepository(database.animeLinkDao(), AniListApi.create(metaHttpClient)) }
    val skipRepository by lazy { SkipRepository(AniSkipApi.create(metaHttpClient)) }

    /** Shinigami's API answers browser-like clients; Comix, Komiku and Webtoon share this client. */
    val mangaHttpClient: OkHttpClient by lazy {
        metaHttpClient
            .newBuilder()
            .addInterceptor { chain ->
                val req = chain.request()
                val host = req.url.host
                val referer = mangaImageReferer(req.url.toString())
                chain.proceed(
                    when {
                        host == "api.shinigami.io" || host == "api.shngm.io" -> {
                            req
                                .newBuilder()
                                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36")
                                .header("Accept", "application/json")
                                .build()
                        }

                        // Webtoon, MangaGoku and MangaPark image CDNs reject requests without their Referer (HTTP 403).
                        referer != null -> {
                            req
                                .newBuilder()
                                .header("Referer", referer)
                                .build()
                        }

                        else -> {
                            req
                        }
                    },
                )
            }.build()
    }

    /** Coil's client: same as [httpClient] plus the Referer manga image CDNs demand (else thumbnails and panels get HTTP 403). */
    val imageHttpClient: OkHttpClient by lazy {
        httpClient
            .newBuilder()
            .addInterceptor { chain ->
                val req = chain.request()
                val referer = mangaImageReferer(req.url.toString())
                chain.proceed(
                    if (referer != null) req.newBuilder().header("Referer", referer).build() else req,
                )
            }.build()
    }
    val mangaRepository by lazy {
        MangaRepository(
            appLanguage = {
                app.resources.configuration.locales[0]
                    .language
            },
            lunesss = LunesssSource(LunesssApi.create(mangaHttpClient)),
            shinigami = ShinigamiSource(ShinigamiApi.create(mangaHttpClient)),
            komiku = KomikuSource(mangaHttpClient),
            webtoon = WebtoonSource(mangaHttpClient),
            kakaManga = KakaMangaSource(mangaHttpClient),
            mangaPark = MangaParkSource(mangaHttpClient),
            rawkuma = RawkumaSource(mangaHttpClient, mature = { settingsStore.matureContent.first() }),
            mature = { settingsStore.matureContent.first() },
        )
    }

    /** Novel: katalog/volume/cover dari API Kahoon, detail/chapter dari asal (archtranslation). */
    val novelRepository by lazy {
        NovelRepository(
            apiHttpClient,
            cacheDir = app.cacheDir.resolve("novel_cache"),
            mature = { settingsStore.matureContent.first() },
        )
    }

    val mangaDownloadDao by lazy { database.mangaDownloadDao() }

    /** Downloaded manga chapters (app-private files), fetched one at a time by MangaDownloadWorker. */
    val mangaDownloads by lazy { MangaDownloadRepository(app, mangaDownloadDao, settingsStore) }

    /** Manga chapter translator: MangaTranslate only (no fallback source). */
    val mangaTranslator: MangaChapterTranslator by lazy {
        MangaTranslateV2ChapterTranslator(app, videoHttpClient)
    }

    /** Daily backup file in a folder the user picked; survives an uninstall. */
    val backupRepository by lazy { BackupRepository(app, libraryRepository, settingsStore) }
}

class KahoonApp :
    Application(),
    SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        catatCrash()
        container = AppContainer(this)
        // WorkManager's first getInstance() touches the disk and its own SQLite; on the main thread that alone
        // pushed the first frame back. Scheduling is not urgent — the workers run minutes later anyway.
        container.appScope.launch {
            EpisodeNotifyWorker.schedule(this@KahoonApp)
            ReleaseNotifyWorker.schedule(this@KahoonApp)
            AppUpdateWorker.schedule(this@KahoonApp)
            ComebackNotifyWorker.schedule(this@KahoonApp)
            val backup = container.settingsStore.backup.first()
            if (backup.treeUri != null && backup.auto) BackupWorker.schedule(this@KahoonApp)
        }
    }

    /**
     * Penangkap crash: menulis stack trace ke folder Download lewat MediaStore (tanpa izin
     * penyimpanan), supaya berkasnya bisa dilihat dan dikirim tanpa logcat maupun root.
     */
    private fun catatCrash() {
        val lama = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val isi =
                    buildString {
                        appendLine("=== ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())} ===")
                        appendLine("thread: ${thread.name}")
                        appendLine(error.stackTraceToString())
                        appendLine()
                    }
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    val nilai =
                        android.content.ContentValues().apply {
                            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "kahoon-crash.txt")
                            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                        }
                    val uri = contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, nilai)
                    if (uri != null) contentResolver.openOutputStream(uri)?.use { it.write(isi.toByteArray()) }
                } else {
                    java.io.File(getExternalFilesDir(null) ?: filesDir, "crash.txt").appendText(isi)
                }
            }
            lama?.uncaughtException(thread, error)
        }
    }

    // Coil 3 ignores HTTP cache headers by default, matching the old respectCacheHeaders(false).
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader
            .Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.imageHttpClient })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache {
                DiskCache
                    .Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }.crossfade(true)
            .build()
}
