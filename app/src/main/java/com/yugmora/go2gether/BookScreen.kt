package com.yugmora.go2gether.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.yugmora.go2gether.AppState
import com.yugmora.go2gether.CompensationEvent
import com.yugmora.go2gether.MapMode
import com.yugmora.go2gether.MockData
import com.yugmora.go2gether.PenaltyScenario
import com.yugmora.go2gether.TimerType
import com.yugmora.go2gether.VehicleType
import com.yugmora.go2gether.location.HyderabadCorridor
import com.yugmora.go2gether.location.LocationPoint
import com.yugmora.go2gether.logic.PenaltyContext
import com.yugmora.go2gether.logic.PenaltyEngine
import com.yugmora.go2gether.ui.components.CaptainActionStack
import com.yugmora.go2gether.ui.components.HelmetGearChips
import com.yugmora.go2gether.ui.components.SlideToAcceptPill
import com.yugmora.go2gether.ui.components.SpotMeBeaconCard
import com.yugmora.go2gether.ui.theme.AppMode
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun BookScreen(
    state: AppState,
    onUpdateState: (AppState) -> Unit,
    onOpenMap: (MapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.appMode == AppMode.CAPTAIN) {
        CaptainBookView(state = state, onUpdateState = onUpdateState, onOpenMap = onOpenMap, modifier = modifier)
    } else {
        RiderBookView(state = state, onUpdateState = onUpdateState, onOpenMap = onOpenMap, modifier = modifier)
    }
}

