package app.mypass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawHexagons(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.16f)
    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val radiusX = tileWidth * 0.5f
        val radiusY = tileWidth * 0.577f
        val path = Path().apply {
            moveTo(centerX, centerY - radiusY)
            lineTo(centerX + radiusX, centerY - radiusY * 0.5f)
            lineTo(centerX + radiusX, centerY + radiusY * 0.5f)
            lineTo(centerX, centerY + radiusY)
            lineTo(centerX - radiusX, centerY + radiusY * 0.5f)
            lineTo(centerX - radiusX, centerY - radiusY * 0.5f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = stroke))
    }
}

internal fun DrawScope.drawChevron(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.2f)
    val color = textureInk(alpha, 0.16f)
    val step = (tileWidth / 2f).coerceAtLeast(1f)

    var row = 0
    var y = -tileHeight
    while (y < size.height + tileHeight) {
        val top = y + tileHeight * 0.20f
        val bottom = y + tileHeight * 0.80f
        val path = Path()
        var x = -tileWidth
        var up = row % 2 == 0
        path.moveTo(x, bottom)
        while (x < size.width + tileWidth) {
            x += step
            path.lineTo(x, if (up) top else bottom)
            up = !up
        }
        drawPath(path, color = color, style = Stroke(width = stroke))
        y += tileHeight
        row += 1
    }
}

internal fun DrawScope.drawScales(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.16f)

    var row = 0
    var y = -tileHeight
    while (y < size.height + tileHeight) {
        val shift = if (row % 2 == 0) 0f else tileWidth / 2f
        var x = -tileWidth + shift
        while (x < size.width + tileWidth) {
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(x, y),
                size = Size(tileWidth, tileHeight),
                style = Stroke(width = stroke),
            )
            x += tileWidth
        }
        y += tileHeight
        row += 1
    }
}

internal fun DrawScope.drawLeaves(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.20f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        rotate(if (row % 2 == 0) -18f else 18f, pivot = Offset(centerX, centerY)) {
            val height = tileHeight * 0.62f
            val top = centerY - height / 2f
            val bottom = centerY + height / 2f
            drawLine(
                color = color,
                start = Offset(centerX, bottom),
                end = Offset(centerX, top),
                strokeWidth = stroke,
            )
            val leafHeight = height * 0.34f
            for (index in 0..2) {
                val leafY = top + height * (0.18f + index * 0.25f)
                val direction = if (index % 2 == 0) 1f else -1f
                val path = Path().apply {
                    moveTo(centerX, leafY)
                    quadraticBezierTo(
                        centerX + direction * tileWidth * 0.22f,
                        leafY - leafHeight * 0.12f,
                        centerX + direction * tileWidth * 0.34f,
                        leafY - leafHeight * 0.48f,
                    )
                    quadraticBezierTo(
                        centerX + direction * tileWidth * 0.12f,
                        leafY - leafHeight * 0.62f,
                        centerX,
                        leafY,
                    )
                }
                drawPath(path, color = color, style = Stroke(width = stroke))
            }
        }
    }
}

internal fun DrawScope.drawFlowers(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.18f)
    val petalRadius = tileWidth * 0.085f
    val ringRadius = tileWidth * 0.20f

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        val baseAngle = if (row % 2 == 0) 0f else (PI / 6.0).toFloat()
        repeat(6) { index ->
            val angle = baseAngle + index * (2.0 * PI / 6.0).toFloat()
            drawCircle(
                color = color,
                radius = petalRadius,
                center = Offset(
                    x = centerX + cos(angle) * ringRadius,
                    y = centerY + sin(angle) * ringRadius,
                ),
                style = Stroke(width = stroke),
            )
        }
        drawCircle(
            color = color,
            radius = petalRadius * 0.45f,
            center = Offset(centerX, centerY),
        )
    }
}

internal fun DrawScope.drawPaws(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val color = textureInk(alpha, 0.18f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        rotate(if (row % 2 == 0) -10f else 10f, pivot = Offset(centerX, centerY)) {
            val padWidth = tileWidth * 0.34f
            val padHeight = tileHeight * 0.25f
            drawOval(
                color = color,
                topLeft = Offset(centerX - padWidth / 2f, centerY + tileHeight * 0.02f),
                size = Size(padWidth, padHeight),
            )
            val toeRadius = tileWidth * 0.075f
            val toeY = centerY - tileHeight * 0.16f
            listOf(-0.32f, -0.11f, 0.11f, 0.32f).forEachIndexed { index, position ->
                drawCircle(
                    color = color,
                    radius = toeRadius,
                    center = Offset(
                        x = centerX + tileWidth * position,
                        y = toeY + if (index == 0 || index == 3) tileHeight * 0.05f else 0f,
                    ),
                )
            }
        }
    }
}

