package com.kahoon.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Menyembunyikan bilah bawah selama layar overlay (detail/pemutar sumber) terbuka. */
internal object NavChrome {
    var hidden by mutableStateOf(false)
}

@Suppress("FunctionNaming")
@Composable
internal fun HideNavChrome(enabled: Boolean) {
    DisposableEffect(enabled) {
        if (enabled) NavChrome.hidden = true
        onDispose {
            if (enabled) NavChrome.hidden = false
        }
    }
}
