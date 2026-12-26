package com.kahoon.app.ui.explore

import com.kahoon.app.data.Anime
import com.kahoon.app.data.manga.titleKey

/**
 * Append-only result feed. New pages and sources never reorder or replace cards already on screen,
 * so scrolling down cannot make previously shown titles jump, disappear, or appear a second time.
 */
internal class ExploreFeed {
    private val items = ArrayList<Anime>()
    private val ids = HashSet<String>()
    private val titles = HashSet<String>()

    val list: List<Anime> get() = items

    fun clear() {
        items.clear()
        ids.clear()
        titles.clear()
    }

    /** Adds unseen ids/titles to the end and returns how many were actually added. */
    fun append(batch: List<Anime>): Int {
        var added = 0
        for (anime in batch) {
            val key = titleKey(anime.title).ifEmpty { anime.title.trim().lowercase() }
            val fresh = anime.id.isNotBlank() && anime.id !in ids &&
                (key.isEmpty() || key !in titles)
            if (fresh) {
                ids += anime.id
                if (key.isNotEmpty()) titles += key
                items += anime
                added++
            }
        }
        return added
    }
}
