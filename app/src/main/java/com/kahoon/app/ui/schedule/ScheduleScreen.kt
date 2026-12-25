package com.kahoon.app.ui.schedule

import com.kahoon.app.R
import com.kahoon.app.data.manga.titleKey
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kahoon.app.ui.components.CoachMarks
import com.kahoon.app.ui.components.CoachStep
import com.kahoon.app.ui.components.CoachTargets
import com.kahoon.app.ui.components.LocalCoachTargets
import com.kahoon.app.ui.components.coachTarget
import com.kahoon.app.ui.components.rememberTour
import com.kahoon.app.ui.components.LocalNavBarPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import java.util.Calendar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kahoon.app.ui.motion.sharedPosterKey
import com.kahoon.app.ui.motion.sharedKey
import com.kahoon.app.ui.motion.OpenAnime
import com.kahoon.app.data.Anime
import com.kahoon.app.data.AnimeRepository
import com.kahoon.app.data.LibraryRepository
import com.kahoon.app.data.local.SettingsStore
import com.kahoon.app.ui.components.ErrorState
import com.kahoon.app.ui.components.MessageState
import com.kahoon.app.ui.components.NetImage
import com.kahoon.app.ui.components.SkeletonBox
import com.kahoon.app.ui.components.TagChip
import com.kahoon.app.util.Day
import com.kahoon.app.util.airTime
import com.kahoon.app.util.compactNumber
import com.kahoon.app.util.UiText
import com.kahoon.app.util.friendlyText
import com.kahoon.app.util.kahoonViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DaySchedule(
    val items: List<Anime> = emptyList(),
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val error: UiText? = null,
)

