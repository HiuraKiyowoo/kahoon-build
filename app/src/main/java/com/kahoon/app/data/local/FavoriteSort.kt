package com.kahoon.app.data.local

import androidx.annotation.StringRes
import com.kahoon.app.R

/** Koleksi → Favorit order; stored by name in [SettingsStore.favoriteSort]. */
enum class FavoriteSort(
    @StringRes val label: Int,
) {
    ADDED(R.string.library_sort_added),
    LAST_WATCHED(R.string.library_sort_last_watched),
    TITLE(R.string.library_sort_title),
}
