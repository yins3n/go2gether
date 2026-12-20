package com.yugmora.go2gether.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SportsMotorsports
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.CaptainGearState
import com.yugmora.go2gether.ui.theme.YugmoraColors

@Composable
fun HelmetGearChips(
    gear: CaptainGearState,
    onToggleHelmet: () -> Unit,
    onToggleRainCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = gear.extraHelmetReady,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleHelmet()
            },
            leadingIcon = {
                Icon(
                    imageVector = if (gear.extraHelmetReady) Icons.Default.Check else Icons.Default.SportsMotorsports,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text("Extra Helmet Ready", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = YugmoraColors.Available,
                selectedLabelColor = Color.White,
                selectedLeadingIconColor = Color.White,
                containerColor = YugmoraColors.UnselectedTier,
                labelColor = YugmoraColors.UnselectedTierText
            )
        )

        FilterChip(
            selected = gear.rainCoverReady,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleRainCover()
            },
            leadingIcon = {
                Icon(
                    imageVector = if (gear.rainCoverReady) Icons.Default.Check else Icons.Default.Umbrella,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text("Rain Cover Ready", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = YugmoraColors.Primary,
                selectedLabelColor = Color.White,
                selectedLeadingIconColor = Color.White,
                containerColor = YugmoraColors.UnselectedTier,
                labelColor = YugmoraColors.UnselectedTierText
            )
        )
    }
}