package com.kahoon.app.ui.glass

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberCanvasBackdrop
import com.kahoon.app.util.loadBitmap
import kotlin.math.roundToInt

/**
 * A [Backdrop] painted from a remote artwork URL. Lets glass chips inside a scrolling list sample
 * the page's artwork without recording the list layer they live in (which would self-sample).
 */
@Composable
fun rememberImageBackdrop(
    url: String,
    maxPx: Int = 160,
): Backdrop? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, url, maxPx) {
        value = loadBitmap(context.applicationContext, url, maxPx)
    }
    val draw: DrawScope.() -> Unit =
        remember(bitmap) {
            draw@{
                val image = bitmap ?: return@draw
                if (image.isRecycled || size.width <= 0f || size.height <= 0f) return@draw
                drawImage(
                    image = image.asImageBitmap(),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
    val backdrop = rememberCanvasBackdrop(draw)
    return backdrop.takeIf { bitmap != null }
}
