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

internal fun DrawScope.drawSeigaiha(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.17f)
    val radii = listOf(tileWidth * 0.5f, tileWidth * 0.344f, tileWidth * 0.188f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val baseY = centerY + tileHeight * 0.45f
        radii.forEach { radius ->
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX - radius, baseY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = stroke),
            )
        }
    }
}

internal fun DrawScope.drawBamboo(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.1f)
    val color = textureInk(alpha, 0.17f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val left = centerX - tileWidth / 2f
        val top = centerY - tileHeight / 2f
        val firstX = left + tileWidth * 0.286f
        val secondX = left + tileWidth * 0.714f
        drawLine(color, Offset(firstX, top), Offset(firstX, top + tileHeight), strokeWidth = stroke)
        drawLine(color, Offset(secondX, top), Offset(secondX, top + tileHeight), strokeWidth = stroke)

        val nodeHalf = tileWidth * 0.107f
        listOf(0.25f, 0.625f, 0.917f).forEach { fraction ->
            val y = top + tileHeight * fraction
            drawLine(color, Offset(firstX - nodeHalf, y), Offset(firstX + nodeHalf, y), strokeWidth = stroke)
        }
        listOf(0.125f, 0.458f, 0.792f).forEach { fraction ->
            val y = top + tileHeight * fraction
            drawLine(color, Offset(secondX - nodeHalf, y), Offset(secondX + nodeHalf, y), strokeWidth = stroke)
        }

        val firstLeaf = Path().apply {
            moveTo(left + tileWidth * 0.46f, top + tileHeight * 0.40f)
            quadraticBezierTo(
                left + tileWidth * 0.56f,
                top + tileHeight * 0.30f,
                left + tileWidth * 0.57f,
                top + tileHeight * 0.23f,
            )
            quadraticBezierTo(
                left + tileWidth * 0.46f,
                top + tileHeight * 0.30f,
                left + tileWidth * 0.46f,
                top + tileHeight * 0.40f,
            )
        }
        drawPath(firstLeaf, color = color, style = Stroke(width = stroke))

        val secondLeaf = Path().apply {
            moveTo(left + tileWidth * 0.54f, top + tileHeight * 0.73f)
            quadraticBezierTo(
                left + tileWidth * 0.44f,
                top + tileHeight * 0.63f,
                left + tileWidth * 0.43f,
                top + tileHeight * 0.56f,
            )
            quadraticBezierTo(
                left + tileWidth * 0.54f,
                top + tileHeight * 0.63f,
                left + tileWidth * 0.54f,
                top + tileHeight * 0.73f,
            )
        }
        drawPath(secondLeaf, color = color, style = Stroke(width = stroke))
    }
}

internal fun DrawScope.drawCactus(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.1f)
    val color = textureInk(alpha, 0.18f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val left = centerX - tileWidth / 2f
        val top = centerY - tileHeight / 2f

        val stem = Path().apply {
            moveTo(left + tileWidth * 0.417f, top + tileHeight * 0.889f)
            lineTo(left + tileWidth * 0.417f, top + tileHeight * 0.417f)
            quadraticBezierTo(
                left + tileWidth * 0.417f,
                top + tileHeight * 0.333f,
                left + tileWidth * 0.5f,
                top + tileHeight * 0.333f,
            )
            quadraticBezierTo(
                left + tileWidth * 0.583f,
                top + tileHeight * 0.333f,
                left + tileWidth * 0.583f,
                top + tileHeight * 0.417f,
            )
            lineTo(left + tileWidth * 0.583f, top + tileHeight * 0.889f)
        }
        drawPath(stem, color = color, style = Stroke(width = stroke))

        val leftArm = Path().apply {
            moveTo(left + tileWidth * 0.417f, top + tileHeight * 0.639f)
            lineTo(left + tileWidth * 0.333f, top + tileHeight * 0.639f)
            quadraticBezierTo(
                left + tileWidth * 0.25f,
                top + tileHeight * 0.639f,
                left + tileWidth * 0.25f,
                top + tileHeight * 0.556f,
            )
            lineTo(left + tileWidth * 0.25f, top + tileHeight * 0.417f)
        }
        drawPath(leftArm, color = color, style = Stroke(width = stroke))

        val rightArm = Path().apply {
            moveTo(left + tileWidth * 0.583f, top + tileHeight * 0.528f)
            lineTo(left + tileWidth * 0.667f, top + tileHeight * 0.528f)
            quadraticBezierTo(
                left + tileWidth * 0.75f,
                top + tileHeight * 0.528f,
                left + tileWidth * 0.75f,
                top + tileHeight * 0.444f,
            )
            lineTo(left + tileWidth * 0.75f, top + tileHeight * 0.333f)
        }
        drawPath(rightArm, color = color, style = Stroke(width = stroke))

        drawLine(
            color,
            Offset(left + tileWidth * 0.333f, top + tileHeight * 0.889f),
            Offset(left + tileWidth * 0.667f, top + tileHeight * 0.889f),
            strokeWidth = stroke,
        )
        drawLine(
            color,
            Offset(left + tileWidth * 0.222f, top + tileHeight * 0.944f),
            Offset(left + tileWidth * 0.778f, top + tileHeight * 0.944f),
            strokeWidth = stroke,
        )
    }
}

internal fun DrawScope.drawTopo(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.17f)
    val rings = listOf(
        0.39f to 0.42f,
        0.25f to 0.27f,
        0.125f to 0.135f,
    )

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        rings.forEach { (widthFactor, heightFactor) ->
            val radiusX = tileWidth * widthFactor
            val radiusY = tileHeight * heightFactor
            drawOval(
                color = color,
                topLeft = Offset(centerX - radiusX, centerY - radiusY),
                size = Size(radiusX * 2f, radiusY * 2f),
                style = Stroke(width = stroke),
            )
        }
    }
}

