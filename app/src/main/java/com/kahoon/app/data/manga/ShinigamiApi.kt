package com.kahoon.app.data.manga

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Locale
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// Shinigami (api.shinigami.io): Indonesian scanlation catalogue with a plain JSON API. Ids get an "sh:" prefix in the app.
const val SH_PREFIX = "sh:"

fun isShinigamiId(id: String): Boolean = id.startsWith(SH_PREFIX)
private fun String.raw() = removePrefix(SH_PREFIX)

@JsonClass(generateAdapter = true)
data class ShMetaDto(
    @Json(name = "total_record") val totalRecord: Int = 0,
    @Json(name = "total_page") val totalPage: Int = 0,
    @Json(name = "has_next") val hasNext: Boolean = false,
    @Json(name = "limit") val limit: Int = 0,
    @Json(name = "offset") val offset: Int = 0,
    @Json(name = "next_cursor") val nextCursor: String? = null,
)

@JsonClass(generateAdapter = true)
data class ShListDto(@Json(name = "data") val data: List<ShMangaDto> = emptyList(), @Json(name = "meta") val meta: ShMetaDto = ShMetaDto())

@JsonClass(generateAdapter = true)
data class ShDetailDto(@Json(name = "data") val data: ShMangaDto? = null)

@JsonClass(generateAdapter = true)
data class ShTermDto(@Json(name = "name") val name: String = "")

@JsonClass(generateAdapter = true)
data class ShTaxonomyDto(
    @Json(name = "Genre") val genre: List<ShTermDto> = emptyList(),
    @Json(name = "Author") val author: List<ShTermDto> = emptyList(),
    @Json(name = "Format") val format: List<ShTermDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ShMangaDto(
    @Json(name = "manga_id") val mangaId: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "alternative_title") val alternativeTitle: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "cover_portrait_url") val coverPortrait: String? = null,
    @Json(name = "cover_image_url") val cover: String? = null,
    @Json(name = "status") val status: Int? = null,
    @Json(name = "release_year") val releaseYear: String? = null,
    @Json(name = "taxonomy") val taxonomy: ShTaxonomyDto? = null,
)

@JsonClass(generateAdapter = true)
data class ShChapterListDto(@Json(name = "data") val data: List<ShChapterDto> = emptyList(), @Json(name = "meta") val meta: ShMetaDto = ShMetaDto())

@JsonClass(generateAdapter = true)
data class ShChapterDto(
    @Json(name = "chapter_id") val chapterId: String = "",
    @Json(name = "chapter_number") val chapterNumber: Double? = null,
    @Json(name = "chapter_title") val chapterTitle: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
)

@JsonClass(generateAdapter = true)
data class ShPagesDto(@Json(name = "data") val data: ShPagesDataDto? = null)

@JsonClass(generateAdapter = true)
data class ShPagesDataDto(
    @Json(name = "base_url") val baseUrl: String = "",
    @Json(name = "chapter") val chapter: ShChapterFilesDto = ShChapterFilesDto(),
)

@JsonClass(generateAdapter = true)
data class ShChapterFilesDto(@Json(name = "path") val path: String = "", @Json(name = "data") val data: List<String> = emptyList())

/** "932" for whole numbers, "10.5" otherwise. */
fun shChapterNumber(n: Double): String = if (n % 1.0 == 0.0) n.toLong().toString() else n.toString()

fun ShMangaDto.toManga() = Manga(
    id = SH_PREFIX + mangaId,
    title = title.trim(),
    coverUrl = (coverPortrait ?: cover)?.takeIf { it.isNotBlank() },
    description = htmlText(description.orEmpty()),
    tags = dedupeGenreNames(taxonomy?.genre.orEmpty().map { it.name }),
    status = when (status) {
        1 -> MangaStatus.ONGOING
        2 -> MangaStatus.COMPLETED
        3 -> MangaStatus.HIATUS
        else -> MangaStatus.UNKNOWN
    },
    year = releaseYear?.toIntOrNull(),
    author = taxonomy?.author.orEmpty().map { it.name }.filter { it.isNotBlank() }.joinToString(", ").ifBlank { null },
    altTitles = alternatives().filterNot { it.equals(title.trim(), ignoreCase = true) },
    type = taxonomy?.format?.firstOrNull()?.name?.takeIf { it.isNotBlank() },
)

