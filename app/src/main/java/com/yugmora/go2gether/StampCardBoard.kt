package com.yugmora.go2gether.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.StampCardState
import com.yugmora.go2gether.ui.theme.YugmoraColors

@Composable
fun StampCardBoard(
    stampCard: StampCardState,
    streakDays: Int,
    freezesLeft: Int,
    referralUnlocked: Boolean,
    ridesCompleted: Int,
    modifier: Modifier = Modifier
) {
    val goldBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFDE68A), YugmoraColors.StampGold, Color(0xFFB45309))
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, YugmoraColors.StampGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Retro board header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "COMMUTER STAMP CARD",
                        color = YugmoraColors.StampGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "${stampCard.tierName} Tier  •  $streakDays-day streak",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "❄ $freezesLeft Freezes",
                    color = YugmoraColors.Focus,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E293B))
                        .border(1.dp, YugmoraColors.Focus.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // 2 x 5 Retro Stamp Grid (Shaded Gold & White Stars)
            val rows = (stampCard.totalSlots + 4) / 5
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (c in 0 until 5) {
                            val index = r * 5 + c
                            if (index < stampCard.totalSlots) {
                                val filled = index < stampCard.filledStars
                                val isMilestone = index == 2 // Ride #3 referral star
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (filled) goldBrush
                                            else Brush.verticalGradient(
                                                listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                            )
                                        )
                                        .border(
                                            width = if (isMilestone) 2.dp else 1.5.dp,
                                            color = if (filled) YugmoraColors.StampWhite else Color(0xFF475569),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (filled) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Stamp ${index + 1}",
                                        tint = if (filled) YugmoraColors.StampWhite else Color(0xFF94A3B8),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Footer: Progress + Ride #3 Referral Unlock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1E293B))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stampCard.filledStars}/${stampCard.totalSlots} stamps collected",
                    color = YugmoraColors.StampWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (referralUnlocked) "Ride #3 ₹100 UNLOCKED" else "${(3 - ridesCompleted).coerceAtLeast(0)} ride to ₹100 ref.",
                    color = if (referralUnlocked) YugmoraColors.BeaconSpotLime else YugmoraColors.StampGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}