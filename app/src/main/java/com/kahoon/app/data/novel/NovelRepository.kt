package com.kahoon.app.data.novel

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Novel data: catalog/index/volumes (termasuk cover volume) come from Kahoon API
 * (api.lunesss.cv, gabungan backend manga + novel); detail enrichment and chapter bodies are read
 * on demand from the origin's SSR/RSC pages and parsed from the flight payload.
 */
class NovelRepository(
    private val client: OkHttpClient,
    private val cacheDir: File? = null,
    private val mature: suspend () -> Boolean = { false },
) {
    @Volatile private var catalogCache: List<Novel>? = null

    @Volatile private var latestCache: List<NovelUpdate>? = null

    @Volatile private var weeklyCache: List<String>? = null
    private val volumesCache = ConcurrentHashMap<String, NovelBook>()
    private val enrichmentCache = ConcurrentHashMap<String, NovelEnrichment>()
    private val chapterCache = ConcurrentHashMap<String, NovelChapterContent>()

    suspend fun catalog(forceRefresh: Boolean = false): List<Novel> {
        val mem = catalogCache
        if (mem != null && !forceRefresh) return mem
        val body = getJsonText(API + "catalog.json", "catalog.json")
        // Parsing 370 KB JSON (264 novel) tidak boleh di main thread.
        val list = withContext(Dispatchers.Default) { parseCatalog(JSONObject(body)) }
        catalogCache = list
        return list
    }

    /** Disk-only read for the cache-first paint; null when nothing was ever fetched. */
    suspend fun cachedCatalog(): List<Novel>? {
        catalogCache?.let { return it }
        val body = readDisk("catalog.json") ?: return null
        return withContext(Dispatchers.Default) {
            runCatching { parseCatalog(JSONObject(body)) }.getOrNull()
        }?.also { catalogCache = it }
    }

    private suspend fun parseCatalog(root: JSONObject): List<Novel> {
        val arr = root.optJSONArray("novels") ?: JSONArray()
        val allowAdult = mature()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val adult = o.optBoolean("isAdult", false)
                if (adult && !allowAdult) continue
                add(o.toNovel())
            }
        }
    }

    suspend fun novelBySlug(slug: String): Novel? = catalog().firstOrNull { it.slug == slug }

    suspend fun latest(forceRefresh: Boolean = false): List<NovelUpdate> {
        val mem = latestCache
        if (mem != null && !forceRefresh) return mem
        val body = getJsonText(API + "latest.json", "latest.json")
        val list = withContext(Dispatchers.Default) { parseLatest(JSONObject(body)) }
        latestCache = list
        return list
    }

    suspend fun cachedLatest(): List<NovelUpdate>? {
        latestCache?.let { return it }
        val body = readDisk("latest.json") ?: return null
        return withContext(Dispatchers.Default) {
            runCatching { parseLatest(JSONObject(body)) }.getOrNull()
        }?.also { latestCache = it }
    }

    private fun parseLatest(root: JSONObject): List<NovelUpdate> {
        val arr = root.optJSONArray("updates") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    NovelUpdate(
                        novelSlug = o.optString("novelSlug"),
                        novelTitle = o.optString("novelTitle"),
                        coverUrl = o.optString("coverImage"),
                        chapterSlug = o.optString("chapterSlug"),
                        chapterTitle = o.optString("chapterTitle"),
                        releasedAtRaw = o.optString("releasedAtRaw"),
                        source = o.optString("source", SOURCE_ARCHTRANSLATION),
                    ),
                )
            }
        }
    }

    /** Weekly leaderboard slugs in rank order (mapped to novels by the caller). */
    suspend fun weeklySlugs(forceRefresh: Boolean = false): List<String> {
        val mem = weeklyCache
        if (mem != null && !forceRefresh) return mem
        val list = parseWeekly(JSONObject(getJsonText(API + "leaderboard.json", "leaderboard.json")))
        weeklyCache = list
        return list
    }

    suspend fun cachedWeeklySlugs(): List<String>? {
        weeklyCache?.let { return it }
        val body = readDisk("leaderboard.json") ?: return null
        return runCatching { parseWeekly(JSONObject(body)) }.getOrNull()?.also { weeklyCache = it }
    }

    private fun parseWeekly(root: JSONObject): List<String> {
        val arr = root.optJSONArray("weekly") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                arr
                    .optJSONObject(i)
                    ?.optString("slug")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { add(it) }
            }
        }
    }

    suspend fun volumes(slug: String): NovelBook {
        volumesCache[slug]?.let { return it }
        // Cache disk juga, supaya detail/daftar chapter yang pernah dibuka tetap tampil offline.
        val body = getJsonText(API + "volumes/$slug.json", "volumes_$slug.json")
        val book = withContext(Dispatchers.Default) { parseVolumes(JSONObject(body), slug) }
        volumesCache[slug] = book
        return book
    }

    private fun parseVolumes(
        o: JSONObject,
        slug: String,
    ): NovelBook {
        val vols =
            buildList {
                val volArr = o.optJSONArray("volumes") ?: JSONArray()
                for (i in 0 until volArr.length()) {
                    val v = volArr.optJSONObject(i) ?: continue
                    val chs =
                        buildList {
                            val chArr = v.optJSONArray("chapters") ?: JSONArray()
                            for (j in 0 until chArr.length()) {
                                val c = chArr.optJSONObject(j) ?: continue
                                add(
                                    NovelChapterMeta(
                                        slug = c.optString("slug"),
                                        title = c.optString("title"),
                                        subTitle = c.optString("subTitle"),
                                        chapterNumber = c.optString("chapterNumber"),
                                        sort = c.optDouble("sort", 0.0),
                                        releaseDate = c.optString("releaseDate"),
                                        releasedAt = c.optString("releasedAt"),
                                        quality = if (c.isNull("quality")) null else c.optString("quality").ifBlank { null },
                                        isFree = c.optBoolean("isFree", true),
                                    ),
                                )
                            }
                        }
                    add(
                        NovelVolume(
                            id = v.optString("id"),
                            name = v.optString("volumeName"),
                            coverUrl = v.optString("coverUrl"),
                            chapters = chs,
                        ),
                    )
                }
            }
        val arts =
            buildList {
                val artArr = o.optJSONArray("arts") ?: JSONArray()
                for (i in 0 until artArr.length()) {
                    val a = artArr.optJSONObject(i) ?: continue
                    add(
                        NovelArt(
                            id = a.optString("id"),
                            title = a.optString("title"),
                            category = a.optString("category"),
                            imageUrl = a.optString("imageUrl"),
                            caption = a.optString("caption"),
                            uploaderName = a.optString("uploaderName"),
                        ),
                    )
                }
            }
        return NovelBook(
            slug = o.optString("slug", slug),
            title = o.optString("title"),
            format = o.optString("format"),
            source = o.optString("source", SOURCE_ARCHTRANSLATION),
            volumes = vols,
            arts = arts,
        )
    }

    /** Full synopsis/translators from the origin detail page; null when unreachable or not archtranslation. */
    suspend fun enrichment(
        slug: String,
        source: String = SOURCE_ARCHTRANSLATION,
    ): NovelEnrichment? {
        if (source != SOURCE_ARCHTRANSLATION) return null
        enrichmentCache[slug]?.let { return it }
        return try {
            val html = get("$ORIGIN/novel/$slug", mapOf("Referer" to "$ORIGIN/"))
            withContext(Dispatchers.Default) {
                NovelFlight.parseEnrichment(NovelFlight.extractFlight(html))
            }?.also { enrichmentCache[slug] = it }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun chapterContent(
        slug: String,
        chapterSlug: String,
        source: String = SOURCE_ARCHTRANSLATION,
    ): NovelChapterContent {
        val key = "$source/$slug/$chapterSlug"
        chapterCache[key]?.let { return it }
        val parsed =
            if (source == SOURCE_LITENOVEL) {
                litChapter(chapterSlug)
            } else {
                archChapter(slug, chapterSlug)
            }
        // Jangan simpan hasil kosong: dulu chapter kosong ikut ter-cache dan tidak pernah dicoba ulang.
        if (parsed.blocks.isNotEmpty()) {
            if (chapterCache.size > 40) chapterCache.clear()
            chapterCache[key] = parsed
        }
        return parsed
    }

    private suspend fun archChapter(
        slug: String,
        chapterSlug: String,
    ): NovelChapterContent {
        // RSC payload dulu (flight stream, tanpa wrapper HTML); kalau parse kosong/gagal, jatuh ke HTML penuh.
        // Header RSC saja: Next-Router-Prefetch membuat server membalas skeleton loading tanpa data chapter.
        val rsc =
            try {
                get(
                    "$ORIGIN/novel/$slug/chapter/$chapterSlug",
                    mapOf(
                        "RSC" to "1",
                        "Referer" to "$ORIGIN/novel/$slug/chapter/$chapterSlug",
                    ),
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        val fromRsc =
            rsc
                ?.let { body ->
                    withContext(Dispatchers.Default) { NovelFlight.parseChapter(NovelFlight.extractFlight(body), chapterSlug) }
                }?.takeIf { it.blocks.isNotEmpty() }
        if (fromRsc != null) return fromRsc

        val html = get("$ORIGIN/novel/$slug/chapter/$chapterSlug", mapOf("Referer" to "$ORIGIN/novel/$slug"))
        return withContext(Dispatchers.Default) {
            NovelFlight.parseChapter(NovelFlight.extractFlight(html), chapterSlug)
        }?.takeIf { it.blocks.isNotEmpty() }
            ?: throw IOException("Chapter tidak bisa dimuat")
    }

    /** litenovel chapters are plain WordPress posts: content.rendered holds the full HTML. */
    private suspend fun litChapter(chapterSlug: String): NovelChapterContent {
        val encoded = java.net.URLEncoder.encode(chapterSlug, "UTF-8")
        val body =
            get(
                "$LIT_ORIGIN/wp-json/wp/v2/posts?slug=$encoded&_fields=id,slug,title,content,date",
                mapOf("Accept" to "application/json"),
            )
        val arr = JSONArray(body)
        val o = arr.optJSONObject(0) ?: throw IOException("Chapter tidak ditemukan")
        return withContext(Dispatchers.Default) {
            val title =
                NovelFlight
                    .plainText(o.optJSONObject("title")?.optString("rendered").orEmpty())
                    .replace(Regex("(?i)\\s*Bahasa Indonesia\\s*$"), "")
                    .trim()
            val html = o.optJSONObject("content")?.optString("rendered").orEmpty()
            val blocks = NovelFlight.parseBlocks(html, "https://litenovel.id")
            if (blocks.isEmpty()) throw IOException("Chapter kosong")
            val number =
                Regex("(?i)\\b(?:Bab|Chapter|Ch\\.?)\\s*([0-9]+(?:\\.[0-9]+)?)")
                    .find(title)
                    ?.groupValues
                    ?.get(1)
                    .orEmpty()
            NovelChapterContent(
                slug = o.optString("slug", chapterSlug),
                title = title,
                chapterNumber = number,
                blocks = blocks,
            )
        }
    }

    /** Network body with disk fallback (and disk write-through): mirrors the anime cache-first read. */
    private suspend fun getJsonText(
        url: String,
        fileName: String,
    ): String =
        withContext(Dispatchers.IO) {
            val networks = listOf(url, url.replace(API, API_FALLBACK)).distinct()
            for (networkUrl in networks) {
                try {
                    val body = get(networkUrl, mapOf("Accept" to "application/json"))
                    // Hanya tulis cache kalau isinya JSON valid; body error/HTML tidak boleh menimpa cache bagus.
                    if (body.isNotBlank() && runCatching { JSONObject(body) }.isSuccess) {
                        writeDisk(fileName, body)
                        return@withContext body
                    }
                } catch (e: Exception) {
                    // coba URL berikutnya, lalu disk
                }
            }
            readDisk(fileName)?.takeIf { runCatching { JSONObject(it) }.isSuccess }?.let { return@withContext it }
            throw IOException("Gagal memuat $fileName")
        }

    private suspend fun readDisk(fileName: String): String? {
        val dir = cacheDir ?: return null
        return withContext(Dispatchers.IO) {
            runCatching { File(dir, fileName).takeIf { it.exists() }?.readText() }.getOrNull()
        }
    }

    private suspend fun writeDisk(
        fileName: String,
        body: String,
    ) {
        val dir = cacheDir ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                dir.mkdirs()
                File(dir, fileName).writeText(body)
            }
        }
    }

    private suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): String =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).header("User-Agent", UA)
            headers.forEach { (k, v) -> req.header(k, v) }
            client.newCall(req.build()).execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code} $url")
                val body = r.body?.string().orEmpty()
                // Body kosong bukan hasil valid: jangan sampai dianggap chapter/katalog sukses.
                if (body.isBlank()) throw IOException("Body kosong $url")
                body
            }
        }

    private fun JSONObject.toNovel(): Novel {
        val latest = optJSONObject("latestChapter")
        return Novel(
            slug = optString("slug"),
            title = optString("title"),
            author = optString("author"),
            genres = optStringList("genres"),
            isAdult = optBoolean("isAdult", false),
            synopsis = optString("synopsis"),
            synopsisTruncated = optBoolean("synopsisTruncated", false),
            coverUrl = optString("coverImage"),
            status = optString("status"),
            storyStatus = optString("storyStatus"),
            releaseYear = optString("releaseYear"),
            country = optString("country"),
            format = optString("format"),
            translationQuality = if (isNull("translationQuality")) null else optString("translationQuality").ifBlank { null },
            rating = if (isNull("rating")) null else optDouble("rating", 0.0),
            viewsLabel = optString("views"),
            rawViews = optLong("rawViews", 0),
            weekViews = optLong("weekViews", 0),
            bookmarkCount = optLong("bookmarkCount", 0),
            source = optString("source", SOURCE_ARCHTRANSLATION),
            latestChapter =
                latest?.let {
                    NovelLatestChapter(
                        slug = it.optString("id"),
                        title = it.optString("title"),
                        chapterNumber = it.optString("chapterNumber"),
                        releasedAt = it.optString("releasedAt"),
                        releasedAtRaw = it.optString("releasedAtRaw"),
                    )
                },
        )
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val a = optJSONArray(key) ?: return emptyList()
        return buildList { for (i in 0 until a.length()) a.optString(i).takeIf { it.isNotBlank() }?.let { add(it) } }
    }

    private companion object {
        // Backend Kahoon (API manga + snapshot novel + cover volume); fallback ke domain Railway.
        const val API = "https://api.lunesss.cv/data/"
        const val API_FALLBACK = "https://kahoon-manga-api-production.up.railway.app/data/"
        const val ORIGIN = "https://archtranslation.com"
        const val LIT_ORIGIN = "https://litenovel.id"
        const val UA = "Mozilla/5.0 (Linux; Android 14; SM-A536E) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36"
    }
}

