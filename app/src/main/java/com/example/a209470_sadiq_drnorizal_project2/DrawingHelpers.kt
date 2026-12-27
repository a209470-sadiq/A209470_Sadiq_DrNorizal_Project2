package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Canvas drawing helpers (sun, skyline, sun track) used by Home, Sun AR and Sun Tools.

internal fun DrawScope.drawFractionalPolygon(points: List<Pair<Float, Float>>, color: Color) {
    val path = Path().apply {
        points.forEachIndexed { i, (x, y) ->
            if (i == 0) moveTo(x * size.width, y * size.height) else lineTo(x * size.width, y * size.height)
        }
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.drawSpokes(
    center: Offset, innerRadius: Float, outerRadius: Float, count: Int, color: Color, strokeWidth: Float,
) {
    repeat(count) { i ->
        val angle = i * 2 * PI / count
        val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        drawLine(color, center + dir * innerRadius, center + dir * outerRadius, strokeWidth, StrokeCap.Round)
    }
}

internal fun DrawScope.drawSun(center: Offset) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SunGlow.copy(alpha = 0.85f), SolarOrangeLight.copy(alpha = 0.35f), Color.Transparent),
            center = center, radius = 90f,
        ),
        radius = 90f, center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(SunCore, SunMid, SolarOrange), center = center, radius = 32f),
        radius = 32f, center = center,
    )
}

internal fun DrawScope.drawSunTrack(config: SunArConfig) {
    fun Offset.scaled() = Offset(x * size.width, y * size.height)
    val p0 = config.trackStart.scaled()
    val p1 = config.trackControl.scaled()
    val p2 = config.trackEnd.scaled()

    drawPath(
        path = Path().apply { moveTo(p0.x, p0.y); quadraticTo(p1.x, p1.y, p2.x, p2.y) },
        color = Color.White.copy(alpha = 0.35f),
        style = Stroke(width = 2f),
    )

    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 10.sp.toPx()
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
    }

    val step = config.minorTicksPerInterval
    val totalTicks = (config.timeLabels.size - 1) * step

    for (i in 0..totalTicks) {
        val t = i.toFloat() / totalTicks
        val u = 1f - t

        val point = p0 * (u * u) + p1 * (2f * u * t) + p2 * (t * t)
        val tangent = (p1 - p0) * (2f * u) + (p2 - p1) * (2f * t)
        val len = hypot(tangent.x, tangent.y)
        val normal = Offset(tangent.y / len, -tangent.x / len)

        val isMajor = i % step == 0
        val halfTick = (if (isMajor) config.majorTick else config.minorTick) / 2

        drawLine(
            color = Color.White.copy(alpha = if (isMajor) 0.95f else 0.45f),
            start = point - normal * halfTick,
            end = point + normal * halfTick,
            strokeWidth = if (isMajor) 2.5f else 1.2f,
        )

        if (isMajor) {
            val label = config.timeLabels.getOrNull(i / step) ?: continue
            val at = point + normal * config.labelOffset
            val angle = Math.toDegrees(atan2(tangent.y.toDouble(), tangent.x.toDouble())).toFloat()
            rotate(angle, pivot = at) {
                drawContext.canvas.nativeCanvas.drawText(label, at.x, at.y + 4f, paint)
            }
        }
    }
}
