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

/**
 * Indices of the preview window: at most [limit] entries. When the last-opened entry sits past the
 * first [limit], the window ends on it so the reader can see where they left off; otherwise the first
 * [limit] entries are shown. A negative [currentIndex] (no progress) starts at the beginning.
 */
fun novelPreviewIndices(size: Int, currentIndex: Int, limit: Int): List<Int> {
    if (size <= limit || limit <= 0) return (0 until size).toList()
    val start = if (currentIndex >= limit) currentIndex - limit + 1 else 0
    return (start until (start + limit).coerceAtMost(size)).toList()
}

/** Preview slice of at most [limit] chapters, anchored on the last-opened chapter when it lies further down. */
fun novelChapterPreview(
    chapters: List<NovelChapterMeta>,
    currentSlug: String?,
    limit: Int,
): List<NovelChapterMeta> {
    val current = currentSlug?.let { slug -> chapters.indexOfFirst { it.slug == slug } } ?: -1
    return novelPreviewIndices(chapters.size, current, limit).map { chapters[it] }
}
