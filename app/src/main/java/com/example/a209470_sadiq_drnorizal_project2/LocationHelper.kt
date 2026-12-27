package com.example.a209470_sadiq_drnorizal_project2

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale

// SENSOR = GPS / location. The phone's location is the input for the live solar data.
// Needs the permissions in AndroidManifest.xml AND the user's permission at runtime.

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

/** Asks the phone for its current position. [onResult] gets null if it could not be found. */
@SuppressLint("MissingPermission") // the caller checks hasLocationPermission() first
fun fetchCurrentLocation(context: Context, onResult: (Coordinates?) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location ->
            onResult(location?.let { Coordinates(it.latitude, it.longitude) })
        }
        .addOnFailureListener { onResult(null) }
}

/** City + full address found from GPS coordinates (reverse geocoding). */
data class FoundAddress(val city: String, val place: String)

/**
 * Turns latitude/longitude into a city and address, e.g. "Bandar Baru Bangi" + "Jalan ..., Selangor".
 * Blocking call: run it on a background thread (the ViewModel uses Dispatchers.IO).
 * Returns null if there is no internet or the phone has no geocoder.
 */
fun findAddress(context: Context, c: Coordinates): FoundAddress? {
    if (!Geocoder.isPresent()) return null
    return try {
        @Suppress("DEPRECATION")
        val a = Geocoder(context, Locale.getDefault()).getFromLocation(c.lat, c.lon, 1)?.firstOrNull()
            ?: return null
        val city = a.locality ?: a.subAdminArea ?: a.adminArea ?: return null
        val place = a.getAddressLine(0) ?: listOfNotNull(a.thoroughfare, a.subLocality).joinToString(", ")
        FoundAddress(city = city, place = place.ifBlank { city })
    } catch (e: Exception) {
        null
    }
}

/** Status text + a function to (re)read the GPS. Returned by [rememberGpsLocator]. */
class GpsLocator(val status: String, val refresh: () -> Unit)

/**
 * Reads the GPS when a screen opens (asks for permission the first time) and sends the
 * coordinates to the ViewModel. Used by Sun Tools so it always matches the emulator/phone location.
 */
@Composable
fun rememberGpsLocator(viewModel: SolarViewModel, autoStart: Boolean = true): GpsLocator {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Using the last known location.") }

    fun fetch() {
        status = "Getting your GPS location..."
        fetchCurrentLocation(context) { found ->
            if (found != null) {
                viewModel.onLocationFound(found, saveAddress = false)
                status = "Using your GPS location."
            } else {
                status = "No GPS fix. On the emulator: Extended controls → Location → Set location."
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) fetch() else status = "Location permission denied. Using the last known location."
    }

    val refresh: () -> Unit = {
        if (hasLocationPermission(context)) fetch()
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    LaunchedEffect(Unit) { if (autoStart) refresh() }
    return GpsLocator(status, refresh)
}
