package com.kahoon.app.data.novel

/**
 * Chapters shown as read for one novel.
 *
 * Only chapters the user actually opened or marked are ticked. A stored entry for [slug] always wins
 * (even an empty set), so marking the last-opened chapter unread is not undone by the legacy progress
 * fallback. Novels without an entry yet fall back to the last-opened chapter only — never to every
 * earlier chapter, which used to tick skipped chapters.
 */
fun novelReadSet(read: Map<String, Set<String>>, slug: String, progressChapterSlug: String?): Set<String> =
    read[slug] ?: setOfNotNull(progressChapterSlug?.takeIf { it.isNotBlank() })

/** Slugs of the chapters that come before [targetSlug] in reading order (oldest first). */
fun novelChaptersBefore(chapters: List<NovelChapterMeta>, targetSlug: String): List<String> {
    val index = chapters.indexOfFirst { it.slug == targetSlug }
    return if (index <= 0) emptyList() else chapters.subList(0, index).map { it.slug }
}

/** First [limit] chapters of a volume for the collapsed preview; [limit] <= 0 means no preview. */
fun novelChapterPreview(chapters: List<NovelChapterMeta>, limit: Int): List<NovelChapterMeta> =
    if (limit <= 0) emptyList() else chapters.take(limit)
