package com.example.a209470_sadiq_drnorizal_project2

import android.hardware.GeomagneticField
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

// Screen 4: Sun AR (sun finder).
//  - Bangi (default) or the GPS coordinates + SunMath -> where the sun is in the sky right now, and its path today
//  - Look around by DRAGGING (works on the emulator) or with the rotation vector sensor (OrientationSensor.kt)
//  - Time slider / Play: watch the sun move from sunrise to sunset
//  - The viewfinder draws the sun and today's sun path as seen through the phone,
//    and tells the user which way to turn. It also suggests the best panel direction and tilt.

// ───────────────────────── Home card (illustration, unchanged) ─────────────────────────

data class SunArConfig(
    val timeLabels: List<String> = listOf("09 AM", "10 AM", "11 AM", "12 PM", "01 PM", "02 PM", "03 PM"),
    val minorTicksPerInterval: Int = 5,
    val skyColors: List<Color> = listOf(SkyTop, SkyUpper, SkyMiddle, SkyHorizon),
    val skylineColor: Color = Skyline.copy(alpha = 0.92f),
    val sunPosition: Offset = Offset(0.32f, 0.34f),
    val trackStart: Offset = Offset(0.08f, 0.82f),
    val trackControl: Offset = Offset(0.42f, 0.54f),
    val trackEnd: Offset = Offset(0.95f, 0.38f),
    val labelOffset: Float = 22f,
    val majorTick: Float = 14f,
    val minorTick: Float = 8f,
)

private val CitySkyline = listOf(
    0f to 1f, 0f to 0.65f, 0.15f to 0.65f, 0.15f to 0.58f, 0.28f to 0.58f,
    0.28f to 0.62f, 0.45f to 0.62f, 0.45f to 0.50f, 0.52f to 0.48f, 0.55f to 0.50f,
    0.55f to 0.68f, 0.72f to 0.68f, 0.72f to 0.60f, 0.85f to 0.75f, 1f to 1f,
)

@Composable
internal fun SunArCard(config: SunArConfig, onClick: () -> Unit) {
    DashboardCard(Modifier.fillMaxWidth().height(Dimens.arCardHeight), onClick) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(config.skyColors))
            drawFractionalPolygon(CitySkyline, config.skylineColor)
            drawSun(Offset(size.width * config.sunPosition.x, size.height * config.sunPosition.y))
            drawSunTrack(config)
        }

        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sun AR", style = AppText.pill)
                Spacer(Modifier.width(6.dp))
                Text(">>>", style = AppText.pillArrows)
            }
        }
    }
}

// ───────────────────────── Sun AR screen ─────────────────────────

/** How the user looks around the sky. */
private enum class ViewMode { Drag, Motion }

/** One point of the sun path. */
private data class PathPoint(val hour: Int, val pos: SunPosition)

/** True on the Android emulator (it has no real compass, so Drag mode is the default there). */
private val isEmulator: Boolean =
    android.os.Build.FINGERPRINT.contains("generic") ||
            android.os.Build.HARDWARE.contains("ranchu") ||
            android.os.Build.PRODUCT.contains("sdk")

