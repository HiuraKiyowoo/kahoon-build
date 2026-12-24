package com.kahoon.app.ui.components

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kahoon.app.ui.glass.GlassSpec
import com.kahoon.app.ui.glass.backdrop.Backdrop
import com.kahoon.app.ui.glass.backdrop.drawBackdrop
import com.kahoon.app.ui.glass.backdrop.effects.blur
import com.kahoon.app.ui.glass.backdrop.effects.colorControls
import com.kahoon.app.ui.glass.backdrop.effects.lens
import com.kahoon.app.ui.glass.backdrop.highlight.Highlight
import com.kahoon.app.ui.glass.backdrop.highlight.HighlightStyle
import com.kahoon.app.ui.glass.backdrop.isRenderEffectSupported
import com.kahoon.app.ui.glass.backdrop.shadow.Shadow
import com.kahoon.app.ui.glass.outerDarkRim
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/** Height of the bottom bar floating over tab content; tab lists add it to their bottom padding. */
val LocalNavBarPadding = compositionLocalOf<Dp> { 0.dp }

/** Frosted glass for bars over scrolling content: blur on API 31+, a translucent scrim below that. */
@Composable
fun frostedStyle(): HazeStyle {
    val bg = MaterialTheme.colorScheme.background
    return HazeStyle(
        backgroundColor = bg,
        tints = listOf(HazeTint(bg.copy(alpha = 0.72f))),
        blurRadius = 24.dp,
        noiseFactor = 0f,
    )
}

/** Caps reading screens at 840dp, centred, so tablets don't stretch lines across the whole width. */
fun Modifier.readableWidth(): Modifier = fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 840.dp)

/** Real blur + rim needs Android 12; older phones keep the flat frosted bar so nothing can break there. */
val supportsGlass: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Frosted chip surface for the detail action row. There is no page texture behind these buttons (they sit
 * on a flat background), so the effect engine would have nothing to refract: this is the honest, cheap
 * material instead — a denser fill with a directional rim and a sheen, no fake lens.
 *
 * The fill used to be so transparent (0.46 → 0.24 of surface) that the chips washed out into the
 * background; it now stays readable in both themes. Works on every API level: nothing here needs
 * RenderEffect, so it is not gated on [supportsGlass].
 *
 * [dark] swaps the theme surface for night glass: video/reader controls always float over media,
 * even when the app itself is in the light theme, so their pills need a dark readable base.
 *
 * When [backdrop] is available on Android 12+, this becomes the same real glass as the nav bar and
 * detail back button: backdrop blur, saturation lift, lens refraction, directional rim and shadow.
 * [blur], [lensHeight] and [lensAmount] let small chips stay subtle instead of turning into a
 * fish-eye. Without a backdrop (legacy API or flat surfaces) the gradient fallback is kept.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RectangleShape,
    tint: Color = Color.Transparent,
    tintStrength: Float = 0.10f,
    dark: Boolean = false,
    backdrop: Backdrop? = null,
    blur: Dp = GlassSpec.SmallBlur,
    lensHeight: Dp = GlassSpec.SmallLensHeight,
    lensAmount: Dp = GlassSpec.SmallLensAmount,
): Modifier {
    val surface = MaterialTheme.colorScheme.surface
    if (backdrop != null && isRenderEffectSupported()) {
        val sample = this
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(saturation = GlassSpec.Saturation)
                    blur(blur.toPx())
                    lens(lensHeight.toPx(), lensAmount.toPx())
                },
                highlight = {
                    Highlight(
                        width = GlassSpec.BarRimWidth,
                        style = HighlightStyle.Default(
                            color = Color.White.copy(alpha = if (dark) 0.42f else GlassSpec.BarRimAlpha),
                            angle = GlassSpec.BarRimAngle,
                        ),
                    )
                },
                shadow = { Shadow.Default },
                onDrawSurface = {
                    if (dark) {
                        drawGlassShape(GlassSpec.BarShadeDark, shape)
                    } else {
                        drawGlassShape(Color.White.copy(alpha = GlassSpec.BarBaseLiftLight), shape)
                    }
                    if (tint.alpha > 0f) {
                        drawGlassShape(tint.copy(alpha = tintStrength.coerceIn(0f, 1f)), shape)
                    }
                },
            )
            .outerDarkRim(
                shape = shape,
                width = GlassSpec.OuterRimWidth,
                alpha = if (dark) GlassSpec.OuterRimAlphaDark else GlassSpec.OuterRimAlphaLight,
                angle = GlassSpec.OuterRimAngle,
            )
        return sample
    }
    val fill = if (dark) {
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.62f),
            0.55f to Color.Black.copy(alpha = 0.48f),
            1f to Color.Black.copy(alpha = 0.56f),
        )
    } else {
        Brush.verticalGradient(
            0f to surface.copy(alpha = 0.82f),
            0.55f to surface.copy(alpha = 0.70f),
            1f to surface.copy(alpha = 0.62f),
        )
    }
    val rim = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.46f else 0.40f),
        0.35f to Color.White.copy(alpha = 0.12f),
        1f to Color.White.copy(alpha = 0.02f),
    )
    val sheenHeight = with(androidx.compose.ui.platform.LocalDensity.current) { 22.dp.toPx() }
    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.14f else 0.10f),
        1f to Color.Transparent,
        startY = 0f,
        endY = sheenHeight,
    )
    return this
        .clip(shape)
        .drawBehind {
            drawRect(fill)
            if (tint.alpha > 0f) drawRect(tint.copy(alpha = tintStrength.coerceIn(0f, 1f)))
        }
        .drawWithContent {
            drawContent()
            val hair = 1.dp.toPx()
            drawLine(rim, Offset(0f, hair / 2f), Offset(size.width, hair / 2f), hair)
            drawRect(rim, style = Stroke(width = hair), alpha = 0.5f)
            drawRect(sheen, size = Size(size.width, sheenHeight))
        }
}

private fun DrawScope.drawGlassShape(brush: Brush, shape: Shape) {
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Generic -> drawPath(outline.path, brush)
        is Outline.Rounded -> drawPath(Path().apply { addRoundRect(outline.roundRect) }, brush)
        else -> drawRect(brush)
    }
}

private fun DrawScope.drawGlassShape(color: Color, shape: Shape) {
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Generic -> drawPath(outline.path, color)
        is Outline.Rounded -> drawPath(Path().apply { addRoundRect(outline.roundRect) }, color)
        else -> drawRect(color)
    }
}
