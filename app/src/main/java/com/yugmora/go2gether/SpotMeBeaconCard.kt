package com.yugmora.go2gether.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.window.DialogProperties
import com.yugmora.go2gether.SpotMeBeacon
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun SpotMeBeaconCard(
    beacon: SpotMeBeacon,
    modifier: Modifier = Modifier
) {
    var expandedFullScreen by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "spotMePulse")
    val pulsingColor by infiniteTransition.animateColor(
        initialValue = beacon.beaconColor,
        targetValue = beacon.beaconColor.copy(alpha = 0.42f),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, pulsingColor, RoundedCornerShape(YugmoraSpacing.CardRadius)),
        shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
        colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "START OTP • ${beacon.driverName}",
                    color = YugmoraColors.Placeholder,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = beacon.otp.toCharArray().joinToString(" "),
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                )
                Text(
                    text = beacon.plateNumber,
                    color = beacon.beaconColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Tappable pulsing color swatch -> expands full-screen
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pulsingColor)
                    .border(2.dp, Color.White, RoundedCornerShape(14.dp))
                    .clickable { expandedFullScreen = true },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Expand beacon",
                        tint = YugmoraColors.DarkNavy,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "SPOT ME",
                        color = YugmoraColors.DarkNavy,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (expandedFullScreen) {
        Dialog(
            onDismissRequest = { expandedFullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pulsingColor)
                    .clickable { expandedFullScreen = false }
                    .padding(24.dp)
            ) {
                IconButton(
                    onClick = { expandedFullScreen = false },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close full-screen beacon",
                        tint = YugmoraColors.DarkNavy,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "MATCH COLOR: ${beacon.beaconLabel.uppercase()}",
                        color = YugmoraColors.DarkNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = beacon.otp.toCharArray().joinToString(" "),
                        color = YugmoraColors.DarkNavy,
                        fontSize = 58.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 6.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = beacon.plateNumber,
                        color = YugmoraColors.DarkNavy,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap anywhere to close",
                        color = YugmoraColors.DarkNavy.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}