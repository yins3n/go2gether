package com.yugmora.go2gether

import androidx.compose.ui.graphics.Color
import com.yugmora.go2gether.ui.theme.AppMode
import com.yugmora.go2gether.ui.theme.YugmoraColors

// ── CORE ENUMS ──────────────────────────────────────────────

enum class RouteTier(val label: String, val extraFare: Int, val note: String) {
    ECO("Eco", 0, "Max pool • Flexible hub"),
    GROUPING("Grouping", 20, "Standard multi-stop"),
    EXPRESS("Express", 50, "1 pickup only • Direct")
}

enum class HandoffMode(val label: String, val adjustment: Int) {
    COME_TO_PROVIDER("Come to Provider", -10),
    GO_TO_SEEKER("Go to Seeker", 15)
}

enum class VehicleType(val label: String) {
    BIKE("Bike"),
    CAR("4-Wheeler"),
    METRO("Metro"),
    OTHER("Other")
}

enum class ZoneState(val label: String) {
    HOT("Hot Zone"),
    BALANCED("Balanced"),
    HIGH_SUPPLY("High Supply")
}

enum class UserRole(val label: String) {
    SEEKER("Seeking"),
    PROVIDER("Providing"),
    BOTH("Both")
}

enum class MapMode {
    PICK_LOCATION,
    ROUTE_PREVIEW,
    HOT_ZONES_OVERLAY
}

enum class TimerType(val defaultLabel: String) {
    SEARCH_TIMEOUT("Finding match"),
    ACCEPT_TIMEOUT("Partner accepting"),
    WAITING_PERIOD("Pickup wait"),
    SCHEDULED_DEPARTURE("Pod departs in")
}

enum class CaptainRequestType { BIKE, CAR }

// ── UNIVERSAL ENGINES ───────────────────────────────────────

data class TimerState(
    val type: TimerType,
    val label: String = type.defaultLabel,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isActive: Boolean = true
)

data class LandmarkGate(
    val id: String,
    val name: String,
    val roadSide: String,
    val oppositeSide: String,
    val directionHint: String,
    val offsetX: Float, // Normalized 0f..1f for offline demo map
    val offsetY: Float,
    val latitude: Double = 17.4567,
    val longitude: Double = 78.3612
)

// ── RIDER & MATCHING ────────────────────────────────────────

data class MatchOption(
    val id: String,
    val driverName: String,
    val org: String,
    val vehicle: String,
    val vehicleType: VehicleType = VehicleType.CAR,
    val plateNumber: String = "TS 09 EK 4421",
    val isEv: Boolean,
    val femaleOnly: Boolean,
    val helmetProvided: Boolean,
    val seatsAvailable: Int,
    val routeOverlapPct: Int,
    val reliabilityPct: Int,
    val habitFitScore: Int,
    val baseFare: Int,
    val etaMinutes: Int = 18,
    val co2SavedKg: Double,
    val departureTime: String,
    val pickupHub: String
)

data class BikeVsCarOption(
    val bikeEtaMin: Int,
    val carEtaMin: Int,
    val bikeFare: Int,
    val carFare: Int,
    val bikeSeats: Int = 1,
    val carSeats: Int = 3
) {
    val timeSavedMin: Int get() = (carEtaMin - bikeEtaMin).coerceAtLeast(0)
}

data class SpotMeBeacon(
    val otp: String,
    val plateNumber: String,
    val driverName: String,
    val beaconColor: Color = YugmoraColors.BeaconSpotLime,
    val beaconLabel: String = "Neon Lime"
)

// ── CAPTAIN (DRIVER) ────────────────────────────────────────

data class CaptainRequest(
    val id: String,
    val riderName: String,
    val type: CaptainRequestType,
    val netEarningsInr: Int,
    val pickupDistanceMeters: Int,
    val dropArea: String,
    val isHighTipOrShortPickup: Boolean = false,
    val otp: String = "4829",
    val beaconColor: Color = YugmoraColors.BeaconSpotLime
)

data class CaptainGearState(
    val extraHelmetReady: Boolean = true,
    val rainCoverReady: Boolean = false
)

// ── HOT ZONES (FR-H) ────────────────────────────────────────

data class ZoneCell(
    val id: String,
    val name: String,
    val destination: String,
    val demand: Int,
    val supply: Int,
    val actionHint: String,
    val latitude: Double = 17.4567,
    val longitude: Double = 78.3612
) {
    val ratio: Float get() = demand.toFloat() / supply.coerceAtLeast(1)
    val state: ZoneState
        get() = when {
            ratio > 1.5f -> ZoneState.HOT
            ratio >= 0.7f -> ZoneState.BALANCED
            else -> ZoneState.HIGH_SUPPLY
        }
}

// ── USER HUB, REWARDS, PASSES & ONBOARDING ──────────────────

data class DualRatings(
    val asDriver: Double = 4.9,
    val asPassenger: Double = 4.8,
    val driverTrips: Int = 42,
    val passengerTrips: Int = 67
)

data class StampCardState(
    val filledStars: Int = 2,
    val totalSlots: Int = 10,
    val tierName: String = "Bronze"
)

data class CouponItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val code: String,
    val valueLabel: String
)

data class PassOption(
    val id: String,
    val name: String,
    val durationLabel: String,
    val priceInr: Int,
    val perk: String
)

data class CommutePod(
    val id: String,
    val corridor: String,
    val timeWindow: String,
    val days: String,
    val membersCount: Int,
    val defaultTier: RouteTier
)

