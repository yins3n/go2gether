package com.yugmora.go2gether.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.AppState
import com.yugmora.go2gether.CompensationEvent
import com.yugmora.go2gether.HandoffMode
import com.yugmora.go2gether.MockData
import com.yugmora.go2gether.RouteTier
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun ServicesScreen(
    state: AppState,
    onUpdateState: (AppState) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(YugmoraColors.Background)
            .padding(YugmoraSpacing.ScreenPad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Saved Default Travel Preferences (Feeds Ride Module)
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
                    Text("Default Search Preferences", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
                    Text("Automatically sent to Ride & Search modules.", fontSize = 12.sp, color = YugmoraColors.SecondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RouteTier.entries.forEach { tier ->
                            FilterChip(
                                selected = state.selectedTier == tier,
                                onClick = { onUpdateState(state.copy(selectedTier = tier)) },
                                label = { Text(tier.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YugmoraColors.SelectedTier,
                                    selectedLabelColor = Color.White,
                                    containerColor = YugmoraColors.UnselectedTier,
                                    labelColor = YugmoraColors.UnselectedTierText
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HandoffMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.handoffMode == mode,
                                onClick = { onUpdateState(state.copy(handoffMode = mode)) },
                                label = { Text(mode.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YugmoraColors.SelectedTier,
                                    selectedLabelColor = Color.White,
                                    containerColor = YugmoraColors.UnselectedTier,
                                    labelColor = YugmoraColors.UnselectedTierText
                                )
                            )
                        }
                    }
                }
            }
        }

        // Daily / Weekly / Monthly Zero-Commission Passes
        item {
            Text("0%-Commission Commuter Passes", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
        }
        items(MockData.passes, key = { it.id }) { pass ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(YugmoraSpacing.CardPad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${pass.name} • ${pass.durationLabel}", fontWeight = FontWeight.Bold, color = YugmoraColors.Heading, fontSize = 14.sp)
                        Text(pass.perk, fontSize = 11.sp, color = YugmoraColors.SecondaryText)
                    }
                    Button(
                        onClick = {
                            val ev = CompensationEvent("Pass Activated (Demo)", "${pass.name} (${pass.durationLabel}) added.", "₹${pass.priceInr}")
                            onUpdateState(state.copy(lastEvent = ev, ledger = listOf(ev) + state.ledger))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                    ) {
                        Text("₹${pass.priceInr}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recurring Commute Pods (FR-B2)
        item {
            Text("Recurring Commute Pods (P2P Habit Fit)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
        }
        items(MockData.commutePods, key = { it.id }) { pod ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(YugmoraSpacing.CardPad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(pod.corridor, fontWeight = FontWeight.Bold, color = YugmoraColors.Heading, fontSize = 14.sp)
                        Text("${pod.days} • ${pod.timeWindow} • ${pod.membersCount} regulars", fontSize = 11.sp, color = YugmoraColors.SecondaryText)
                    }
                    Text(
                        text = pod.defaultTier.label,
                        color = YugmoraColors.MatchBadgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(YugmoraColors.MatchBadgeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}