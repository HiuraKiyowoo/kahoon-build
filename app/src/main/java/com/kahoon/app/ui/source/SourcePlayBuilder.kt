package com.kahoon.app.ui.source

import com.kahoon.app.data.LibraryRepository
import com.kahoon.app.data.source.SourceEpisode
import com.kahoon.app.data.source.SourceGateway
import com.kahoon.app.data.source.SourcePack

/**
 * Menyusun [Play] dari /playback atau fallback HTML, dengan posisi lanjut dari riwayat lokal
 * (lebih diutamakan daripada resume_ms server yang bisa basi).
 */
internal suspend fun buildSourcePlay(
    gerbang: SourceGateway,
    pack: SourcePack,
    ep: SourceEpisode,
    judul: String,
    poster: String,
    slugSeri: String,
    library: LibraryRepository,
): Play {
    val kunci = ep.id.ifBlank { ep.slug }
    val seriId = "src:${pack.id}:$slugSeri"
    val lokal =
        runCatching {
            library.historyEntry(kunci)?.let { if (it.isFinished) 0L else it.positionMs }
        }.getOrNull() ?: 0L

    val pb = runCatching { gerbang.playback(kunci) }.getOrNull()
    if (pb != null && pb.servers.isNotEmpty()) {
        val varian = pb.keVarian()
        val utama = varian.firstOrNull() ?: pb.servers.first()
        return Play(
            utama.url,
            gerbang.streamHeaders() + utama.headers,
            judul = judul,
            episodeId = kunci,
            episodeLabel = ep.label,
            seriId = seriId,
            seriJudul = judul,
            poster = poster,
            serverLabel =
                utama.sourceName.ifBlank { utama.name }.ifBlank {
                    utama.url.substringAfter("://", utama.url).substringBefore('/')
                },
            varian = varian,
            lanjutMs = if (lokal > 0) lokal else pb.resumeMs,
            prevId = pb.prevId,
            nextId = pb.nextId,
            daftarEp = pb.episodes,
        )
    }

    val stream = runCatching { gerbang.streamUrl(kunci) }.getOrNull()
    if (stream != null) {
        // Fallback HTML tidak membawa daftar episode; ambil dari detail supaya tombol
        // sebelumnya/berikutnya dan pemilih episode tetap bekerja.
        val seriSlug = ep.slug.ifBlank { kunci }.replace(Regex("-episode-\\d+(?:\\.\\d+)?$"), "")
        val detail =
            runCatching { gerbang.detail(slugSeri) }.getOrNull()
                ?: runCatching { gerbang.detail(seriSlug) }.getOrNull()
        val daftar = detail?.items.orEmpty().map { it.id.ifBlank { it.slug } to it.label }
        val idx = daftar.indexOfFirst { it.first == kunci || it.first == ep.slug }
        val prevId = if (idx > 0) daftar[idx - 1].first else null
        val nextId = if (idx >= 0 && idx < daftar.lastIndex) daftar[idx + 1].first else null
        return Play(
            stream.first,
            stream.second,
            judul = detail?.title?.takeIf { it.isNotBlank() } ?: judul,
            episodeId = kunci,
            episodeLabel = ep.label,
            seriId = seriId,
            seriJudul = detail?.title?.takeIf { it.isNotBlank() } ?: judul,
            poster = poster.ifBlank { detail?.poster.orEmpty() },
            serverLabel = stream.first.substringAfter("://", stream.first).substringBefore('/'),
            lanjutMs = lokal,
            prevId = prevId,
            nextId = nextId,
            daftarEp = daftar,
        )
    }

    return Play(
        url = null,
        web = runCatching { gerbang.playPage(kunci) }.getOrNull(),
        judul = judul,
        catatan = gerbang.pesanGagal,
        episodeId = kunci,
        episodeLabel = ep.label,
        seriId = seriId,
        seriJudul = judul,
        poster = poster,
        lanjutMs = lokal,
    )
}
