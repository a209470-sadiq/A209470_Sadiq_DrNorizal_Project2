package com.example.a209470_sadiq_drnorizal_project2

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.pow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

// Sun position maths (Sun Tools, Sun AR, Live Solar, Home). Calculated on the device, no internet.
// Uses the NOAA solar position equations, so it works for any latitude/longitude on Earth.

/** A place on Earth. [zoneId] is a Java time-zone id, so daylight saving is handled. */
data class SunLocation(
    val label: String,
    val lat: Double,
    val lon: Double,
    val zoneId: String,
)

val SunLocations = listOf(
    SunLocation("Malaysia · Bangi", 2.9167, 101.7833, "Asia/Kuala_Lumpur"),
    SunLocation("Malaysia · Kuala Lumpur", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
    SunLocation("Singapore", 1.3521, 103.8198, "Asia/Singapore"),
    SunLocation("Indonesia · Jakarta", -6.2088, 106.8456, "Asia/Jakarta"),
    SunLocation("Thailand · Bangkok", 13.7563, 100.5018, "Asia/Bangkok"),
    SunLocation("Brunei", 4.9031, 114.9398, "Asia/Brunei"),
    SunLocation("Philippines · Manila", 14.5995, 120.9842, "Asia/Manila"),
    SunLocation("Japan · Tokyo", 35.6762, 139.6503, "Asia/Tokyo"),
    SunLocation("India · New Delhi", 28.6139, 77.2090, "Asia/Kolkata"),
    SunLocation("Saudi Arabia · Riyadh", 24.7136, 46.6753, "Asia/Riyadh"),
    SunLocation("UK · London", 51.5074, -0.1278, "Europe/London"),
    SunLocation("USA · New York", 40.7128, -74.0060, "America/New_York"),
    SunLocation("Australia · Sydney", -33.8688, 151.2093, "Australia/Sydney"),
)

/** Sun direction: [azimuth] is degrees clockwise from north, [altitude] is degrees above the horizon. */
data class SunPosition(val azimuth: Double, val altitude: Double)

/**
 * Times are in minutes after local midnight. When the sun never sets (midnight sun) or never
 * rises (polar night), sunrise/sunset are null and [allDay] / [allNight] say which.
 */
data class SunDay(
    val sunriseMin: Double?,
    val noonMin: Double,
    val sunsetMin: Double?,
    val allDay: Boolean = false,
    val allNight: Boolean = false,
)

// ───────────── NOAA solar position algorithm (accurate to about 0.01°, valid worldwide) ─────────────
// Source: NOAA Global Monitoring Laboratory "Solar Calculator" equations (based on Jean Meeus).

/** Declination (degrees) and equation of time (minutes) for a Julian day. */
private fun solarCoordinates(julianDay: Double): Pair<Double, Double> {
    val t = (julianDay - 2451545.0) / 36525.0 // Julian centuries since J2000
    val l0 = (280.46646 + t * (36000.76983 + t * 0.0003032)).mod(360.0)   // mean longitude
    val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)                 // mean anomaly
    val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)            // orbit eccentricity
    val mRad = Math.toRadians(m)
    val center = sin(mRad) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * mRad) * (0.019993 - 0.000101 * t) + sin(3 * mRad) * 0.000289
    val omega = Math.toRadians(125.04 - 1934.136 * t)
    val apparentLong = Math.toRadians(l0 + center - 0.00569 - 0.00478 * sin(omega))
    val obliquity0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
    val obliquity = Math.toRadians(obliquity0 + 0.00256 * cos(omega))

    val declination = Math.toDegrees(asin(sin(obliquity) * sin(apparentLong)))

    val y = tan(obliquity / 2).let { it * it }
    val l0Rad = Math.toRadians(l0)
    val eqTime = 4 * Math.toDegrees(
        y * sin(2 * l0Rad) - 2 * e * sin(mRad) + 4 * e * y * sin(mRad) * cos(2 * l0Rad) -
                0.5 * y * y * sin(4 * l0Rad) - 1.25 * e * e * sin(2 * mRad)
    )
    return declination to eqTime
}

/** Julian day for a day of the CURRENT year at a given UTC hour. */
private fun julianDay(dayOfYear: Int, utcHour: Double): Double {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(Calendar.DAY_OF_YEAR, dayOfYear)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis / 86_400_000.0 + 2440587.5 + utcHour / 24.0
}

/** Light bends in the air, so the sun looks higher than it really is (biggest near the horizon). */
private fun refractionDeg(elevation: Double): Double {
    val tanE = tan(Math.toRadians(elevation))
    val arcSeconds = when {
        elevation > 85.0 -> 0.0
        elevation > 5.0 -> 58.1 / tanE - 0.07 / (tanE * tanE * tanE) + 0.000086 / tanE.pow(5)
        elevation > -0.575 -> 1735.0 + elevation * (-518.2 + elevation * (103.4 + elevation * (-12.79 + elevation * 0.711)))
        else -> -20.774 / tanE
    }
    return arcSeconds / 3600.0
}

