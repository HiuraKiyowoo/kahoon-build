package com.kahoon.app

import com.kahoon.app.data.novel.NovelChapterMeta
import com.kahoon.app.data.novel.novelChaptersBefore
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

    @Test fun markBeforeCoversOnlyEarlierChaptersInReadingOrder() {
        val chapters = listOf(ch("a"), ch("b"), ch("c"))
        assertEquals(listOf("a", "b"), novelChaptersBefore(chapters, "c"))
        assertEquals(emptyList<String>(), novelChaptersBefore(chapters, "a"))
        assertEquals(emptyList<String>(), novelChaptersBefore(chapters, "missing"))
    }
}
