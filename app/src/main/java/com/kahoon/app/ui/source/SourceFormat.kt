package com.kahoon.app.ui.source

import android.content.res.Resources
import com.kahoon.app.R
import com.kahoon.app.data.Anime
import com.kahoon.app.data.source.SourceDetail
import com.kahoon.app.data.source.SourceItem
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

/** Baris meta tunggal: kategori · jumlah episode · rilis. */
internal fun metaBaris(
    res: Resources,
    d: SourceDetail,
): String {
    val bagian = ArrayList<String>()
    if (d.views > 0) bagian += compactNumber(res, d.views) + " " + res.getString(R.string.watch_stat_views)
    if (d.tags.isNotEmpty()) bagian += d.tags.take(3).joinToString(" · ")
    d.chips.firstOrNull { it.label == "Status" }?.let { bagian += it.value }
    d.chips.firstOrNull { it.label == "Episode" }?.let { bagian += "${it.value} episode" }
    d.chips.firstOrNull { it.label == "Rilis" }?.let { bagian += it.value }
    return bagian.filter { it.isNotBlank() }.joinToString(" · ")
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
