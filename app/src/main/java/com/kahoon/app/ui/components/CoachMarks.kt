package com.kahoon.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateBottomPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kahoon.app.KahoonApp
import com.kahoon.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One coach-mark step: the spotlight lands on the control registered under [target].
 * Set [above] when the card should prefer the space above the hole (toolbars, bottom bars).
 */
data class CoachStep(
    val target: String,
    val title: String,
    val text: String,
    val above: Boolean = false,
)

/** Window-space anchors of everything a tour can point at, filled by [coachTarget]. */
class CoachTargets {
    val bounds = mutableStateMapOf<String, Rect>()

    /** Target the running tour is pointing at; that element scrolls itself into view. */
    var active by mutableStateOf<String?>(null)
}

val LocalCoachTargets = androidx.compose.runtime.compositionLocalOf<CoachTargets?> { null }

/** Registers this element as a spotlight target; a no-op when no tour is hosted above it. */
fun Modifier.coachTarget(key: String): Modifier =
    composed {
        val targets = LocalCoachTargets.current
        if (targets == null) {
            this
        } else {
            // Lists bring the target into view before the spotlight lands, so a step never points off-screen.
            val requester = remember { BringIntoViewRequester() }
            LaunchedEffect(targets.active, key) {
                if (targets.active == key) requester.bringIntoView()
            }
            bringIntoViewRequester(requester).onGloballyPositioned { targets.bounds[key] = it.boundsInWindow() }
        }
    }

/** A one-time tour: [pending] until the user finishes or skips it on this install. */
class TourGate(
    val pending: Boolean,
    private val ack: () -> Unit,
) {
    fun dismiss() = ack()
}

@Composable
fun rememberTour(name: String): TourGate {
    val context = LocalContext.current
    val store =
        remember(context) {
            (context.applicationContext as KahoonApp).container.settingsStore
        }
    val scope = rememberCoroutineScope()
    val stored by remember(store, name) {
        store.tourShown(name)
    }.collectAsStateWithLifecycle(initialValue = true)
    var acked by remember(name) { mutableStateOf(false) }
    val pending = !stored && !acked
    return remember(pending) {
        TourGate(pending) {
            acked = true
            scope.launch { store.dismissTour(name) }
        }
    }
}

private val ScrimColor = Color(0xCC02050C)
private val Accent = Color(0xFF7CB2FF)
private val CardFill = Color(0xF2090F1B)
private val CardRim = Color(0x477CB2FF)

/**
 * Variant D coach marks: a cut-out scrim with camera-style corner brackets on the target,
 * plus a compact dark card with a monospace step counter.
 */
@Composable
fun CoachMarks(
    steps: List<CoachStep>,
    targets: CoachTargets,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onStep: (CoachStep) -> Unit = {},
) {
    if (steps.isEmpty()) return
    var index by remember(steps) { mutableIntStateOf(0) }
    var ready by remember(steps) { mutableStateOf(false) }
    LaunchedEffect(steps) {
        delay(450)
        ready = true
    }
    val step = steps[index.coerceIn(0, steps.lastIndex)]
    val anchor = targets.bounds[step.target]
    LaunchedEffect(index, ready) {
        if (ready) targets.active = step.target
    }
    // Lets a lazy page scroll its target into view before the spotlight lands.
    LaunchedEffect(index) {
        onStep(steps[index.coerceIn(0, steps.lastIndex)])
    }
    // A missing anchor means the page has nothing to show (empty list, no next episode); move on.
    LaunchedEffect(step.target, ready) {
        if (ready && targets.bounds[step.target] == null) {
            delay(1_500)
            if (targets.bounds[step.target] == null) {
                if (index >= steps.lastIndex) onDone() else index += 1
            }
        }
    }
    DisposableEffect(Unit) { onDispose { targets.active = null } }
    if (!ready || anchor == null) return

    var origin by remember { mutableStateOf(IntOffset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val pad = with(density) { 7.dp.toPx() }
    val gap = with(density) { 10.dp.roundToPx() }
    val margin = with(density) { 10.dp.roundToPx() }
    val cardWidth = with(density) { 246.dp.roundToPx() }
    // The floating nav bar sits on top of the page, so both the cut-out and the card stop above it.
    val reservedBottom =
        maxOf(
            LocalNavBarPadding.current,
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        )
    val reservedPx = with(density) { reservedBottom.roundToPx() }
    val hole =
        Rect(
            anchor.left - origin.x - pad,
            anchor.top - origin.y - pad,
            anchor.right - origin.x + pad,
            (anchor.bottom - origin.y + pad).coerceAtMost((boxSize.height - reservedPx).coerceAtLeast(margin + pad)),
        )

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                val pos = it.positionInWindow()
                origin = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                boxSize = it.size
            }
            // Swallows taps so the page under the scrim never reacts to a stray touch.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Canvas(Modifier.fillMaxSize()) { drawSpotlight(hole) }
        val cardHeight = if (cardSize.height > 0) cardSize.height else with(density) { 150.dp.roundToPx() }
        var x = hole.center.x - cardWidth / 2f
        val maxX = (boxSize.width - cardWidth - margin).coerceAtLeast(margin)
        x = x.coerceIn(margin.toFloat(), maxX.toFloat())
        val usableBottom = (boxSize.height - reservedPx).coerceAtLeast(margin)
        var y = hole.bottom + gap
        val fitsBelow = y + cardHeight <= usableBottom - margin
        if (step.above || !fitsBelow) y = hole.top - gap - cardHeight
        y =
            y.coerceIn(
                margin.toFloat(),
                (usableBottom - cardHeight - margin).coerceAtLeast(margin).toFloat(),
            )

        CoachCard(
            step = step,
            number = index + 1,
            count = steps.size,
            onNext = {
                if (index >= steps.lastIndex) onDone() else index += 1
            },
            onSkip = onDone,
            modifier =
                Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .width(246.dp)
                    .onSizeChanged { cardSize = it },
        )
    }
}

