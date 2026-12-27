package com.example.a209470_sadiq_drnorizal_project2

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Assumed grid emission factor (kg CO₂ per kWh). An estimate, shown as "est." in the app. */
const val CO2_KG_PER_KWH = 0.6

// All data classes of the app in one place.
//  - SolarProfile, Appliance : Room @Entity  -> saved on the phone (local persistence)
//  - Coordinates, LiveSolar  : sensor + web API data (kept in memory)
//  - SharedSystem            : a document in Firebase Firestore (cloud)

/**
 * Room table "profile". There is only ONE row (id = 1): the user's solar system.
 * The computed values below have no backing field, so Room ignores them.
 */
@Entity(tableName = "profile")
data class SolarProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "Solar Explorer",
    val city: String = "Bandar Baru Bangi",
    val place: String = "Evo Mall Bangi",
    val panelCount: Int = 6,
    val panelWatt: Int = 400,
    /** Average peak sun hours per day (Malaysia is roughly 4–5). Can be updated from the live API. */
    val sunHours: Double = 4.5,
    /** How many days the system has been generating. */
    val daysRunning: Int = 30,
    /** Electricity price in RM per kWh (editable; check your own TNB bill). */
    val tariffRm: Double = 0.40,
) {
    val systemKw: Double get() = panelCount * panelWatt / 1000.0

    /** Estimated energy produced per day. */
    val dailyKwh: Double get() = systemKw * sunHours

    /** Total energy accumulated since the system started. */
    val totalKwh: Double get() = dailyKwh * daysRunning

    /** Money saved on the electricity bill, in Ringgit Malaysia. */
    val savingsRm: Double get() = totalKwh * tariffRm

    /** Estimated CO₂ avoided by using solar instead of grid electricity. */
    val co2AvoidedKg: Double get() = totalKwh * CO2_KG_PER_KWH
}

/** Room table "appliances": one row per appliance (e.g. "Air-cond", 1000 W, 6 h/day). */
@Entity(tableName = "appliances")
data class Appliance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val watts: Int,
    val hoursPerDay: Double,
) {
    /** Energy this appliance uses per day. */
    val dailyKwh: Double get() = watts * hoursPerDay / 1000.0
}

/** Total daily energy used by all appliances. */
fun List<Appliance>.totalDailyKwh(): Double = sumOf { it.dailyKwh }

/** How much of the usage the solar production covers, from 0 to 100. */
fun coveragePercent(solarKwh: Double, usageKwh: Double): Double =
    if (usageKwh <= 0.0) 0.0 else (solarKwh / usageKwh * 100.0).coerceAtMost(100.0)

// ───────────── Sensor (GPS) + Web API (Open-Meteo) ─────────────

/** A latitude/longitude pair (from the GPS sensor, or the default location). */
data class Coordinates(val lat: Double, val lon: Double)

/** Default place used until the GPS gives a location: Bandar Baru Bangi. */
val DEFAULT_COORDINATES = Coordinates(2.9167, 101.7833)

/** Live values from the internet for the current coordinates. */
data class LiveSolar(
    val tempC: Double?,
    val cloudPct: Double?,
    /** Estimated peak sun hours today = today's solar radiation (kWh/m²). */
    val sunHours: Double?,
)

/** What the Live Solar screen shows: loading, data, or an error message. */
data class LiveSolarState(
    val loading: Boolean = false,
    val data: LiveSolar? = null,
    val error: String? = null,
)

// ───────────── Cloud (Firestore) ─────────────

/** One entry on the public Community Solar Board (a Firestore document). */
data class SharedSystem(
    val id: String = "",
    val name: String = "",
    val city: String = "",
    val systemKw: Double = 0.0,
    val dailyKwh: Double = 0.0,
    val sunHours: Double = 0.0,
    val timestamp: Long = 0L,
)
