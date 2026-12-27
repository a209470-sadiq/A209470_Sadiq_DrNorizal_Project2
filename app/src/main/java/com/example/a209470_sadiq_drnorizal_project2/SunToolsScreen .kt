package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import java.util.Date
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

// Screen 6: Sun Tools. Pick a location + time of day, see azimuth, altitude, sunrise, sunset.
// The maths is in SunMath.kt (NOAA equations); everything is calculated on the device.
// Works for any place: GPS location, the city list, or a custom latitude/longitude.

@Composable
fun SunToolsScreen(viewModel: SolarViewModel, onBack: () -> Unit) {
    val coords by viewModel.coordinates.collectAsState()

    // Custom place: any latitude/longitude on Earth (time zone estimated from longitude).
    var customLat by rememberSaveable { mutableStateOf("21.4225") }
    var customLon by rememberSaveable { mutableStateOf("39.8262") }
    val latValue = customLat.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
    val lonValue = customLon.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }

    // Read the GPS as soon as the screen opens, so "My location" = the emulator/phone location.
    // GPS is only read when the user picks "My location" or taps Refresh GPS.
    val gps = rememberGpsLocator(viewModel, autoStart = false)
    val apiZone by viewModel.locationZoneId.collectAsState()
    val placeName by viewModel.placeName.collectAsState()

    val locations = remember(coords, apiZone, latValue, lonValue) {
        // "My location" time zone, best source first:
        //  1) the real zone from the Open-Meteo API (e.g. America/Los_Angeles, with daylight saving)
        //  2) the phone's own zone, if it fits the longitude
        //  3) an estimate from the longitude (15° = 1 hour)
        val phoneZone = TimeZone.getDefault()
        val phoneOffset = phoneZone.getOffset(System.currentTimeMillis()) / 3_600_000.0
        val zoneFits = kotlin.math.abs(phoneOffset - coords.lon / 15.0) <= 2.5
        val zoneId = apiZone ?: if (zoneFits) phoneZone.id else estimatedZoneId(coords.lon)
        val mine = SunLocation("My location", coords.lat, coords.lon, zoneId)

        val custom = SunLocation(
            "Custom place",
            latValue ?: 0.0,
            lonValue ?: 0.0,
            estimatedZoneId(lonValue ?: 0.0),
        )
        listOf(mine) + SunLocations + custom
    }
    // Opens on Bangi (index 1, the first city after "My location"), in Malaysia time.
    var locIndex by rememberSaveable { mutableStateOf(1) }
    val loc = locations[locIndex.coerceIn(0, locations.lastIndex)]
    val isCustom = locIndex == locations.lastIndex

    // The time is ALWAYS local time at the chosen place. When the place changes,
    // jump to the current time there (before, it kept Malaysia's time for every city).
    var hour by rememberSaveable { mutableStateOf(currentHourIn(loc.zoneId)) }
    LaunchedEffect(locIndex, loc.zoneId) { hour = currentHourIn(loc.zoneId) }

    val tz = remember(loc) { TimeZone.getTimeZone(loc.zoneId) }
    val cal = remember(loc) { Calendar.getInstance(tz) }
    val doy = cal.get(Calendar.DAY_OF_YEAR)
    val tzHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0
    val dateText = remember(loc) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
    }

    val position = sunPosition(loc, doy, tzHours, hour.toDouble())
    val day = sunDay(loc, doy, tzHours)
    val daylightMin =
        if (day.sunriseMin != null && day.sunsetMin != null) day.sunsetMin - day.sunriseMin else null

    ScreenScaffold(title = "Sun Tools", onBack = onBack) {
        // 1) Location chips
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Choose your location",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    locations.forEachIndexed { i, l ->
                        LocationChip(l.label, selected = i == locIndex) {
                            locIndex = i
                            if (i == 0) gps.refresh()
                        }
                    }
                }
                if (locIndex == 0) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${placeName ?: "GPS location"} · ${gps.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = gps.refresh, shape = RoundedCornerShape(12.dp)) { Text("Refresh GPS") }
                    }
                }
                if (isCustom) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            FormField(
                                label = "Latitude (-90 to 90)",
                                value = customLat,
                                onChange = { customLat = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                                isError = latValue == null,
                                keyboardType = KeyboardType.Text,
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            FormField(
                                label = "Longitude (-180 to 180)",
                                value = customLon,
                                onChange = { customLon = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                                isError = lonValue == null,
                                keyboardType = KeyboardType.Text,
                            )
                        }
                    }
                }
                Text(
                    "%.4f, %.4f · $dateText · UTC%+.1f".format(loc.lat, loc.lon, tzHours),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (loc.zoneId.startsWith("GMT")) {
                    Text(
                        "Time zone estimated from longitude (15° = 1 hour). Real borders and daylight " +
                                "saving may differ by an hour; the sun's position is still exact for the chosen time.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 1b) Clock here (phone) vs. clock at the GPS location
        LocalTimesCard(
            gpsLabel = placeName ?: "GPS location",
            gpsZoneId = locations[0].zoneId,
        )

        // 2) Sun path chart + time slider
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Sun position at ${formatMinutes(hour * 60.0)} (local time)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SunPathChart(loc, doy, tzHours, hour.toDouble())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("12 AM", "6 AM", "12 PM", "6 PM", "12 AM").forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Slider(
                    value = hour,
                    onValueChange = { hour = it },
                    valueRange = 0f..24f,
                )
                OutlinedButton(
                    onClick = { hour = currentHourIn(loc.zoneId) },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Use current time here") }
            }
        }

        // 3) Numbers
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (position.altitude > 0) "Daytime: the sun is up" else "Night: the sun is below the horizon",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRowOnSecondary("Azimuth", "%.1f° (%s)".format(position.azimuth, compassName(position.azimuth)))
                InfoRowOnSecondary("Altitude", "%.1f°".format(position.altitude))
                val polarNote = when {
                    day.allDay -> "Sun up all day"
                    day.allNight -> "Sun does not rise"
                    else -> null
                }
                InfoRowOnSecondary("Sunrise", polarNote ?: formatMinutes(day.sunriseMin))
                InfoRowOnSecondary("Solar noon", formatMinutes(day.noonMin))
                InfoRowOnSecondary("Sunset", polarNote ?: formatMinutes(day.sunsetMin))
                InfoRowOnSecondary(
                    "Daylight",
                    when {
                        day.allDay -> "24h 00m"
                        day.allNight -> "0h 00m"
                        else -> daylightMin?.let {
                            val total = it.roundToInt()
                            "%dh %02dm".format(total / 60, total % 60)
                        } ?: "--"
                    },
                )
                Text(
                    "Azimuth is measured clockwise from north (90° = east, 180° = south). " +
                            "Altitude is the height above the horizon (corrected for air refraction). " +
                            "Solar panels produce the most " +
                            "around solar noon, when the sun is highest.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun InfoRowOnSecondary(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun LocationChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Altitude of the sun over a 24 h day (the arc), with the sun drawn at the chosen time. */
@Composable
private fun SunPathChart(loc: SunLocation, dayOfYear: Int, tzHours: Double, hour: Double) {
    val sky = remember { listOf(SkyTop, SkyUpper, SkyMiddle, SkyHorizon) }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        drawRect(Brush.verticalGradient(sky))

        val horizonY = size.height * 0.82f
        val topPad = size.height * 0.12f
        fun xAt(h: Double) = (h / 24.0 * size.width).toFloat()
        fun yAt(alt: Double) =
            (horizonY - (alt.coerceAtLeast(0.0) / 90.0) * (horizonY - topPad)).toFloat()

        // Ground
        drawRect(
            Skyline.copy(alpha = 0.92f),
            topLeft = Offset(0f, horizonY),
            size = Size(size.width, size.height - horizonY),
        )

        // Daily path (only the part where the sun is above the horizon)
        val path = Path()
        var started = false
        for (i in 0..96) {
            val h = i * 0.25
            val alt = sunPosition(loc, dayOfYear, tzHours, h).altitude
            if (alt >= 0) {
                val x = xAt(h)
                val y = yAt(alt)
                if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
            }
        }
        drawPath(path, Color.White.copy(alpha = 0.65f), style = Stroke(width = 3f, cap = StrokeCap.Round))

        // Sun (or a pale dot on the horizon at night)
        val now = sunPosition(loc, dayOfYear, tzHours, hour)
        val center = Offset(xAt(hour), yAt(now.altitude))
        if (now.altitude > 0) drawSun(center)
        else drawCircle(Color.White.copy(alpha = 0.4f), radius = 14f, center = center)
    }
}

/** Table: Location | Current time | Date | Time zone, for the phone's clock and the GPS location. */
@Composable
private fun LocalTimesCard(gpsLabel: String, gpsZoneId: String) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = System.currentTimeMillis()
        }
    }
    val phoneZone = TimeZone.getDefault()
    val phoneLabel = phoneZone.id.substringAfterLast('/').replace('_', ' ') + " (this phone)"

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Local time",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TimeTableRow("Location", "Current time", "Date", "Time zone", header = true)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TimeTableRow(phoneLabel, timeIn(now, phoneZone), dateIn(now, phoneZone), zoneLabel(now, phoneZone))
            val gpsZone = TimeZone.getTimeZone(gpsZoneId)
            TimeTableRow(gpsLabel, timeIn(now, gpsZone), dateIn(now, gpsZone), zoneLabel(now, gpsZone))
        }
    }
}

