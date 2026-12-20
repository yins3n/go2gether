package com.yugmora.go2gether.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.yugmora.go2gether.BuildConfig
import com.yugmora.go2gether.LandmarkGate
import com.yugmora.go2gether.MapMode
import com.yugmora.go2gether.MockData
import com.yugmora.go2gether.ZoneCell
import com.yugmora.go2gether.ZoneState
import com.yugmora.go2gether.location.HyderabadCorridor
import com.yugmora.go2gether.location.LocationPermissionHandler
import com.yugmora.go2gether.location.LocationPoint
import com.yugmora.go2gether.location.rememberLocationTracker
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun UniversalMapSheet(
    mode: MapMode,
    title: String = when (mode) {
        MapMode.PICK_LOCATION -> "Pin Pickup Location"
        MapMode.ROUTE_PREVIEW -> "Corridor Route Preview"
        MapMode.HOT_ZONES_OVERLAY -> "Hot Zones & Cluster Density"
    },
    initialLocation: LocationPoint? = null,
    pickupLocation: LocationPoint? = null,
    dropLocation: LocationPoint? = null,
    liveLocation: LocationPoint? = null,
    onDismiss: () -> Unit,
    onLocationConfirmed: ((LandmarkGate, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val locationTracker = rememberLocationTracker()

    val hasMapsApiKey = remember {
        BuildConfig.MAPS_API_KEY.trim().isNotEmpty() &&
            !BuildConfig.MAPS_API_KEY.trim().equals("YOUR_API_KEY_HERE", ignoreCase = true)
    }
    val hasPlayServices = remember(context) {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }
    var mapsInitialized by remember { mutableStateOf(false) }
    var isMapLoaded by remember(mode) { mutableStateOf(false) }
    var showMapLoadSlowHint by remember(mode) { mutableStateOf(false) }
    var forceOfflineFallback by remember { mutableStateOf(false) }
    val useLiveGoogleMap = hasMapsApiKey && hasPlayServices && !forceOfflineFallback

    // Explicitly initialize Google Maps SDK before any CameraUpdateFactory/BitmapDescriptorFactory call
    LaunchedEffect(useLiveGoogleMap, context) {
        if (useLiveGoogleMap) {
            runCatching {
                MapsInitializer.initialize(context.applicationContext, MapsInitializer.Renderer.LATEST) {
                    mapsInitialized = true
                }
            }.onFailure {
                forceOfflineFallback = true
            }
        }
    }

    // Surface a helpful diagnostic hint if tiles don't finish loading within 5s
    LaunchedEffect(useLiveGoogleMap, isMapLoaded, mode) {
        showMapLoadSlowHint = false
        if (useLiveGoogleMap && !isMapLoaded) {
            delay(5000L)
            if (!isMapLoaded) {
                showMapLoadSlowHint = true
            }
        }
    }

    // PICK_LOCATION state
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var snappedLandmark by remember { mutableStateOf(MockData.landmarks.first()) }
    var isFlippedSide by remember { mutableStateOf(false) }
    var currentFix by remember { mutableStateOf(initialLocation ?: liveLocation ?: HyderabadCorridor.KONDAPUR_DEFAULT) }
    var pendingCameraTarget by remember { mutableStateOf<LatLng?>(null) }
    var wrongSideWarning by remember { mutableStateOf(false) }

    // HOT_ZONES state
    var driverView by remember { mutableStateOf(true) }
    var selectedZone by remember { mutableStateOf(MockData.zones.first()) }

    val startLatLng = remember(pickupLocation, initialLocation) {
        val base = pickupLocation ?: initialLocation ?: HyderabadCorridor.KONDAPUR_DEFAULT
        LatLng(base.latitude, base.longitude)
    }
    val destLatLng = remember(dropLocation) {
        val base = dropLocation ?: HyderabadCorridor.MINDSPACE_DESTINATION
        LatLng(base.latitude, base.longitude)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            when (mode) {
                MapMode.PICK_LOCATION -> LatLng(currentFix.latitude, currentFix.longitude)
                MapMode.ROUTE_PREVIEW -> LatLng(
                    (startLatLng.latitude + destLatLng.latitude) / 2.0,
                    (startLatLng.longitude + destLatLng.longitude) / 2.0
                )
                MapMode.HOT_ZONES_OVERLAY -> LatLng(17.4562, 78.3665)
            },
            when (mode) {
                MapMode.PICK_LOCATION -> 15.8f
                MapMode.ROUTE_PREVIEW -> 14.0f
                MapMode.HOT_ZONES_OVERLAY -> 13.7f
            }
        )
    }

    fun snapToNearestByLatLng(target: LatLng) {
        val nearest = MockData.landmarks.minByOrNull { lm ->
            HyderabadCorridor.distanceMeters(target.latitude, target.longitude, lm.latitude, lm.longitude)
        }
        if (nearest != null) {
            if (nearest.id != snappedLandmark.id) {
                snappedLandmark = nearest
                isFlippedSide = false
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            wrongSideWarning = HyderabadCorridor.isLikelyWrongSideOfRoad(
                currentFix,
                nearest.latitude,
                nearest.longitude
            )
        }
    }

    // One-shot GPS snap when opening PICK_LOCATION (never calls CameraUpdateFactory before map is ready)
    LaunchedEffect(mode) {
        if (mode == MapMode.PICK_LOCATION) {
            val fix = locationTracker.getCurrentLocation()
            val target = LatLng(fix.latitude, fix.longitude)
            currentFix = fix
            snapToNearestByLatLng(target)
            pendingCameraTarget = target
        }
    }

    // Safely execute camera moves ONLY after GoogleMap reports onMapLoaded
    LaunchedEffect(isMapLoaded, pendingCameraTarget, mode, useLiveGoogleMap) {
        if (!useLiveGoogleMap || !isMapLoaded) return@LaunchedEffect

        if (mode == MapMode.PICK_LOCATION) {
            val target = pendingCameraTarget ?: return@LaunchedEffect
            runCatching {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(target, 15.8f))
            }
            pendingCameraTarget = null
        } else if (mode == MapMode.ROUTE_PREVIEW) {
            val bounds = LatLngBounds.builder()
                .include(startLatLng)
                .include(destLatLng)
                .apply {
                    liveLocation?.let { include(LatLng(it.latitude, it.longitude)) }
                }
                .build()
            runCatching {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 120))
            }
        }
    }

    // Sync real Google Map camera idle -> Magnetic Landmark Pin
    LaunchedEffect(cameraPositionState.isMoving, mode, useLiveGoogleMap, isMapLoaded) {
        if (useLiveGoogleMap && isMapLoaded && mode == MapMode.PICK_LOCATION && !cameraPositionState.isMoving) {
            snapToNearestByLatLng(cameraPositionState.position.target)
        }
    }

    LocationPermissionHandler(
        tracker = locationTracker,
        autoRequest = false,
        onPermissionResult = { granted ->
            if (granted && mode == MapMode.PICK_LOCATION) {
                scope.launch {
                    val fix = locationTracker.getCurrentLocation()
                    val target = LatLng(fix.latitude, fix.longitude)
                    currentFix = fix
                    snapToNearestByLatLng(target)
                    pendingCameraTarget = target
                }
            }
        }
    ) { hasPermission, requestPermission ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(YugmoraColors.ModalOverlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(top = 36.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Column(Modifier.fillMaxSize()) {
                    // ── HEADER ──────────────────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = YugmoraColors.Heading,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = when (mode) {
                                    MapMode.PICK_LOCATION ->
                                        if (useLiveGoogleMap) "Drag map to snap to nearest gate"
                                        else "Drag map to snap to nearest gate (offline fallback)"
                                    MapMode.ROUTE_PREVIEW -> "Kondapur ↔ Mindspace Corridor"
                                    MapMode.HOT_ZONES_OVERLAY ->
                                        if (driverView) "H3 Res-8 demand/supply (no fake surge)"
                                        else "High-supply hubs for Eco walk discount"
                                },
                                color = YugmoraColors.SecondaryText,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close map",
                                tint = YugmoraColors.SecondaryText
                            )
                        }
                    }

                    // Role toggle for Hot Zones mode
                    if (mode == MapMode.HOT_ZONES_OVERLAY) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = driverView,
                                onClick = { driverView = true },
                                label = { Text("Driver View (Hot Zones)", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YugmoraColors.SelectedTier,
                                    selectedLabelColor = YugmoraColors.SelectedTierText,
                                    containerColor = YugmoraColors.UnselectedTier,
                                    labelColor = YugmoraColors.UnselectedTierText
                                )
                            )
                            FilterChip(
                                selected = !driverView,
                                onClick = { driverView = false },
                                label = { Text("Rider View (Best Hubs)", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YugmoraColors.SelectedTier,
                                    selectedLabelColor = YugmoraColors.SelectedTierText,
                                    containerColor = YugmoraColors.UnselectedTier,
                                    labelColor = YugmoraColors.UnselectedTierText
                                )
                            )
                        }
                    }

                    // ── MAP CONTAINER (Google Maps SDK or Offline Fallback) ──
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                        shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                        colors = CardDefaults.cardColors(containerColor = YugmoraColors.MapBackground)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (useLiveGoogleMap) {
                                // ── LIVE GOOGLE MAPS (maps-compose) ─────────
                                val corridorPolyline = remember(startLatLng, destLatLng) {
                                    buildList {
                                        add(startLatLng)
                                        HyderabadCorridor.CORRIDOR_WAYPOINTS.drop(1).dropLast(1).forEach { (lat, lng) ->
                                            add(LatLng(lat, lng))
                                        }
                                        add(destLatLng)
                                    }
                                }
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraPositionState,
                                    properties = MapProperties(isMyLocationEnabled = hasPermission),
                                    uiSettings = MapUiSettings(
                                        zoomControlsEnabled = false,
                                        myLocationButtonEnabled = false,
                                        compassEnabled = false,
                                        mapToolbarEnabled = false
                                    ),
                                    onMapLoaded = { isMapLoaded = true }
                                ) {
                                    // Wait until map SDK is initialized before calling BitmapDescriptorFactory
                                    if (mapsInitialized || isMapLoaded) {
                                        when (mode) {
                                            MapMode.PICK_LOCATION -> {
                                                MockData.landmarks.forEach { lm ->
                                                    val lmPos = LatLng(lm.latitude, lm.longitude)
                                                    Marker(
                                                        state = remember(lm.id) { MarkerState(position = lmPos) },
                                                        title = lm.name,
                                                        snippet = "${lm.roadSide} • ${lm.directionHint}",
                                                        alpha = if (lm.id == snappedLandmark.id) 1f else 0.6f,
                                                        icon = BitmapDescriptorFactory.defaultMarker(
                                                            if (lm.id == snappedLandmark.id) BitmapDescriptorFactory.HUE_GREEN
                                                            else BitmapDescriptorFactory.HUE_AZURE
                                                        )
                                                    )
                                                }
                                            }

                                            MapMode.ROUTE_PREVIEW -> {
                                                Polyline(
                                                    points = corridorPolyline,
                                                    color = YugmoraColors.RouteLine,
                                                    width = 14f
                                                )
                                                Marker(
                                                    state = remember(startLatLng) { MarkerState(position = startLatLng) },
                                                    title = "Pickup",
                                                    snippet = snappedLandmark.name,
                                                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                                                )
                                                Marker(
                                                    state = remember(destLatLng) { MarkerState(position = destLatLng) },
                                                    title = "Drop",
                                                    snippet = "Mindspace Building 12",
                                                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                                                )
                                                liveLocation?.let { live ->
                                                    val liveLatLng = LatLng(live.latitude, live.longitude)
                                                    Marker(
                                                        state = remember(liveLatLng) { MarkerState(position = liveLatLng) },
                                                        title = if (live.isFallback) "Corridor Demo Position" else "Live GPS",
                                                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                                                    )
                                                }
                                            }

                                            MapMode.HOT_ZONES_OVERLAY -> {
                                                MockData.zones.forEach { zone ->
                                                    val isSelected = zone.id == selectedZone.id
                                                    val baseColor = when (zone.state) {
                                                        ZoneState.HOT -> YugmoraColors.Hot
                                                        ZoneState.BALANCED -> YugmoraColors.Balanced
                                                        ZoneState.HIGH_SUPPLY -> YugmoraColors.HighSupply
                                                    }
                                                    val strokeColor = if (isSelected) {
                                                        YugmoraColors.SelectedHexBorder
                                                    } else {
                                                        when (zone.state) {
                                                            ZoneState.HOT -> YugmoraColors.HotBorder
                                                            ZoneState.BALANCED -> YugmoraColors.BalancedBorder
                                                            ZoneState.HIGH_SUPPLY -> YugmoraColors.HighSupplyBorder
                                                        }
                                                    }
                                                    val center = LatLng(zone.latitude, zone.longitude)
                                                    val hexPoints = remember(zone.id) {
                                                        buildGeoHexagon(center, radiusMeters = 360.0)
                                                    }
                                                    Polygon(
                                                        points = hexPoints,
                                                        fillColor = baseColor.copy(alpha = if (isSelected) 0.42f else 0.25f),
                                                        strokeColor = strokeColor,
                                                        strokeWidth = if (isSelected) 7f else 4f,
                                                        clickable = true,
                                                        onClick = { selectedZone = zone }
                                                    )
                                                    Marker(
                                                        state = remember(zone.id) { MarkerState(position = center) },
                                                        title = "${zone.name} (${"%.1f".format(zone.ratio)}x)",
                                                        snippet = "${zone.state.label} • ${zone.demand} riders / ${zone.supply} seats",
                                                        icon = BitmapDescriptorFactory.defaultMarker(
                                                            when (zone.state) {
                                                                ZoneState.HOT -> BitmapDescriptorFactory.HUE_RED
                                                                ZoneState.BALANCED -> BitmapDescriptorFactory.HUE_ORANGE
                                                                ZoneState.HIGH_SUPPLY -> BitmapDescriptorFactory.HUE_GREEN
                                                            }
                                                        ),
                                                        onClick = {
                                                            selectedZone = zone
                                                            false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Loading / slow tile diagnostic banner so map never looks silently blank
                                if (!isMapLoaded) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(YugmoraColors.CardBackground.copy(alpha = 0.94f))
                                            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = YugmoraColors.Primary
                                        )
                                        Text(
                                            text = if (showMapLoadSlowHint) {
                                                "Map slow to load — check Maps SDK, billing & SHA-1"
                                            } else {
                                                "Loading Google Map..."
                                            },
                                            fontSize = 10.sp,
                                            color = YugmoraColors.Subheading,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (showMapLoadSlowHint) {
                                            Text(
                                                text = "Offline",
                                                fontSize = 10.sp,
                                                color = YugmoraColors.Primary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { forceOfflineFallback = true }
                                            )
                                        }
                                    }
                                }
                            } else {
                                // ── STYLED OFFLINE FALLBACK CANVAS ──────────
                                OfflineFallbackMapCanvas(
                                    mode = mode,
                                    panX = panX,
                                    panY = panY,
                                    selectedZone = selectedZone,
                                    onDragDelta = { dx, dy ->
                                        panX = (panX + dx).coerceIn(-220f, 220f)
                                        panY = (panY + dy).coerceIn(-220f, 220f)
                                    },
                                    onDragEnd = { width, height ->
                                        val normX = (0.5f - (panX / width.coerceAtLeast(1))).coerceIn(0f, 1f)
                                        val normY = (0.5f - (panY / height.coerceAtLeast(1))).coerceIn(0f, 1f)
                                        val nearest = MockData.landmarks.minByOrNull { lm ->
                                            hypot((lm.offsetX - normX).toDouble(), (lm.offsetY - normY).toDouble())
                                        }
                                        if (nearest != null && nearest.id != snappedLandmark.id) {
                                            snappedLandmark = nearest
                                            isFlippedSide = false
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onSelectZone = { selectedZone = it }
                                )

                                // Subtle offline key hint pill
                                Text(
                                    text = when {
                                        !hasMapsApiKey -> "Offline Map • Add MAPS_API_KEY in local.properties"
                                        !hasPlayServices -> "Offline Map • Google Play Services unavailable"
                                        else -> "Offline Demo Map • Tap to retry Live Map"
                                    },
                                    color = YugmoraColors.Subheading,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(YugmoraColors.CardBackground.copy(alpha = 0.92f))
                                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(8.dp))
                                        .clickable(enabled = hasMapsApiKey && hasPlayServices) {
                                            forceOfflineFallback = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            // Compact Legend badge for Hot Zones
                            if (mode == MapMode.HOT_ZONES_OVERLAY) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(YugmoraColors.CardBackground)
                                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LegendDot("Hot", YugmoraColors.Hot)
                                    LegendDot("Balanced", YugmoraColors.Balanced)
                                    LegendDot("High Supply", YugmoraColors.HighSupply)
                                }
                            }

                            // My GPS / Re-center button in PICK_LOCATION
                            if (mode == MapMode.PICK_LOCATION) {
                                FloatingActionButton(
                                    onClick = {
                                        if (!hasPermission) {
                                            requestPermission()
                                        } else {
                                            scope.launch {
                                                val fix = locationTracker.getCurrentLocation()
                                                val target = LatLng(fix.latitude, fix.longitude)
                                                currentFix = fix
                                                snapToNearestByLatLng(target)
                                                pendingCameraTarget = target
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    },
                                    containerColor = YugmoraColors.CardBackground,
                                    contentColor = YugmoraColors.Primary,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                        .size(44.dp)
                                ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Snap to My GPS",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Center Magnetic Landmark Pin + Flip Side Tooltip
                            val activeSide = if (isFlippedSide) snappedLandmark.oppositeSide else snappedLandmark.roadSide
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = snappedLandmark.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = "Pickup on $activeSide (${snappedLandmark.directionHint})",
                                            color = YugmoraColors.Focus,
                                            fontSize = 11.sp
                                        )
                                        if (wrongSideWarning) {
                                            Text(
                                                text = "GPS suggests you may be across the road",
                                                color = YugmoraColors.RatingAmber,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF1E293B))
                                                .clickable {
                                                    isFlippedSide = !isFlippedSide
                                                    wrongSideWarning = false
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapHoriz,
                                                contentDescription = null,
                                                tint = YugmoraColors.BeaconSpotLime,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Flip Side of Road",
                                                color = YugmoraColors.BeaconSpotLime,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = YugmoraColors.PickupIcon,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .offset(y = (-4).dp)
                                )
                            }
                        }
                        }
                    }

                    // ── BOTTOM ACTION / INFO CARD ───────────────────
                    when (mode) {
                        MapMode.PICK_LOCATION -> {
                            val activeSide = if (isFlippedSide) snappedLandmark.oppositeSide else snappedLandmark.roadSide
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Snapped Gate: ${snappedLandmark.name} — $activeSide",
                                        color = YugmoraColors.Subheading,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (currentFix.isFallback) "Demo GPS" else "Live GPS",
                                        color = if (currentFix.isFallback) YugmoraColors.SecondaryText else YugmoraColors.Available,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (currentFix.isFallback) YugmoraColors.NeutralBg else YugmoraColors.AvailableBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Button(
                                    onClick = {
                                        onLocationConfirmed?.invoke(snappedLandmark, activeSide)
                                        onDismiss()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                                ) {
                                    Text("Confirm Pickup Pin", color = Color.White)
                                }
                            }
                        }

                        MapMode.HOT_ZONES_OVERLAY -> {
                            ZoneInfoFooter(zone = selectedZone, driverView = driverView)
                        }

                        MapMode.ROUTE_PREVIEW -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Kondapur → Mindspace", fontWeight = FontWeight.Bold, color = YugmoraColors.Heading)
                                    Text(
                                        text = "ETA: 14 min (Bike) • 28 min (Car)",
                                        color = YugmoraColors.Secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Button(
                                    onClick = onDismiss,
                                    colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                                ) {
                                    Text("Done", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineFallbackMapCanvas(
    mode: MapMode,
    panX: Float,
    panY: Float,
    selectedZone: ZoneCell,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: (Int, Int) -> Unit,
    onSelectZone: (ZoneCell) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mode) {
                if (mode == MapMode.PICK_LOCATION) {
                    detectDragGestures(
                        onDragEnd = { onDragEnd(size.width, size.height) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount.x, dragAmount.y)
                        }
                    )
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ox = if (mode == MapMode.PICK_LOCATION) panX else 0f
            val oy = if (mode == MapMode.PICK_LOCATION) panY else 0f

            // Water patch (Durgam Cheruvu / lake styling)
            drawCircle(
                color = YugmoraColors.MapWater,
                radius = w * 0.22f,
                center = Offset(w * 0.85f + ox * 0.4f, h * 0.18f + oy * 0.4f)
            )

            // Secondary roads
            listOf(0.2f, 0.42f, 0.65f, 0.82f).forEach { rx ->
                drawLine(
                    color = YugmoraColors.MapRoads,
                    start = Offset(w * rx + ox, 0f),
                    end = Offset(w * (rx + 0.08f) + ox, h),
                    strokeWidth = 8f
                )
            }
            listOf(0.22f, 0.48f, 0.72f).forEach { ry ->
                drawLine(
                    color = YugmoraColors.MapRoads,
                    start = Offset(0f, h * ry + oy),
                    end = Offset(w, h * (ry - 0.05f) + oy),
                    strokeWidth = 8f
                )
            }

            // Main arterial corridor road
            drawLine(
                color = YugmoraColors.MainRoads,
                start = Offset(w * 0.08f + ox, h * 0.82f + oy),
                end = Offset(w * 0.92f + ox, h * 0.16f + oy),
                strokeWidth = 22f,
                cap = StrokeCap.Round
            )

            if (mode == MapMode.ROUTE_PREVIEW) {
                val start = Offset(w * 0.22f, h * 0.70f)
                val end = Offset(w * 0.76f, h * 0.28f)
                drawLine(
                    color = YugmoraColors.RouteLine,
                    start = start,
                    end = end,
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = YugmoraColors.PickupIcon, radius = 14f, center = start)
                drawCircle(color = Color.White, radius = 6f, center = start)
                drawCircle(color = YugmoraColors.DropIcon, radius = 14f, center = end)
                drawCircle(color = Color.White, radius = 6f, center = end)
            }

            if (mode == MapMode.HOT_ZONES_OVERLAY) {
                val centers = listOf(
                    Offset(w * 0.28f, h * 0.36f),
                    Offset(w * 0.56f, h * 0.28f),
                    Offset(w * 0.34f, h * 0.66f),
                    Offset(w * 0.68f, h * 0.58f)
                )
                val hexRadius = w * 0.16f
                MockData.zones.forEachIndexed { idx, zone ->
                    val c = centers.getOrElse(idx) { centers.first() }
                    val isSelected = zone.id == selectedZone.id
                    val fill = when (zone.state) {
                        ZoneState.HOT -> YugmoraColors.Hot
                        ZoneState.BALANCED -> YugmoraColors.Balanced
                        ZoneState.HIGH_SUPPLY -> YugmoraColors.HighSupply
                    }.copy(alpha = if (isSelected) 0.42f else 0.24f)
                    val borderColor = if (isSelected) {
                        YugmoraColors.SelectedHexBorder
                    } else {
                        when (zone.state) {
                            ZoneState.HOT -> YugmoraColors.HotBorder
                            ZoneState.BALANCED -> YugmoraColors.BalancedBorder
                            ZoneState.HIGH_SUPPLY -> YugmoraColors.HighSupplyBorder
                        }
                    }
                    val hexPath = buildHexPath(c, hexRadius)
                    drawPath(path = hexPath, color = fill)
                    drawPath(path = hexPath, color = borderColor, style = Stroke(width = if (isSelected) 6f else 3f))
                }
            }
        }

        // Overlay labels for offline HOT_ZONES_OVERLAY (tappable)
        if (mode == MapMode.HOT_ZONES_OVERLAY) {
            val zoneOffsets = listOf(
                IntOffset(48, 140),
                IntOffset(320, 100),
                IntOffset(90, 320),
                IntOffset(350, 280)
            )
            MockData.zones.forEachIndexed { idx, zone ->
                val isSelected = zone.id == selectedZone.id
                val offset = zoneOffsets.getOrElse(idx) { IntOffset(60, 120) }
                val dotColor = when (zone.state) {
                    ZoneState.HOT -> YugmoraColors.Hot
                    ZoneState.BALANCED -> YugmoraColors.Balanced
                    ZoneState.HIGH_SUPPLY -> YugmoraColors.HighSupply
                }
                Box(
                    modifier = Modifier
                        .offset { offset }
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) YugmoraColors.SelectedHex else YugmoraColors.CardBackground)
                        .border(
                            1.dp,
                            if (isSelected) YugmoraColors.SelectedHexBorder else YugmoraColors.Border,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectZone(zone) }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else dotColor)
                        )
                        Text(
                            text = "${zone.name} (${"%.1f".format(zone.ratio)}x)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else YugmoraColors.Heading
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, fontSize = 10.sp, color = YugmoraColors.BodyText)
    }
}

@Composable
private fun ZoneInfoFooter(zone: ZoneCell, driverView: Boolean) {
    val badgeBg = when (zone.state) {
        ZoneState.HOT -> YugmoraColors.UnavailableBg
        ZoneState.BALANCED -> YugmoraColors.PendingBg
        ZoneState.HIGH_SUPPLY -> YugmoraColors.AvailableBg
    }
    val badgeFg = when (zone.state) {
        ZoneState.HOT -> YugmoraColors.HotBorder
        ZoneState.BALANCED -> YugmoraColors.BalancedBorder
        ZoneState.HIGH_SUPPLY -> YugmoraColors.HighSupplyBorder
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = YugmoraColors.SecondaryBg),
        shape = RoundedCornerShape(YugmoraSpacing.CardRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(zone.name, fontWeight = FontWeight.Bold, color = YugmoraColors.Heading, fontSize = 15.sp)
                Text(
                    text = zone.state.label,
                    color = badgeFg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text("Top flow → ${zone.destination}", color = YugmoraColors.SecondaryText, fontSize = 12.sp)
            Text(
                text = "Demand: ${zone.demand} riders  •  Supply: ${zone.supply} seats  •  Ratio: ${"%.1f".format(zone.ratio)}x",
                color = YugmoraColors.Subheading,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (driverView) "Driver tip: ${zone.actionHint}" else "Rider tip: Walk 200m to nearest High Supply hub for Eco discount.",
                color = YugmoraColors.Secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun buildGeoHexagon(center: LatLng, radiusMeters: Double): List<LatLng> {
    val latOffsetPerMeter = 1.0 / 111_320.0
    val lngOffsetPerMeter = 1.0 / (111_320.0 * cos(Math.toRadians(center.latitude)).coerceAtLeast(0.1))
    return (0..5).map { i ->
        val angleRad = (60 * i - 30) * PI / 180.0
        val dx = radiusMeters * cos(angleRad)
        val dy = radiusMeters * sin(angleRad)
        LatLng(
            center.latitude + dy * latOffsetPerMeter,
            center.longitude + dx * lngOffsetPerMeter
        )
    }
}

private fun buildHexPath(center: Offset, radius: Float): Path {
    return Path().apply {
        for (i in 0..5) {
            val angleRad = (60 * i - 30) * PI / 180.0
            val x = center.x + (radius * cos(angleRad)).toFloat()
            val y = center.y + (radius * sin(angleRad)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
