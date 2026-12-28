package com.kahoon.app.ui.source

import android.content.res.Resources
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.source.SourceDetail
import com.kahoon.app.data.source.SourceItem
import com.kahoon.app.data.source.SourcePlayback
import com.kahoon.app.data.source.SourceServer
import com.kahoon.app.util.compactNumber

/** Baris kecil di bawah poster: episode/chapter + tayangan, seperti caption Anime. */
internal fun keterangan(
    res: Resources,
    item: SourceItem,
): String? {
    val bagian = ArrayList<String>()
    if (item.subtitle.isNotBlank()) bagian += item.subtitle
    if (item.views > 0) bagian += compactNumber(res, item.views) + " ×"
    return bagian.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/** Dua badge pertama jadi pil di kartu (mis. "Hentai · Sub"); sisanya masuk keterangan. */
internal fun labelBadge(item: SourceItem): String? =
    item.tags
        .take(2)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" · ")

internal fun sisaBadge(item: SourceItem): String? =
    item.tags
        .drop(2)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" · ")

internal fun jumlahKartu(
    res: Resources,
    n: Int,
): String = res.getString(R.string.source_title_count, n)

/** Genre untuk baris pil: chip Genre + label kartu yang benar-benar kata. */
internal fun genreList(
    d: SourceDetail,
    tagKartu: List<String>,
): List<String> =
    (
        d.chips.filter { it.label == "Genre" }.map { it.value } +
            tagKartu.filter { it.any { c -> c.isLetter() } }
    ).map { it.trim() }
        .filter { it.isNotBlank() && it.length < 24 }
        .distinct()
        .take(8)

/** Baris meta tunggal ala Header Anime: tahun · tipe · status · jumlah episode. */
internal fun metaBaris(
    res: Resources,
    d: SourceDetail,
): String {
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
    val tipe =
        d.chips
            .firstOrNull { it.label == "Tipe" }
            ?.value
            .orEmpty()
            .ifBlank {
                d.tags
                    .firstOrNull { t ->
                        listOf("TV", "JAV", "OVA", "ONA", "Movie", "Manga", "Manhwa", "Hentai", "Comic")
                            .any { it.equals(t, true) }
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
    return listOf(
        tahun,
        tipe,
        status,
        total.takeIf { it > 0 }?.let { res.getString(R.string.watch_episode_count, it.toString()) }.orEmpty(),
    ).filter { it.isNotBlank() }.joinToString(" · ")
}

/** Semua server/kualitas dari /playback dijadikan satu daftar varian yang bisa dipilih pemutar. */
internal fun SourcePlayback.keVarian(): List<SourceServer> =
    servers.flatMap { server ->
        if (server.qualities.isEmpty()) {
            listOf(server.copy(sourceName = server.name))
        } else {
            server.qualities.map { q ->
                server.copy(
                    id = server.id + ":" + q.label,
                    name = q.label,
                    url = q.url,
                    qualities = emptyList(),
                    sourceName = server.name,
                )
            }
        }
    }

internal fun SourceItem.asAnime() =
    Anime(
        id = id.ifBlank { slug },
        title = title,
        poster = poster,
        // Dipakai HeroPager untuk baris meta kecil (tipe · tahun), sama seperti hero Anime.
        type = tags.firstOrNull { it.length <= 4 } ?: "",
        status = tags.firstOrNull { it.equals("Ongoing", true) || it.equals("Completed", true) } ?: "",
        views = views,
    )

/** mm:ss (atau h:mm:ss kalau panjang). */
internal fun waktu(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val jam = total / 3600
    val menit = (total % 3600) / 60
    val detik = total % 60
    return if (jam > 0) "%d:%02d:%02d".format(jam, menit, detik) else "%02d:%02d".format(menit, detik)
}