/** Sun position at [hour] LOCAL time (UTC offset [tzHours]) on [dayOfYear]. */
fun sunPosition(loc: SunLocation, dayOfYear: Int, tzHours: Double, hour: Double): SunPosition {
    val utcHour = hour - tzHours
    val (declDeg, eqTime) = solarCoordinates(julianDay(dayOfYear, utcHour))
    val lat = Math.toRadians(loc.lat)
    val decl = Math.toRadians(declDeg)

    val trueSolarMin = (utcHour * 60 + eqTime + 4 * loc.lon).mod(1440.0)
    val hourAngle = Math.toRadians(trueSolarMin / 4 - 180)

    val cosZenith = (sin(lat) * sin(decl) + cos(lat) * cos(decl) * cos(hourAngle)).coerceIn(-1.0, 1.0)
    val elevation = 90.0 - Math.toDegrees(acos(cosZenith))
    val azimuth = (Math.toDegrees(
        atan2(sin(hourAngle), cos(hourAngle) * sin(lat) - tan(decl) * cos(lat))
    ) + 180.0).mod(360.0)
    return SunPosition(azimuth, elevation + refractionDeg(elevation))
}

/** Sunrise, solar noon and sunset (local minutes after midnight). */
fun sunDay(loc: SunLocation, dayOfYear: Int, tzHours: Double): SunDay {
    // Solar noon (UTC minutes), refined once with the equation of time at noon.
    var noonUtc = 720 - 4 * loc.lon
    noonUtc = 720 - 4 * loc.lon - solarCoordinates(julianDay(dayOfYear, noonUtc / 60)).second

    /** Minutes from noon to sunrise/sunset, using the sun's declination at [utcMin]. */
    fun halfDay(utcMin: Double): Double? {
        val decl = Math.toRadians(solarCoordinates(julianDay(dayOfYear, utcMin / 60)).first)
        val lat = Math.toRadians(loc.lat)
        // 90.833° = sun's centre 0.833° below the horizon (refraction + sun's radius).
        val c = cos(Math.toRadians(90.833)) / (cos(lat) * cos(decl)) - tan(lat) * tan(decl)
        if (c < -1.0 || c > 1.0) return null
        return 4 * Math.toDegrees(acos(c))
    }

    val noonLocal = noonUtc + tzHours * 60
    val first = halfDay(noonUtc)
    if (first == null) {
        // Midnight sun if the sun is above the horizon at noon, otherwise polar night.
        val up = sunPosition(loc, dayOfYear, tzHours, noonLocal / 60).altitude > 0
        return SunDay(null, noonLocal, null, allDay = up, allNight = !up)
    }
    // Second pass: use the declination at the actual sunrise/sunset time.
    val rise = halfDay(noonUtc - first) ?: first
    val set = halfDay(noonUtc + first) ?: first
    return SunDay(noonLocal - rise, noonLocal, noonLocal + set)
}

/** A whole-hour time zone guessed from longitude (15° = 1 hour), e.g. "GMT+07:00". */
fun estimatedZoneId(lon: Double): String {
    val hours = (lon / 15.0).roundToInt().coerceIn(-12, 14)
    return "GMT%+03d:00".format(hours)
}

internal fun compassName(azimuth: Double): String {
    val names = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    return names[((azimuth + 22.5) / 45).toInt() % 8]
}

internal fun formatMinutes(minutes: Double?): String {
    if (minutes == null) return "--"
    val total = ((minutes.roundToInt() % 1440) + 1440) % 1440
    val h24 = total / 60
    val m = total % 60
    val h12 = (h24 % 12).let { if (it == 0) 12 else it }
    return "%02d:%02d %s".format(h12, m, if (h24 < 12) "AM" else "PM")
}

internal fun currentHourIn(zoneId: String): Float {
    val c = Calendar.getInstance(TimeZone.getTimeZone(zoneId))
    return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60f
}

/** Sun position right now at any coordinates, using the phone's own time zone. */
fun currentSunPosition(lat: Double, lon: Double): SunPosition {
    val tz = TimeZone.getDefault()
    val cal = Calendar.getInstance(tz)
    val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
    val tzHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0
    return sunPosition(SunLocation("Here", lat, lon, tz.id), cal.get(Calendar.DAY_OF_YEAR), tzHours, hour)
}

/** Sunrise, solar noon and sunset today at any coordinates, using the phone's time zone. */
fun currentSunDay(lat: Double, lon: Double): SunDay {
    val tz = TimeZone.getDefault()
    val cal = Calendar.getInstance(tz)
    val tzHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0
    return sunDay(SunLocation("Here", lat, lon, tz.id), cal.get(Calendar.DAY_OF_YEAR), tzHours)
}
