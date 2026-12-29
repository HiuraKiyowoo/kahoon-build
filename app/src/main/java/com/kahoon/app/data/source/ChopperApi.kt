package com.kahoon.app.data.source

import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Klien API resmi aplikasi sumber (endpoint `/api/v1/...`): beranda bersection, detail per jenis
 * (anime/jav/comic), dan playback yang langsung memberi URL HLS. Jauh lebih stabil daripada
 * scraping HTML, dan menyediakan angka tayangan yang tidak ada di halaman web.
 */
class ChopperApi(
    private val pack: SourcePack,
    cacheDir: java.io.File? = null,
) : SourceGateway {
    private val akar = pack.apiBase.trimEnd('/')
    private val klien: OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .apply {
                if (cacheDir != null) cache(okhttp3.Cache(java.io.File(cacheDir, "api"), 24L * 1024 * 1024))
            }.build()

    @Volatile
    override var pesanGagal: String? = null
        private set

    private fun get(
        jalur: String,
        kueri: String = "",
    ): JSONObject {
        val url = akar + jalur + kueri
        val req =
            okhttp3.Request
                .Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("User-Agent", pack.headers["User-Agent"] ?: "okhttp/4.12.0")
                .build()
        klien.newCall(req).execute().use { r ->
            val isi = r.body?.string().orEmpty()
            if (!r.isSuccessful) error("Sumber ${pack.name}: HTTP ${r.code} untuk $jalur")
            return JSONObject(isi)
        }
    }

    private fun data(o: JSONObject): JSONObject = o.optJSONObject("data") ?: JSONObject()

    // ------------------------------------------------------------- beranda

    override fun home(): SourceHome {
        SourceCache.beranda(pack.id)?.let { return it }
        val d = data(get("/home"))

        val hero = ArrayList<SourceItem>()
        d.optJSONArray("hero")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { hero += item(it) }
        }

        val sections = ArrayList<SourceSection>()
        var heroDariSection: List<SourceItem> = emptyList()
        val kunciHero = pack.heroSection.trim().lowercase()
        d.optJSONArray("sections")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                val judul = s.optString("title").ifBlank { s.optString("id") }
                val items = ArrayList<SourceItem>()
                s.optJSONArray("items")?.let { it2 ->
                    for (j in 0 until it2.length()) it2.optJSONObject(j)?.let { items += item(it) }
                }
                val unik = items.distinctBy { it.id.ifBlank { it.slug } }
                items.clear()
                items.addAll(unik)
                if (items.isEmpty()) continue
                val id = s.optString("id")
                // Hero dicocokkan lewat id section ("popular") atau judul yang memuat kata kuncinya.
                val cocokHero =
                    id.equals(pack.heroSection, true) ||
                        id == "popular" ||
                        (kunciHero.isNotEmpty() && judul.lowercase().contains(kunciHero))
                if (hero.isEmpty() && cocokHero) {
                    heroDariSection = items
                    continue
                }
                sections +=
                    SourceSection(
                        title = judul,
                        items = items,
                        id = id,
                        seeAll = s.optString("see_all").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                        seeAllList = s.optString("see_all_list").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    )
            }
        }
        val heroBersih =
            (if (hero.isNotEmpty()) hero else heroDariSection)
                .distinctBy { it.id.ifBlank { it.slug } }
        val hasil = SourceHome(heroBersih, sections)
        SourceCache.simpanBeranda(pack.id, hasil)
        return hasil
    }

    private fun item(o: JSONObject): SourceItem {
        val badges = ArrayList<String>()
        o.optJSONArray("badges")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr
                    .optJSONObject(i)
                    ?.optString("label")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { badges += it }
            }
        }
        val id = o.optString("id")
        val slug = o.optString("slug")
        val family = o.optString("type")
        // Ingat jenisnya: detail/playback butuh jalur yang benar (/anime, /jav, /comic) dan hanya
        // menerima id numerik — slug selalu 404.
        SourceCache.simpanJenis(id, family)
        SourceCache.simpanJenis(slug, family)
        SourceCache.simpanSlug(id, slug)
        return SourceItem(
            id = id,
            slug = slug,
            title = o.optString("title"),
            poster = o.optString("poster"),
            subtitle = o.optString("subtitle").let { if (it == "null") "" else it },
            views = o.optString("views").toLongOrNull() ?: o.optLong("views", 0),
            tags = badges.distinct(),
            family = family,
        )
    }

    // --------------------------------------------------------------- detail

    override fun detail(kunci: String): SourceDetail {
        val cacheKey = "${pack.id}|api|$kunci"
        SourceCache.detail(cacheKey)?.let { return it }

        // Jenis diambil dari ingatan (diisi saat kartu/pencarian diparse), lalu dicoba berurutan.
        // Endpoint hanya menerima id numerik; slug selalu 404.
        val (jenis, d) = muatDetail(kunci)

        val judul = teks(d, "title").ifBlank { kunci }
        val poster = teks(d, "poster").ifBlank { teks(d, "cover") }
        val sinopsis = teks(d, "synopsis")
        val views = d.optString("views").toLongOrNull() ?: d.optLong("views", 0)
        val altTitle = teks(d, "alt_title").ifBlank { teks(d, "alternative_title") }
        val season = d.optJSONObject("season")?.let { teks(it, "name") } ?: teks(d, "season")
        val year = teks(d, "year")
        val status = teks(d, "status")
        val format = teks(d, "format")
        val censorship = teks(d, "censorship")

        val genre = ArrayList<String>()
        d.optJSONArray("genres")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr
                    .optJSONObject(i)
                    ?.let { g -> teks(g, "name") }
                    ?.takeIf { it.isNotBlank() }
                    ?.let { genre += it }
            }
        }
        val cast = ArrayList<String>()
        d.optJSONArray("cast")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr
                    .optJSONObject(i)
                    ?.let { c -> teks(c, "name") }
                    ?.takeIf { it.isNotBlank() }
                    ?.let { cast += it }
            }
        }
        val studio = ArrayList<String>()
        d.optJSONArray("studios")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr
                    .optJSONObject(i)
                    ?.let { st -> teks(st, "name") }
                    ?.takeIf { it.isNotBlank() }
                    ?.let { studio += it }
            }
        }

        val items = ArrayList<SourceEpisode>()
        d.optJSONArray("episodes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                val nomor = teks(e, "number")
                val epId = teks(e, "id")
                if (epId.isBlank()) continue
                SourceCache.simpanJenis(epId, jenis)
                SourceCache.simpanSlug(epId, teks(e, "slug"))
                val tanggal = teks(e, "released_at").let { if (it.length > 6 && it.all(Char::isDigit)) detikKeTanggal(it) else it }
                items +=
                    SourceEpisode(
                        id = epId,
                        slug = teks(e, "slug"),
                        label = "Episode $nomor",
                        number = nomor.toFloatOrNull() ?: 0f,
                        thumbnail = teks(e, "thumbnail"),
                        title = teks(e, "title"),
                        releaseDate = tanggal,
                    )
            }
        }
        d.optJSONArray("chapters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val nomor = teks(c, "number")
                items +=
                    SourceEpisode(
                        id = nomor,
                        slug = nomor,
                        label = teks(c, "title").ifBlank { nomor },
                        direct = true,
                    )
            }
        }

        val totalEpisodes =
            d.optInt("total_episodes", 0).takeIf { it > 0 }
                ?: items.size.takeIf { it > 1 } ?: 0

        val chips = ArrayList<SourceChip>()
        genre.forEach { chips += SourceChip("Genre", it) }
        status.takeIf { it.isNotBlank() }?.let { chips += SourceChip("Status", it) }
        format.takeIf { it.isNotBlank() }?.let { chips += SourceChip("Tipe", it) }
        censorship.takeIf { it.isNotBlank() }?.let { chips += SourceChip("Sensor", it) }
        year.takeIf { it.isNotBlank() }?.let { chips += SourceChip("Rilis", it) }
        season.takeIf { it.isNotBlank() }?.let { chips += SourceChip("Musim", it) }
        studio.firstOrNull()?.let { chips += SourceChip("Studio", it) }
        totalEpisodes.takeIf { it > 0 }?.let { chips += SourceChip("Episode", it.toString()) }

        val related = ArrayList<SourceItem>()
        d.optJSONArray("related")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { related += item(it) }
        }

        val selesai =
            SourceDetail(
                slug = teks(d, "slug").ifBlank { kunci },
                title = judul,
                poster = poster,
                synopsis = sinopsis,
                chips = chips.distinct(),
                kind = if (items.size > 1) "series" else "single",
                items = if (items.isEmpty()) listOf(SourceEpisode(id = kunci, slug = kunci, label = pack.singleLabel, direct = true)) else items,
                tags = genre.take(4),
                related = related,
                views = views,
                studios = studio,
                cast = cast,
                code = teks(d, "code"),
                released = teks(d, "released_at").let { if (it.length > 6 && it.all(Char::isDigit)) detikKeTanggal(it) else it },
                durationMin = teks(d, "duration_min").toIntOrNull() ?: 0,
                censorship = censorship,
                player = pack.player,
                alternativeTitle = altTitle,
                season = season,
                totalEpisodes = totalEpisodes,
            )
        SourceCache.simpanDetail(cacheKey, selesai)
        return selesai
    }

    /** String aman dari JSONObject: null/JSONObject.NULL/"null" jadi kosong. */
    private fun teks(
        o: JSONObject,
        kunci: String,
    ): String {
        val v = o.opt(kunci)
        return when (v) {
            null, JSONObject.NULL -> ""
            is String -> if (v == "null") "" else v
            else -> v.toString()
        }
    }

    /** 1795777740 -> "2026-11-27" (tanggal rilis dari API berbentuk epoch detik). */
    private fun detikKeTanggal(nilai: String): String {
        val detik = nilai.toLongOrNull() ?: return ""
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return fmt.format(java.util.Date(detik * 1000))
    }

    /**
     * Detail harus memakai jalur jenis yang benar (/anime, /jav, /comic) dan id numerik. Urutan
     * percobaan: jenis yang diingat → tebakan lama dari tag beranda → anime, jav, comic.
     * Jenis konten untuk sebuah id: dari cache beranda, fallback "anime".
     */
    private fun muatDetail(kunci: String): Pair<String, org.json.JSONObject> {
        val kandidat =
            (listOfNotNull(SourceCache.jenis(kunci), jenisDari(kunci)) + listOf("anime", "jav", "comic"))
                .filter { it.isNotBlank() }
                .distinct()
        for (j in kandidat) {
            val hasil = runCatching { data(get("/$j/$kunci")) }.getOrNull()
            if (hasil != null) {
                SourceCache.simpanJenis(kunci, j)
                return j to hasil
            }
        }
        throw java.io.IOException("Detail tidak ditemukan untuk $kunci")
    }

    private fun jenisDari(kunci: String): String {
        val dariBeranda =
            SourceCache.beranda(pack.id)?.let { h ->
                (h.hero + h.sections.flatMap { it.items }).firstOrNull { it.id == kunci }?.tags
            }
        val tag = dariBeranda?.firstOrNull { it.equals("JAV", true) || it.equals("Manga", true) || it.equals("Manhwa", true) || it.equals("Hentai", true) }
        return when {
            tag.equals("JAV", true) -> "jav"
            tag.equals("Manga", true) || tag.equals("Manhwa", true) -> "comic"
            else -> "anime"
        }
    }

    // ---------------------------------------------------------------- putar

    /**
     * /playback mengirim lebih dari satu server (HLS + MP4), jumlah subtitel, episode tetangga,
     * posisi lanjut, dan daftar episode — semuanya dipakai pemutar.
     */
    override fun playback(item: String): SourcePlayback? {
        val jenis = SourceCache.jenis(item) ?: jenisDari(item)
        if (jenis == "comic") return null
        val jalur = if (jenis == "jav") "/jav/$item/playback" else "/anime/episode/$item/playback"
        val d = runCatching { data(get(jalur)) }.getOrNull() ?: return null

        val servers = ArrayList<SourceServer>()
        d.optJSONArray("servers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = teks(o, "url")
                if (url.isBlank()) continue
                val headers = LinkedHashMap<String, String>()
                o.optJSONObject("headers")?.let { h ->
                    val keys = h.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        teks(h, k).takeIf { it.isNotBlank() }?.let { headers[k] = it }
                    }
                }
                val qualities = ArrayList<SourceQuality>()
                o.optJSONArray("qualities")?.let { qs ->
                    for (j in 0 until qs.length()) {
                        val q = qs.optJSONObject(j) ?: continue
                        val qUrl = teks(q, "url")
                        if (qUrl.isBlank()) continue
                        val label = teks(q, "label").ifBlank { teks(q, "height").let { if (it.isNotBlank()) "${it}p" else "Kualitas ${j + 1}" } }
                        qualities += SourceQuality(label = label, height = q.optInt("height", 0), url = qUrl)
                    }
                }
                servers +=
                    SourceServer(
                        id = teks(o, "id"),
                        name = teks(o, "name").ifBlank { "Server ${i + 1}" },
                        kind = teks(o, "kind"),
                        url = url,
                        headers = headers,
                        qualities = qualities,
                        mime = teks(o, "mime"),
                    )
            }
        }
        if (servers.isEmpty()) return null

        // Server default dari API ditaruh paling depan supaya pemutar memilihnya lebih dulu.
        val defaultIdx = d.optInt("default_server", 0).coerceIn(0, servers.size - 1)
        if (defaultIdx > 0) {
            val pilih = servers.removeAt(defaultIdx)
            servers.add(0, pilih)
        }

        val eps = ArrayList<Pair<String, String>>()
        d.optJSONArray("episodes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = teks(o, "id")
                if (id.isBlank()) continue
                val nomor = teks(o, "number")
                eps += id to "Episode $nomor"
            }
        }

        val prev = d.optJSONObject("prev")?.let { teks(it, "id") }?.takeIf { it.isNotBlank() }
        val next = d.optJSONObject("next")?.let { teks(it, "id") }?.takeIf { it.isNotBlank() }

        return SourcePlayback(
            servers = servers,
            subtitles = d.optJSONArray("subtitles")?.length() ?: 0,
            prevId = prev,
            nextId = next,
            resumeMs = teks(d, "resume_ms").toLongOrNull() ?: 0L,
            episodes = eps,
        )
    }

    override fun streamUrl(item: String): Pair<String, Map<String, String>>? {
        pesanGagal = null
        val jenis = SourceCache.jenis(item) ?: jenisDari(item)
        val jalur =
            when (jenis) {
                "jav" -> "/jav/$item/playback"
                "comic" -> return null
                else -> "/anime/episode/$item/playback"
            }
        val d =
            runCatching { data(get(jalur)) }
                .onFailure {
                    pesanGagal = "playback: ${it.message}"
                }.getOrNull() ?: return null

        val servers = d.optJSONArray("servers")
        if (servers == null || servers.length() == 0) {
            pesanGagal = "server tidak tersedia di balasan playback"
            return null
        }
        val pilih =
            servers.optJSONObject(d.optInt("default_server", 0).coerceIn(0, servers.length() - 1))
                ?: servers.optJSONObject(0)
        val url = pilih?.let { teks(it, "url") }.orEmpty()
        if (url.isBlank()) {
            pesanGagal = "URL server kosong"
            return null
        }
        val headers = LinkedHashMap<String, String>(streamHeaders())
        pilih?.optJSONObject("headers")?.let { h ->
            val keys = h.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                teks(h, k).takeIf { it.isNotBlank() }?.let { headers[k] = it }
            }
        }
        return url to headers
    }

    override fun playPage(item: String): String? = null

    override fun streamHeaders(): Map<String, String> =
        mapOf(
            "User-Agent" to (pack.headers["User-Agent"] ?: "okhttp/4.12.0"),
            "Accept" to "*/*",
            // Tanpa Referer situs, CDN membalas 403 (terbukti: 200 hanya dengan header ini).
            "Referer" to (pack.base.trimEnd('/') + pack.streamReferer),
        )

    override fun search(query: String): List<SourceItem> {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        val d = data(get("/search", "?q=$q"))
        val out = ArrayList<SourceItem>()
        d.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out += item(it) }
        }
        return out
    }

    /** Ambil nilai string pertama yang tidak kosong dari beberapa nama kunci. */
    private fun org.json.JSONObject.firstStr(vararg keys: String): String = keys.firstNotNullOfOrNull { k -> optString(k).takeIf { it.isNotBlank() && it != "null" } } ?: ""

    /** /notification → { items: [...], unread: n }. Bentuk item belum terdokumentasi, jadi dibaca defensif. */
    override fun notifications(): List<SourceNotice> {
        val d = runCatching { data(get("/notification")) }.getOrNull() ?: return emptyList()
        val out = ArrayList<SourceNotice>()
        d.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val judul = o.firstStr("title", "subject", "name", "heading")
                val isi = o.firstStr("body", "message", "content", "description")
                if (judul.isBlank() && isi.isBlank()) continue
                out +=
                    SourceNotice(
                        title = judul.ifBlank { "Pengumuman" },
                        body = isi,
                        date = o.firstStr("created_at", "date", "published_at", "time"),
                        unread = !o.optBoolean("is_read", false),
                    )
            }
        }
        return out
    }

    /** "Lihat semua" memakai /<jenis>?list=<daftar>&page=N (mis. /anime?list=latest, /comic?list=popular). */
    override fun catalogList(
        jenis: String,
        list: String,
        page: Int,
    ): List<SourceItem> {
        val cacheKey = "${pack.id}|api|daftar|$jenis|$list|$page"
        SourceCache.daftar(cacheKey)?.let { return it }
        val q =
            buildString {
                if (list.isNotBlank()) append("?list=").append(java.net.URLEncoder.encode(list, "UTF-8"))
                append(if (list.isNotBlank()) "&" else "?").append("page=").append(page)
            }
        val d = data(get("/$jenis$q"))
        val out = ArrayList<SourceItem>()
        d.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out += item(it) }
        }
        SourceCache.simpanDaftar(cacheKey, out)
        return out
    }

    /** /genre → 119 genre bertaxonomy "genre" (dipakai layar Jelajah). */
    override fun genres(): List<SourceGenre> {
        val cacheKey = "${pack.id}|api|genres"
        SourceCache.daftarGenre(cacheKey)?.let { return it }
        val d = data(get("/genre"))
        val out = ArrayList<SourceGenre>()
        d.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val slug = o.optString("slug")
                val nama = o.optString("name")
                if (slug.isBlank() || nama.isBlank()) continue
                if (!o.optString("taxonomy").equals("genre", true)) continue
                out += SourceGenre(slug = slug, name = nama, count = o.optInt("count", 0))
            }
        }
        val hasil = out.sortedBy { it.name.lowercase() }
        SourceCache.simpanGenre(cacheKey, hasil)
        return hasil
    }

    /** /anime?genre=<slug>&page=N → 24 kartu per halaman. */
    override fun catalog(
        genreSlug: String,
        page: Int,
    ): List<SourceItem> {
        val cacheKey = "${pack.id}|api|katalog|$genreSlug|$page"
        SourceCache.daftar(cacheKey)?.let { return it }
        val d = data(get("/anime", "?genre=" + java.net.URLEncoder.encode(genreSlug, "UTF-8") + "&page=$page"))
        val out = ArrayList<SourceItem>()
        d.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out += item(it) }
        }
        SourceCache.simpanDaftar(cacheKey, out)
        return out
    }

    /** /<jenis>?list=&status=&genre=&page=N: filter gabungan untuk Jelajah kategori sumber. */
    override fun catalogFiltered(
        jenis: String,
        list: String,
        status: String,
        genreSlug: String,
        page: Int,
    ): List<SourceItem> {
        val j = jenis.ifBlank { "anime" }
        val cacheKey = "${pack.id}|api|filter|$j|$list|$status|$genreSlug|$page"
        SourceCache.daftar(cacheKey)?.let { return it }
        val kueri =
            buildList {
                if (list.isNotBlank()) add("list=" + java.net.URLEncoder.encode(list, "UTF-8"))
                if (status.isNotBlank()) add("status=" + java.net.URLEncoder.encode(status, "UTF-8"))
                if (genreSlug.isNotBlank()) add("genre=" + java.net.URLEncoder.encode(genreSlug, "UTF-8"))
                add("page=$page")
            }.joinToString("&")
        val d = data(get("/$j", "?$kueri"))
        val out = ArrayList<SourceItem>()
        d.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out += item(it) }
        }
        SourceCache.simpanDaftar(cacheKey, out)
        return out
    }
}
