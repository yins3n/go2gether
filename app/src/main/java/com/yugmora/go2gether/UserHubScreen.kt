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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.AppState
import com.yugmora.go2gether.MockData
import com.yugmora.go2gether.PenaltyRecord
import com.yugmora.go2gether.ui.components.StampCardBoard
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun UserHubScreen(
    state: AppState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(YugmoraColors.Background)
            .padding(YugmoraSpacing.ScreenPad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. User Profile + Dual Ratings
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(state.profile.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = YugmoraColors.Heading)
                            Text("${state.profile.userId} • ${state.profile.phone} • ${state.profile.role.label}", fontSize = 11.sp, color = YugmoraColors.SecondaryText)
                        }
                        Text(
                            text = "KYC ✓",
                            color = YugmoraColors.SuccessText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(YugmoraColors.SuccessBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RatingBox("Driver Rating", "★ ${state.ratings.asDriver}", "${state.ratings.driverTrips} trips", Modifier.weight(1f))
                        RatingBox("Passenger Rating", "★ ${state.ratings.asPassenger}", "${state.ratings.passengerTrips} trips", Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. Retro Stamp Card UI (Streaks + Gold & White Stars)
        item {
            StampCardBoard(
                stampCard = state.stampCard,
                streakDays = state.streakDays,
                freezesLeft = state.freezesLeft,
                referralUnlocked = state.referralUnlocked,
                ridesCompleted = state.ridesCompleted
            )
        }

        // 3. Impact & Compensation Wallet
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
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("Perks & Recovery Wallet", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
                    Text("CO₂ Saved: ${"%.1f".format(state.co2TotalKg)} kg  •  Money Saved: ₹${state.inrSavedTotal}", fontSize = 12.sp, color = YugmoraColors.Secondary, fontWeight = FontWeight.SemiBold)
                    Text("Free Express Tokens: ${state.expressTokens}  •  Coupons (₹40): ${state.couponsCount}", fontSize = 12.sp, color = YugmoraColors.BodyText)
                    Text("Fuel Credits: ₹${state.fuelCreditInr}  •  Wait Credits: ₹${state.driverWaitCreditInr}  •  0%-Comm Bonus: +${state.passBonusHours} hrs", fontSize = 12.sp, color = YugmoraColors.BodyText)
                }
            }
        }

        // 3b. Reliability Score & Active Standing Flags
        item {
            val relColor = when {
                state.reliabilityScore >= 90f -> YugmoraColors.Available
                state.reliabilityScore >= 75f -> YugmoraColors.Pending
                else -> YugmoraColors.Unavailable
            }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Reliability Score", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
                        Text(
                            text = "${"%.1f".format(state.reliabilityScore)} / 100",
                            color = relColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (state.reliabilityScore / 100f).coerceIn(0f, 1f) },
                        color = relColor,
                        trackColor = YugmoraColors.SecondaryBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                    )
                    if (state.driverCooldownMinutes > 0 || state.priorityBadgeSuspendedHours > 0 || state.walletBonusFrozen) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (state.driverCooldownMinutes > 0) {
                                StatusPill("Cooldown: ${state.driverCooldownMinutes}m", YugmoraColors.PendingBg, YugmoraColors.Pending)
                            }
                            if (state.priorityBadgeSuspendedHours > 0) {
                                StatusPill("Priority -${state.priorityBadgeSuspendedHours}h", YugmoraColors.PendingBg, YugmoraColors.RecoveryText)
                            }
                            if (state.walletBonusFrozen) {
                                StatusPill("Bonus Frozen", YugmoraColors.ErrorBg, YugmoraColors.ErrorText)
                            }
                        }
                    } else {
                        Text("Good standing • Eligible for priority corridor pods & 0%-comm rewards", fontSize = 11.sp, color = YugmoraColors.ActiveStatus)
                    }
                }
            }
        }

        // 4. Coupons / Vouchers / Discounts
        item {
            Text("Active Coupons & Vouchers", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
        }
        items(MockData.coupons, key = { it.id }) { c ->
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
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(c.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = YugmoraColors.Heading)
                        Text("${c.subtitle} • Code: ${c.code}", fontSize = 11.sp, color = YugmoraColors.SecondaryText)
                    }
                    Text(
                        text = c.valueLabel,
                        color = YugmoraColors.Secondary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // 5. Safety & Insurance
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Safety & Insurance", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = YugmoraColors.Heading)
                    Text("Pooled Passenger Cover: ₹5 Lakh active • Live SOS & Trip Share enabled", fontSize = 12.sp, color = YugmoraColors.ActiveStatus)
                    Text("Vehicle Docs: Licence ✓  •  RC ✓  •  Insurance ✓", fontSize = 11.sp, color = YugmoraColors.SecondaryText)
                }
            }
        }

        // 6. Symmetrical Penalty & Compliance History
        if (state.penaltyHistory.isNotEmpty()) {
            item {
                Text("Symmetrical Penalty & Recovery History", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
            }
            items(state.penaltyHistory, key = { it.id }) { rec ->
                PenaltyRecordCard(rec)
            }
        }

        // 7. Activity Ledger
        if (state.ledger.isNotEmpty()) {
            item {
                Text("Recent Logs", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
            }
            items(state.ledger) { ev ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp)),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${ev.title} — ${ev.badge}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = YugmoraColors.Heading)
                        Text(ev.detail, fontSize = 11.sp, color = YugmoraColors.SecondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Text(
        text = label,
        color = fg,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun PenaltyRecordCard(record: PenaltyRecord) {
    val badgeBg = when {
        record.antiCollusionBlocked -> YugmoraColors.ErrorBg
        record.reliabilityDelta < 0f -> YugmoraColors.PendingBg
        else -> YugmoraColors.SuccessBg
    }
    val badgeFg = when {
        record.antiCollusionBlocked -> YugmoraColors.ErrorText
        record.reliabilityDelta < 0f -> YugmoraColors.RecoveryText
        else -> YugmoraColors.SuccessText
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp)),
        colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.scenario.label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = YugmoraColors.Heading,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(record.scenario.badge, badgeBg, badgeFg)
            }
            Text(record.summary, fontSize = 11.sp, color = YugmoraColors.BodyText)
            val metaParts = buildList {
                add("Actor: ${record.actorRole}")
                if (record.reliabilityDelta != 0f) add("Reliability: ${record.reliabilityDelta}")
                record.gpsDistanceMovedMeters?.let { add("GPS: ${it.toInt()}m") }
                if (record.antiCollusionBlocked) add("Anti-Collusion BLOCKED")
            }
            Text(metaParts.joinToString(" • "), fontSize = 10.sp, color = YugmoraColors.SecondaryText, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun RatingBox(
    label: String,
    score: String,
    meta: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(YugmoraColors.SecondaryBg)
            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(label, fontSize = 10.sp, color = YugmoraColors.SecondaryText, fontWeight = FontWeight.SemiBold)
        Text(score, fontSize = 16.sp, color = YugmoraColors.RatingAmber, fontWeight = FontWeight.ExtraBold)
        Text(meta, fontSize = 10.sp, color = YugmoraColors.BodyText)
    }
}