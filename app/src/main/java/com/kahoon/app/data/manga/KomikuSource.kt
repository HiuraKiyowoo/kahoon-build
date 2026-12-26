package com.kahoon.app.data.manga

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request

// Komiku (komiku.org): ~8000 Indonesian titles incl. classics and seinen/horror. HTML pages, read with small regexes.
// Ids: "km:<slug>" for titles, "km:/<chapter-path>/" for chapters.
const val KM_PREFIX = "km:"

fun isKomikuId(id: String): Boolean = id.startsWith(KM_PREFIX)

private val ENTITY = Regex("&#(x[0-9a-fA-F]+|\\d+);", RegexOption.IGNORE_CASE)

private val BR = Regex("(?i)\\s*<br\\s*/?>\\s*")

/**
 * Plain text from an HTML fragment (source synopses): `<br>` becomes a line break, other tags are dropped, common
 * entities decoded, spaces collapsed within each line and at most one blank line kept.
 */
fun htmlText(s: String): String = s.replace(BR, "\n").replace(Regex("<[^>]+>"), "")
    .replace(ENTITY) { m ->
        val v = m.groupValues[1]
        val code = if (v[0] in "xX") v.drop(1).toIntOrNull(16) else v.toIntOrNull()
        // Code points above U+FFFF need a surrogate pair; an invalid one stays as written.
        if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else m.value
    }
    .replace("&rsquo;", "\u2019").replace("&lsquo;", "\u2018").replace("&ldquo;", "\u201C").replace("&rdquo;", "\u201D")
    .replace("&hellip;", "\u2026").replace("&ndash;", "\u2013").replace("&mdash;", "\u2014").replace("&apos;", "'")
    .replace("&amp;", "&").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
    .lines().joinToString("\n") { it.replace(Regex("[ \\t]+"), " ").trim() }
    .replace(Regex("\n{3,}"), "\n\n").trim()

/** [htmlText] on one line, for titles, labels and genres. */
fun htmlLine(s: String): String = htmlText(s).replace(Regex("\\s+"), " ")

private fun slugOf(href: String): String? = Regex("/manga/([^/]+)/?").find(href)?.groupValues?.get(1)

/** Komiku's genre slug for a genre name: "Slice of Life" -> "slice-of-life". */
fun komikuGenreSlug(name: String): String = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

/** A list page from api.komiku.org (popular, latest, search): title, slug and cover per card. */
fun parseKomikuList(html: String): List<Manga> =
    Regex("""<div class="bge">.*?<a href="([^"]+)".*?<img[^>]+src="([^"]+)".*?<h3>\s*(.*?)\s*</h3>""", RegexOption.DOT_MATCHES_ALL)
        .findAll(html)
        .mapNotNull { m ->
            val slug = slugOf(m.groupValues[1]) ?: return@mapNotNull null
            Manga(
                id = KM_PREFIX + slug,
                title = htmlLine(m.groupValues[3]),
                coverUrl = htmlLine(m.groupValues[2]),
                description = "",
                tags = emptyList(),
                status = MangaStatus.UNKNOWN,
                year = null,
                author = null,
            )
        }
        .distinctBy { it.id }
        .toList()

/** "51 detik lalu" / "2 jam lalu" from a Komiku card as an instant; 0 when the label is missing. */
private fun komikuAgoMillis(label: String, now: Long): Long {
    val m = Regex("""(\d+)\s*(detik|menit|jam|hari|minggu|bulan|tahun)\s*lalu""", RegexOption.IGNORE_CASE).find(label)
        ?: return 0L
    val n = m.groupValues[1].toLongOrNull() ?: return 0L
    val unit = when (m.groupValues[2].lowercase()) {
        "detik" -> 1_000L
        "menit" -> 60_000L
        "jam" -> 3_600_000L
        "hari" -> 86_400_000L
        "minggu" -> 604_800_000L
        "bulan" -> 2_592_000_000L
        else -> 31_536_000_000L
    }
    return now - n * unit
}

/**
 * Release feed from a Komiku list page: one entry per card with its newest chapter link and the
 * relative upload time the card prints. Cards without a "Terbaru" chapter are skipped.
 */
