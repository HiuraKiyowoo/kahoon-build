package com.kahoon.app.ui.home

import com.kahoon.app.data.Anime
import com.kahoon.app.data.AnimeRepository
import com.kahoon.app.data.LatestRelease
import com.kahoon.app.data.SortOrder
import com.kahoon.app.util.Day
import com.kahoon.app.R
import com.kahoon.app.util.UiText
import com.kahoon.app.util.friendlyText
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Calendar

val OFFLINE_EMPTY = UiText(R.string.common_offline_empty)

/** One load of the Beranda feed. [popular]/[latest] are null when that call failed; [error] only when nothing useful came back. */
data class FeedResult(
    val popular: List<Anime>?,
    val today: List<Anime>,
    val season: List<Anime>,
    val latest: List<LatestRelease>?,
    val hot: List<Anime>? = null,
    val studio: List<Anime>? = null,
    val error: Throwable?,
) {
    val hasData: Boolean get() = !popular.isNullOrEmpty() || season.isNotEmpty() || !latest.isNullOrEmpty()
}

class HomeFeedLoader(private val anime: AnimeRepository, private val today: Day) {

    suspend fun fetch(cacheOnly: Boolean): FeedResult = coroutineScope {
        val popularJob = async { anime.explore(page = 0, sort = SortOrder.POPULAR, cacheOnly = cacheOnly) }
        val latestJob = async { anime.latestReleases(LATEST_LIMIT, cacheOnly = cacheOnly) }
        val picksJob = async { anime.homePicks(cacheOnly = cacheOnly) }
        // Airing titles come from one year listing (2 pages) instead of seven weekday schedule calls.
        val airingJob = async { anime.airingThisYear(Calendar.getInstance().get(Calendar.YEAR).toString(), cacheOnly = cacheOnly) }
        // Only today's weekday is needed; the other six days were fetched purely to approximate "this season".
        val todayJob = async { anime.schedule(today.apiValue, cacheOnly = cacheOnly) }
        val studioJob = async { anime.byStudio(STUDIO_FEATURED, cacheOnly = cacheOnly) }

        val popular = popularJob.await()
        val season = airingJob.await().getOrDefault(emptyList())
        FeedResult(
            popular = popular.getOrNull(),
            today = todayJob.await().getOrDefault(emptyList()),
            season = season,
            latest = latestJob.await().getOrNull(),
            hot = picksJob.await().getOrNull(),
            studio = studioJob.await().getOrNull(),
            error = popular.exceptionOrNull()?.takeIf { season.isEmpty() },
        )
    }

    private companion object {
        const val LATEST_LIMIT = 20

        /** Studio whose catalogue backs the "Studio Pilihan" section; 25 titles, all with poster + cover. */
        const val STUDIO_FEATURED = "Studio Ghibli"
    }
}

/**
 * Applies a load to the feed; null means "ignore it" (an empty or late cache read). Cached data shows at once and keeps
 * [HomeFeed.stale] until the network answers; a failed network load never replaces data already on screen.
 */
fun HomeFeed.reduce(
    result: FeedResult,
    fromCache: Boolean,
    online: Boolean,
    /** A network load the offline fallback answered from cache: show it, but keep it marked stale. */
    servedFromCache: Boolean = false,
): HomeFeed? = when {
    fromCache && (!stale && hasData) -> null
    fromCache && (result.error != null || !result.hasData) -> null
    fromCache -> HomeFeed(
        popular = result.popular.orEmpty(),
        today = result.today,
        thisSeason = result.season,
        latest = result.latest.orEmpty(),
        hot = result.hot.orEmpty(),
        studio = result.studio.orEmpty(),
        loading = false,
        syncing = true,
        stale = true,
    )
    result.error == null -> HomeFeed(
        popular = result.popular ?: popular,
        today = result.today,
        thisSeason = result.season,
        latest = result.latest ?: latest,
        hot = result.hot ?: hot,
        studio = result.studio ?: studio,
        loading = false,
        stale = servedFromCache,
    )
    hasData -> copy(loading = false, refreshing = false, syncing = false, error = null)
    else -> copy(
        loading = false,
        refreshing = false,
        syncing = false,
        error = if (online) result.error.friendlyText() else OFFLINE_EMPTY,
    )
}

/** Back online: refresh only when what is on screen came from the cache. */
fun shouldAutoRefresh(feed: HomeFeed): Boolean = feed.stale