internal fun DrawScope.drawStars(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 0.9f)
    val color = textureInk(alpha, 0.20f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, column ->
        val radius = tileWidth * 0.22f
        if ((row + column) % 3 == 0) {
            drawCircle(
                color = color,
                radius = radius * 0.18f,
                center = Offset(centerX + radius * 0.9f, centerY - radius * 0.8f),
            )
            return@forEachTextureCell
        }

        val path = Path().apply {
            moveTo(centerX, centerY - radius)
            quadraticBezierTo(centerX, centerY, centerX + radius, centerY)
            quadraticBezierTo(centerX, centerY, centerX, centerY + radius)
            quadraticBezierTo(centerX, centerY, centerX - radius, centerY)
            quadraticBezierTo(centerX, centerY, centerX, centerY - radius)
        }
        drawPath(path, color = color, style = Stroke(width = stroke))
    }
}

internal fun DrawScope.drawMoons(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val color = textureInk(alpha, 0.16f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        val radius = tileWidth * 0.26f
        val outer = Rect(
            left = centerX - radius,
            top = centerY - radius,
            right = centerX + radius,
            bottom = centerY + radius,
        )
        val innerRadius = radius * 0.86f
        val innerCenterX = centerX + radius * 0.42f
        val innerCenterY = centerY - radius * 0.10f
        val inner = Rect(
            left = innerCenterX - innerRadius,
            top = innerCenterY - innerRadius,
            right = innerCenterX + innerRadius,
            bottom = innerCenterY + innerRadius,
        )
        val path = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(outer)
            addOval(inner)
        }
        drawPath(path, color = color, style = Fill)
        if (row % 2 == 0) {
            drawCircle(
                color = color,
                radius = radius * 0.12f,
                center = Offset(centerX + radius * 0.55f, centerY + radius * 0.62f),
            )
        }
    }
}

internal fun DrawScope.drawClouds(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.1f)
    val color = textureInk(alpha, 0.17f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val width = tileWidth * 0.66f
        val height = tileHeight * 0.42f
        val left = centerX - width / 2f
        val right = centerX + width / 2f
        val bottom = centerY + height * 0.35f
        val path = Path().apply {
            moveTo(left, bottom)
            cubicTo(
                left - width * 0.12f,
                centerY - height * 0.15f,
                left + width * 0.10f,
                centerY - height * 0.55f,
                centerX - width * 0.16f,
                centerY - height * 0.42f,
            )
            cubicTo(
                centerX - width * 0.12f,
                centerY - height * 0.85f,
                centerX + width * 0.20f,
                centerY - height * 0.85f,
                centerX + width * 0.22f,
                centerY - height * 0.38f,
            )
            cubicTo(
                right + width * 0.08f,
                centerY - height * 0.50f,
                right + width * 0.16f,
                centerY + height * 0.05f,
                right,
                bottom,
            )
            close()
        }
        drawPath(path, color = color, style = Stroke(width = stroke))
    }
}

internal fun DrawScope.drawCoffee(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.18f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        rotate(if (row % 2 == 0) -4f else 4f, pivot = Offset(centerX, centerY)) {
            val cupWidth = tileWidth * 0.40f
            val cupHeight = tileHeight * 0.34f
            val cupLeft = centerX - cupWidth * 0.54f
            val cupTop = centerY - cupHeight * 0.12f
            drawRoundRect(
                color = color,
                topLeft = Offset(cupLeft, cupTop),
                size = Size(cupWidth, cupHeight),
                cornerRadius = CornerRadius(cupHeight * 0.18f),
                style = Stroke(width = stroke),
            )
            drawArc(
                color = color,
                startAngle = -75f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cupLeft + cupWidth * 0.90f, cupTop + cupHeight * 0.18f),
                size = Size(cupHeight * 0.48f, cupHeight * 0.48f),
                style = Stroke(width = stroke),
            )
            val steam = Path().apply {
                moveTo(centerX - cupWidth * 0.20f, cupTop - cupHeight * 0.20f)
                quadraticBezierTo(
                    centerX - cupWidth * 0.32f,
                    cupTop - cupHeight * 0.52f,
                    centerX - cupWidth * 0.12f,
                    cupTop - cupHeight * 0.72f,
                )
            }
            drawPath(steam, color = color, style = Stroke(width = stroke))
            drawLine(
                color = color,
                start = Offset(cupLeft - cupWidth * 0.08f, cupTop + cupHeight * 1.12f),
                end = Offset(cupLeft + cupWidth * 1.08f, cupTop + cupHeight * 1.12f),
                strokeWidth = stroke,
            )
        }
    }
}

