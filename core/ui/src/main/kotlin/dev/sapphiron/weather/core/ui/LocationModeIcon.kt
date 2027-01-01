package dev.sapphiron.weather.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun LocationModeIcon(
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minSide = minOf(w, h)
        val strokeWidth = 1.8.dp.toPx()
        if (isCurrent) {
            val center = Offset(w / 2f, h / 2f)
            drawCircle(
                color = tint,
                radius = minSide * 0.27f,
                center = center,
                style = Stroke(width = strokeWidth),
            )
            drawCircle(
                color = tint,
                radius = minSide * 0.085f,
                center = center,
            )
            val inner = minSide * 0.36f
            val outer = minSide * 0.47f
            drawLine(
                color = tint,
                start = Offset(w / 2f, h / 2f - inner),
                end = Offset(w / 2f, h / 2f - outer),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = Offset(w / 2f, h / 2f + inner),
                end = Offset(w / 2f, h / 2f + outer),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = Offset(w / 2f - inner, h / 2f),
                end = Offset(w / 2f - outer, h / 2f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = Offset(w / 2f + inner, h / 2f),
                end = Offset(w / 2f + outer, h / 2f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        } else {
            val cx = w / 2f
            val cy = h * 0.37f
            val radius = w * 0.27f
            val pin =
                Path().apply {
                    fillType = PathFillType.EvenOdd
                    moveTo(cx, h * 0.93f)
                    cubicTo(
                        cx - radius * 1.15f,
                        cy + radius * 0.85f,
                        cx - radius,
                        cy + radius * 0.15f,
                        cx - radius,
                        cy,
                    )
                    cubicTo(
                        cx - radius,
                        cy - radius * 1.25f,
                        cx + radius,
                        cy - radius * 1.25f,
                        cx + radius,
                        cy,
                    )
                    cubicTo(
                        cx + radius,
                        cy + radius * 0.15f,
                        cx + radius * 1.15f,
                        cy + radius * 0.85f,
                        cx,
                        h * 0.93f,
                    )
                    close()
                    addOval(
                        Rect(
                            left = cx - radius * 0.4f,
                            top = cy - radius * 0.4f,
                            right = cx + radius * 0.4f,
                            bottom = cy + radius * 0.4f,
                        ),
                    )
                }
            drawPath(path = pin, color = tint)
        }
    }
}
