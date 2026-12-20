package com.yugmora.go2gether.ui.components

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

@Composable
fun CaptainActionStack(
    arrived: Boolean,
    expectedOtp: String,
    beaconBorderColor: Color = YugmoraColors.BeaconSpotLime,
    onMarkArrived: () -> Unit,
    onCallRider: () -> Unit,
    onOtpVerified: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showKeypad by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.End
    ) {
        // 1. At Gate / Arrived
        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onMarkArrived()
            },
            containerColor = if (arrived) YugmoraColors.Available else YugmoraColors.Primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(64.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CheckCircle, contentDescription = "At Gate", modifier = Modifier.size(24.dp))
                Text(if (arrived) "HERE" else "GATE", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // 2. One-Tap Call Rider
        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCallRider()
            },
            containerColor = YugmoraColors.Secondary,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(64.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Call, contentDescription = "Call Rider", modifier = Modifier.size(24.dp))
                Text("CALL", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // 3. Custom 4-Digit OTP Keypad (No soft keyboard popup)
        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showKeypad = true
            },
            containerColor = YugmoraColors.DarkNavy,
            contentColor = beaconBorderColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .size(64.dp)
                .border(2.dp, beaconBorderColor, RoundedCornerShape(16.dp))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Pin, contentDescription = "Enter OTP", modifier = Modifier.size(24.dp))
                Text("OTP", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    if (showKeypad) {
        CaptainOtpKeypadDialog(
            expectedOtp = expectedOtp,
            accentColor = beaconBorderColor,
            onDismiss = { showKeypad = false },
            onVerified = {
                showKeypad = false
                onOtpVerified()
            }
        )
    }
}

@Composable
private fun CaptainOtpKeypadDialog(
    expectedOtp: String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "CLR", "0", "DEL")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, accentColor, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enter Rider OTP",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = YugmoraColors.Placeholder)
                    }
                }

                // 4 OTP slots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    for (i in 0..3) {
                        val digit = entered.getOrNull(i)?.toString() ?: ""
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E293B))
                                .border(
                                    width = 2.dp,
                                    color = if (digit.isNotEmpty()) accentColor else Color(0xFF334155),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = digit,
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = YugmoraColors.Hot,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // 3x4 Glove-Friendly Keypad Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(keys) { key ->
                        Box(
                            modifier = Modifier
                                .height(58.dp)
                                .clip(RoundedCornerShape(YugmoraSpacing.CardRadius))
                                .background(
                                    when (key) {
                                        "CLR", "DEL" -> Color(0xFF334155)
                                        else -> Color(0xFF1E293B)
                                    }
                                )
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    errorMsg = null
                                    when (key) {
                                        "CLR" -> entered = ""
                                        "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> {
                                            if (entered.length < 4) {
                                                entered += key
                                                if (entered.length == 4) {
                                                    if (entered == expectedOtp) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onVerified()
                                                    } else {
                                                        errorMsg = "Wrong OTP (demo: $expectedOtp)"
                                                        entered = ""
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (key == "DEL") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete",
                                    tint = Color.White
                                )
                            } else {
                                Text(
                                    text = key,
                                    color = if (key == "CLR") accentColor else Color.White,
                                    fontSize = if (key == "CLR") 14.sp else 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}