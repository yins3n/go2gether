package com.yugmora.go2gether

import androidx.lifecycle.ViewModel
import com.yugmora.go2gether.location.HyderabadCorridor
import com.yugmora.go2gether.location.LocationPoint
import com.yugmora.go2gether.ui.theme.AppMode
import com.yugmora.go2gether.ui.theme.YugmoraColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ShellUiState(
    val selectedTab: Int = 0,
    val activeMapMode: MapMode? = null,
    val pickupLabel: String = "Botanical Garden Main Gate • East Side",
    val pickupCoords: LocationPoint = HyderabadCorridor.KONDAPUR_DEFAULT,
    val showAuthQuiz: Boolean = false,
    val pendingPinTarget: String? = null, // "HOME" or "WORK"
    val homePinOverride: String? = null,
    val workPinOverride: String? = null
)

/**
 * Holds [AppState] and shell navigation state across configuration changes
 * (rotation, split-screen, dusk/theme toggles).
 */
class YugmoraViewModel : ViewModel() {

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _shell = MutableStateFlow(ShellUiState())
    val shell: StateFlow<ShellUiState> = _shell.asStateFlow()

    fun updateState(newState: AppState) {
        _state.value = newState
    }

    fun updateState(transform: (AppState) -> AppState) {
        _state.update(transform)
    }

    fun selectTab(index: Int) {
        _shell.update { it.copy(selectedTab = index) }
    }

    fun switchMode(mode: AppMode) {
        _state.update { it.copy(appMode = mode) }
        if (mode == AppMode.CAPTAIN) {
            _shell.update { it.copy(selectedTab = 1) }
        }
    }

    fun openMap(mode: MapMode, pinTarget: String? = null) {
        _shell.update {
            it.copy(
                activeMapMode = mode,
                pendingPinTarget = pinTarget
            )
        }
    }

    fun dismissMap() {
        _shell.update { it.copy(activeMapMode = null) }
    }

    fun onLocationConfirmed(landmark: LandmarkGate, side: String) {
        val formatted = "${landmark.name} • $side"
        _shell.update { current ->
            when (current.pendingPinTarget) {
                "HOME" -> current.copy(homePinOverride = formatted, pendingPinTarget = null)
                "WORK" -> current.copy(workPinOverride = formatted, pendingPinTarget = null)
                else -> current.copy(
                    pickupLabel = formatted,
                    pickupCoords = LocationPoint(
                        latitude = landmark.latitude,
                        longitude = landmark.longitude,
                        isFallback = false
                    ),
                    pendingPinTarget = null
                )
            }
        }
    }

    fun completeOnboarding(updatedProfile: OnboardingProfile) {
        _state.update { it.copy(profile = updatedProfile) }
        _shell.update {
            it.copy(
                pickupLabel = updatedProfile.homePin,
                showAuthQuiz = false
            )
        }
    }

    fun updateLiveLocation(point: LocationPoint) {
        _state.update {
            it.copy(
                liveLat = point.latitude,
                liveLng = point.longitude,
                gpsIsFallback = point.isFallback
            )
        }
    }

    fun confirmRide(match: MatchOption) {
        val beacon = SpotMeBeacon(
            otp = "4829",
            plateNumber = match.plateNumber,
            driverName = match.driverName,
            beaconColor = if (match.vehicleType == VehicleType.BIKE) {
                YugmoraColors.BeaconSpotLime
            } else {
                YugmoraColors.BeaconSpotCyan
            },
            beaconLabel = if (match.vehicleType == VehicleType.BIKE) "Neon Lime" else "Electric Cyan"
        )
        _state.update { current ->
            current.copy(
                activeRide = match,
                activeBeacon = beacon,
                activeRideStartedAtMs = System.currentTimeMillis(),
                tripStartLat = current.liveLat,
                tripStartLng = current.liveLng,
                activeTimer = TimerState(
                    type = TimerType.WAITING_PERIOD,
                    label = "Pickup wait",
                    totalSeconds = 180,
                    remainingSeconds = 180
                ),
                lastEvent = null
            )
        }
        _shell.update { it.copy(selectedTab = 1) }
    }

    fun onTimerExpired(expired: TimerState) {
        val ev = CompensationEvent(
            title = "${expired.label} ended",
            detail = "Timer expired — ready for next action.",
            badge = "EXPIRED"
        )
        _state.update { current ->
            current.copy(
                activeTimer = null,
                lastEvent = ev,
                ledger = listOf(ev) + current.ledger
            )
        }
    }
}