@Composable
private fun TimeTableRow(a: String, b: String, c: String, d: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall
    val weight = if (header) FontWeight.Bold else FontWeight.Normal
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(a, Modifier.weight(1.3f), style = style, fontWeight = if (header) weight else FontWeight.Bold, color = color)
        Text(b, Modifier.weight(0.9f), style = style, fontWeight = weight, color = color)
        Text(c, Modifier.weight(1.4f), style = style, fontWeight = weight, color = color)
        Text(d, Modifier.weight(1.1f), style = style, fontWeight = weight, color = color)
    }
}

private fun timeIn(millis: Long, tz: TimeZone): String =
    SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = tz }.format(Date(millis))

private fun dateIn(millis: Long, tz: TimeZone): String =
    SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).apply { timeZone = tz }.format(Date(millis))

/** e.g. "MYT (UTC+8)", "PST (UTC-8)", "IST (UTC+5:30)". */
private fun zoneLabel(millis: Long, tz: TimeZone): String {
    val offsetMin = tz.getOffset(millis) / 60_000
    val sign = if (offsetMin < 0) "-" else "+"
    val h = kotlin.math.abs(offsetMin) / 60
    val m = kotlin.math.abs(offsetMin) % 60
    val utc = "UTC$sign$h" + if (m != 0) ":%02d".format(m) else ""
    if (tz.id.startsWith("GMT")) return "$utc (est.)"
    val abbr = tz.getDisplayName(tz.inDaylightTime(Date(millis)), TimeZone.SHORT, Locale.US)
    return if (abbr.startsWith("GMT")) utc else "$abbr ($utc)"
}