/** Parser for the Next.js flight payload embedded in archtranslation SSR/RSC pages. Best-effort by design. */
internal object NovelFlight {
    fun extractFlight(body: String): String {
        val re = Regex("""self\.__next_f\.push\(\[1,"((?:[^"\\]|\\.)*)"\]\)""")
        val pushes = re.findAll(body).toList()
        // RSC responses are the flight stream itself, without push() wrappers.
        if (pushes.isEmpty()) return body
        // Push chunks can split in the middle of a row, so concatenate raw without separators.
        return pushes.joinToString("") { decodeEscaped(it.groupValues[1]) }
    }

    fun parseChapter(
        flight: String,
        chapterSlug: String,
    ): NovelChapterContent? {
        val chIdx = flight.indexOf("\"chapter\":{")
        if (chIdx < 0) return null
        val objStart = flight.indexOf('{', chIdx)
        val obj = balanced(flight, objStart) ?: return null
        val ref = Regex(""""content"\s*:\s*"\$([0-9a-zA-Z]+)"""").find(obj)?.groupValues?.get(1)
        // With a ref, only the T row is valid content: never fall back to the literal "$6d" placeholder.
        val htmlContent =
            (
                if (ref != null) {
                    resolveT(flight, ref)
                } else {
                    Regex(""""content"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(obj)?.let { decodeEscaped(it.groupValues[1]) }
                }
            )?.takeUnless { isRefPlaceholder(it) } ?: return null
        val translator =
            Regex(""""translator"\s*:\s*\{([^}]*)\}""")
                .find(obj)
                ?.groupValues
                ?.get(1)
                ?.let { strField(it, "name") }
        return NovelChapterContent(
            slug = chapterSlug,
            title = strField(obj, "chapterTitle") ?: strField(obj, "title") ?: "",
            chapterNumber = strField(obj, "chapterNumber") ?: strField(obj, "chapterNum") ?: "",
            blocks = parseBlocks(htmlContent),
            prevSlug = strField(obj, "prevChapterSlug")?.takeIf { it.isNotBlank() },
            nextSlug = strField(obj, "nextChapterSlug")?.takeIf { it.isNotBlank() },
            translatorName = translator,
        )
    }

    fun parseEnrichment(flight: String): NovelEnrichment? {
        val idx = flight.indexOf("\"novel\":{")
        if (idx < 0) return null
        val objStart = flight.indexOf('{', idx)
        val obj = balanced(flight, objStart) ?: return null
        var synopsis = strField(obj, "synopsis").orEmpty().takeUnless { isRefPlaceholder(it) } ?: ""
        if (synopsis.isBlank()) {
            val ref = Regex(""""synopsis"\s*:\s*"\$([0-9a-zA-Z]+)"""").find(flight)?.groupValues?.get(1)
            synopsis = ref?.let { resolveT(flight, it) } ?: ""
        }
        val translators =
            buildList {
                val arrStart = flight.indexOf("\"translators\":[")
                if (arrStart >= 0) {
                    val arr = balanced(flight, flight.indexOf('[', arrStart))
                    if (arr != null) {
                        val starts = Regex("""\{"id":"""").findAll(arr).map { it.range.first }.toList()
                        for (s in starts.indices) {
                            val end = if (s + 1 < starts.size) starts[s + 1] else arr.length
                            val seg = arr.substring(starts[s], end)
                            val name = strField(seg, "name") ?: continue
                            add(
                                NovelTranslator(
                                    name = name,
                                    slug = strField(seg, "slug") ?: "",
                                    avatarUrl =
                                        strField(seg, "avatar")
                                            ?.takeIf { it.isNotBlank() }
                                            ?.let { absolutize(it, "https://archtranslation.com") } ?: "",
                                    bio = strField(seg, "bio") ?: "",
                                ),
                            )
                        }
                    }
                }
            }
        return NovelEnrichment(
            japaneseTitle = strField(obj, "japaneseTitle") ?: "",
            artist = strField(obj, "artist") ?: "",
            synopsisFull = synopsis,
            translators = translators,
        )
    }

    fun parseBlocks(
        contentHtml: String,
        baseUrl: String = "https://archtranslation.com",
    ): List<NovelBlock> {
        val cleaned =
            contentHtml
                .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
                .replace(Regex("(?i)<br\\s*/?>"), "\n")
        val out = mutableListOf<NovelBlock>()

        fun emitText(raw: String) {
            val text =
                plainText(raw)
                    .replace(Regex("[ \\t]+\\n"), "\n")
                    .replace(Regex("\n{3,}"), "\n\n")
                    .trim()
            if (text.isNotBlank()) out += NovelBlock.Text(text)
        }
        // Split on images and block boundaries so every chunk is a self-contained text run.
        val tokenRe =
            Regex(
                """<img[^>]*?\bsrc\s*=\s*["']([^"']+)["'][^>]*>|</(?:p|div|h[1-6]|blockquote|li|figure|section|article|td)\s*>""",
                setOf(RegexOption.IGNORE_CASE),
            )
        var last = 0
        for (m in tokenRe.findAll(cleaned)) {
            emitText(cleaned.substring(last, m.range.first))
            val img = m.groupValues[1]
            if (img.isNotBlank()) out += NovelBlock.Image(absolutize(img, baseUrl))
            last = m.range.last + 1
        }
        emitText(cleaned.substring(last))
        return out
    }

    /** HTML fragment to plain text, keeping line breaks from block elements. */
    fun plainText(raw: String): String =
        Html
            .fromHtml(raw, Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace('\u00A0', ' ')
            .trim()

    /** A literal `$ref` token leaking through (e.g. "$6d") is never real chapter text. */
    fun isRefPlaceholder(text: String): Boolean = Regex("""^\$[0-9a-zA-Z]{1,8}$""").matches(text.trim())

    /**
     * Resolves a Next.js flight T row (`<ref>:T<hexbyteLen>,<content>`).
     * Length is hex and counts UTF-8 bytes, and the row can follow `}`/`]` with no newline.
     */
    fun resolveT(
        flight: String,
        ref: String,
    ): String? {
        val m = Regex("""(?<![0-9A-Za-z])""" + Regex.escape(ref) + """:T([0-9a-fA-F]+),""").find(flight) ?: return null
        val len = m.groupValues[1].toIntOrNull(16) ?: return null
        val start = m.range.last + 1
        if (start >= flight.length || len <= 0) return null
        // UTF-8 uses at least 1 byte per char, so `len` chars cover at least `len` bytes.
        val tail = flight.substring(start, minOf(flight.length, start + len))
        val bytes = tail.toByteArray(Charsets.UTF_8)
        if (bytes.size < len) return null
        val decoder =
            Charsets.UTF_8
                .newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.IGNORE)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.IGNORE)
        val out =
            runCatching {
                decoder.decode(java.nio.ByteBuffer.wrap(bytes, 0, len)).toString()
            }.getOrNull() ?: return null
        return out.takeUnless { isRefPlaceholder(it) }
    }

    /** Balanced {...} or [...] segment starting at [start], respecting strings. Null when unbalanced. */
    fun balanced(
        text: String,
        start: Int,
    ): String? {
        if (start < 0 || start >= text.length) return null
        var depth = 0
        var inStr = false
        var esc = false
        for (i in start until text.length) {
            val c = text[i]
            if (inStr) {
                if (esc) {
                    esc = false
                } else if (c == '\\') {
                    esc = true
                } else if (c == '"') {
                    inStr = false
                }
            } else {
                when (c) {
                    '"' -> {
                        inStr = true
                    }

                    '{', '[' -> {
                        depth++
                    }

                    '}', ']' -> {
                        depth--
                        if (depth == 0) return text.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }

    fun strField(
        text: String,
        key: String,
    ): String? {
        val m = Regex(""""${Regex.escape(key)}"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(text) ?: return null
        return decodeEscaped(m.groupValues[1])
    }

    fun decodeEscaped(raw: String): String {
        if ('\\' !in raw) return raw
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c != '\\' || i + 1 >= raw.length) {
                sb.append(c)
                i++
                continue
            }
            when (val n = raw[i + 1]) {
                'n' -> {
                    sb.append('\n')
                }

                't' -> {
                    sb.append('\t')
                }

                'r' -> {
                    sb.append('\r')
                }

                'b' -> {
                    sb.append('\b')
                }

                'f' -> {
                    sb.append('\u000C')
                }

                '/' -> {
                    sb.append('/')
                }

                '\\' -> {
                    sb.append('\\')
                }

                '"' -> {
                    sb.append('"')
                }

                '\'' -> {
                    sb.append('\'')
                }

                'u' -> {
                    val hex = raw.substring(i + 2, minOf(i + 6, raw.length))
                    val code = hex.toIntOrNull(16)
                    if (code != null) {
                        sb.append(code.toChar())
                        i += 4
                    }
                }

                else -> {
                    sb.append(n)
                }
            }
            i += 2
        }
        return sb.toString()
    }

    fun absolutize(
        url: String,
        base: String,
    ): String =
        when {
            url.startsWith("http") -> url
            url.startsWith("//") -> "https:$url"
            url.startsWith("/") -> base + url
            else -> "$base/$url"
        }
}
