package com.yugmora.go2gether

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.location.HyderabadCorridor
import com.yugmora.go2gether.location.LocationPoint
import com.yugmora.go2gether.location.rememberLocationTracker
import com.yugmora.go2gether.ui.components.LiveTimerPill
import com.yugmora.go2gether.ui.components.UniversalMapSheet
import com.yugmora.go2gether.ui.screens.AuthQuizScreen
import com.yugmora.go2gether.ui.screens.BookScreen
import com.yugmora.go2gether.ui.screens.RideScreen
import com.yugmora.go2gether.ui.screens.ServicesScreen
import com.yugmora.go2gether.ui.screens.UserHubScreen
import com.yugmora.go2gether.ui.theme.AppMode
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing
import com.yugmora.go2gether.ui.theme.YugmoraTheme

class MainActivity : ComponentActivity() {
    private val viewModel: YugmoraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YugmoraApp(viewModel = viewModel)
        }
    }
}

@Composable
fun YugmoraApp(viewModel: YugmoraViewModel) {
    val state by viewModel.state.collectAsState()
    val shell by viewModel.shell.collectAsState()

    val locationTracker = rememberLocationTracker()
    val hasActiveTrip = state.activeRide != null || state.captainActiveRequest != null

    // One-shot initial location fix on launch (falls back cleanly to Hyderabad corridor)
    LaunchedEffect(locationTracker) {
        val fix = locationTracker.getCurrentLocation()
        viewModel.updateLiveLocation(fix)
    }

    // Stream live GPS every 4 seconds during active Rider or Captain trips
    DisposableEffect(hasActiveTrip, locationTracker) {
        if (hasActiveTrip) {
            locationTracker.startLiveUpdates(intervalMs = 4000L) { point ->
                viewModel.updateLiveLocation(point)
            }
        } else {
            locationTracker.stopLiveUpdates()
        }
        onDispose { locationTracker.stopLiveUpdates() }
    }

    YugmoraTheme(
        mode = state.appMode,
        useDarkForCaptain = state.useDarkForCaptain
    ) {
        Box(Modifier.fillMaxSize()) {
            if (shell.showAuthQuiz) {
                AuthQuizScreen(
                    initialProfile = state.profile,
                    pendingHomePin = shell.homePinOverride,
                    pendingWorkPin = shell.workPinOverride,
                    onOpenMapForPin = { mode, target -> viewModel.openMap(mode, target) },
                    onComplete = { updatedProfile -> viewModel.completeOnboarding(updatedProfile) }
                )
            } else {
                Scaffold(
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(YugmoraColors.DarkNavy)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Yugmora",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        text = "0% Comm • 🔥 ${state.streakDays}d streak",
                                        color = YugmoraColors.BeaconSpotLime,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                // Unified Rider / Captain Mode Switcher
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                                        .background(Color(0xFF1E293B))
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    AppMode.entries.forEach { m ->
                                        val isSelected = state.appMode == m
                                        Text(
                                            text = if (m == AppMode.RIDER) "Rider" else "Captain",
                                            color = if (isSelected) Color.White else YugmoraColors.Placeholder,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                                                .background(if (isSelected) YugmoraColors.Primary else Color.Transparent)
                                                .clickable { viewModel.switchMode(m) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Persistent Dynamic Island-style Live Timer Pill
                            LiveTimerPill(
                                timer = state.activeTimer,
                                onTick = { updated -> viewModel.updateState { it.copy(activeTimer = updated) } },
                                onExpire = { expired -> viewModel.onTimerExpired(expired) }
                            )
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = YugmoraColors.CardBackground) {
                            NavigationBarItem(
                                selected = shell.selectedTab == 0,
                                onClick = { viewModel.selectTab(0) },
                                icon = { Icon(Icons.Default.DirectionsCar, contentDescription = "Ride") },
                                label = { Text("Ride") }
                            )
                            NavigationBarItem(
                                selected = shell.selectedTab == 1,
                                onClick = { viewModel.selectTab(1) },
                                icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = "Book") },
                                label = { Text("Book") }
                            )
                            NavigationBarItem(
                                selected = shell.selectedTab == 2,
                                onClick = { viewModel.selectTab(2) },
                                icon = { Icon(Icons.Default.Build, contentDescription = "Services") },
                                label = { Text("Services") }
                            )
                            NavigationBarItem(
                                selected = shell.selectedTab == 3,
                                onClick = { viewModel.selectTab(3) },
                                icon = { Icon(Icons.Default.Person, contentDescription = "User") },
                                label = { Text("User") }
                            )
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (shell.selectedTab) {
                            0 -> RideScreen(
                                state = state,
                                pickupLabel = shell.pickupLabel,
                                onUpdateState = { viewModel.updateState(it) },
                                onOpenMap = { viewModel.openMap(it) },
                                onConfirmRide = { match -> viewModel.confirmRide(match) }
                            )
                            1 -> BookScreen(
                                state = state,
                                onUpdateState = { viewModel.updateState(it) },
                                onOpenMap = { viewModel.openMap(it) }
                            )
                            2 -> ServicesScreen(
                                state = state,
                                onUpdateState = { viewModel.updateState(it) }
                            )
                            3 -> UserHubScreen(state = state)
                        }
                    }
                }
            }

            // Universal Map Engine overlay (launched lazily on demand)
            shell.activeMapMode?.let { mode ->
                UniversalMapSheet(
                    mode = mode,
                    initialLocation = shell.pickupCoords,
                    pickupLocation = shell.pickupCoords,
                    dropLocation = HyderabadCorridor.MINDSPACE_DESTINATION,
                    liveLocation = LocationPoint(
                        latitude = state.liveLat,
                        longitude = state.liveLng,
                        isFallback = state.gpsIsFallback
                    ),
                    onDismiss = { viewModel.dismissMap() },
                    onLocationConfirmed = { landmark, side ->
                        viewModel.onLocationConfirmed(landmark, side)
                    }
                )
            }
        }
    }
}
