package com.yugmora.go2gether.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.CaptainRequest
import com.yugmora.go2gether.CaptainRequestType
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SlideToAcceptPill(
    request: CaptainRequest,
    timeoutSeconds: Int = 15,
    onAccept: (CaptainRequest) -> Unit,
    onTimeout: (CaptainRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var secondsLeft by remember(request.id) { mutableIntStateOf(timeoutSeconds) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var dragOffsetPx by remember(request.id) { mutableFloatStateOf(0f) }
    val thumbSizeDp = 52.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val maxDragPx = (trackWidthPx - thumbSizePx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)

    LaunchedEffect(request.id, secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        } else {
            onTimeout(request)
        }
    }

    val typeBorderColor = when (request.type) {
        CaptainRequestType.BIKE -> YugmoraColors.BeaconBikeAmber
        CaptainRequestType.CAR -> YugmoraColors.BeaconCarBlue
    }
    val typeIcon = when (request.type) {
        CaptainRequestType.BIKE -> Icons.Default.TwoWheeler
        CaptainRequestType.CAR -> Icons.Default.DirectionsCar
    }

    val drainProgress by animateFloatAsState(
        targetValue = (secondsLeft.toFloat() / timeoutSeconds.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900, easing = LinearEasing),
        label = "captainDrain"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(3.dp, typeBorderColor, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header: Type Badge + High-Tip/Short-Pickup Pill + Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = typeBorderColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (request.type == CaptainRequestType.BIKE) "BIKE REQUEST" else "CAR REQUEST",
                        color = typeBorderColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (request.isHighTipOrShortPickup) {
                        Text(
                            text = "SHORT PICKUP",
                            color = YugmoraColors.SuccessText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(YugmoraColors.SuccessBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${secondsLeft}s",
                    color = if (secondsLeft <= 5) YugmoraColors.Hot else Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Oversized Glanceable Earnings, Pickup Distance & Drop Area
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "₹${request.netEarningsInr}",
                        color = Color.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "NET EARNINGS • 0% COMM",
                        color = YugmoraColors.Placeholder,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${request.pickupDistanceMeters}m away",
                        color = YugmoraColors.Secondary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Drop: ${request.dropArea}",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // Edge-to-Edge Draining Slide-to-Accept Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                    .background(Color(0xFF1E293B))
                    .onSizeChanged { trackWidthPx = it.width.toFloat() }
            ) {
                // Draining progress fill behind slider
                LinearProgressIndicator(
                    progress = { drainProgress },
                    modifier = Modifier.fillMaxSize(),
                    color = typeBorderColor.copy(alpha = 0.35f),
                    trackColor = Color.Transparent
                )

                Text(
                    text = "SLIDE TO ACCEPT  »",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.align(Alignment.Center)
                )

                // Draggable thumb
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                        .size(thumbSizeDp)
                        .clip(CircleShape)
                        .background(typeBorderColor)
                        .pointerInput(request.id, maxDragPx) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetPx >= maxDragPx * 0.78f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAccept(request)
                                    } else {
                                        dragOffsetPx = 0f
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxDragPx)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Slide to accept",
                        tint = YugmoraColors.DarkNavy,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}