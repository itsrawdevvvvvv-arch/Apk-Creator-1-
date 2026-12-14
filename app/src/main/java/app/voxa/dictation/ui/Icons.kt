package app.voxa.dictation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Small hand-drawn icons, so the app carries no icon dependency. */
@Composable
fun NavIcon(kind: String, tint: Color, dim: Int = 22) {
    Canvas(Modifier.size(dim.dp)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.1f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        when (kind) {
            "home" -> {
                val roof = Path().apply {
                    moveTo(w * 0.14f, h * 0.47f)
                    lineTo(w * 0.5f, h * 0.17f)
                    lineTo(w * 0.86f, h * 0.47f)
                }
                drawPath(roof, tint, style = stroke)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.45f),
                    size = Size(w * 0.52f, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.1f),
                    style = stroke
                )
            }
            "files" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.13f),
                    size = Size(w * 0.64f, h * 0.74f),
                    cornerRadius = CornerRadius(w * 0.16f),
                    style = stroke
                )
                val play = Path().apply {
                    moveTo(w * 0.44f, h * 0.36f)
                    lineTo(w * 0.66f, h * 0.5f)
                    lineTo(w * 0.44f, h * 0.64f)
                    close()
                }
                drawPath(play, tint)
            }
            "history" -> {
                drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(
                    tint, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.31f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
                drawLine(
                    tint, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.66f, h * 0.58f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
            }
            "words" -> {
                drawLine(
                    tint, Offset(w * 0.2f, h * 0.3f), Offset(w * 0.8f, h * 0.3f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
                drawLine(
                    tint, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.68f, h * 0.5f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
                drawLine(
                    tint, Offset(w * 0.2f, h * 0.7f), Offset(w * 0.54f, h * 0.7f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
            }
            else -> {
                drawLine(
                    tint, Offset(w * 0.16f, h * 0.34f), Offset(w * 0.84f, h * 0.34f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.62f, h * 0.34f))
                drawLine(
                    tint, Offset(w * 0.16f, h * 0.66f), Offset(w * 0.84f, h * 0.66f),
                    strokeWidth = sw, cap = StrokeCap.Round
                )
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.38f, h * 0.66f))
            }
        }
    }
}

@Composable
fun TickIcon(tint: Color, dim: Dp = 16.dp) {
    Canvas(Modifier.size(dim)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.16f
        val p = Path().apply {
            moveTo(w * 0.18f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(p, tint, style = Stroke(width = sw, cap = StrokeCap.Round))
    }
}

@Composable
fun CopyIcon(tint: Color, dim: Dp = 16.dp) {
    Canvas(Modifier.size(dim)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.52f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = stroke
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.36f),
            size = Size(w * 0.52f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = stroke
        )
    }
}
