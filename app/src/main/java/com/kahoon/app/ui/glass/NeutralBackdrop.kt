package com.kahoon.app.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberCanvasBackdrop

/**
 * A neutral [Backdrop] for glass chips that sit in a scrolling page. It paints the page's own flat
 * base colour instead of the poster artwork: sampling the artwork tinted every chip with the cover's
 * palette, so the glass stopped reading as glass and started reading as a coloured pill.
 */
@Composable
fun rememberNeutralGlassBackdrop(dark: Boolean): Backdrop {
    val draw: DrawScope.() -> Unit =
        remember(dark) {
            draw@{
                if (size.width <= 0f || size.height <= 0f) return@draw
                val base = if (dark) Color(0xFF0A1120) else Color(0xFFF2F4F8)
                drawRect(
                    Brush.verticalGradient(
                        0f to base,
                        0.55f to if (dark) Color(0xFF0E1626) else Color(0xFFFAFBFD),
                        1f to base,
                    ),
                )
            }
        }
    return rememberCanvasBackdrop(draw)
}
