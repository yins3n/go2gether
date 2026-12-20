package com.yugmora.go2gether.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugmora.go2gether.MapMode
import com.yugmora.go2gether.OnboardingProfile
import com.yugmora.go2gether.UserRole
import com.yugmora.go2gether.ui.theme.YugmoraColors
import com.yugmora.go2gether.ui.theme.YugmoraSpacing

private enum class AuthMode { SIGN_UP, LOGIN }

@Composable
fun AuthQuizScreen(
    initialProfile: OnboardingProfile,
    onOpenMapForPin: (MapMode, String) -> Unit,
    pendingHomePin: String? = null,
    pendingWorkPin: String? = null,
    onComplete: (OnboardingProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var authMode by remember { mutableStateOf(AuthMode.SIGN_UP) }
    var step by remember { mutableIntStateOf(0) } // 0: Credentials, 1: Quiz, 2: Locations & Driver KYC

    // Step 0: Credentials
    var name by remember { mutableStateOf(initialProfile.name) }
    var phone by remember { mutableStateOf(initialProfile.phone) }
    var password by remember { mutableStateOf("••••••") }
    var otpCode by remember { mutableStateOf("4829") }

    // Step 1: Profile Quiz
    var standing by remember { mutableStateOf(initialProfile.standing) }
    var gender by remember { mutableStateOf(initialProfile.gender) }
    var age by remember { mutableStateOf(initialProfile.age) }
    var role by remember { mutableStateOf(initialProfile.role) }

    // Step 2: Saved Permanent Locations + Driver Vehicle & Verification
    var homePin by remember(pendingHomePin) { mutableStateOf(pendingHomePin ?: initialProfile.homePin) }
    var workPin by remember(pendingWorkPin) { mutableStateOf(pendingWorkPin ?: initialProfile.workPin) }
    var vehicleModel by remember { mutableStateOf(initialProfile.vehicleModel) }
    var vehicleSeats by remember { mutableStateOf(initialProfile.vehicleSeats.toString()) }
    var isEvVehicle by remember { mutableStateOf(true) }
    var licenceVerified by remember { mutableStateOf(initialProfile.licenceVerified) }
    var rcVerified by remember { mutableStateOf(initialProfile.rcVerified) }
    var insuranceVerified by remember { mutableStateOf(initialProfile.insuranceVerified) }

    val totalSteps = if (authMode == AuthMode.LOGIN) 1 else 3
    val progress = ((step + 1).toFloat() / totalSteps).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(YugmoraColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(YugmoraSpacing.ScreenPad),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = YugmoraColors.DarkNavy)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Yugmora",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                )
                Text(
                    text = if (authMode == AuthMode.LOGIN) "Welcome back • Phone & Password"
                    else "Quick Setup Quiz (${step + 1}/$totalSteps) • Habit-First Pooling",
                    color = YugmoraColors.Placeholder,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = YugmoraColors.BeaconSpotLime,
                    trackColor = Color(0xFF334155)
                )
            }
        }

        // Sign-Up / Login Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                .background(YugmoraColors.CardBackground)
                .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.PillRadius))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AuthMode.entries.forEach { m ->
                val active = authMode == m
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(YugmoraSpacing.PillRadius))
                        .background(if (active) YugmoraColors.Primary else Color.Transparent)
                        .clickable {
                            authMode = m
                            step = 0
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (m == AuthMode.SIGN_UP) "New Account" else "Login",
                        color = if (active) Color.White else YugmoraColors.BodyText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // ── LOGIN FLOW ──────────────────────────────────────────
        if (authMode == AuthMode.LOGIN) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Login to Yugmora", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YugmoraColors.Heading)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onComplete(initialProfile.copy(phone = phone, onboardingCompleted = true))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                    ) {
                        Text("Login", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // ── SIGN-UP STEP 0: CREDENTIALS & OTP ───────────────
            if (step == 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                    shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. Account & OTP", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YugmoraColors.Heading)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { otpCode = it },
                                label = { Text("OTP") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Set Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { step = 1 },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                        ) {
                            Text("Next: Profile Quiz", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ── SIGN-UP STEP 1: PROFILE QUIZ & ROLE ─────────────
            if (step == 1) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                    shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("2. Quick Profile Quiz", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YugmoraColors.Heading)
                        Text("Helps match you with trusted corridor partners.", fontSize = 12.sp, color = YugmoraColors.SecondaryText)

                        Text("Standing / Status", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = YugmoraColors.Subheading)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Student", "Working Professional", "Other").forEach { item ->
                                FilterChip(
                                    selected = standing == item,
                                    onClick = { standing = item },
                                    label = { Text(item, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YugmoraColors.SelectedTier,
                                        selectedLabelColor = Color.White,
                                        containerColor = YugmoraColors.UnselectedTier,
                                        labelColor = YugmoraColors.UnselectedTierText
                                    )
                                )
                            }
                        }

                        Text("Gender (for Female-Only pool)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = YugmoraColors.Subheading)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Female", "Male", "Prefer not to say").forEach { item ->
                                FilterChip(
                                    selected = gender == item,
                                    onClick = { gender = item },
                                    label = { Text(item, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YugmoraColors.SelectedTier,
                                        selectedLabelColor = Color.White,
                                        containerColor = YugmoraColors.UnselectedTier,
                                        labelColor = YugmoraColors.UnselectedTierText
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = age,
                            onValueChange = { age = it.filter(Char::isDigit).take(2) },
                            label = { Text("Age") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("How will you use Yugmora?", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = YugmoraColors.Subheading)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UserRole.entries.forEach { r ->
                                FilterChip(
                                    selected = role == r,
                                    onClick = { role = r },
                                    label = { Text(r.label, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YugmoraColors.Secondary,
                                        selectedLabelColor = Color.White,
                                        containerColor = YugmoraColors.UnselectedTier,
                                        labelColor = YugmoraColors.UnselectedTierText
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { step = 0 }, modifier = Modifier.weight(1f)) {
                                Text("Back", color = YugmoraColors.BodyText)
                            }
                            Button(
                                onClick = { step = 2 },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Primary)
                            ) {
                                Text("Next: Locations", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // ── SIGN-UP STEP 2: HOME/WORK PINS + PROVIDER KYC ───
            if (step == 2) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, YugmoraColors.Border, RoundedCornerShape(YugmoraSpacing.CardRadius)),
                    shape = RoundedCornerShape(YugmoraSpacing.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = YugmoraColors.CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("3. Saved Corridor Locations", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YugmoraColors.Heading)
                        Text("Saved permanently for fast Habit Fit matching.", fontSize = 12.sp, color = YugmoraColors.SecondaryText)

                        PinPickerRow(
                            label = "HOME PIN",
                            value = homePin,
                            iconTint = YugmoraColors.PickupIcon,
                            onClick = { onOpenMapForPin(MapMode.PICK_LOCATION, "HOME") }
                        )
                        PinPickerRow(
                            label = "WORK / SCHOOL PIN",
                            value = workPin,
                            iconTint = YugmoraColors.DropIcon,
                            onClick = { onOpenMapForPin(MapMode.PICK_LOCATION, "WORK") }
                        )

                        // Show Vehicle + Verification section for Providers or Both
                        if (role == UserRole.PROVIDER || role == UserRole.BOTH) {
                            Spacer(Modifier.height(4.dp))
                            Text("Vehicle & KYC Verification", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YugmoraColors.Heading)
                            OutlinedTextField(
                                value = vehicleModel,
                                onValueChange = { vehicleModel = it },
                                label = { Text("Vehicle Model & Year") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = vehicleSeats,
                                    onValueChange = { vehicleSeats = it.filter(Char::isDigit).take(1) },
                                    label = { Text("Seats") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = isEvVehicle,
                                    onClick = { isEvVehicle = !isEvVehicle },
                                    label = { Text("⚡ EV Vehicle", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YugmoraColors.Secondary,
                                        selectedLabelColor = Color.White,
                                        containerColor = YugmoraColors.UnselectedTier,
                                        labelColor = YugmoraColors.UnselectedTierText
                                    )
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KycChip("Licence", licenceVerified) { licenceVerified = !licenceVerified }
                                KycChip("RC", rcVerified) { rcVerified = !rcVerified }
                                KycChip("Insurance", insuranceVerified) { insuranceVerified = !insuranceVerified }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { step = 1 }, modifier = Modifier.weight(1f)) {
                                Text("Back", color = YugmoraColors.BodyText)
                            }
                            Button(
                                onClick = {
                                    onComplete(
                                        initialProfile.copy(
                                            name = name.ifBlank { initialProfile.name },
                                            phone = phone.ifBlank { initialProfile.phone },
                                            standing = standing,
                                            gender = gender,
                                            age = age,
                                            role = role,
                                            homePin = homePin,
                                            workPin = workPin,
                                            vehicleModel = vehicleModel,
                                            vehicleSeats = vehicleSeats.toIntOrNull() ?: 1,
                                            licenceVerified = licenceVerified,
                                            rcVerified = rcVerified,
                                            insuranceVerified = insuranceVerified,
                                            onboardingCompleted = true
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = YugmoraColors.Available)
                            ) {
                                Text("Finish & Start", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinPickerRow(
    label: String,
    value: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(YugmoraColors.SecondaryBg)
            .border(1.dp, YugmoraColors.Border, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.LocationOn, contentDescription = label, tint = iconTint, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 10.sp, color = YugmoraColors.SecondaryText, fontWeight = FontWeight.Bold)
            Text(value, fontSize = 13.sp, color = YugmoraColors.Heading, fontWeight = FontWeight.SemiBold)
        }
        Text("Set Pin", fontSize = 11.sp, color = YugmoraColors.Primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun KycChip(
    label: String,
    verified: Boolean,
    onToggle: () -> Unit
) {
    FilterChip(
        selected = verified,
        onClick = onToggle,
        leadingIcon = {
            Icon(
                imageVector = if (verified) Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
        },
        label = { Text(label, fontSize = 11.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = YugmoraColors.AvailableBg,
            selectedLabelColor = YugmoraColors.SuccessText,
            selectedLeadingIconColor = YugmoraColors.Available,
            containerColor = YugmoraColors.NeutralBg,
            labelColor = YugmoraColors.BodyText
        )
    )
}