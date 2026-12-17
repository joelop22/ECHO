package com.opentune.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Thin ECHO rail with a full touch target, keyboard and accessibility actions. */
@Composable
internal fun EchoSlider(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0) {
    val change by rememberUpdatedState(onValueChange)
    val ink = MaterialTheme.colorScheme.primary
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(.0001f)
    fun quantize(raw: Float): Float {
        val fraction = ((raw - valueRange.start) / span).coerceIn(0f, 1f)
        val snapped = if (steps > 0) (fraction * (steps + 1)).roundToInt().toFloat() / (steps + 1) else fraction
        return valueRange.start + snapped * span
    }
    Canvas(modifier.fillMaxWidth().height(44.dp)
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange), valueRange, steps)
            setProgress { change(quantize(it)); true } }
        .onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) false else when (event.key) {
                Key.DirectionLeft -> { change(quantize(value - span / if (steps > 0) steps + 1 else 20)); true }
                Key.DirectionRight -> { change(quantize(value + span / if (steps > 0) steps + 1 else 20)); true }
                else -> false
            }
        }.focusable()
        .pointerInput(valueRange, steps) { detectTapGestures { point ->
            val edge = 6.dp.toPx()
            change(quantize(valueRange.start + ((point.x - edge) / (size.width - edge * 2).coerceAtLeast(1f)) * span))
        } }
        .pointerInput(valueRange, steps) { detectHorizontalDragGestures { event, _ ->
            event.consume()
            val edge = 6.dp.toPx()
            change(quantize(valueRange.start + ((event.position.x - edge) / (size.width - edge * 2).coerceAtLeast(1f)) * span))
        } }) {
        val edge = 6.dp.toPx()
        val start = Offset(edge, size.height / 2)
        val end = Offset((size.width - edge).coerceAtLeast(edge), start.y)
        val at = Offset(start.x + (end.x - start.x) * ((value - valueRange.start) / span).coerceIn(0f, 1f), start.y)
        drawLine(ink.copy(alpha = .18f), start, end, 3.dp.toPx(), StrokeCap.Round)
        drawLine(ink.copy(alpha = .8f), start, at, 3.dp.toPx(), StrokeCap.Round)
        drawCircle(ink, 5.dp.toPx(), at)
    }
}