internal fun DrawScope.drawDeco(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor)
    val color = textureInk(alpha, 0.16f)
    val radii = listOf(tileWidth * 0.4375f, tileWidth * 0.281f, tileWidth * 0.125f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val bottom = centerY + tileHeight / 2f
        drawLine(color, Offset(centerX - tileWidth / 2f, centerY), Offset(centerX + tileWidth / 2f, centerY), strokeWidth = stroke)
        drawLine(color, Offset(centerX - tileWidth / 2f, bottom), Offset(centerX + tileWidth / 2f, bottom), strokeWidth = stroke)
        radii.forEach { radius ->
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX - radius, bottom - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = stroke),
            )
        }
    }
}

internal fun DrawScope.drawTerrazzo(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val color = textureInk(alpha, 0.18f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val left = centerX - tileWidth / 2f
        val top = centerY - tileHeight / 2f

        fun chip(vararg points: Pair<Float, Float>) {
            val path = Path()
            points.forEachIndexed { index, (x, y) ->
                val px = left + tileWidth * x
                val py = top + tileHeight * y
                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, color = color, style = Fill)
        }

        chip(0.159f to 0.205f, 0.273f to 0.159f, 0.318f to 0.273f, 0.227f to 0.341f, 0.136f to 0.250f)
        drawCircle(color, radius = tileWidth * 0.050f, center = Offset(left + tileWidth * 0.682f, top + tileHeight * 0.227f))
        chip(0.795f to 0.523f, 0.909f to 0.568f, 0.886f to 0.682f, 0.773f to 0.659f)
        drawCircle(color, radius = tileWidth * 0.043f, center = Offset(left + tileWidth * 0.341f, top + tileHeight * 0.682f))
        chip(0.545f to 0.841f, 0.636f to 0.773f, 0.727f to 0.864f, 0.659f to 0.932f)
        drawCircle(color, radius = tileWidth * 0.034f, center = Offset(left + tileWidth * 0.159f, top + tileHeight * 0.886f))
        drawCircle(color, radius = tileWidth * 0.032f, center = Offset(left + tileWidth * 0.864f, top + tileHeight * 0.864f))
        chip(0.409f to 0.409f, 0.477f to 0.364f, 0.545f to 0.432f, 0.500f to 0.500f)
    }
}

internal fun DrawScope.drawCircuit(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.1f)
    val color = textureInk(alpha, 0.17f)
    val dotsColor = textureInk(alpha, 0.18f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val left = centerX - tileWidth / 2f
        val top = centerY - tileHeight / 2f

        fun path(vararg points: Pair<Float, Float>) {
            val drawn = Path()
            points.forEachIndexed { index, (x, y) ->
                val px = left + tileWidth * x
                val py = top + tileHeight * y
                if (index == 0) drawn.moveTo(px, py) else drawn.lineTo(px, py)
            }
            drawPath(drawn, color = color, style = Stroke(width = stroke))
        }

        path(0f to 0.2f, 0.25f to 0.2f, 0.35f to 0.3f, 0.6f to 0.3f)
        path(0.8f to 0f, 0.8f to 0.25f, 0.9f to 0.35f, 0.9f to 0.6f)
        path(0.2f to 1f, 0.2f to 0.75f, 0.35f to 0.6f, 0.6f to 0.6f)
        path(1f to 0.65f, 0.8f to 0.65f)
        path(0.5f to 0.6f, 0.5f to 0.85f)
        path(0f to 0.8f, 0.2f to 0.8f)
        path(0.6f to 0.35f, 0.8f to 0.35f, 0.9f to 0.45f)

        listOf(
            0.6f to 0.3f,
            0.6f to 0.85f,
            0.8f to 0.65f,
            0.2f to 0.8f,
        ).forEach { (x, y) ->
            drawCircle(dotsColor, radius = tileWidth * 0.0425f, center = Offset(left + tileWidth * x, top + tileHeight * y))
        }
        drawCircle(dotsColor, radius = tileWidth * 0.0375f, center = Offset(left + tileWidth * 0.8f, top + tileHeight * 0.35f))
    }
}

internal fun DrawScope.drawFireworks(tileWidth: Float, tileHeight: Float, factor: Float, alpha: Float) {
    val stroke = textureStroke(factor, 1.1f)
    val color = textureInk(alpha, 0.19f)

    forEachTextureCell(tileWidth, tileHeight) { centerX, centerY, _, _ ->
        val center = Offset(centerX, centerY)
        val rx = tileWidth * 0.34f
        val ry = tileHeight * 0.34f
        val dx = tileWidth * 0.23f
        val dy = tileHeight * 0.23f
        val endpoints = listOf(
            Offset(centerX, centerY - ry),
            Offset(centerX + rx, centerY),
            Offset(centerX, centerY + ry),
            Offset(centerX - rx, centerY),
            Offset(centerX + dx, centerY - dy),
            Offset(centerX + dx, centerY + dy),
            Offset(centerX - dx, centerY + dy),
            Offset(centerX - dx, centerY - dy),
        )
        endpoints.forEach { endpoint ->
            drawLine(color, center, endpoint, strokeWidth = stroke)
        }
        drawCircle(color, radius = tileWidth * 0.034f, center = center)
        listOf(
            Offset(centerX - rx, centerY - ry),
            Offset(centerX + rx, centerY - ry),
            Offset(centerX + rx, centerY + ry),
            Offset(centerX - rx, centerY + ry),
        ).forEach { dot ->
            drawCircle(color, radius = tileWidth * 0.023f, center = dot)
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
