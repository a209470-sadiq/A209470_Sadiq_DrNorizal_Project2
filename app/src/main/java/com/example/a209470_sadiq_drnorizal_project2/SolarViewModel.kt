package com.example.a209470_sadiq_drnorizal_project2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import java.util.TimeZone

/**
 * ONE ViewModel shared by every screen (created once in [SolarApp]). It connects all 4 pillars:
 *   Room       -> profile, appliances   (saved on the phone)
 *   Sensor     -> coordinates           (from the GPS, see LocationHelper.kt)
 *   Web API    -> live                  (Retrofit, see WeatherApi.kt)
 *   Firestore  -> community             (cloud, see CommunityRepository.kt)
 * AndroidViewModel is used because Room needs the Application context.
 */
class SolarViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val profileDao = db.profileDao()
    private val applianceDao = db.applianceDao()

    // ───────────── ROOM (local) ─────────────
    // Flow from Room -> StateFlow. The UI updates by itself when the database changes.

    val profile: StateFlow<SolarProfile> = profileDao.observe()
        .map { it ?: SolarProfile() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SolarProfile())

    val appliances: StateFlow<List<Appliance>> = applianceDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun updateProfile(newProfile: SolarProfile) {
        viewModelScope.launch { profileDao.save(newProfile.copy(id = 1)) }
    }

    fun updateName(name: String) = updateProfile(profile.value.copy(name = name))

    fun addAppliance(name: String, watts: Int, hoursPerDay: Double) {
        viewModelScope.launch {
            applianceDao.insert(Appliance(name = name, watts = watts, hoursPerDay = hoursPerDay))
        }
    }

    fun removeAppliance(id: Long) {
        viewModelScope.launch { applianceDao.deleteById(id) }
    }

    // ───────────── SENSOR (GPS) + WEB API (Retrofit) ─────────────

    private val _coordinates = MutableStateFlow(DEFAULT_COORDINATES)
    val coordinates: StateFlow<Coordinates> = _coordinates.asStateFlow()

    private val _live = MutableStateFlow(LiveSolarState())
    val live: StateFlow<LiveSolarState> = _live.asStateFlow()

    init {
        loadLive() // load live data for the default location as soon as the app starts
    }

    /** Message shown on the Live Solar screen after the address lookup. */
    private val _addressMessage = MutableStateFlow<String?>(null)
    val addressMessage: StateFlow<String?> = _addressMessage.asStateFlow()

    /** Town name of the current coordinates (reverse geocoding). */
    private val _placeName = MutableStateFlow<String?>("Bangi, Selangor")
    val placeName: StateFlow<String?> = _placeName.asStateFlow()

    /** Real time zone of the current coordinates, from the Open-Meteo API (e.g. "America/Los_Angeles"). */
    private val _locationZoneId = MutableStateFlow<String?>(null)
    val locationZoneId: StateFlow<String?> = _locationZoneId.asStateFlow()

    /**
     * Called when the GPS finds the phone's location.
     * [saveAddress] = true also saves the city/address into the Room profile (Live Solar screen).
     * Sun Tools passes false, so just opening that screen never overwrites what the user typed.
     */
    fun onLocationFound(c: Coordinates, saveAddress: Boolean = true) {
        _coordinates.value = c
        _locationZoneId.value = null // old zone no longer valid until the API answers
        loadLive()
        lookupAddress(c, saveAddress)
    }

    /** SENSOR -> (geocoder) -> place name, and optionally -> ROOM profile. */
    private fun lookupAddress(c: Coordinates, saveAddress: Boolean) {
        if (saveAddress) _addressMessage.value = "Looking up your address..."
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { findAddress(getApplication<Application>(), c) }
            _placeName.value = found?.city
            if (!saveAddress) return@launch
            if (found != null) {
                updateProfile(profile.value.copy(city = found.city, place = found.place))
                _addressMessage.value = "Saved to your profile: ${found.place}"
            } else {
                _addressMessage.value = "Could not find an address for this location (check internet)."
            }
        }
    }

    /** Calls the Open-Meteo API (suspend function, so it runs in a coroutine). */
    fun loadLive() {
        val c = _coordinates.value
        viewModelScope.launch {
            _live.update { it.copy(loading = true, error = null) }
            try {
                val response = WeatherService.api.getForecast(c.lat, c.lon)
                // The API tells us the real time zone of these coordinates (handles daylight saving too).
                response.timezone
                    ?.takeIf { it in TimeZone.getAvailableIDs() && _coordinates.value == c }
                    ?.let { _locationZoneId.value = it }
                val radiationMj = response.daily?.radiationSum?.firstOrNull()
                _live.value = LiveSolarState(
                    data = LiveSolar(
                        tempC = response.current?.temperature,
                        cloudPct = response.current?.cloudCover,
                        sunHours = radiationMj?.let { it / 3.6 }, // MJ/m² -> kWh/m² = peak sun hours
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _live.update { it.copy(loading = false, error = "Could not load live data. Check your internet connection.") }
            }
        }
    }

    /** Copies the live peak sun hours into the saved profile (so kWh and RM use real data). */
    fun applyLiveSunHours() {
        val hours = _live.value.data?.sunHours ?: return
        val rounded = ((hours * 10).roundToInt() / 10.0).coerceAtLeast(0.1)
        updateProfile(profile.value.copy(sunHours = rounded))
    }

    // ───────────── FIRESTORE (cloud) ─────────────

    private val _community = MutableStateFlow<List<SharedSystem>>(emptyList())
    val community: StateFlow<List<SharedSystem>> = _community.asStateFlow()

    private val _communityMessage = MutableStateFlow<String?>(null)
    val communityMessage: StateFlow<String?> = _communityMessage.asStateFlow()

    private var registration: ListenerRegistration? = null

    /** Start listening to the community board (called when the Community screen opens). */
    fun startCommunity() {
        if (registration != null) return
        try {
            registration = CommunityRepository.listen(
                onChange = { _community.value = it },
                onError = { _communityMessage.value = "Could not load the board: $it" },
            )
        } catch (e: Exception) {
            _communityMessage.value = "Firebase is not set up: ${e.message}"
        }
    }

    fun stopCommunity() {
        registration?.remove()
        registration = null
    }

    fun shareToCommunity() {
        try {
            CommunityRepository.share(profile.value) { ok, error ->
                _communityMessage.value =
                    if (ok) "Shared! Your system is on the community board." else "Could not share: $error"
            }
        } catch (e: Exception) {
            _communityMessage.value = "Firebase is not set up: ${e.message}"
        }
    }

    fun removeFromCommunity() {
        try {
            CommunityRepository.remove(profile.value) { ok, error ->
                _communityMessage.value =
                    if (ok) "Your entry was removed." else "Could not remove: $error"
            }
        } catch (e: Exception) {
            _communityMessage.value = "Firebase is not set up: ${e.message}"
        }
    }

    override fun onCleared() {
        stopCommunity()
        super.onCleared()
    }
}