// Pages are only known when the chapter is opened; 1 marks the chapter as readable in the app.
fun ShChapterDto.toChapter() = MangaChapter(
    id = SH_PREFIX + chapterId,
    number = chapterNumber?.let(::shChapterNumber),
    title = chapterTitle?.takeIf { it.isNotBlank() },
    language = "id",
    group = "Shinigami",
    pages = 1,
    externalUrl = null,
    publishAt = runCatching { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssX", Locale.US).parse(releaseDate!!)!!.time }.getOrDefault(0L),
)

fun ShPagesDataDto.toPageUrls(): List<String> = chapter.data.map { baseUrl.trimEnd('/') + chapter.path + it }

/** A title reduced to lowercase letters and digits, so "Mu Shen Ji" and "Mushen Ji!" compare equal. */
fun titleKey(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

private fun norm(s: String) = titleKey(s)

/** True when a Shinigami title (or one of its comma-separated alternative titles) is the same as [title]. */
fun sameTitle(title: String, shTitle: String, shAlternatives: List<String>): Boolean {
    val want = norm(title).ifEmpty { return false }
    // Alt titles are comma-split fragments; a short one ("Love") would match unrelated titles.
    return norm(shTitle) == want || (want.length >= 5 && shAlternatives.any { norm(it) == want })
}

fun ShMangaDto.alternatives(): List<String> = alternativeTitle.orEmpty()
    .split(',', '|').map { it.trim() }.filter { it.isNotEmpty() }

interface ShinigamiApi {
    @GET("v1/manga/list")
    suspend fun list(
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("sort") sort: String?,
        @Query("q") query: String?,
        @Query("format") format: String? = null,
    ): ShListDto

    @GET("v1/manga/detail/{id}")
    suspend fun detail(@Path("id") id: String): ShDetailDto

    @GET("v1/chapter/{id}/list")
    suspend fun chapters(
        @Path("id") id: String,
        @Query("limit") limit: Int = 100,
        @Query("cursor") cursor: String? = null,
    ): ShChapterListDto

    @GET("v1/chapter/detail/{id}")
    suspend fun pages(@Path("id") chapterId: String): ShPagesDto

    companion object {
        fun create(client: OkHttpClient, baseUrl: String = "https://api.shinigami.io/"): ShinigamiApi = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(ShinigamiApi::class.java)
    }
}

/** Shinigami calls for [MangaRepository]: browse, detail, chapters, pages, and finding a title there. */
class ShinigamiSource(private val api: ShinigamiApi) {
    suspend fun browse(sort: String?, query: String?, page: Int = 1, format: String? = null): MangaPage {
        val offset = (page.coerceAtLeast(1) - 1) * PAGE_SIZE
        val dto = api.list(offset, PAGE_SIZE, sort, query?.trim()?.ifEmpty { null }, format)
        // The current API reports has_next instead of a total; a sentinel keeps paged callers loading next page.
        val total = if (dto.meta.hasNext) offset + dto.data.size + 1 else offset + dto.data.size
        return MangaPage(dto.data.map { it.toManga() }, total, offset)
    }

    suspend fun detail(id: String): Manga? = api.detail(id.raw()).data?.toManga()

    suspend fun chapters(id: String): List<MangaChapter> {
        val all = ArrayList<MangaChapter>()
        var cursor: String? = null
        var page = 0
        while (page < MAX_CHAPTER_PAGES) {
            val dto = api.chapters(id.raw(), CHAPTER_PAGE, cursor)
            all += dto.data.map { it.toChapter() }
            val next = dto.meta.nextCursor
            if (dto.data.isEmpty() || next.isNullOrBlank() || next == cursor) break
            cursor = next
            page++
        }
        return pickChapters(all, "id")
    }

    suspend fun pages(chapterId: String): List<String> = api.pages(chapterId.raw()).data?.toPageUrls().orEmpty()

    /** The Shinigami entry for a title (tries each name in order), or null. */
    suspend fun find(names: List<String>): Manga? {
        for (name in names.filter { it.isNotBlank() }.distinct().take(3)) {
            val hit = runCatching { api.list(0, 10, null, name).data }.getOrNull()
                ?.firstOrNull { sameTitle(name, it.title, it.alternatives()) }
            if (hit != null) return hit.toManga()
        }
        return null
    }

    private companion object {
        const val PAGE_SIZE = 30
        const val CHAPTER_PAGE = 100
        const val MAX_CHAPTER_PAGES = 30
    }
}
