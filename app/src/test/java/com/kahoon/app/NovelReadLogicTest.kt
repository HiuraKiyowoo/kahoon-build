package com.kahoon.app

import com.kahoon.app.data.novel.NovelChapterMeta
import com.kahoon.app.data.novel.novelChapterPreview
import com.kahoon.app.data.novel.novelChaptersBefore
import com.kahoon.app.data.novel.novelPreviewIndices
import com.kahoon.app.data.novel.novelReadSet
import org.junit.Assert.assertEquals
import org.junit.Test

class NovelReadLogicTest {
    private fun ch(slug: String) = NovelChapterMeta(slug = slug, title = slug)

    @Test fun onlyChaptersActuallyOpenedAreRead() {
        val read = mapOf("n" to setOf("ch2", "ch4"))
        assertEquals(setOf("ch2", "ch4"), novelReadSet(read, "n", "ch4"))
    }

    @Test fun skippedChapterStaysUnreadEvenAfterReadingLaterOne() {
        val read = mapOf("n" to setOf("ch1", "ch3"))
        assertEquals(false, "ch2" in novelReadSet(read, "n", "ch3"))
    }

    @Test fun explicitEmptySetWinsOverLegacyProgressFallback() {
        val read = mapOf("n" to emptySet<String>())
        assertEquals(emptySet<String>(), novelReadSet(read, "n", "ch1"))
    }

    @Test fun legacyProgressWithoutReadMapOnlyMarksLastOpenedChapter() {
        assertEquals(setOf("ch3"), novelReadSet(emptyMap(), "n", "ch3"))
        assertEquals(emptySet<String>(), novelReadSet(emptyMap(), "n", null))
    }

    @Test fun previewStartsAtTheFirstChaptersWithoutProgress() {
        val chapters = (1..12).map { ch("c$it") }
        assertEquals(listOf("c1", "c2", "c3", "c4", "c5"), novelChapterPreview(chapters, null, 5).map { it.slug })
    }

    @Test fun previewWindowEndsOnTheLastOpenedChapter() {
        val chapters = (1..12).map { ch("c$it") }
        assertEquals(listOf("c6", "c7", "c8", "c9", "c10"), novelChapterPreview(chapters, "c10", 5).map { it.slug })
        assertEquals(listOf("c1", "c2", "c3", "c4", "c5"), novelChapterPreview(chapters, "c3", 5).map { it.slug })
    }

    @Test fun volumePreviewWindowFollowsTheOpenVolume() {
        assertEquals(listOf(0, 1, 2, 3, 4), novelPreviewIndices(48, -1, 5))
        assertEquals(listOf(0, 1, 2, 3, 4), novelPreviewIndices(48, 2, 5))
        assertEquals(listOf(5, 6, 7, 8, 9), novelPreviewIndices(48, 9, 5))
        assertEquals(listOf(43, 44, 45, 46, 47), novelPreviewIndices(48, 47, 5))
    }

    @Test fun previewReturnsEverythingWhenItFits() {
        val chapters = (1..3).map { ch("c$it") }
        assertEquals(chapters, novelChapterPreview(chapters, "c3", 5))
    }

    @Test fun markBeforeCoversOnlyEarlierChaptersInReadingOrder() {
        val chapters = listOf(ch("a"), ch("b"), ch("c"))
        assertEquals(listOf("a", "b"), novelChaptersBefore(chapters, "c"))
        assertEquals(emptyList<String>(), novelChaptersBefore(chapters, "a"))
        assertEquals(emptyList<String>(), novelChaptersBefore(chapters, "missing"))
    }
}
