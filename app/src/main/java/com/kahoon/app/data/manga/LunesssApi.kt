package com.kahoon.app.data.manga

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// Backend scraper milik Kahoon (api.lunesss.cv): sumber Indonesia sh: + km: dalam satu API.
const val LUNESSS_API_BASE = "https://api.lunesss.cv/"

@JsonClass(generateAdapter = true)
data class LunesssMangaDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "source") val source: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "coverUrl") val coverUrl: String? = null,
    @Json(name = "description") val description: String = "",
    @Json(name = "tags") val tags: List<String> = emptyList(),
    @Json(name = "status") val status: String? = null,
    @Json(name = "year") val year: Int? = null,
    @Json(name = "author") val author: String? = null,
    @Json(name = "altTitles") val altTitles: List<String> = emptyList(),
    @Json(name = "type") val type: String? = null,
)

@JsonClass(generateAdapter = true)
data class LunesssPageDto(
    @Json(name = "items") val items: List<LunesssMangaDto> = emptyList(),
    @Json(name = "page") val page: Int = 1,
    @Json(name = "limit") val limit: Int = 30,
    @Json(name = "total") val total: Int? = null,
    @Json(name = "hasMore") val hasMore: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class LunesssChapterDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "number") val number: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "language") val language: String = "id",
    @Json(name = "group") val group: String? = null,
    @Json(name = "pages") val pages: Int = 1,
    @Json(name = "externalUrl") val externalUrl: String? = null,
    @Json(name = "publishAt") val publishAt: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class LunesssChaptersDto(
    @Json(name = "items") val items: List<LunesssChapterDto> = emptyList(),
    @Json(name = "total") val total: Int = 0,
)

@JsonClass(generateAdapter = true)
data class LunesssPagesDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "pages") val pages: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class LunesssReleaseDto(
    @Json(name = "mangaId") val mangaId: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "chapterId") val chapterId: String = "",
    @Json(name = "chapter") val chapter: String? = null,
    @Json(name = "publishAt") val publishAt: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class LunesssReleasesDto(
    @Json(name = "items") val items: List<LunesssReleaseDto> = emptyList(),
    @Json(name = "total") val total: Int = 0,
)

fun LunesssMangaDto.toManga() = Manga(
    id = id,
    title = title.trim(),
    coverUrl = coverUrl?.takeIf { it.isNotBlank() },
    description = htmlText(description),
    tags = dedupeGenreNames(tags),
    status = when (status?.lowercase()) {
        "ongoing" -> MangaStatus.ONGOING
        "completed" -> MangaStatus.COMPLETED
        "hiatus" -> MangaStatus.HIATUS
        "cancelled", "canceled" -> MangaStatus.CANCELLED
        else -> MangaStatus.UNKNOWN
    },
    year = year,
    author = author?.takeIf { it.isNotBlank() },
    altTitles = altTitles.map { it.trim() }.filter { it.isNotEmpty() && !it.equals(title.trim(), ignoreCase = true) }.distinct(),
    type = type?.takeIf { it.isNotBlank() },
)

fun LunesssChapterDto.toChapter() = MangaChapter(
    id = id,
    number = number?.takeIf { it.isNotBlank() },
    title = title?.takeIf { it.isNotBlank() },
    language = language.ifBlank { "id" },
    group = group?.takeIf { it.isNotBlank() },
    pages = pages.coerceAtLeast(0),
    externalUrl = externalUrl?.takeIf { it.isNotBlank() },
    publishAt = publishAt,
)

fun LunesssReleaseDto.toRelease() = MangaRelease(
    mangaId = mangaId,
    title = title,
    chapterId = chapterId,
    chapter = chapter?.takeIf { it.isNotBlank() },
    publishAt = publishAt,
)

interface LunesssApi {
    @GET("v1/manga/browse")
    suspend fun browse(
        @Query("source") source: String,
        @Query("sort") sort: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("type") type: String? = null,
        @Query("genre") genre: String? = null,
    ): LunesssPageDto

    @GET("v1/manga/search")
    suspend fun search(
        @Query("q") q: String,
        @Query("source") source: String = "all",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30,
    ): LunesssPageDto

    @GET("v1/manga/releases")
    suspend fun releases(@Query("limit") limit: Int): LunesssReleasesDto

    @GET("v1/manga/{id}")
    suspend fun detail(@Path("id") id: String): LunesssMangaDto

    @GET("v1/manga/{id}/chapters")
    suspend fun chapters(@Path("id") id: String): LunesssChaptersDto

    @GET("v1/chapter/{id}/pages")
    suspend fun pages(@Path("id") id: String): LunesssPagesDto

    companion object {
        fun create(client: OkHttpClient, baseUrl: String = LUNESSS_API_BASE): LunesssApi = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(LunesssApi::class.java)
    }
}

/** Calls to the Kahoon manga backend; ids keep their sh:/km: prefixes end to end. */
class LunesssSource(private val api: LunesssApi) {
    suspend fun browse(
        source: String,
        sort: String,
        page: Int = 1,
        limit: Int = 30,
        type: String? = null,
        genre: String? = null,
    ): MangaPage {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceIn(1, 60)
        val dto = api.browse(source, sort, safePage, safeLimit, type, genre?.trim()?.ifEmpty { null })
        val offset = (safePage - 1) * safeLimit
        val total = dto.total ?: if (dto.hasMore) offset + dto.items.size + 1 else offset + dto.items.size
        return MangaPage(dto.items.map { it.toManga() }, total, offset)
    }

    suspend fun search(query: String, source: String = "all", page: Int = 1, limit: Int = 30): MangaPage {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceIn(1, 60)
        val dto = api.search(query.trim(), source, safePage, safeLimit)
        val offset = (safePage - 1) * safeLimit
        val total = dto.total ?: if (dto.hasMore) offset + dto.items.size + 1 else offset + dto.items.size
        return MangaPage(dto.items.map { it.toManga() }, total, offset)
    }

    suspend fun detail(id: String): Manga = api.detail(id).toManga()

    suspend fun chapters(id: String): List<MangaChapter> =
        pickChapters(api.chapters(id).items.map { it.toChapter() }, "id")

    suspend fun pages(chapterId: String): List<String> =
        api.pages(chapterId).pages.map { it.trim() }.filter { it.isNotEmpty() }

    suspend fun releases(limit: Int): List<MangaRelease> =
        api.releases(limit.coerceIn(1, 100)).items.map { it.toRelease() }.filter { it.mangaId.isNotBlank() && it.chapterId.isNotBlank() }

    /** The backend entry for a title (tries each name in order), or null. */
    suspend fun find(names: List<String>, source: String = "all"): Manga? {
        for (name in names.filter { it.isNotBlank() }.distinct().take(3)) {
            val hits = runCatching { api.search(name, source, 1, 10).items }.getOrNull().orEmpty()
            val hit = hits.firstOrNull { sameTitle(name, it.title, it.altTitles) }
            if (hit != null) return hit.toManga()
        }
        return null
    }
}