@Composable
fun SunArScreen(viewModel: SolarViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val gpsCoords by viewModel.coordinates.collectAsState()
    val gpsZone by viewModel.locationZoneId.collectAsState()

    // ── Where: Bangi (default) or the GPS location ──
    val bangi = SunLocations[0]
    var useGps by rememberSaveable { mutableStateOf(false) }
    val gps = rememberGpsLocator(viewModel, autoStart = false)
    val coords = if (useGps) gpsCoords else Coordinates(bangi.lat, bangi.lon)
    val zoneId = if (useGps) (gpsZone ?: TimeZone.getDefault().id) else bangi.zoneId
    val here = SunLocation("Here", coords.lat, coords.lon, zoneId)

    // ── When: live time, or a chosen time of day (slider / Play) ──
    val tz = remember(zoneId) { TimeZone.getTimeZone(zoneId) }
    var clock by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); clock = System.currentTimeMillis() }
    }
    val cal = remember(zoneId, clock) { Calendar.getInstance(tz).apply { timeInMillis = clock } }
    val doy = cal.get(Calendar.DAY_OF_YEAR)
    val tzHours = tz.getOffset(clock) / 3_600_000.0
    val nowHour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f

    var chosenHour by rememberSaveable { mutableStateOf<Float?>(null) } // null = live
    var playing by remember { mutableStateOf(false) }
    val hour = chosenHour ?: nowHour

    val day = remember(here, doy) { sunDay(here, doy, tzHours) }
    val sun = remember(here, doy, hour) { sunPosition(here, doy, tzHours, hour.toDouble()) }
    val path = remember(here, doy) {
        (0..23).map { h -> PathPoint(h, sunPosition(here, doy, tzHours, h.toDouble())) }
            .filter { it.pos.altitude > -2 }
    }

    // ▶ Play: move the sun from sunrise to sunset in about 10 seconds.
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var h = ((day.sunriseMin ?: 360.0) / 60.0).toFloat()
        val end = ((day.sunsetMin ?: 1140.0) / 60.0).toFloat()
        while (h <= end) {
            chosenHour = h
            h += 0.05f            // 3 minutes of sun time per frame
            delay(40)
        }
        playing = false
    }

    // ── How to look around: drag (works everywhere) or the motion sensor ──
    val sensor = remember { OrientationSensor(context) }
    var mode by rememberSaveable {
        mutableStateOf(if (isEmulator || !sensor.isAvailable) ViewMode.Drag else ViewMode.Motion)
    }
    var pointing by remember { mutableStateOf<PhonePointing?>(null) }

    // The sensor runs ONLY in Motion mode, and stops when the screen closes (saves battery).
    DisposableEffect(mode) {
        if (mode == ViewMode.Motion) {
            sensor.onChange = { pointing = it }
            sensor.start()
        }
        onDispose {
            sensor.stop()
            sensor.onChange = null
            pointing = null
        }
    }

    // Drag mode view direction. Starts pointing at the sun.
    var viewAz by rememberSaveable { mutableStateOf(sun.azimuth.toFloat()) }
    var viewEl by rememberSaveable { mutableStateOf(sun.altitude.toFloat().coerceIn(10f, 60f)) }
    fun lookAtSun() {
        viewAz = sun.azimuth.toFloat()
        viewEl = sun.altitude.toFloat().coerceIn(5f, 80f)
    }
    LaunchedEffect(coords) { lookAtSun() }

    // Compass points to MAGNETIC north; the declination corrects it to TRUE north.
    val declination = remember(coords) {
        GeomagneticField(coords.lat.toFloat(), coords.lon.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    val phone = pointing?.let { it.copy(azimuth = (it.azimuth + declination + 360f) % 360f) }

    val centerAz = if (mode == ViewMode.Motion && phone != null) phone.azimuth else viewAz
    val centerEl = if (mode == ViewMode.Motion && phone != null) phone.elevation else viewEl

    val sunUp = sun.altitude > 0
    val dAz = angleDiff(sun.azimuth.toFloat(), centerAz)
    val dEl = sun.altitude.toFloat() - centerEl
    val locked = sunUp && abs(dAz) < 8f && abs(dEl) < 8f

    val idealFacing = if (coords.lat >= 0) 180f else 0f
    val idealTilt = maxOf(abs(coords.lat), 10.0).roundToInt()

    ScreenScaffold(title = "Sun AR", onBack = onBack) {
        // ── Place + mode ──
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PlaceButton("Bangi", selected = !useGps) { useGps = false }
            PlaceButton("My GPS location", selected = useGps) {
                useGps = true
                gps.refresh()
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaceButton("✋ Drag", selected = mode == ViewMode.Drag) { mode = ViewMode.Drag }
            PlaceButton("📱 Motion sensor", selected = mode == ViewMode.Motion) { mode = ViewMode.Motion }
        }

        // ── Viewfinder ──
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(Dimens.cardRadius))
                .pointerInput(mode) {
                    if (mode != ViewMode.Drag) return@pointerInput
                    detectDragGestures { change, amount ->
                        change.consume()
                        val pxPerDeg = size.width / FIELD_OF_VIEW
                        // Drag left = look right, like moving a photo with your finger.
                        viewAz = (viewAz - amount.x / pxPerDeg + 360f) % 360f
                        viewEl = (viewEl + amount.y / pxPerDeg).coerceIn(-20f, 85f)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) { drawSkyView(centerAz, centerEl, sun, path, locked) }
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 6.dp,
            ) {
                Text(
                    guidanceText(mode, sunUp, phone, dAz, dEl, locked, sensor.isAvailable, day),
                    style = AppText.pill.copy(fontSize = 14.sp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // ── Time of day ──
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Time: ${formatMinutes(hour * 60.0)}" + if (chosenHour == null) " (live)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Slider(
                    value = hour,
                    onValueChange = { playing = false; chosenHour = it },
                    valueRange = 5f..20f,
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlaceButton(if (playing) "⏸ Pause" else "▶ Play day", selected = playing) { playing = !playing }
                    PlaceButton("Now", selected = chosenHour == null) { playing = false; chosenHour = null }
                    if (mode == ViewMode.Drag) {
                        PlaceButton("☀ Look at sun", selected = false) { lookAtSun() }
                    }
                }
            }
        }

        Text(
            if (mode == ViewMode.Drag)
                "Drag the sky to look around. Press ▶ Play day to watch the sun move from sunrise to sunset. " +
                        "Anything blocking the dotted path (buildings, trees) would shade your panels at those hours."
            else
                "Hold the phone upright and point the back camera at the sky. Turn and tilt until the sun is in the circle.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ── Sun numbers ──
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sun at ${formatMinutes(hour * 60.0)}", style = MaterialTheme.typography.titleMedium)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ArRow("Sun direction", "%.0f° (%s)".format(sun.azimuth, compassName(sun.azimuth)))
                ArRow("Sun height", "%.0f°".format(sun.altitude))
                ArRow("You are looking", "%.0f° (%s), %.0f° up".format(centerAz, compassName(centerAz.toDouble()), centerEl))
                ArRow("Sunrise", formatMinutes(day.sunriseMin))
                ArRow("Solar noon (best output)", formatMinutes(day.noonMin))
                ArRow("Sunset", formatMinutes(day.sunsetMin))
                Text(
                    "Location: %s · %.4f, %.4f".format(if (useGps) "GPS" else "Bangi", coords.lat, coords.lon),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        // ── Panel direction helper ──
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Best way to mount your panels", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Face ${if (idealFacing == 180f) "south" else "north"}, tilted about $idealTilt°",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                val off = abs(angleDiff(centerAz, idealFacing))
                val rating = when {
                    off <= 30 -> "Excellent"
                    off <= 60 -> "Good"
                    off <= 100 -> "Fair"
                    else -> "Poor"
                }
                Text("Roof check: look the way your roof faces.", style = MaterialTheme.typography.bodyMedium)
                ArRow("Roof faces", "%.0f° (%s)".format(centerAz, compassName(centerAz.toDouble())))
                ArRow("Away from ideal", "%.0f° · %s".format(off, rating))
                Text(
                    "Near the equator (like Malaysia) the sun is high all year, so a low tilt works " +
                            "in most directions. A small tilt still helps rain wash the panels clean.",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

private fun guidanceText(
    mode: ViewMode,
    sunUp: Boolean,
    phone: PhonePointing?,
    dAz: Float,
    dEl: Float,
    locked: Boolean,
    hasSensor: Boolean,
    day: SunDay,
): String = when {
    !sunUp -> "Sun is below the horizon · sunrise ${formatMinutes(day.sunriseMin)}"
    mode == ViewMode.Motion && !hasSensor -> "No motion sensor here: use ✋ Drag"
    mode == ViewMode.Motion && phone == null -> "Move your phone to start"
    locked -> "☀ Sun found!"
    mode == ViewMode.Drag -> "Drag to look around"
    else -> buildString {
        if (abs(dAz) >= 8f) append(if (dAz > 0) "Turn right %.0f°".format(dAz) else "Turn left %.0f°".format(-dAz))
        if (abs(dAz) >= 8f && abs(dEl) >= 8f) append(" · ")
        if (abs(dEl) >= 8f) append(if (dEl > 0) "Tilt up %.0f°".format(dEl) else "Tilt down %.0f°".format(-dEl))
    }
}

@Composable
private fun PlaceButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    if (selected) Button(onClick = onClick, shape = shape) { Text(text) }
    else OutlinedButton(onClick = onClick, shape = shape) { Text(text) }
}

@Composable
private fun ArRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

// ───────────────────────── Viewfinder drawing ─────────────────────────

/** One reusable text paint (creating a new one every frame is slow). */
private val LabelPaint = android.graphics.Paint().apply {
    color = android.graphics.Color.WHITE
    textAlign = android.graphics.Paint.Align.CENTER
    isAntiAlias = true
    typeface = android.graphics.Typeface.DEFAULT_BOLD
}

/** Degrees of sky visible across the width of the viewfinder. */
private const val FIELD_OF_VIEW = 60f

private fun DrawScope.drawSkyView(
    centerAz: Float,
    centerEl: Float,
    sun: SunPosition,
    path: List<PathPoint>,
    locked: Boolean,
) {
    val pxPerDeg = size.width / FIELD_OF_VIEW
    val mid = Offset(size.width / 2, size.height / 2)

    /** Sky angle -> screen point (the screen centre is where the phone points). */
    fun project(az: Float, alt: Float) = Offset(
        mid.x + angleDiff(az, centerAz) * pxPerDeg,
        mid.y - (alt - centerEl) * pxPerDeg,
    )

    // Sky and ground
    drawRect(Brush.verticalGradient(listOf(SkyTop, SkyUpper, SkyMiddle, SkyHorizon)))
    val horizonY = project(centerAz, 0f).y
    if (horizonY < size.height) {
        drawRect(
            Skyline.copy(alpha = 0.92f),
            topLeft = Offset(0f, horizonY.coerceAtLeast(0f)),
            size = androidx.compose.ui.geometry.Size(size.width, size.height - horizonY.coerceAtLeast(0f)),
        )
    }

    val paint = LabelPaint.apply { textSize = 12.sp.toPx() }

    // Compass letters on the horizon
    listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW").forEachIndexed { i, name ->
        val p = project(i * 45f, 0f)
        if (p.x in -20f..size.width + 20f && p.y in 0f..size.height) {
            drawLine(Color.White.copy(alpha = 0.7f), Offset(p.x, p.y - 10f), Offset(p.x, p.y + 10f), 3f)
            drawContext.canvas.nativeCanvas.drawText(name, p.x, p.y + 30f, paint)
        }
    }

    // Today's sun path (only segments in front of the phone, so nothing wraps around the screen)
    val visible = path.map { it to project(it.pos.azimuth.toFloat(), it.pos.altitude.toFloat()) }
    val line = Path()
    var started = false
    visible.forEachIndexed { i, (pt, p) ->
        val inFront = abs(angleDiff(pt.pos.azimuth.toFloat(), centerAz)) < 90f
        val prevFront = i > 0 && abs(angleDiff(visible[i - 1].first.pos.azimuth.toFloat(), centerAz)) < 90f
        if (inFront && started && prevFront) line.lineTo(p.x, p.y) else if (inFront) {
            line.moveTo(p.x, p.y); started = true
        }
    }
    drawPath(line, Color.White.copy(alpha = 0.6f), style = Stroke(width = 3f))
    visible.forEach { (pt, p) ->
        if (abs(angleDiff(pt.pos.azimuth.toFloat(), centerAz)) < 90f) {
            drawCircle(Color.White, radius = 5f, center = p)
            val h12 = (pt.hour % 12).let { if (it == 0) 12 else it }
            drawContext.canvas.nativeCanvas.drawText(
                "$h12${if (pt.hour < 12) "am" else "pm"}", p.x, p.y - 12f, paint,
            )
        }
    }

    // The sun: on screen, or a marker on the edge showing which way to turn
    if (sun.altitude > -2) {
        val s = project(sun.azimuth.toFloat(), sun.altitude.toFloat())
        val margin = 36f
        val onScreen = s.x in margin..size.width - margin && s.y in margin..size.height - margin &&
                abs(angleDiff(sun.azimuth.toFloat(), centerAz)) < 90f
        if (onScreen) {
            drawSun(s)
        } else {
            var dx = angleDiff(sun.azimuth.toFloat(), centerAz)
            var dy = -(sun.altitude.toFloat() - centerEl)
            val len = hypot(dx, dy).coerceAtLeast(0.001f)
            dx /= len; dy /= len
            val reach = minOf(size.width, size.height) / 2 - margin
            val edge = Offset(mid.x + dx * reach, mid.y + dy * reach)
            drawLine(Color.White.copy(alpha = 0.8f), mid, edge, 4f)
            drawCircle(SunMid, radius = 22f, center = edge)
            drawCircle(Color.White, radius = 22f, center = edge, style = Stroke(3f))
        }
    }

    // Crosshair = where the phone points
    val ring = if (locked) SunMid else Color.White
    drawCircle(ring, radius = 34f, center = mid, style = Stroke(if (locked) 6f else 3f))
    drawLine(ring, Offset(mid.x - 50f, mid.y), Offset(mid.x - 38f, mid.y), 3f)
    drawLine(ring, Offset(mid.x + 38f, mid.y), Offset(mid.x + 50f, mid.y), 3f)
    drawLine(ring, Offset(mid.x, mid.y - 50f), Offset(mid.x, mid.y - 38f), 3f)
    drawLine(ring, Offset(mid.x, mid.y + 38f), Offset(mid.x, mid.y + 50f), 3f)
}