class ScheduleViewModel(
    private val repo: AnimeRepository,
    library: LibraryRepository,
    settingsStore: SettingsStore,
) : ViewModel() {
    private val _days = MutableStateFlow(Day.entries.associateWith { DaySchedule() })
    val days: StateFlow<Map<Day, DaySchedule>> = _days.asStateFlow()

    /** Collection ids; the schedule can be narrowed to these titles. */
    val favoriteIds: StateFlow<Set<String>> = library.favoriteList
        .map { list -> list.mapTo(HashSet()) { it.animeId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        viewModelScope.launch {
            settingsStore.matureContent.distinctUntilChanged().drop(1).collect {
                val loaded = _days.value.filterValues { day -> day.loaded }.keys
                _days.value = Day.entries.associateWith { DaySchedule() }
                loaded.forEach { ensureLoaded(it) }
            }
        }
    }

    fun ensureLoaded(day: Day, force: Boolean = false) {
        val current = _days.value.getValue(day)
        if (current.loading || (current.loaded && !force)) return
        _days.update { it + (day to current.copy(loading = true, error = null)) }
        viewModelScope.launch {
            val ak = repo.animekompiSchedule(day.apiValue.replaceFirstChar { it.uppercase() }).getOrDefault(emptyList())
            val result = repo.schedule(day.apiValue)
            _days.update { map ->
                map + (day to DaySchedule(
                    // Earliest release first; unknown times sink to the bottom.
                    items = (result.getOrDefault(emptyList()) + ak)
                        .distinctBy { titleKey(it.title).ifEmpty { it.title.trim().lowercase() } }
                        .sortedBy { airTime(it.nextAirTime).ifBlank { "99" } },
                    loading = false,
                    loaded = result.isSuccess,
                    error = result.exceptionOrNull()?.friendlyText(),
                ))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleRoute(onAnimeClick: OpenAnime) {
    val vm: ScheduleViewModel = kahoonViewModel { c, _ ->
        ScheduleViewModel(c.animeRepository, c.libraryRepository, c.settingsStore)
    }
    val days by vm.days.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    var mineOnly by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val today = Day.today()
    // Pages 0–6 are the days; the last page is "Musim ini".
    val pager = rememberPagerState(initialPage = today.ordinal) { Day.entries.size + 1 }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pager.currentPage) {
        Day.entries.getOrNull(pager.currentPage)?.let(vm::ensureLoaded) ?: Day.entries.forEach { vm.ensureLoaded(it) }
    }

    val tourTargets = remember { CoachTargets() }
    val scheduleTour = rememberTour("schedule")
    val tourSteps = listOf(
        CoachStep("schedule-mine", stringResource(R.string.tour_schedule_mine_title), stringResource(R.string.tour_schedule_mine_text)),
        CoachStep("schedule-days", stringResource(R.string.tour_schedule_days_title), stringResource(R.string.tour_schedule_days_text)),
        CoachStep("schedule-list", stringResource(R.string.tour_schedule_list_title), stringResource(R.string.tour_schedule_list_text)),
    )
    Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalCoachTargets provides tourTargets) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            stringResource(R.string.browse_schedule_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp),
        )
        Text(
            stringResource(R.string.browse_schedule_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
        )
        TagChip(
            stringResource(R.string.ux_schedule_mine),
            onClick = { mineOnly = !mineOnly },
            selected = mineOnly,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp).coachTarget("schedule-mine"),
        )
        PrimaryScrollableTabRow(
            selectedTabIndex = pager.currentPage,
            edgePadding = 12.dp,
            modifier = Modifier.coachTarget("schedule-days"),
        ) {
            Day.entries.forEachIndexed { i, day ->
                Tab(
                    selected = pager.currentPage == i,
                    onClick = { scope.launch { pager.animateScrollToPage(i) } },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(day.full))
                            if (day == today) {
                                Spacer(Modifier.width(6.dp))
                                Badge(containerColor = MaterialTheme.colorScheme.primary) { Text(stringResource(R.string.browse_schedule_today_badge)) }
                            }
                        }
                    },
                )
            }
            Tab(
                selected = pager.currentPage == Day.entries.size,
                onClick = { scope.launch { pager.animateScrollToPage(Day.entries.size) } },
                text = { Text(stringResource(R.string.browse_schedule_season_tab)) },
            )
        }
        HorizontalPager(pager, Modifier.fillMaxSize().coachTarget("schedule-list")) { page ->
            val day = Day.entries.getOrNull(page) ?: run {
                SeasonPage(
                    state = seasonTabState(days.values),
                    onRetry = { Day.entries.forEach { vm.ensureLoaded(it, force = true) } },
                    onAnimeClick = onAnimeClick,
                    favoriteIds = favoriteIds,
                    mineOnly = mineOnly,
                )
                return@HorizontalPager
            }
            val schedule = days.getValue(day)
            val shown = if (mineOnly) schedule.items.filter { it.id in favoriteIds } else schedule.items
            PullToRefreshBox(
                isRefreshing = schedule.loading && schedule.loaded,
                onRefresh = { vm.ensureLoaded(day, force = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    !schedule.loaded && schedule.error == null -> ScheduleSkeleton()
                    schedule.error != null && schedule.items.isEmpty() ->
                        ErrorState(schedule.error, { vm.ensureLoaded(day, force = true) })
                    shown.isEmpty() -> MessageState(
                        Icons.Rounded.EventBusy,
                        stringResource(R.string.browse_schedule_empty_title),
                        message = stringResource(R.string.browse_schedule_empty_message, stringResource(day.full)),
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalNavBarPadding.current),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(shown, key = { _, anime -> anime.id }) { index, anime ->
                            ScheduleRow(
                                anime,
                                origin = "schedule-${day.apiValue}",
                                onClick = { onAnimeClick(anime, "schedule-${day.apiValue}") },
                                isLast = index == shown.lastIndex,
                            )
                        }                    }
                }
            }
        }
    }
        if (scheduleTour.pending) CoachMarks(steps = tourSteps, targets = tourTargets, onDone = { scheduleTour.dismiss() })
    }
    }
}

