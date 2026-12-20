package com.yugmora.go2gether.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.yugmora.go2gether.AppState
import com.yugmora.go2gether.HandoffMode
import com.yugmora.go2gether.MapMode
import com.yugmora.go2gether.MatchOption
import com.yugmora.go2gether.MockData
import com.yugmora.go2gether.RouteTier
import com.yugmora.go2gether.ui.components.TrafficCutSplitCard
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun RideScreen(
    state: AppState,
    pickupLabel: String,
    onUpdateState: (AppState) -> Unit,
    onOpenMap: (MapMode) -> Unit,
    onConfirmRide: (MatchOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var searched by remember { mutableStateOf(false) }

    val filtered = MockData.matches.filter { m ->
        (!state.evOnly || m.isEv) &&
                (!state.femaleOnly || m.femaleOnly) &&
                (state.selectedVehicleFilter == null || m.vehicleType == state.selectedVehicleFilter)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(YugmoraColors.Background)
            .padding(horizontal = YugmoraSpacing.ScreenPad, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── SEARCH BAR + HOT ZONES TOGGLE PILL (NO MAP ON LAUNCH) ──
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, YugmoraColors.SearchBorder, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Column(
                    modifier = Modifier.padding(YugmoraSpacing.CardPad),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pickup Row (taps open UniversalMapSheet PICK_LOCATION)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(YugmoraColors.SecondaryBg)
                            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp))
                            .clickable { onOpenMap(MapMode.PICK_LOCATION) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Pickup",
                            tint = YugmoraColors.PickupIcon,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text("PICKUP", fontSize = 10.sp, color = YugmoraColors.SecondaryText, fontWeight = FontWeight.Bold)
                            Text(pickupLabel, fontSize = 13.sp, color = YugmoraColors.Heading, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Drop Pin", fontSize = 11.sp, color = YugmoraColors.Primary, fontWeight = FontWeight.Bold)
                    }

                    // Destination + Schedule Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(YugmoraColors.SecondaryBg)
                            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Drop",
                            tint = YugmoraColors.DropIcon,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text("DROP-OFF", fontSize = 10.sp, color = YugmoraColors.SecondaryText, fontWeight = FontWeight.Bold)
                            Text("Mindspace IT Park, Bldg 12", fontSize = 13.sp, color = YugmoraColors.Heading, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(YugmoraColors.UnselectedTier)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = YugmoraColors.Primary, modifier = Modifier.size(13.dp))
                            Text("Now", fontSize = 11.sp, color = YugmoraColors.Primary, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Hot Zones Map Outlier Toggle Pill + Follow-Up Re-Book Shortcut
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                                .background(YugmoraColors.UnselectedTier)
                                .border(1.dp, YugmoraColors.Primary.copy(alpha = 0.35f), RoundedCornerShape(YugmoraSpacing.PillRadius))
                                .clickable { onOpenMap(MapMode.HOT_ZONES_OVERLAY) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = YugmoraColors.Primary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("Hot Zones Map", fontSize = 12.sp, color = YugmoraColors.Primary, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                                .background(YugmoraColors.AvailableBg)
                                .clickable { searched = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = YugmoraColors.ActiveStatus, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Re-Book (₹0 fee)", fontSize = 12.sp, color = YugmoraColors.ActiveStatus, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ── PRE-SEARCH PREFERENCES (APPLIED BEFORE SEARCH) ───────
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Column(
                    modifier = Modifier.padding(YugmoraSpacing.CardPad),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Route Tier (Locked Pre-Search)",
                        color = YugmoraColors.Heading,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RouteTier.entries.forEach { tier ->
                            FilterChip(
                                selected = state.selectedTier == tier,
                                onClick = { onUpdateState(state.copy(selectedTier = tier)) },
                                label = { Text("${tier.label} (+₹${tier.extraFare})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YugmoraColors.SelectedTier,
                                    selectedLabelColor = YugmoraColors.SelectedTierText,
                                    containerColor = YugmoraColors.UnselectedTier,
                                    labelColor = YugmoraColors.UnselectedTierText
                                )
                            )
                        }
                    }
                    Text(state.selectedTier.note, fontSize = 11.sp, color = YugmoraColors.SecondaryText)

                    Text(
                        text = "Handoff & Preferences",
                        color = YugmoraColors.Heading,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HandoffMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.handoffMode == mode,
                                onClick = { onUpdateState(state.copy(handoffMode = mode)) },
                                label = { Text(mode.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YugmoraColors.SelectedTier,
                                    selectedLabelColor = YugmoraColors.SelectedTierText,
                                    containerColor = YugmoraColors.UnselectedTier,
                                    labelColor = YugmoraColors.UnselectedTierText
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = state.evOnly,
                            onClick = { onUpdateState(state.copy(evOnly = !state.evOnly)) },
                            label = { Text("⚡ EV Only", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YugmoraColors.Secondary,
                                selectedLabelColor = Color.White,
                                containerColor = YugmoraColors.UnselectedTier,
                                labelColor = YugmoraColors.UnselectedTierText
                            )
                        )
                        FilterChip(
                            selected = state.femaleOnly,
                            onClick = { onUpdateState(state.copy(femaleOnly = !state.femaleOnly)) },
                            label = { Text("Female Only", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YugmoraColors.SelectedTier,
                                selectedLabelColor = Color.White,
                                containerColor = YugmoraColors.UnselectedTier,
                                labelColor = YugmoraColors.UnselectedTierText
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { searched = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Search (${filtered.size})", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdateState(
                                    state.copy(
                                        selectedTier = RouteTier.ECO,
                                        handoffMode = HandoffMode.COME_TO_PROVIDER,
                                        evOnly = false,
                                        femaleOnly = false,
                                        selectedVehicleFilter = null
                                    )
                                )
                                searched = false
                            }
                        ) {
                            Text("Reset", color = YugmoraColors.ResetText)
                        }
                    }
                }
            }
        }

        // ── BIKE VS. CAR TRAFFIC-CUT SPLIT CARD ──────────────────
        item {
            TrafficCutSplitCard(
                comparison = MockData.trafficCutComparison,
                selectedVehicle = state.selectedVehicleFilter,
                onSelect = { vt ->
                    val next = if (state.selectedVehicleFilter == vt) null else vt
                    onUpdateState(state.copy(selectedVehicleFilter = next))
                }
            )
        }

        // ── POST-SEARCH COST-SHARING RESULTS LIST ────────────────
        if (searched) {
            item {
                Text(
                    text = "Cost-Sharing Matches (${state.selectedTier.label} • ${filtered.size})",
                    color = YugmoraColors.Heading,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            items(filtered, key = { it.id }) { match ->
                val estFare = (match.baseFare + state.selectedTier.extraFare + state.handoffMode.adjustment)
                    .coerceAtLeast(20)
                MatchResultCard(
                    match = match,
                    estFare = estFare,
                    selectedTier = state.selectedTier,
                    onConfirm = { onConfirmRide(match) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MatchResultCard(
    match: MatchOption,
    estFare: Int,
    selectedTier: RouteTier,
    onConfirm: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
        shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
        colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
    ) {
        Column(
            modifier = Modifier.padding(YugmoraSpacing.CardPad),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(YugmoraColors.AvatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = match.driverName.take(1),
                            color = YugmoraColors.AvatarText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = "${match.driverName} • ${match.departureTime}",
                            color = YugmoraColors.Heading,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${match.vehicle} • ${match.org}",
                            color = YugmoraColors.SecondaryText,
                            fontSize = 11.sp
                        )
                    }
                }
                Text(
                    text = "₹$estFare",
                    color = YugmoraColors.PriceTeal,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${match.habitFitScore}% Habit Fit",
                    color = YugmoraColors.MatchBadgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(YugmoraColors.MatchBadgeBg)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
                Text(
                    text = "${match.routeOverlapPct}% overlap",
                    color = YugmoraColors.Subheading,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(YugmoraColors.NeutralBg)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
                Text(
                    text = "${match.etaMinutes} min ETA",
                    color = YugmoraColors.ActiveStatus,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(YugmoraColors.AvailableBg)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Text(
                text = "Hub: ${match.pickupHub} • Saves ${match.co2SavedKg} kg CO₂" +
                        (if (match.helmetProvided) " • 2nd Helmet ✓" else ""),
                color = YugmoraColors.SecondaryText,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
            ) {
                Text("Confirm ${selectedTier.label} Cost-Share", color = Color.White)
            }
        }
    }
}