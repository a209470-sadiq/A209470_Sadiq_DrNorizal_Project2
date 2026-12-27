package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke

// Custom icons drawn with Canvas (theme-aware default tints).

@Composable
internal fun HamburgerIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) = Canvas(modifier) {
    listOf(0.25f, 0.50f, 0.75f).forEach { y ->
        drawLine(tint, Offset(0f, size.height * y), Offset(size.width, size.height * y), 3f, StrokeCap.Round)
    }
}

@Composable
internal fun BackIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) = Canvas(modifier) {
    val (w, h) = size
    val path = Path().apply {
        moveTo(w * 0.75f, h * 0.15f)
        lineTo(w * 0.25f, h * 0.50f)
        lineTo(w * 0.75f, h * 0.85f)
    }
    drawPath(path, tint, style = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
internal fun LocationPinIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    holeColor: Color = MaterialTheme.colorScheme.surface,
) = Canvas(modifier) {
    val (w, h) = size
    drawCircle(tint, radius = w * 0.36f, center = Offset(w / 2, h * 0.36f))
    drawCircle(holeColor, radius = w * 0.16f, center = Offset(w / 2, h * 0.36f))
    drawPath(
        Path().apply {
            moveTo(w * 0.18f, h * 0.42f)
            lineTo(w * 0.82f, h * 0.42f)
            lineTo(w * 0.50f, h * 0.96f)
            close()
        },
        tint,
    )
}

@Composable
internal fun ChevronIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) = Canvas(modifier) {
    val (w, h) = size
    val path = Path().apply {
        moveTo(w * 0.25f, h * 0.15f)
        lineTo(w * 0.75f, h * 0.50f)
        lineTo(w * 0.25f, h * 0.85f)
    }
    drawPath(path, tint, style = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
internal fun ThumbsUpIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) = Canvas(modifier) {
    val (w, h) = size

    drawPath(
        Path().apply {
            moveTo(w * 0.32f, h * 0.42f)
            lineTo(w * 0.48f, h * 0.10f)
            cubicTo(w * 0.54f, h * 0.02f, w * 0.68f, h * 0.02f, w * 0.74f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.38f)
            lineTo(w * 0.92f, h * 0.38f)
            cubicTo(w * 0.99f, h * 0.38f, w * 1.02f, h * 0.48f, w * 0.98f, h * 0.58f)
            lineTo(w * 0.88f, h * 0.90f)
            cubicTo(w * 0.82f, h * 0.98f, w * 0.72f, h * 1.0f, w * 0.62f, h * 1.0f)
            lineTo(w * 0.32f, h * 1.0f)
            close()
        },
        tint,
    )
    drawRoundRect(tint, Offset(0f, h * 0.42f), Size(w * 0.22f, h * 0.58f), CornerRadius(4f))
    drawLine(tint, Offset(w * 0.88f, h * 0.12f), Offset(w * 0.96f, h * 0.04f), 2.5f, StrokeCap.Round)
    drawLine(tint, Offset(w * 0.96f, h * 0.22f), Offset(w * 1.05f, h * 0.22f), 2.5f, StrokeCap.Round)
}

@Composable
internal fun GlowingSunIcon(modifier: Modifier = Modifier) = Canvas(modifier) {
    val center = Offset(size.width / 2, size.height / 2)
    val radius = size.width * 0.32f

    drawSpokes(center, radius + 4, radius + 13, 12, SolarOrangeLight, 4.5f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SolarOrangeLight.copy(alpha = 0.55f), Color.Transparent),
            center = center, radius = radius * 1.7f,
        ),
        radius = radius * 1.7f, center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SunCore, SunMid, SunEdge),
            center = center - Offset(radius * 0.35f, radius * 0.35f),
            radius = radius * 1.4f,
        ),
        radius = radius, center = center,
    )
}

@Composable
internal fun SunEmblemIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) = Canvas(modifier) {
    val center = Offset(size.width / 2, size.height / 2)
    val inner = size.width * 0.22f

    drawSpokes(center, inner + 3, size.width * 0.40f, 12, color = tint, 5.5f)
    drawCircle(tint, inner, center, style = Stroke(4.5f))
    drawCircle(tint, inner * 0.45f, center)
}

@Composable
internal fun SolarPanelIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) = Canvas(modifier) {
    val (w, h) = size
    val cellW = w * 0.26f
    val cellH = h * 0.26f
    val gap = w * 0.06f

    for (r in 0..1) for (c in 0..2) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(c * (cellW + gap) + gap / 2, r * (cellH + gap) + gap / 2),
            size = Size(cellW, cellH),
            cornerRadius = CornerRadius(4f),
        )
    }
    drawLine(tint, Offset(w * 0.5f, h * 0.64f), Offset(w * 0.5f, h * 0.96f), 4f)
    drawLine(tint, Offset(w * 0.3f, h * 0.96f), Offset(w * 0.7f, h * 0.96f), 4f, StrokeCap.Round)
}