private fun DrawScope.drawSpotlight(hole: Rect) {
    val width = size.width
    val height = size.height
    drawRect(ScrimColor, Offset.Zero, Size(width, hole.top.coerceIn(0f, height)))
    drawRect(ScrimColor, Offset(0f, hole.bottom.coerceIn(0f, height)), Size(width, (height - hole.bottom).coerceAtLeast(0f)))
    drawRect(ScrimColor, Offset(0f, hole.top), Size(hole.left.coerceIn(0f, width), (hole.bottom - hole.top).coerceAtLeast(0f)))
    drawRect(ScrimColor, Offset(hole.right, hole.top), Size((width - hole.right).coerceAtLeast(0f), (hole.bottom - hole.top).coerceAtLeast(0f)))

    val corner = 15.dp.toPx()
    val stroke = 2.5.dp.toPx()

    fun line(
        a: Offset,
        b: Offset,
    ) = drawLine(Accent, a, b, stroke, StrokeCap.Round)
    line(Offset(hole.left, hole.top), Offset(hole.left + corner, hole.top))
    line(Offset(hole.left, hole.top), Offset(hole.left, hole.top + corner))
    line(Offset(hole.right, hole.top), Offset(hole.right - corner, hole.top))
    line(Offset(hole.right, hole.top), Offset(hole.right, hole.top + corner))
    line(Offset(hole.left, hole.bottom), Offset(hole.left + corner, hole.bottom))
    line(Offset(hole.left, hole.bottom), Offset(hole.left, hole.bottom - corner))
    line(Offset(hole.right, hole.bottom), Offset(hole.right - corner, hole.bottom))
    line(Offset(hole.right, hole.bottom), Offset(hole.right, hole.bottom - corner))
}

@Composable
private fun CoachCard(
    step: CoachStep,
    number: Int,
    count: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .background(CardFill, shape)
            .border(1.dp, CardRim, shape),
    ) {
        Spacer(Modifier.fillMaxWidth().height(2.dp).background(Accent))
        Column(Modifier.padding(start = 13.dp, end = 13.dp, top = 10.dp, bottom = 11.dp)) {
            Text(
                stringResource(R.string.tour_step_label, number, count),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Accent,
            )
            Text(
                step.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF4F7FF),
                modifier = Modifier.padding(top = 5.dp),
            )
            Text(
                step.text,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9FB0CE),
                modifier = Modifier.padding(top = 3.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(count) { i ->
                    Box(
                        Modifier
                            .padding(end = 3.dp)
                            .width(if (i == number - 1) 14.dp else 5.dp)
                            .height(5.dp)
                            .background(
                                if (i == number - 1) Accent else Color(0x3DFFFFFF),
                                RoundedCornerShape(1.dp),
                            ),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(Modifier.weight(1f))
                Text(
                    stringResource(R.string.tour_skip),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9FB0CE),
                    modifier =
                        Modifier
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                )
                Text(
                    stringResource(if (number >= count) R.string.tour_done else R.string.tour_next),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCFE1FF),
                    modifier =
                        Modifier
                            .semantics { role = Role.Button }
                            .background(Color(0x244C8DFF), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0x8C7CB2FF), RoundedCornerShape(6.dp))
                            .clickable(onClick = onNext)
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                )
            }
        }
    }
}