data class CompensationEvent(
    val title: String,
    val detail: String,
    val badge: String
)

// ── SYMMETRICAL PENALTY & RECOVERY (MVAG 2025) ─────────────

enum class PenaltyScenario(val label: String, val badge: String) {
    GRACE_WINDOW_CANCEL("Grace-Window Cancel (<2m)", "₹0 FEE"),
    LATE_RIDER_CANCEL("Late Rider Cancel", "FR-C3"),
    RIDER_NO_SHOW("Rider No-Show", "STRIKE"),
    RIDER_DELAYS_PICKUP("Rider Delays Pickup", "WAIT CREDIT"),
    LATE_DRIVER_CANCEL("Late Driver Cancel", "₹40 COUPON"),
    DRIVER_DELAY_OVER_10M("Driver Delay >10m", "EXPRESS TOKEN"),
    DRIVER_NO_SHOW_WRONG_GATE("Driver No-Show / Wrong Gate", "₹50 + FREEZE"),
    MID_TRIP_BREAKDOWN_RAIN("Mid-Trip Breakdown / Rain", "₹0 PROTECTED"),
    MISSING_SECOND_HELMET("Missing 2nd Helmet", "BADGE -24H"),
    ANTI_GAMING_COLLUSION_FLAG("Anti-Gaming / Collusion Flag", "BLOCKED")
}

data class PenaltyRecord(
    val id: String,
    val scenario: PenaltyScenario,
    val timestampMs: Long = System.currentTimeMillis(),
    val actorRole: String, // "RIDER" | "CAPTAIN" | "SYSTEM"
    val feeChargedInr: Int = 0,
    val riderCouponInr: Int = 0,
    val driverFuelCreditInr: Int = 0,
    val driverWaitCreditInr: Int = 0,
    val passBonusHours: Int = 0,
    val expressTokensIssued: Int = 0,
    val streakFreezeProtected: Boolean = false,
    val reliabilityDelta: Float = 0f,
    val cooldownMinutes: Int = 0,
    val priorityBadgeLostHours: Int = 0,
    val antiCollusionBlocked: Boolean = false,
    val gpsDistanceMovedMeters: Double? = null,
    val summary: String
)

data class OnboardingProfile(
    val userId: String = "YG-1048",
    val name: String = "Karthik R.",
    val phone: String = "+91 98XXX XX412",
    val standing: String = "Working Professional",
    val gender: String = "Prefer not to say",
    val age: String = "24",
    val role: UserRole = UserRole.BOTH,
    val homePin: String = "Kondapur Botanical Gate",
    val workPin: String = "Mindspace Building 12",
    val vehicleModel: String = "Ather 450X (EV)",
    val vehicleSeats: Int = 1,
    val licenceVerified: Boolean = true,
    val rcVerified: Boolean = true,
    val insuranceVerified: Boolean = true,
    val onboardingCompleted: Boolean = true
)

// ── GLOBAL APP STATE ────────────────────────────────────────

data class AppState(
    val appMode: AppMode = AppMode.RIDER,
    val useDarkForCaptain: Boolean = true,
    val selectedTier: RouteTier = RouteTier.ECO,
    val handoffMode: HandoffMode = HandoffMode.COME_TO_PROVIDER,
    val selectedVehicleFilter: VehicleType? = null,
    val evOnly: Boolean = false,
    val femaleOnly: Boolean = false,
    val seatCount: Int = 1,
    val streakDays: Int = 2,
    val freezesLeft: Int = 2,
    val ridesCompleted: Int = 2, // Completing next ride triggers Ride #3 Referral Unlock
    val expressTokens: Int = 0,
    val couponsCount: Int = 1,
    val co2TotalKg: Double = 4.2,
    val inrSavedTotal: Int = 240,
    val referralUnlocked: Boolean = false,
    val passBonusHours: Int = 0,
    val fuelCreditInr: Int = 0,
    val driverWaitCreditInr: Int = 0,
    val reliabilityScore: Float = 100f,
    val driverCooldownMinutes: Int = 0,
    val priorityBadgeSuspendedHours: Int = 0,
    val walletBonusFrozen: Boolean = false,
    val samePairCancelCount: Int = 0,
    val liveLat: Double = 17.4567,
    val liveLng: Double = 78.3612,
    val tripStartLat: Double? = null,
    val tripStartLng: Double? = null,
    val gpsIsFallback: Boolean = true,
    val activeRideStartedAtMs: Long? = null,
    val activeRide: MatchOption? = null,
    val activeBeacon: SpotMeBeacon? = null,
    val activeTimer: TimerState? = TimerState(
        type = TimerType.SCHEDULED_DEPARTURE,
        label = "Next Pod",
        totalSeconds = 600,
        remainingSeconds = 420
    ),
    val captainGear: CaptainGearState = CaptainGearState(),
    val captainActiveRequest: CaptainRequest? = null,
    val captainArrived: Boolean = false,
    val ratings: DualRatings = DualRatings(),
    val stampCard: StampCardState = StampCardState(filledStars = 2, totalSlots = 10, tierName = "Bronze"),
    val profile: OnboardingProfile = OnboardingProfile(),
    val lastEvent: CompensationEvent? = null,
    val ledger: List<CompensationEvent> = emptyList(),
    val penaltyHistory: List<PenaltyRecord> = emptyList()
)