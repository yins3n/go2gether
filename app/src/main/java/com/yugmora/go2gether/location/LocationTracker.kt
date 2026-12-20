package com.yugmora.go2gether.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight immutable GPS coordinate snapshot used across the map,
 * active trip ETA/gate verification, and anti-collusion checks.
 */
data class LocationPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float = 0f,
    val timestampMs: Long = System.currentTimeMillis(),
    val isFallback: Boolean = false
)

/**
 * Default Hyderabad Kondapur ↔ Mindspace corridor coordinates and pure-Kotlin
 * geospatial utilities (Haversine distance, wrong-side-of-road check).
 */
object HyderabadCorridor {
    val KONDAPUR_DEFAULT = LocationPoint(
        latitude = 17.4567,
        longitude = 78.3612,
        accuracyMeters = 25f,
        isFallback = true
    )

    val MINDSPACE_DESTINATION = LocationPoint(
        latitude = 17.4435,
        longitude = 78.3772,
        accuracyMeters = 25f,
        isFallback = true
    )

    val CORRIDOR_WAYPOINTS = listOf(
        Pair(17.4567, 78.3612), // Botanical Garden Main Gate
        Pair(17.4582, 78.3688), // Kothaguda Junction
        Pair(17.4483, 78.3806), // Hitec City Metro Exit B
        Pair(17.4435, 78.3772)  // Mindspace Building 12
    )

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(a: LocationPoint, b: LocationPoint): Double =
        distanceMeters(a.latitude, a.longitude, b.latitude, b.longitude)

    fun distanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val h = sin(dLat / 2).pow(2) + cos(rLat1) * cos(rLat2) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /**
     * Heuristic check for whether a user appears across the arterial carriageway
     * from a snapped pickup gate (between ~28m and ~160m lateral/radial offset).
     */
    fun isLikelyWrongSideOfRoad(
        current: LocationPoint,
        gateLat: Double,
        gateLng: Double
    ): Boolean {
        if (current.isFallback) return false
        val dist = distanceMeters(current.latitude, current.longitude, gateLat, gateLng)
        return dist in 28.0..160.0
    }

    /**
     * Returns true when a driver is confirmed physically at the pickup gate
     * (within 100m, or simulated true if GPS fell back during indoor demo).
     */
    fun isDriverAtGate(
        driver: LocationPoint,
        gateLat: Double,
        gateLng: Double,
        thresholdMeters: Double = 100.0
    ): Boolean {
        if (driver.isFallback) return true
        return distanceMeters(driver.latitude, driver.longitude, gateLat, gateLng) <= thresholdMeters
    }
}

/**
 * Foreground location wrapper around Google Play Services [FusedLocationProviderClient].
 * Supports one-shot location snapping and periodic live updates with graceful fallback
 * to default Hyderabad corridor coordinates when permission is denied or GPS is unavailable.
 */
class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private var activeCallback: LocationCallback? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * One-shot high-accuracy fix for snapping pickup pins when opening PICK_LOCATION.
     * Gracefully falls back to last known location, then [HyderabadCorridor.KONDAPUR_DEFAULT].
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(
        fallback: LocationPoint = HyderabadCorridor.KONDAPUR_DEFAULT
    ): LocationPoint {
        if (!hasLocationPermission()) return fallback

        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            try {
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            if (cont.isActive) {
                                cont.resume(
                                    LocationPoint(
                                        latitude = location.latitude,
                                        longitude = location.longitude,
                                        accuracyMeters = location.accuracy,
                                        timestampMs = location.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
                                        isFallback = false
                                    )
                                )
                            }
                        } else {
                            fetchLastKnownOrFallback(fallback) { point ->
                                if (cont.isActive) cont.resume(point)
                            }
                        }
                    }
                    .addOnFailureListener {
                        fetchLastKnownOrFallback(fallback) { point ->
                            if (cont.isActive) cont.resume(point)
                        }
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(fallback)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchLastKnownOrFallback(
        fallback: LocationPoint,
        onResult: (LocationPoint) -> Unit
    ) {
        if (!hasLocationPermission()) {
            onResult(fallback)
            return
        }
        try {
            fusedClient.lastLocation
                .addOnSuccessListener { last ->
                    if (last != null) {
                        onResult(
                            LocationPoint(
                                latitude = last.latitude,
                                longitude = last.longitude,
                                accuracyMeters = last.accuracy,
                                timestampMs = last.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
                                isFallback = false
                            )
                        )
                    } else {
                        onResult(fallback)
                    }
                }
                .addOnFailureListener { onResult(fallback) }
        } catch (_: SecurityException) {
            onResult(fallback)
        }
    }

    /**
     * Streams live lat/lng updates every [intervalMs] milliseconds during active trips
     * (used for ETA, wrong-side-of-road checks, no-show distance checks, and anti-collusion GPS checks).
     */
    @SuppressLint("MissingPermission")
    fun startLiveUpdates(
        intervalMs: Long = 4000L,
        fallback: LocationPoint = HyderabadCorridor.KONDAPUR_DEFAULT,
        onUpdate: (LocationPoint) -> Unit
    ) {
        stopLiveUpdates()

        if (!hasLocationPermission()) {
            onUpdate(fallback)
            return
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis((intervalMs / 2L).coerceAtLeast(1000L))
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onUpdate(
                    LocationPoint(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = loc.accuracy,
                        timestampMs = loc.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
                        isFallback = false
                    )
                )
            }
        }

        activeCallback = callback
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener { onUpdate(fallback) }
        } catch (_: SecurityException) {
            activeCallback = null
            onUpdate(fallback)
        }
    }

    fun stopLiveUpdates() {
        activeCallback?.let { callback ->
            fusedClient.removeLocationUpdates(callback)
        }
        activeCallback = null
    }

    /**
     * Cold Flow wrapper around [startLiveUpdates] for coroutine collection.
     */
    fun locationFlow(
        intervalMs: Long = 4000L,
        fallback: LocationPoint = HyderabadCorridor.KONDAPUR_DEFAULT
    ): Flow<LocationPoint> = callbackFlow {
        startLiveUpdates(intervalMs = intervalMs, fallback = fallback) { point ->
            trySend(point)
        }
        awaitClose { stopLiveUpdates() }
    }
}

/**
 * Remembers a lifecycle-safe [LocationTracker] scoped to the current composition.
 * Automatically stops active GPS callbacks when disposed.
 */
@Composable
fun rememberLocationTracker(): LocationTracker {
    val context = LocalContext.current.applicationContext
    val tracker = remember(context) { LocationTracker(context) }
    DisposableEffect(tracker) {
        onDispose { tracker.stopLiveUpdates() }
    }
    return tracker
}

/**
 * Compose-friendly runtime permission handler for foreground location access
 * (`ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`).
 */
@Composable
fun LocationPermissionHandler(
    tracker: LocationTracker = rememberLocationTracker(),
    autoRequest: Boolean = false,
    onPermissionResult: (Boolean) -> Unit = {},
    content: @Composable (hasPermission: Boolean, requestPermission: () -> Unit) -> Unit
) {
    var hasPermission by remember(tracker) { mutableStateOf(tracker.hasLocationPermission()) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        onPermissionResult(granted)
    }

    val requestPermission = remember(launcher) {
        {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(autoRequest) {
        if (autoRequest && !hasPermission) {
            requestPermission()
        }
    }

    content(hasPermission, requestPermission)
}
