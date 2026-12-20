package com.yugmora.go2gether.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.TimerState
import com.yugmora.go2gether.TimerType
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing
import kotlinx.coroutines.delay

@Composable
fun LiveTimerPill(
    timer: TimerState?,
    onTick: (TimerState) -> Unit,
    onExpire: (TimerState) -> Unit,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LaunchedEffect(timer?.type, timer?.isActive, timer?.remainingSeconds) {
        if (timer != null && timer.isActive) {
            if (timer.remainingSeconds > 0) {
                delay(1000L)
                onTick(timer.copy(remainingSeconds = timer.remainingSeconds - 1))
            } else {
                onExpire(timer)
            }
        }
    }

    AnimatedVisibility(
        visible = timer != null && timer.isActive,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        if (timer == null) return@AnimatedVisibility

        val progress = (timer.remainingSeconds.toFloat() / timer.totalSeconds.coerceAtLeast(1))
            .coerceIn(0f, 1f)
        val isUrgent = timer.remainingSeconds <= 15 && timer.type != TimerType.SCHEDULED_DEPARTURE

        val accentColor by animateColorAsState(
            targetValue = when {
                isUrgent -> YugmoraColors.Hot
                timer.type == TimerType.WAITING_PERIOD -> YugmoraColors.Pending
                timer.type == TimerType.ACCEPT_TIMEOUT -> YugmoraColors.RatingAmber
                else -> YugmoraColors.Focus
            },
            label = "timerAccent"
        )

        val icon = when (timer.type) {
            TimerType.SEARCH_TIMEOUT -> Icons.Default.Search
            TimerType.SCHEDULED_DEPARTURE -> Icons.Default.Schedule
            else -> Icons.Default.Timer
        }

        val mins = timer.remainingSeconds / 60
        val secs = timer.remainingSeconds % 60
        val formattedTime = "%02d:%02d".format(mins, secs)

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                .background(YugmoraColors.DarkNavy)
                .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(YugmoraSpacing.PillRadius))
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = timer.label,
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accentColor,
                    trackColor = Color(0xFF334155)
                )
                Text(
                    text = formattedTime,
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}