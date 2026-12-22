package com.kahoon.app.data

import androidx.annotation.StringRes
import com.kahoon.app.R

/** [apiType] is the API's `type` value; null means no type filter. */
enum class TypeFilter(
    @StringRes val label: Int,
    val apiType: String?,
) {
    ALL(R.string.browse_all, null),
    SERIES(R.string.browse_type_series, "SERIES"),
    MOVIE(R.string.browse_type_movie, "MOVIE"),
    LIVE_ACTION(R.string.browse_type_live_action, "LIVE ACTION"),
    ONA(R.string.browse_type_ona, "ONA"),
    OVA(R.string.browse_type_ova, "OVA"),
    SPECIAL(R.string.browse_type_special, "SPECIAL"),
    ;

    fun matches(type: String): Boolean = apiType == null || type.trim().replace('-', ' ').equals(apiType, ignoreCase = true)
}