/** Everything airing this week, split into what premiered this season and what continues from before. */
@Composable
private fun SeasonPage(
    state: SeasonTab,
    onRetry: () -> Unit,
    onAnimeClick: OpenAnime,
    favoriteIds: Set<String>,
    mineOnly: Boolean,
) {
    when (state) {
        SeasonTab.Loading -> ScheduleSkeleton()
        is SeasonTab.Error -> ErrorState(state.message, onRetry)
        is SeasonTab.Ready -> {
            val season = remember {
                val c = Calendar.getInstance()
                seasonOf(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
            }
            val visible = remember(state.all, favoriteIds, mineOnly) {
                if (mineOnly) state.all.filter { it.id in favoriteIds } else state.all
            }
            val (fresh, continuing) = remember(visible, season) { splitBySeason(visible, season) }
            if (fresh.isEmpty() && continuing.isEmpty()) {
                MessageState(
                    Icons.Rounded.EventBusy,
                    stringResource(R.string.browse_schedule_empty_title),
                    modifier = Modifier.padding(bottom = LocalNavBarPadding.current),
                    message = stringResource(R.string.browse_schedule_season_empty_message),
                )
                return
            }
            val sections = listOf(stringResource(R.string.browse_schedule_new_season) to fresh, stringResource(R.string.browse_schedule_continuing) to continuing)
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalNavBarPadding.current),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "season-title") {
                    Text("${stringResource(season.name)} ${season.year}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                sections.forEach { (title, list) ->
                    if (list.isNotEmpty()) {
                        item(key = "h-$title") {
                            Text(
                                stringResource(R.string.browse_schedule_section, title, list.size),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        itemsIndexed(list, key = { _, anime -> "$title-${anime.id}" }) { index, anime ->
                            ScheduleRow(
                                anime,
                                origin = "schedule-season",
                                onClick = { onAnimeClick(anime, "schedule-season") },
                                isLast = index == list.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One schedule entry, laid out as a timeline: the air time on the left, a rail with a dot, then the poster and the
 * title. Reading down the rail gives the day's order at a glance, which a plain poster row does not.
 *
 * The rail is drawn behind the row rather than composed as a Box, so it follows whatever height the text ends up
 * with (large font scales, two-line titles) and still reaches into the gap before the next entry.
 */
@Composable
private fun ScheduleRow(anime: Anime, origin: String, onClick: () -> Unit, isLast: Boolean = false) {
    val time = airTime(anime.nextAirTime)
    val dot = MaterialTheme.colorScheme.tertiary
    val hairline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val gap = 12.dp
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val cx = 50.dp.toPx()
                drawCircle(dot, 4.dp.toPx(), Offset(cx, 13.dp.toPx()))
                if (!isLast) {
                    // Ends inside the next entry, where its dot takes over, so the track reads as one line.
                    drawRect(
                        hairline,
                        topLeft = Offset(cx - 0.75.dp.toPx(), 22.dp.toPx()),
                        size = Size(1.5.dp.toPx(), size.height + gap.toPx() - 22.dp.toPx()),
                    )
                }
            },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.Top,
        ) {
            // Time gutter: fixed width so every rail dot lines up, blank when the API has no air time.
            Text(
                time,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                modifier = Modifier.padding(top = 6.dp).width(44.dp),
            )
            Spacer(Modifier.width(12.dp))
            NetImage(
                anime.poster,
                Modifier
                    .width(62.dp)
                    .aspectRatio(2f / 3f)
                    .sharedKey(sharedPosterKey(anime.id, origin))
                    .clip(RoundedCornerShape(10.dp)),
                // The clickable row merges its texts for TalkBack; an image description would replace them.
                null,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(top = 2.dp)) {
                Text(anime.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val genres = anime.genres.take(3).joinToString(" • ")
                if (genres.isNotBlank()) {
                    Text(
                        genres,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                // Schedule items from Animekompi carry no view count; hide the line instead of showing "0".
                if (anime.views > 0) {
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Visibility,
                            null,
                            Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            compactNumber(LocalContext.current.resources, anime.views),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSkeleton() {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(5) {
            Row {
                SkeletonBox(Modifier.width(76.dp).aspectRatio(2f / 3f), MaterialTheme.shapes.small)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(Modifier.width(60.dp).height(18.dp))
                    SkeletonBox(Modifier.fillMaxWidth().height(16.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.6f).height(12.dp))
                }
            }
        }
    }
}