fun parseKomikuReleases(html: String, now: Long = System.currentTimeMillis()): List<MangaRelease> =
    html.split("""<div class="bge">""").drop(1).mapNotNull { block ->
        val slug = Regex("""/manga/([^/"?]+)""").find(block)?.groupValues?.get(1) ?: return@mapNotNull null
        val title = Regex("""<h3>\s*(.*?)\s*</h3>""", RegexOption.DOT_MATCHES_ALL)
            .find(block)?.groupValues?.get(1)?.let(::htmlLine).orEmpty()
        if (title.isBlank()) return@mapNotNull null
        val latest = Regex(
            """<div class="new1">\s*<a href="([^"]+)"[^>]*>\s*<span>\s*Terbaru:\s*</span>\s*<span>(.*?)</span>""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(block) ?: return@mapNotNull null
        val timeLabel = Regex("""<span class="judul2">\s*(.*?)\s*</span>""", RegexOption.DOT_MATCHES_ALL)
            .find(block)?.groupValues?.get(1)?.let(::htmlLine).orEmpty()
        MangaRelease(
            mangaId = KM_PREFIX + slug,
            title = title,
            chapterId = KM_PREFIX + latest.groupValues[1],
            chapter = htmlLine(latest.groupValues[2]),
            publishAt = komikuAgoMillis(timeLabel, now),
        )
    }.distinctBy { it.mangaId }

private fun infoRow(html: String, label: String): String? =
    Regex("""<td>$label:</td><td[^>]*>(.*?)</td>""", RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1)?.let(::htmlText)?.ifBlank { null }

private val OG_IMAGE = Regex("""<meta property="og:image" content="([^"]+)"""")

/** Portrait cover from a title page's og:image; listing cards carry a landscape crop instead. */
fun parseKomikuCover(html: String): String? =
    OG_IMAGE.find(html)?.groupValues?.get(1)?.substringBefore('?')?.trim()?.takeIf { it.startsWith("http") }

fun parseKomikuDetail(html: String, slug: String): Manga {
    val title = infoRow(html, "Judul")
        ?: Regex("""<meta property="og:title" content="(?:Komik )?([^"]+)"""").find(html)?.groupValues?.get(1)?.let(::htmlText)
        ?: slug
    return Manga(
        id = KM_PREFIX + slug,
        title = title,
        coverUrl = parseKomikuCover(html),
        description = Regex("""<p class="desc"[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1)?.let(::htmlText).orEmpty(),
        tags = dedupeGenreNames(Regex("""<li class="genre">.*?<span>(.*?)</span>""", RegexOption.DOT_MATCHES_ALL).findAll(html).map { htmlLine(it.groupValues[1]) }.asIterable()),
        status = when (infoRow(html, "Status")?.lowercase()) {
            "ongoing" -> MangaStatus.ONGOING
            "end", "completed", "tamat" -> MangaStatus.COMPLETED
            else -> MangaStatus.UNKNOWN
        },
        year = null,
        author = infoRow(html, "Author"),
        type = infoRow(html, "Tipe"),
        altTitles = infoRow(html, "Judul Alternatif")?.split(',', '/')?.map { it.trim() }?.filter { it.isNotEmpty() && it != title }.orEmpty(),
    )
}

/** The chapter table of a title page, newest first as Komiku lists it. Page counts are only known when read; 1 marks "readable". */
fun parseKomikuChapters(html: String): List<MangaChapter> {
    val date = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    return Regex("""<td class="judulseries">.*?<a href="(/[^"]+)"[^>]*>.*?<b>(.*?)</b>.*?<td class="tanggalseries">\s*([^<]*?)\s*</td>""", RegexOption.DOT_MATCHES_ALL)
        .findAll(html)
        .map { m ->
            val label = htmlLine(m.groupValues[2])
            MangaChapter(
                id = KM_PREFIX + m.groupValues[1],
                number = Regex("""(\d+(?:\.\d+)?)""").find(label)?.groupValues?.get(1)?.trimStart('0')?.ifEmpty { "0" },
                title = label.takeUnless { Regex("""^Chapter\s+[\d.]+$""").matches(it) },
                language = "id",
                group = "Komiku",
                pages = 1,
                externalUrl = null,
                publishAt = runCatching { date.parse(m.groupValues[3])!!.time }.getOrDefault(0L),
            )
        }
        .toList()
}

