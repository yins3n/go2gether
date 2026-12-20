package com.yugmora.go2gether.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.BikeVsCarOption
import com.yugmora.go2gether.VehicleType
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun TrafficCutSplitCard(
    comparison: BikeVsCarOption,
    selectedVehicle: VehicleType?,
    onSelect: (VehicleType) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val maxEta = comparison.bikeEtaMin.coerceAtLeast(comparison.carEtaMin).coerceAtLeast(1)
    val bikeRatio by animateFloatAsState(
        targetValue = (comparison.bikeEtaMin.toFloat() / maxEta).coerceIn(0.15f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "bikeEtaBar"
    )
    val carRatio by animateFloatAsState(
        targetValue = (comparison.carEtaMin.toFloat() / maxEta).coerceIn(0.15f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "carEtaBar"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Live "Time Saved in Traffic" pill
        if (comparison.timeSavedMin > 0) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                    .background(YugmoraColors.AvailableBg)
                    .border(1.dp, YugmoraColors.Available.copy(alpha = 0.35f), RoundedCornerShape(YugmoraSpacing.PillRadius))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = YugmoraColors.ActiveStatus,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Bike is ${comparison.timeSavedMin} mins faster than Car in current traffic",
                    color = YugmoraColors.ActiveStatus,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Side-by-side interactive cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrafficCutOptionCard(
                title = "Bike",
                subtitle = "Fastest through gridlock",
                etaMin = comparison.bikeEtaMin,
                fare = comparison.bikeFare,
                seatsText = "${comparison.bikeSeats} seat",
                etaFraction = bikeRatio,
                barColor = YugmoraColors.BeaconBikeAmber,
                icon = Icons.Default.TwoWheeler,
                selected = selectedVehicle == VehicleType.BIKE,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(VehicleType.BIKE)
                },
                modifier = Modifier.weight(1f)
            )
            TrafficCutOptionCard(
                title = "Car",
                subtitle = "AC • Comfort pool",
                etaMin = comparison.carEtaMin,
                fare = comparison.carFare,
                seatsText = "${comparison.carSeats} seats",
                etaFraction = carRatio,
                barColor = YugmoraColors.BeaconCarBlue,
                icon = Icons.Default.DirectionsCar,
                selected = selectedVehicle == VehicleType.CAR,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(VehicleType.CAR)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TrafficCutOptionCard(
    title: String,
    subtitle: String,
    etaMin: Int,
    fare: Int,
    seatsText: String,
    etaFraction: Float,
    barColor: Color,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elevation by animateDpAsState(
        targetValue = if (selected) 6.dp else 1.dp,
        label = "cardElev"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        label = "cardBorderW"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) YugmoraColors.SelectedBorder else YugmoraColors.Border,
        label = "cardBorderC"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) YugmoraColors.SelectedCard else YugmoraColors.CardBackground,
        label = "cardBg"
    )

    Card(
        modifier = modifier
            .border(borderWidth, borderColor, RoundedCornerShape(YugmoraSpacing.CardRadius))
            .clip(RoundedCornerShape(YugmoraSpacing.CardRadius))
            .clickable { onClick() },
        shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (selected) YugmoraColors.Primary else barColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        color = YugmoraColors.Heading,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = "₹$fare",
                    color = YugmoraColors.PriceTeal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Text(
                text = subtitle,
                color = YugmoraColors.SecondaryText,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(2.dp))

            // Animated ETA comparison bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(YugmoraColors.UpcomingProgress.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(etaFraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$etaMin min ETA",
                    color = YugmoraColors.Subheading,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = seatsText,
                    color = YugmoraColors.SecondaryText,
                    fontSize = 11.sp
                )
            }
        }
    }
}