internal fun DrawScope.drawMusic(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.20f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        rotate(if (row % 2 == 0) -8f else 8f, pivot = Offset(centerX, centerY)) {
            val size = tileWidth * 0.30f
            val headRadius = size * 0.13f
            val leftX = centerX - size * 0.34f
            val rightX = centerX + size * 0.34f
            val headY = centerY + size * 0.34f
            drawOval(
                color = color,
                topLeft = Offset(leftX - headRadius, headY - headRadius * 0.72f),
                size = Size(headRadius * 2f, headRadius * 1.44f),
            )
            drawOval(
                color = color,
                topLeft = Offset(rightX - headRadius, headY - headRadius * 0.72f),
                size = Size(headRadius * 2f, headRadius * 1.44f),
            )
            drawLine(
                color = color,
                start = Offset(leftX + headRadius * 0.8f, headY),
                end = Offset(leftX + headRadius * 0.8f, headY - size * 0.72f),
                strokeWidth = stroke,
            )
            drawLine(
                color = color,
                start = Offset(rightX + headRadius * 0.8f, headY),
                end = Offset(rightX + headRadius * 0.8f, headY - size * 0.72f),
                strokeWidth = stroke,
            )
            drawLine(
                color = color,
                start = Offset(leftX + headRadius * 0.8f, headY - size * 0.70f),
                end = Offset(rightX + headRadius * 0.8f, headY - size * 0.70f),
                strokeWidth = stroke * 1.8f,
            )
        }
    }
}

internal fun DrawScope.drawTravel(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.1f)
    val color = textureInk(alpha, 0.18f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        rotate(if (row % 2 == 0) -12f else 12f, pivot = Offset(centerX, centerY)) {
            val width = tileWidth * 0.44f
            val height = tileHeight * 0.38f
            val nose = Offset(centerX + width, centerY - height)
            val path = Path().apply {
                moveTo(centerX - width, centerY + height * 0.4f)
                lineTo(nose.x, nose.y)
                lineTo(centerX - width * 0.1f, centerY + height)
                close()
            }
            drawPath(path, color = color, style = Stroke(width = stroke))
            drawLine(
                color = color,
                start = Offset(centerX - width * 0.1f, centerY + height),
                end = Offset(nose.x, nose.y),
                strokeWidth = stroke,
            )
            drawCircle(
                color = color,
                radius = stroke * 0.8f,
                center = Offset(centerX - width * 1.05f, centerY + height * 0.58f),
            )
        }
    }
}

internal fun DrawScope.drawConfetti(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.20f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, column ->
        val size = tileWidth * 0.16f
        when ((row + column) % 3) {
            0 -> {
                drawLine(
                    color = color,
                    start = Offset(centerX - size, centerY),
                    end = Offset(centerX + size, centerY),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = color,
                    start = Offset(centerX, centerY - size),
                    end = Offset(centerX, centerY + size),
                    strokeWidth = stroke,
                )
            }

            1 -> {
                drawCircle(
                    color = color,
                    radius = size * 0.45f,
                    center = Offset(centerX, centerY),
                )
            }

            else -> {
                drawLine(
                    color = color,
                    start = Offset(centerX - size, centerY + size * 0.5f),
                    end = Offset(centerX + size, centerY - size * 0.5f),
                    strokeWidth = stroke,
                )
            }
        }
    }
}

internal fun DrawScope.drawHearts(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.19f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, row, _ ->
        rotate(if (row % 2 == 0) -8f else 8f, pivot = Offset(centerX, centerY)) {
            val width = tileWidth * 0.24f
            val height = tileHeight * 0.24f
            val path = Path().apply {
                moveTo(centerX, centerY + height)
                cubicTo(
                    centerX - width * 1.1f,
                    centerY - height * 0.05f,
                    centerX - width * 0.55f,
                    centerY - height * 0.95f,
                    centerX,
                    centerY - height * 0.28f,
                )
                cubicTo(
                    centerX + width * 0.55f,
                    centerY - height * 0.95f,
                    centerX + width * 1.1f,
                    centerY - height * 0.05f,
                    centerX,
                    centerY + height,
                )
            }
            drawPath(path, color = color, style = Stroke(width = stroke))
        }
    }
}

private inline fun DrawScope.forEachTextureCell(
    tileWidth: Float,
    tileHeight: Float,
    draw: (centerX: Float, centerY: Float, row: Int, column: Int) -> Unit,
) {
    if (tileWidth < 1f || tileHeight < 1f) {
        return
    }

    var row = 0
    var top = -tileHeight
    while (top < size.height + tileHeight) {
        val shift = if (row % 2 == 0) 0f else tileWidth / 2f
        var left = -tileWidth + shift
        var column = 0
        while (left < size.width + tileWidth) {
            draw(left + tileWidth / 2f, top + tileHeight / 2f, row, column)
            left += tileWidth
            column += 1
        }
        top += tileHeight
        row += 1
    }
}

private fun DrawScope.textureStroke(factor: Float, baseDp: Float = 1f): Float =
    baseDp.dp.toPx() * factor.coerceIn(0.7f, 1.8f)

private fun textureInk(alpha: Float, baseAlpha: Float): Color =
    Color.White.copy(alpha = baseAlpha * alpha)