/** Page images of a chapter, without Komiku's own promo banners. */
fun parseKomikuPages(html: String): List<String> {
    val start = html.indexOf("id=\"Baca_Komik\"").takeIf { it >= 0 } ?: 0
    val end = listOf("<footer", "id=\"comment", "class=\"rekomendasi")
        .map { html.indexOf(it, start) }
        .filter { it > start }
        .minOrNull() ?: html.length
    return Regex("""<img[^>]+>""").findAll(html.substring(start, end))
        .mapNotNull { tag ->
            val value = tag.value
            val src = Regex("""\sdata-src="([^"]+)"""").find(value)?.groupValues?.get(1)
                ?: Regex("""\ssrc="([^"]+)"""").find(value)?.groupValues?.get(1)
            src?.let(::htmlLine)?.takeIf { it.startsWith("http") }
        }
        .filter { "/upload" in it }
        .distinct()
        .toList()
}

class KomikuSource(private val client: OkHttpClient) {
    private val coverClient = client.newBuilder()
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = COVER_PARALLELISM })
        .build()
    private val coverCache = ConcurrentHashMap<String, String>()

    private suspend fun get(url: String, http: OkHttpClient = client): String = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(url).header("User-Agent", UA).build()).execute().use { r ->
            if (!r.isSuccessful) throw java.io.IOException("Komiku HTTP ${r.code}")
            r.body?.string().orEmpty()
        }
    }

    /** Listing cards ship landscape banners; resolve their portrait covers once and cache them. */
    private suspend fun withPortraitCovers(items: List<Manga>): List<Manga> {
        if (items.isEmpty()) return items
        return withTimeoutOrNull(COVER_TIMEOUT_MS) {
            coroutineScope {
                items.map { manga ->
                    async {
                        val slug = manga.id.removePrefix(KM_PREFIX)
                        val cover = coverCache[slug] ?: try {
                            parseKomikuCover(get("$SITE/manga/$slug/", coverClient))?.also { coverCache[slug] = it }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                        if (cover.isNullOrBlank()) manga else manga.copy(coverUrl = cover)
                    }
                }.awaitAll()
            }
        } ?: items
    }

    /** [order]: "meta_value_num" (popular) or "modified" (latest). 10 titles per page. */
    suspend fun browse(order: String, page: Int = 1, tipe: String? = null, genre: String? = null): MangaPage {
        val path = if (page <= 1) "manga/" else "manga/page/$page/"
        val items = parseKomikuList(get("$API$path?orderby=$order" + (tipe?.let { "&tipe=$it" } ?: "") + (genre?.let { "&genre=${komikuGenreSlug(it)}" } ?: "")))
        return MangaPage(withPortraitCovers(items), if (items.isEmpty()) 0 else Int.MAX_VALUE, (page - 1) * 10)
    }

    suspend fun search(query: String, enrich: Boolean = true): List<Manga> {
        val items = parseKomikuList(get("$API?post_type=manga&s=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")))
        return if (enrich) withPortraitCovers(items) else items
    }

    suspend fun detail(id: String): Manga {
        val slug = id.removePrefix(KM_PREFIX)
        return parseKomikuDetail(get("$SITE/manga/$slug/"), slug)
    }

    suspend fun chapters(id: String): List<MangaChapter> =
        pickChapters(parseKomikuChapters(get("$SITE/manga/${id.removePrefix(KM_PREFIX)}/")), "id")

    /** Newest chapter per title from the "latest" listing; relative times become instants. */
    suspend fun releases(limit: Int = 40): List<MangaRelease> {
        val pages = ((limit + 9) / 10).coerceIn(1, 5)
        val out = mutableListOf<MangaRelease>()
        for (page in 1..pages) {
            val path = if (page <= 1) "manga/" else "manga/page/$page/"
            out += runCatching { parseKomikuReleases(get("$API$path?orderby=modified")) }.getOrDefault(emptyList())
        }
        return latestPerManga(out).take(limit)
    }

    suspend fun pages(chapterId: String): List<String> = parseKomikuPages(get(SITE + chapterId.removePrefix(KM_PREFIX)))

    /** The Komiku entry for a title (tries each name), matched by normalised title. */
    suspend fun find(names: List<String>): Manga? {
        for (name in names.filter { it.isNotBlank() }.distinct().take(3)) {
            val hit = runCatching { search(name, enrich = false) }.getOrNull()?.firstOrNull { sameTitle(name, it.title, emptyList()) }
            if (hit != null) return hit
        }
        return null
    }

    private companion object {
        const val SITE = "https://komiku.org"
        const val API = "https://api.komiku.org/"
        const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36"
        const val COVER_PARALLELISM = 24
        const val COVER_TIMEOUT_MS = 8_000L
    }
}
