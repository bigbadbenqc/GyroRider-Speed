package com.unihorn.speed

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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.sin

/** Mégaphone du gros bouton (trait, comme la version web). */
@Composable
fun MegaphoneIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(3f * k, 11f * k)
            lineTo(21f * k, 6f * k)
            lineTo(21f * k, 18f * k)
            lineTo(3f * k, 13f * k)
            close()
        }
        val handle = Path().apply {
            moveTo(11.6f * k, 16.8f * k)
            cubicTo(12.4f * k, 20.4f * k, 6.8f * k, 21f * k, 5.8f * k, 15.2f * k)
        }
        drawPath(body, color = color, style = stroke)
        drawPath(handle, color = color, style = stroke)
    }
}

/** Engrenage des réglages (trait, sans texte). */
@Composable
fun GearIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 1.8f * k, cap = StrokeCap.Round)
        val center = Offset(12f * k, 12f * k)
        drawCircle(color = color, radius = 7f * k, center = center, style = stroke)
        drawCircle(color = color, radius = 3f * k, center = center, style = stroke)
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val from = Offset(
                12f * k + (7f * k * cos(a)).toFloat(),
                12f * k + (7f * k * sin(a)).toFloat()
            )
            val to = Offset(
                12f * k + (10f * k * cos(a)).toFloat(),
                12f * k + (10f * k * sin(a)).toFloat()
            )
            drawLine(color = color, start = from, end = to, strokeWidth = 1.8f * k, cap = StrokeCap.Round)
        }
    }
}

/** Cadenas du bouton verrouillé (trait). */
@Composable
fun LockIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(5f * k, 11f * k),
            size = Size(14f * k, 10f * k),
            cornerRadius = CornerRadius(2f * k),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(8f * k, 11f * k)
            lineTo(8f * k, 7f * k)
            cubicTo(8f * k, 4.8f * k, 9.8f * k, 3.5f * k, 12f * k, 3.5f * k)
            cubicTo(14.2f * k, 3.5f * k, 16f * k, 4.8f * k, 16f * k, 7f * k)
            lineTo(16f * k, 11f * k)
        }
        drawPath(shackle, color = color, style = stroke)
    }
}

/**
 * Pictogrammes des étapes et des cartes d'information (même famille de traits que la version web).
 * 1 téléphone, 2 haut-parleur, 3 ondes Bluetooth, 4 batterie, 5 bouclier, 6 étincelles, 7 touche.
 */
@Composable
fun Pictogram(kind: Int, size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 1.9f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            1 -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(7f * k, 3f * k),
                    size = Size(10f * k, 18f * k),
                    cornerRadius = CornerRadius(2.5f * k),
                    style = stroke
                )
                drawCircle(color = color, radius = 0.9f * k, center = Offset(12f * k, 17.5f * k))
            }
            2 -> {
                val speaker = Path().apply {
                    moveTo(4f * k, 9f * k)
                    lineTo(7.5f * k, 9f * k)
                    lineTo(12.5f * k, 5f * k)
                    lineTo(12.5f * k, 19f * k)
                    lineTo(7.5f * k, 15f * k)
                    lineTo(4f * k, 15f * k)
                    close()
                }
                val wave = Path().apply {
                    moveTo(16f * k, 9f * k)
                    cubicTo(17.6f * k, 10.2f * k, 17.6f * k, 13.8f * k, 16f * k, 15f * k)
                }
                drawPath(speaker, color = color, style = stroke)
                drawPath(wave, color = color, style = stroke)
            }
            3 -> {
                drawCircle(color = color, radius = 1.6f * k, center = Offset(12f * k, 12f * k))
                listOf(
                    Path().apply {
                        moveTo(8.5f * k, 8.5f * k)
                        cubicTo(6.7f * k, 10.3f * k, 6.7f * k, 13.7f * k, 8.5f * k, 15.5f * k)
                    },
                    Path().apply {
                        moveTo(15.5f * k, 8.5f * k)
                        cubicTo(17.3f * k, 10.3f * k, 17.3f * k, 13.7f * k, 15.5f * k, 15.5f * k)
                    },
                    Path().apply {
                        moveTo(5.6f * k, 5.6f * k)
                        cubicTo(2.4f * k, 8.8f * k, 2.4f * k, 15.2f * k, 5.6f * k, 18.4f * k)
                    },
                    Path().apply {
                        moveTo(18.4f * k, 5.6f * k)
                        cubicTo(21.6f * k, 8.8f * k, 21.6f * k, 15.2f * k, 18.4f * k, 18.4f * k)
                    },
                ).forEach { drawPath(it, color = color, style = stroke) }
            }
            4 -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(3f * k, 7f * k),
                    size = Size(16f * k, 10f * k),
                    cornerRadius = CornerRadius(2f * k),
                    style = stroke
                )
                drawLine(color = color, start = Offset(21f * k, 10.5f * k), end = Offset(21f * k, 13.5f * k), strokeWidth = 1.9f * k, cap = StrokeCap.Round)
                val bolt = Path().apply {
                    moveTo(12.5f * k, 9f * k)
                    lineTo(10.5f * k, 12.5f * k)
                    lineTo(13.5f * k, 12.5f * k)
                    lineTo(11.5f * k, 16f * k)
                }
                drawPath(bolt, color = color, style = stroke)
            }
            5 -> {
                val shield = Path().apply {
                    moveTo(12f * k, 3f * k)
                    lineTo(19f * k, 6f * k)
                    lineTo(19f * k, 11f * k)
                    cubicTo(19f * k, 15.5f * k, 16f * k, 19f * k, 12f * k, 21f * k)
                    cubicTo(8f * k, 19f * k, 5f * k, 15.5f * k, 5f * k, 11f * k)
                    lineTo(5f * k, 6f * k)
                    close()
                }
                drawPath(shield, color = color, style = stroke)
                drawLine(color = color, start = Offset(12f * k, 8f * k), end = Offset(12f * k, 12.5f * k), strokeWidth = 1.9f * k, cap = StrokeCap.Round)
                drawCircle(color = color, radius = 0.9f * k, center = Offset(12f * k, 15.5f * k))
            }
            6 -> {
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    drawLine(
                        color = color,
                        start = Offset(12f * k + (5f * k * cos(a)).toFloat(), 12f * k + (5f * k * sin(a)).toFloat()),
                        end = Offset(12f * k + (9f * k * cos(a)).toFloat(), 12f * k + (9f * k * sin(a)).toFloat()),
                        strokeWidth = 1.9f * k,
                        cap = StrokeCap.Round
                    )
                }
            }
            8 -> {
                drawCircle(color = color, radius = 9f * k, center = Offset(12f * k, 12f * k), style = stroke)
                drawCircle(color = color, radius = 1.2f * k, center = Offset(12f * k, 7.8f * k))
                drawLine(color = color, start = Offset(12f * k, 11f * k), end = Offset(12f * k, 16.6f * k), strokeWidth = 1.9f * k, cap = StrokeCap.Round)
            }
            else -> {
                drawCircle(color = color, radius = 8f * k, center = Offset(12f * k, 12f * k), style = stroke)
                drawCircle(color = color, radius = 3f * k, center = Offset(12f * k, 12f * k))
            }
        }
    }
}
