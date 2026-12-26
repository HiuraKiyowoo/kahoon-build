package com.kahoon.app.ui.novel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kahoon.app.R
import com.kahoon.app.ui.components.LocalNavBarPadding
import com.kahoon.app.ui.home.HeroPager
import com.kahoon.app.ui.home.HomeTopBar
import com.kahoon.app.ui.home.heroBleedHeightDp

/** Beranda category "Novel": same shell as the anime home (hero, quick summary, shelves), novel feed. */
@Composable
fun NovelHomeScreen(
    state: NovelHomeState,
    onNovelClick: (slug: String) -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
    onToggleBookmark: (slug: String) -> Unit,
    onRefresh: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    listState: LazyListState,
    categoryLabel: String? = null,
    onCategoryClick: () -> Unit = {},
) {
    val density = LocalDensity.current
    val solidThresholdPx = with(density) {
        (heroBleedHeightDp(density.fontScale, LocalConfiguration.current.screenHeightDp) * 0.55f).dp.toPx()
    }
    val solid by remember(solidThresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > solidThresholdPx }
    }
    val favoriteIds = remember(state.bookmarks) { state.bookmarks.map { "nv:$it" }.toSet() }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp + LocalNavBarPadding.current),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "novelHero") {
                    val heroItems = remember(state.heroNovels) { state.heroNovels.map { it.toPosterAnime() } }
                    if (heroItems.isNotEmpty()) {
                        HeroPager(
                            items = heroItems,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { onToggleBookmark(novelSlugOf(it.id)) },
                            onOpen = { onNovelClick(novelSlugOf(it.id)) },
                            actionLabel = stringResource(R.string.novel_read_start),
                            reading = true,
                        )
                    } else {
                        Spacer(Modifier.statusBarsPadding().height(72.dp))
                    }
                }

                item(key = "novelQuick") {
                    NovelQuickRow(state, onNovelClick, onRead)
                }

                if (state.updateCount > 0) {
                    item(key = "novelUpdates") {
                        Row(
                            Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                            Spacer(Modifier.width(9.dp))
                            Text(
                                "${state.updateCount} bab baru dari koleksimu sejak kunjungan terakhir",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                novelHomeItems(state, onNovelClick, onRead, onRefresh)
            }
        }

        HomeTopBar(
            solid = solid,
            syncing = state.refreshing,
            onSearch = onSearch,
            onSettings = onSettings,
            overImage = true,
            categoryLabel = categoryLabel,
            onCategoryClick = onCategoryClick,
        )
    }
}

@Composable
private fun NovelQuickRow(
    state: NovelHomeState,
    onNovelClick: (slug: String) -> Unit,
    onRead: (slug: String, chapterSlug: String) -> Unit,
) {
    val continueEntry = state.continueItems.firstOrNull()
    val fallback = state.heroNovels.firstOrNull()
    val rilis = state.rilisTerbaru
    if (continueEntry == null && fallback == null && rilis.isEmpty()) return
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        // Left: continue reading (or start the hero novel).
        Box(
            Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .clickable {
                    if (continueEntry != null) {
                        val (novel, progress) = continueEntry
                        if (progress.chapterSlug.isNotBlank()) onRead(novel.slug, progress.chapterSlug)
                        else onNovelClick(novel.slug)
                    } else if (fallback != null) {
                        onNovelClick(fallback.slug)
                    }
                },
        ) {
            val novel = continueEntry?.first ?: fallback
            if (novel != null) {
                AsyncImage(novel.coverUrl, null, Modifier.width(58.dp).height(76.dp), contentScale = ContentScale.Crop)
                Box(
                    Modifier.width(74.dp).height(76.dp).background(
                        Brush.horizontalGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color.Transparent,
                                MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        ),
                    ),
                )
                Column(Modifier.padding(start = 62.dp, end = 10.dp, top = 12.dp)) {
                    Text(
                        if (continueEntry != null) "LANJUT · ${continueEntry.second.chapterLabel}" else "MULAI BACA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        novel.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                    Text(
                        continueEntry?.second?.chapterLabel ?: novel.latestChapter?.chapterNumber.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // Right: releases in the current "Rilis Terbaru" window.
        val rilisTotal = rilis.sumOf { it.second }
        Box(
            Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .clickable { rilis.firstOrNull()?.let { onNovelClick(it.first.novelSlug) } },
        ) {
            val first = rilis.firstOrNull()?.first
            if (first != null) {
                AsyncImage(first.coverUrl, null, Modifier.width(58.dp).height(76.dp), contentScale = ContentScale.Crop)
                Box(
                    Modifier.width(74.dp).height(76.dp).background(
                        Brush.horizontalGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color.Transparent,
                                MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        ),
                    ),
                )
            }
            Column(Modifier.padding(start = 62.dp, end = 10.dp, top = 12.dp)) {
                Text(
                    "RILIS TERBARU",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Text(
                    "$rilisTotal Bab Baru",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 3.dp),
                )
                Text(
                    rilis.firstOrNull()?.let { "${it.first.novelTitle} +${rilis.size - 1} lainnya" }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
