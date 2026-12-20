package com.kahoon.app.data.novel

import androidx.compose.runtime.Immutable

/** Catalog origins the app can read from. */
const val SOURCE_ARCHTRANSLATION = "archtranslation"
const val SOURCE_LITENOVEL = "litenovel"

/** Novel (light novel / web novel) from the kahoon-ln-api repo: only fields the origin API actually sends. */
@Immutable
data class Novel(
    val slug: String,
    val title: String,
    val author: String = "",
    val genres: List<String> = emptyList(),
    val isAdult: Boolean = false,
    /** Catalog synopsis is truncated by the origin (≈180 chars); the full text comes from the detail page. */
    val synopsis: String = "",
    val synopsisTruncated: Boolean = false,
    val coverUrl: String = "",
    val status: String = "",
    val storyStatus: String = "",
    val releaseYear: String = "",
    val country: String = "",
    val format: String = "",
    val translationQuality: String? = null,
    val rating: Double? = null,
    val viewsLabel: String = "",
    val rawViews: Long = 0,
    val weekViews: Long = 0,
    val bookmarkCount: Long = 0,
    /** Origin the catalog entry came from: "archtranslation" or "litenovel". */
    val source: String = SOURCE_ARCHTRANSLATION,
    val latestChapter: NovelLatestChapter? = null,
) {
    val id: String get() = "nv:$slug"
    val isOngoing: Boolean get() = status.equals("Ongoing", ignoreCase = true)
}

@Immutable
data class NovelLatestChapter(
    val slug: String = "",
    val title: String = "",
    val chapterNumber: String = "",
    /** Relative label as sent by the origin (e.g. "2 jam lalu"). */
    val releasedAt: String = "",
    /** ISO instant of the release. */
    val releasedAtRaw: String = "",
)

/** One entry of the latest-updates index (latest.json). */
@Immutable
data class NovelUpdate(
    val novelSlug: String,
    val novelTitle: String = "",
    val coverUrl: String = "",
    val chapterSlug: String = "",
    val chapterTitle: String = "",
    val releasedAtRaw: String = "",
    val source: String = SOURCE_ARCHTRANSLATION,
) {
    /** Epoch millis of [releasedAtRaw], di-parse sekali saat pertama dibaca (bukan tiap kartu di-scroll). */
    val releasedAtMs: Long by lazy { novelInstantOf(releasedAtRaw) }
}

private val NOVEL_TIME_PATTERNS = listOf(
    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    "yyyy-MM-dd'T'HH:mm:ss'Z'",
    "yyyy-MM-dd'T'HH:mm:ss.SSSX",
    "yyyy-MM-dd'T'HH:mm:ssX",
)

/** Parse an ISO instant from the index. Tries the shapes the two origins emit, UTC. */
fun novelInstantOf(raw: String): Long {
    if (raw.isBlank()) return 0L
    for (pattern in NOVEL_TIME_PATTERNS) {
        val format = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
        format.timeZone = java.util.TimeZone.getTimeZone("UTC")
        format.isLenient = false
        val parsed = runCatching { format.parse(raw)?.time ?: 0L }.getOrDefault(0L)
        if (parsed > 0L) return parsed
    }
    return 0L
}

@Immutable
data class NovelChapterMeta(
    val slug: String,
    val title: String = "",
    val subTitle: String = "",
    val chapterNumber: String = "",
    val sort: Double = 0.0,
    val releaseDate: String = "",
    val releasedAt: String = "",
    val quality: String? = null,
    val isFree: Boolean = true,
)

@Immutable
data class NovelVolume(
    val id: String = "",
    val name: String = "",
    /** Cover art for this volume, when the API has one. Blank hides the thumbnail. */
    val coverUrl: String = "",
    val chapters: List<NovelChapterMeta> = emptyList(),
)

@Immutable
data class NovelArt(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val caption: String = "",
    val uploaderName: String = "",
)

@Immutable
data class NovelBook(
    val slug: String,
    val title: String = "",
    val format: String = "",
    val source: String = SOURCE_ARCHTRANSLATION,
    val volumes: List<NovelVolume> = emptyList(),
    val arts: List<NovelArt> = emptyList(),
) {
    /** All chapters across volumes, in reading order. */
    val allChapters: List<NovelChapterMeta> get() = volumes.flatMap { it.chapters }
}

/** One block of a rendered chapter: a paragraph of text or an inline illustration. */
sealed interface NovelBlock {
    data class Text(val text: String) : NovelBlock
    data class Image(val url: String) : NovelBlock
}

@Immutable
data class NovelChapterContent(
    val slug: String,
    val title: String = "",
    val chapterNumber: String = "",
    val blocks: List<NovelBlock> = emptyList(),
    val prevSlug: String? = null,
    val nextSlug: String? = null,
    val translatorName: String? = null,
)

/** Detail-page enrichment scraped from the origin SSR page (synopsis penuh, translator, judul asli). */
@Immutable
data class NovelEnrichment(
    val japaneseTitle: String = "",
    val artist: String = "",
    val synopsisFull: String = "",
    val translators: List<NovelTranslator> = emptyList(),
)

@Immutable
data class NovelTranslator(
    val name: String = "",
    val slug: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
)

/** Local reading progress for one novel (last opened chapter). */
@Immutable
data class NovelProgress(
    val chapterSlug: String = "",
    val chapterLabel: String = "",
    val updatedAt: Long = 0,
)
