package com.kahoon.app.ui.glass

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.media3.ui.PlayerView
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.LayerBackdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.layerBackdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberCanvasBackdrop
import com.kahoon.app.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.kahoon.app.ui.glass.backdrop.isRenderEffectSupported
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private const val VIDEO_FRAME_REFRESH_MS = 450L

/**
 * A private captured-frame backdrop for video controls. A SurfaceView is composited by SurfaceFlinger,
 * so it never appears in a normal Compose layer recording; [VideoFrameBackdropLayer] draws a hidden
 * copy of the latest [PixelCopy] frame in a layer the glass chips can sample.
 */
@Stable
class VideoFrameBackdropState internal constructor(
    internal val backdrop: LayerBackdrop,
) {
    internal var bitmap: Bitmap? = null
    internal var surfaceRect: Rect = Rect(0, 0, 0, 0)
    internal var pending = false
    internal var disposed = false
    var frameVersion by mutableIntStateOf(0)
        private set
    var hasFrame by mutableStateOf(false)
        private set

    internal fun markFrame(rect: Rect) {
        surfaceRect = rect
        frameVersion++
        hasFrame = true
    }

    internal fun release() {
        disposed = true
        if (!pending) {
            bitmap?.recycle()
            bitmap = null
        }
    }
}

@Composable
fun rememberPlayerFrameBackdrop(
    playerView: PlayerView?,
    active: Boolean,
): VideoFrameBackdropState {
    val backdrop = rememberLayerBackdrop()
    val state = remember(backdrop) { VideoFrameBackdropState(backdrop) }
    val surface = playerView?.videoSurfaceView as? SurfaceView
    val handler = remember { Handler(Looper.getMainLooper()) }

    LaunchedEffect(surface, playerView, active) {
        if (surface == null || !isRenderEffectSupported()) return@LaunchedEffect
        if (!active && state.hasFrame) return@LaunchedEffect
        while (isActive) {
            captureFrame(surface, playerView, state, handler)
            if (!active && state.hasFrame) break
            delay(VIDEO_FRAME_REFRESH_MS)
        }
    }
    DisposableEffect(state) {
        onDispose { state.release() }
    }
    return state
}

private suspend fun captureFrame(
    surface: SurfaceView,
    host: View?,
    state: VideoFrameBackdropState,
    handler: Handler,
) {
    val width = surface.width
    val height = surface.height
    if (width <= 0 || height <= 0) return
    val old = state.bitmap
    val target =
        if (old != null && !old.isRecycled && old.width == width && old.height == height) {
            old
        } else {
            old?.recycle()
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { state.bitmap = it }
        }
    if (state.disposed) return
    state.pending = true
    val result =
        suspendCancellableCoroutine<Int> { continuation ->
            try {
                PixelCopy.request(
                    surface,
                    target,
                    { code ->
                        state.pending = false
                        if (state.disposed) state.release()
                        if (continuation.isActive) continuation.resume(code)
                    },
                    handler,
                )
            } catch (_: Throwable) {
                state.pending = false
                if (continuation.isActive) continuation.resume(PixelCopy.ERROR_UNKNOWN)
            }
        }
    if (result != PixelCopy.SUCCESS || state.disposed || target.isRecycled) return
    val surfaceLocation = IntArray(2)
    val hostLocation = IntArray(2)
    surface.getLocationInWindow(surfaceLocation)
    (host ?: surface).getLocationInWindow(hostLocation)
    val left = surfaceLocation[0] - hostLocation[0]
    val top = surfaceLocation[1] - hostLocation[1]
    state.markFrame(Rect(left, top, left + width, top + height))
}

@Composable
fun VideoFrameBackdropLayer(
    state: VideoFrameBackdropState,
    modifier: Modifier = Modifier,
) {
    Box(modifier.alpha(0f).layerBackdrop(state.backdrop)) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                val version = state.frameVersion
                val bitmap = state.bitmap ?: return@drawBehind
                if (version < 0 || bitmap.isRecycled) return@drawBehind
                val rect = state.surfaceRect
                val dstOffset = IntOffset(rect.left, rect.top)
                val dstSize = IntSize(rect.width(), rect.height())
                if (dstSize.width <= 0 || dstSize.height <= 0) return@drawBehind
                drawImage(
                    image = bitmap.asImageBitmap(),
                    dstOffset = dstOffset,
                    dstSize = dstSize,
                    filterQuality = FilterQuality.Low,
                )
            },
        )
    }
}

/**
 * A [Backdrop] that paints the latest captured video frame across the sampler's bounds. Used by
 * glass surfaces outside the video's own recording layer (the episode panel below the player).
 */
@Composable
fun rememberVideoFrameCanvasBackdrop(state: VideoFrameBackdropState?): Backdrop? {
    val draw: DrawScope.() -> Unit =
        remember(state) {
            draw@{
                val frame = state ?: return@draw
                val version = frame.frameVersion
                if (version < 0) return@draw
                val bitmap = frame.bitmap ?: return@draw
                if (bitmap.isRecycled || size.width <= 0f || size.height <= 0f) return@draw
                drawImage(
                    image = bitmap.asImageBitmap(),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
    val backdrop = rememberCanvasBackdrop(draw)
    return backdrop.takeIf { state?.hasFrame == true }
}