@Composable
private fun RiderBookView(
    state: AppState,
    onUpdateState: (AppState) -> Unit,
    onOpenMap: (MapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCancelModal by remember { mutableStateOf(false) }
    var simulateRainTraffic by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(YugmoraColors.Background)
            .padding(YugmoraSpacing.ScreenPad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val active = state.activeRide
        val beacon = state.activeBeacon

        if (active == null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                    shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No Active Trip", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = YugmoraColors.Heading)
                        Text(
                            "Confirm a cost-sharing match on the Ride tab to unlock your live Spot-Me Beacon, giant OTP card, and symmetrical trip recovery tools.",
                            fontSize = 13.sp,
                            color = YugmoraColors.BodyText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenMap(MapMode.PICK_LOCATION) },
                                colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                            ) { Text("Pin Pickup Gate", color = Color.White) }
                            OutlinedButton(onClick = { onOpenMap(MapMode.ROUTE_PREVIEW) }) {
                                Text("Preview Corridor", color = YugmoraColors.Primary)
                            }
                        }
                    }
                }
            }
        } else {
            val totalFare = (active.baseFare + state.selectedTier.extraFare + state.handoffMode.adjustment).coerceAtLeast(20)
            val gpsMovedMeters = if (state.tripStartLat != null && state.tripStartLng != null && !state.gpsIsFallback) {
                HyderabadCorridor.distanceMeters(state.tripStartLat, state.tripStartLng, state.liveLat, state.liveLng)
            } else {
                250.0 // Default verified corridor movement when indoors/offline demo
            }

            // Color-Sync "Spot Me" Beacon + Giant OTP Card
            if (beacon != null) {
                item { SpotMeBeaconCard(beacon = beacon) }
            }

            // Active Trip Summary + Symmetrical Recovery Buttons
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                    shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("ACTIVE TRIP", color = YugmoraColors.ActiveStatus, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${active.driverName} • ${active.vehicle}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YugmoraColors.Heading)
                                Text("Locked: ${state.selectedTier.label} • ${state.handoffMode.label} • ₹$totalFare share", fontSize = 12.sp, color = YugmoraColors.SecondaryText)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${active.etaMinutes}m ETA",
                                    color = YugmoraColors.Secondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (state.gpsIsFallback) "Demo GPS" else "Live GPS",
                                    color = if (state.gpsIsFallback) YugmoraColors.SecondaryText else YugmoraColors.Available,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onOpenMap(MapMode.ROUTE_PREVIEW) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = YugmoraColors.Primary)
                            Text("  View Live Corridor Route", color = YugmoraColors.Primary)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val newRides = state.ridesCompleted + 1
                                    val unlockNow = newRides >= 3 && !state.referralUnlocked
                                    val newStars = (state.stampCard.filledStars + 1).coerceAtMost(state.stampCard.totalSlots)
                                    val ev = CompensationEvent(
                                        "Trip Completed!",
                                        if (unlockNow) "Streak +1 • Ride #3 UNLOCKED ₹100 Corridor Referral!"
                                        else "Streak +1 • +${active.co2SavedKg} kg CO₂ saved • Tipping optional post-trip",
                                        "+1 STAMP"
                                    )
                                    onUpdateState(
                                        state.copy(
                                            activeRide = null,
                                            activeBeacon = null,
                                            activeRideStartedAtMs = null,
                                            tripStartLat = null,
                                            tripStartLng = null,
                                            ridesCompleted = newRides,
                                            streakDays = state.streakDays + 1,
                                            co2TotalKg = state.co2TotalKg + active.co2SavedKg,
                                            inrSavedTotal = state.inrSavedTotal + 60,
                                            referralUnlocked = state.referralUnlocked || unlockNow,
                                            stampCard = state.stampCard.copy(filledStars = newStars),
                                            lastEvent = ev,
                                            ledger = listOf(ev) + state.ledger
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Available)
                            ) { Text("Complete Ride", color = Color.White) }

                            OutlinedButton(
                                onClick = {
                                    val res = PenaltyEngine.evaluate(
                                        state = state,
                                        scenario = PenaltyScenario.DRIVER_DELAY_OVER_10M,
                                        context = PenaltyContext(
                                            fareInr = totalFare,
                                            driverDelayMinutes = 12,
                                            heavyTrafficOrRainConfirmed = simulateRainTraffic,
                                            gpsMovedMeters = gpsMovedMeters,
                                            samePairCancelCount = state.samePairCancelCount
                                        )
                                    )
                                    onUpdateState(res.updatedState)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(">10m Delay", color = YugmoraColors.Pending) }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = simulateRainTraffic,
                                onCheckedChange = { simulateRainTraffic = it }
                            )
                            Text(
                                text = "GPS confirms heavy traffic/rain (waives driver delay dip)",
                                fontSize = 11.sp,
                                color = YugmoraColors.SecondaryText
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val res = PenaltyEngine.evaluate(
                                        state = state,
                                        scenario = PenaltyScenario.LATE_DRIVER_CANCEL,
                                        context = PenaltyContext(
                                            fareInr = totalFare,
                                            isNonEmergency = true,
                                            gpsMovedMeters = gpsMovedMeters,
                                            samePairCancelCount = state.samePairCancelCount
                                        )
                                    )
                                    onUpdateState(res.updatedState)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Driver Cancel", color = YugmoraColors.BodyText) }

                            Button(
                                onClick = { showCancelModal = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.CancelButton)
                            ) { Text("Cancel Ride", color = Color.White) }
                        }

                        // Extra symmetrical scenarios for live demo & QA
                        Text(
                            text = "Additional Recovery Scenarios",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = YugmoraColors.SecondaryText
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val res = PenaltyEngine.evaluate(
                                        state = state,
                                        scenario = PenaltyScenario.DRIVER_NO_SHOW_WRONG_GATE,
                                        context = PenaltyContext(
                                            fareInr = totalFare,
                                            gpsMovedMeters = gpsMovedMeters,
                                            samePairCancelCount = state.samePairCancelCount
                                        )
                                    )
                                    onUpdateState(res.updatedState)
                                }
                            ) { Text("Wrong Gate / No-Show", fontSize = 11.sp, color = YugmoraColors.Hot) }

                            if (active.vehicleType == VehicleType.BIKE && active.helmetProvided) {
                                OutlinedButton(
                                    onClick = {
                                        val res = PenaltyEngine.evaluate(
                                            state = state,
                                            scenario = PenaltyScenario.MISSING_SECOND_HELMET,
                                            context = PenaltyContext(
                                                fareInr = totalFare,
                                                bikeMarkedExtraHelmetReady = true,
                                                gpsMovedMeters = gpsMovedMeters
                                            )
                                        )
                                        onUpdateState(res.updatedState)
                                    }
                                ) { Text("No 2nd Helmet", fontSize = 11.sp, color = YugmoraColors.Pending) }
                            }

                            OutlinedButton(
                                onClick = {
                                    val res = PenaltyEngine.evaluate(
                                        state = state,
                                        scenario = PenaltyScenario.MID_TRIP_BREAKDOWN_RAIN,
                                        context = PenaltyContext(
                                            fareInr = totalFare,
                                            verifiedBreakdownOrRain = true,
                                            tripProgressFraction = 0.45f
                                        )
                                    )
                                    onUpdateState(res.updatedState)
                                }
                            ) { Text("Rain / Breakdown", fontSize = 11.sp, color = YugmoraColors.Secondary) }

                            OutlinedButton(
                                onClick = {
                                    val res = PenaltyEngine.evaluate(
                                        state = state,
                                        scenario = PenaltyScenario.LATE_RIDER_CANCEL,
                                        context = PenaltyContext(
                                            fareInr = totalFare,
                                            gpsMovedMeters = 42.0, // <100m triggers anti-collusion guard
                                            samePairCancelCount = state.samePairCancelCount
                                        )
                                    )
                                    onUpdateState(res.updatedState)
                                }
                            ) { Text("Test Anti-Collusion (<100m)", fontSize = 11.sp, color = YugmoraColors.ErrorText) }
                        }
                    }
                }
            }
        }

        // Last compensation / recovery event banner
        state.lastEvent?.let { ev ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(ev.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(ev.detail, color = YugmoraColors.Placeholder, fontSize = 11.sp)
                        }
                        Text(ev.badge, color = YugmoraColors.BeaconSpotLime, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    // Cancel Recovery Modal (outside LazyColumn, exact #0F172A8C overlay + warning/recovery palette)
    val activeForModal = state.activeRide
    if (showCancelModal && activeForModal != null) {
        val totalFare = (activeForModal.baseFare + state.selectedTier.extraFare + state.handoffMode.adjustment).coerceAtLeast(20)
        val elapsedSec = state.activeRideStartedAtMs?.let {
            ((System.currentTimeMillis() - it) / 1000L).toInt().coerceAtLeast(0)
        } ?: 180
        val gpsMovedMeters = if (state.tripStartLat != null && state.tripStartLng != null && !state.gpsIsFallback) {
            HyderabadCorridor.distanceMeters(state.tripStartLat, state.tripStartLng, state.liveLat, state.liveLng)
        } else {
            250.0
        }
        val inGrace = elapsedSec < PenaltyEngine.GRACE_WINDOW_SECONDS
        val cappedFee = PenaltyEngine.cappedCancelFee(totalFare)

        Dialog(onDismissRequest = { showCancelModal = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, YugmoraColors.Border, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(YugmoraColors.WarningBg)
                                .padding(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = YugmoraColors.WarningIcon)
                        }
                        Column {
                            Text("Cancel Active Ride?", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = YugmoraColors.Heading)
                            Text(
                                text = if (inGrace) "Grace window active (${elapsedSec}s / 120s)" else "Past 2m grace window (${elapsedSec}s)",
                                fontSize = 11.sp,
                                color = if (inGrace) YugmoraColors.Available else YugmoraColors.WarningIcon,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = if (inGrace) {
                            "Cancel now for ₹0 fee and no reliability score impact."
                        } else {
                            "Late-cancel fee is ₹$cappedFee (10% of ₹$totalFare, max ₹100 per MVAG 2025)."
                        },
                        fontSize = 12.sp,
                        color = YugmoraColors.SecondaryText
                    )
                    Text(
                        text = if (inGrace) {
                            "Driver Recovery: Captain returns immediately to top of corridor queue."
                        } else {
                            "Driver Recovery (FR-C3): Captain receives ₹30 deadhead fuel credit + 6 free hours on their 0%-commission pass."
                        },
                        fontSize = 12.sp,
                        color = YugmoraColors.RecoveryText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(YugmoraColors.RecoveryBg)
                            .padding(10.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showCancelModal = false },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                        ) { Text("Keep Ride", color = Color.White) }
                        Button(
                            onClick = {
                                showCancelModal = false
                                val scenario = if (inGrace) {
                                    PenaltyScenario.GRACE_WINDOW_CANCEL
                                } else {
                                    PenaltyScenario.LATE_RIDER_CANCEL
                                }
                                val res = PenaltyEngine.evaluate(
                                    state = state,
                                    scenario = scenario,
                                    context = PenaltyContext(
                                        fareInr = totalFare,
                                        elapsedSinceAcceptSec = elapsedSec,
                                        gpsMovedMeters = gpsMovedMeters,
                                        samePairCancelCount = state.samePairCancelCount
                                    )
                                )
                                onUpdateState(res.updatedState)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.CancelButton)
                        ) { Text(if (inGrace) "Cancel (₹0)" else "Confirm", color = Color.White) }
                    }
                    if (inGrace) {
                        OutlinedButton(
                            onClick = {
                                showCancelModal = false
                                val res = PenaltyEngine.evaluate(
                                    state = state,
                                    scenario = PenaltyScenario.LATE_RIDER_CANCEL,
                                    context = PenaltyContext(
                                        fareInr = totalFare,
                                        elapsedSinceAcceptSec = 240,
                                        gpsMovedMeters = 250.0,
                                        samePairCancelCount = state.samePairCancelCount
                                    )
                                )
                                onUpdateState(res.updatedState)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simulate Past-Grace Cancel (₹$cappedFee / FR-C3)", fontSize = 11.sp, color = YugmoraColors.CancelButton)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptainBookView(
    state: AppState,
    onUpdateState: (AppState) -> Unit,
    onOpenMap: (MapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeReq = state.captainActiveRequest
    val incomingPreview = MockData.captainRequests.first()
    val defaultGate = MockData.landmarks.first()
    val driverLoc = LocationPoint(state.liveLat, state.liveLng, isFallback = state.gpsIsFallback)
    val driverAtGate = HyderabadCorridor.isDriverAtGate(driverLoc, defaultGate.latitude, defaultGate.longitude)
    val waitRemaining = state.activeTimer?.takeIf { it.type == TimerType.WAITING_PERIOD }?.remainingSeconds ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (state.useDarkForCaptain) YugmoraColors.DarkNavy else YugmoraColors.Background)
            .padding(YugmoraSpacing.ScreenPad)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (activeReq == null) "CAPTAIN RADAR • ONLINE" else "ACTIVE PICKUP NAV",
                color = YugmoraColors.BeaconSpotLime,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )

            // Bike Helmet & Rain Cover Quick-Check Chips
            HelmetGearChips(
                gear = state.captainGear,
                onToggleHelmet = {
                    onUpdateState(state.copy(captainGear = state.captainGear.copy(extraHelmetReady = !state.captainGear.extraHelmetReady)))
                },
                onToggleRainCover = {
                    onUpdateState(state.copy(captainGear = state.captainGear.copy(rainCoverReady = !state.captainGear.rainCoverReady)))
                }
            )

            if (activeReq == null) {
                SlideToAcceptPill(
                    request = incomingPreview,
                    timeoutSeconds = 15,
                    onAccept = { accepted ->
                        onUpdateState(state.copy(captainActiveRequest = accepted, captainArrived = false))
                    },
                    onTimeout = {
                        val ev = CompensationEvent("Request Timed Out", "Auto-rotated to next corridor match.", "TIMEOUT")
                        onUpdateState(state.copy(lastEvent = ev, ledger = listOf(ev) + state.ledger))
                    }
                )

                OutlinedButton(
                    onClick = { onOpenMap(MapMode.HOT_ZONES_OVERLAY) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Hot Zones Heatmap", color = YugmoraColors.Focus, fontWeight = FontWeight.Bold)
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, activeReq.beaconColor, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(activeReq.riderName, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Drop: ${activeReq.dropArea}", color = Color(0xFFE2E8F0), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("₹${activeReq.netEarningsInr} NET • ${activeReq.pickupDistanceMeters}m away", color = YugmoraColors.Secondary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.captainArrived) "STATUS: AT GATE (waiting for OTP ${activeReq.otp})" else "STATUS: EN ROUTE TO PICKUP",
                            color = activeReq.beaconColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "GPS Gate Check: ${if (driverAtGate) "CONFIRMED" else "TOO FAR"} • Wait Timer: ${waitRemaining}s",
                            color = YugmoraColors.Placeholder,
                            fontSize = 11.sp
                        )
                    }
                }

                // Captain Symmetrical Penalty & Recovery Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val res = PenaltyEngine.evaluate(
                                state = state,
                                scenario = PenaltyScenario.RIDER_NO_SHOW,
                                context = PenaltyContext(
                                    fareInr = activeReq.netEarningsInr,
                                    waitTimerRemainingSec = 0, // Verified 00:00 demo action
                                    driverAtGateConfirmed = driverAtGate,
                                    gpsMovedMeters = 250.0,
                                    samePairCancelCount = state.samePairCancelCount
                                )
                            )
                            onUpdateState(res.updatedState)
                        }
                    ) { Text("Rider No-Show (00:00)", color = YugmoraColors.BeaconBikeAmber, fontSize = 11.sp) }

                    OutlinedButton(
                        onClick = {
                            val res = PenaltyEngine.evaluate(
                                state = state,
                                scenario = PenaltyScenario.RIDER_DELAYS_PICKUP,
                                context = PenaltyContext(
                                    fareInr = activeReq.netEarningsInr,
                                    riderLateMinutes = 4
                                )
                            )
                            onUpdateState(res.updatedState)
                        }
                    ) { Text("Rider Late (+4m)", color = YugmoraColors.Focus, fontSize = 11.sp) }

                    OutlinedButton(
                        onClick = {
                            val res = PenaltyEngine.evaluate(
                                state = state,
                                scenario = PenaltyScenario.MID_TRIP_BREAKDOWN_RAIN,
                                context = PenaltyContext(
                                    fareInr = activeReq.netEarningsInr,
                                    verifiedBreakdownOrRain = true,
                                    tripProgressFraction = 0.5f
                                )
                            )
                            onUpdateState(res.updatedState)
                        }
                    ) { Text("Breakdown / Rain", color = YugmoraColors.Secondary, fontSize = 11.sp) }
                }
            }
        }

        // Right-hand thumb-friendly Floating Action Stack during active Captain trip
        if (activeReq != null) {
            CaptainActionStack(
                arrived = state.captainArrived,
                expectedOtp = activeReq.otp,
                beaconBorderColor = activeReq.beaconColor,
                onMarkArrived = { onUpdateState(state.copy(captainArrived = true)) },
                onCallRider = {
                    val ev = CompensationEvent("Masked Call Initiated", "Connecting to ${activeReq.riderName} safely.", "CALL")
                    onUpdateState(state.copy(lastEvent = ev, ledger = listOf(ev) + state.ledger))
                },
                onOtpVerified = {
                    val ev = CompensationEvent("OTP Verified — Trip Started!", "Rider matched on ${activeReq.dropArea} corridor.", "STARTED")
                    onUpdateState(state.copy(captainActiveRequest = null, captainArrived = false, lastEvent = ev, ledger = listOf(ev) + state.ledger))
                },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}
