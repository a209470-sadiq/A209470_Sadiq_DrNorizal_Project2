package com.example.a209470_sadiq_drnorizal_project2

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Screen 8: SENSOR (GPS) + WEB API (Open-Meteo).
//   1. Tap "Use my GPS location"  -> ask permission -> LocationHelper gets lat/lon
//   2. The ViewModel sends lat/lon to the API -> live temperature, cloud cover, sun hours
//   3. "Use live sun hours" saves the real sun hours into the profile (Room)

@Composable
fun LiveSolarScreen(viewModel: SolarViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val live by viewModel.live.collectAsState()
    val coords by viewModel.coordinates.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val addressMessage by viewModel.addressMessage.collectAsState()

    var status by rememberSaveable { mutableStateOf("Using the default location (Bangi).") }
    var applied by rememberSaveable { mutableStateOf(false) }

    fun requestLocation() {
        status = "Getting your location..."
        fetchCurrentLocation(context) { found ->
            if (found != null) {
                viewModel.onLocationFound(found)
                status = "Using your GPS location."
                applied = false
            } else {
                status = "Could not get a location. Turn on location (on the emulator, set one in Extended controls)."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) requestLocation() else status = "Location permission was denied."
    }

    val data = live.data
    val day = currentSunDay(coords.lat, coords.lon)

    ScreenScaffold(title = "Live Solar", onBack = onBack) {
        // 1) Location (sensor)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Your location (GPS sensor)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Latitude %.4f, Longitude %.4f".format(coords.lat, coords.lon),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${profile.city} · ${profile.place}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                addressMessage?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Button(
                    onClick = {
                        if (hasLocationPermission(context)) {
                            requestLocation()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Use my GPS location") }
            }
        }

        // 2) Live data (web API)
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Live data from the internet", style = MaterialTheme.typography.titleMedium)
                    if (live.loading) CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                }

                if (live.error != null) {
                    Text(live.error ?: "", style = MaterialTheme.typography.bodyMedium)
                }

                if (data != null) {
                    LiveRow("Temperature", data.tempC?.let { "%.1f °C".format(it) } ?: "--")
                    LiveRow("Cloud cover", data.cloudPct?.let { "%.0f%%".format(it) } ?: "--")
                    LiveRow("Peak sun hours today", data.sunHours?.let { "%.1f h".format(it) } ?: "--")
                    LiveRow("Solar outlook", solarOutlook(data.sunHours))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    LiveRow("Sun hours in your profile", "%.1f h".format(profile.sunHours))
                    LiveRow("Your daily energy", "%.1f kWh".format(profile.dailyKwh))
                } else if (!live.loading && live.error == null) {
                    Text("No data yet.", style = MaterialTheme.typography.bodyMedium)
                }

                Button(
                    onClick = {
                        viewModel.applyLiveSunHours()
                        applied = true
                    },
                    enabled = data?.sunHours != null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Use live sun hours in my calculations") }

                OutlinedButton(
                    onClick = { viewModel.loadLive() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Refresh") }

                if (applied) {
                    Text(
                        "Saved. Your kWh and Ringgit now use today's real sun hours.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    "Weather data by Open-Meteo.com",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        // 3) Smart tip (uses the sun maths from SunMath.kt for your coordinates)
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
                Text("Best time to use power", style = MaterialTheme.typography.titleMedium)
                LiveRow("Sunrise", formatMinutes(day.sunriseMin))
                LiveRow("Solar noon", formatMinutes(day.noonMin))
                LiveRow("Sunset", formatMinutes(day.sunsetMin))
                Text(
                    "Run heavy appliances such as the washing machine around " +
                            "${formatMinutes(day.noonMin)} to use the most solar power.",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Plain-language rating of today's peak sun hours. */
private fun solarOutlook(sunHours: Double?): String = when {
    sunHours == null -> "--"
    sunHours >= 4.5 -> "Excellent"
    sunHours >= 3.5 -> "Good"
    sunHours >= 2.5 -> "Fair"
    else -> "Low"
}

@Composable
private fun LiveRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
