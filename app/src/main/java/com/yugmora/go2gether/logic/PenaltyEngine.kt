package com.yugmora.go2gether.logic

import com.yugmora.go2gether.AppState
import com.yugmora.go2gether.CompensationEvent
import com.yugmora.go2gether.PenaltyRecord
import com.yugmora.go2gether.PenaltyScenario
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Inputs evaluated by [PenaltyEngine.evaluate] for symmetrical, MVAG 2025-compliant
 * rider/captain accountability and anti-collusion verification.
 */
data class PenaltyContext(
    val fareInr: Int = 70,
    val elapsedSinceAcceptSec: Int = 180,
    val waitTimerRemainingSec: Int = 0,
    val riderLateMinutes: Int = 4,
    val driverDelayMinutes: Int = 12,
    val driverAtGateConfirmed: Boolean = true,
    val heavyTrafficOrRainConfirmed: Boolean = false,
    val verifiedBreakdownOrRain: Boolean = true,
    val tripProgressFraction: Float = 0.5f,
    val bikeMarkedExtraHelmetReady: Boolean = true,
    val gpsMovedMeters: Double? = null,
    val samePairCancelCount: Int = 0,
    val isNonEmergency: Boolean = true
)

data class PenaltyResult(
    val record: PenaltyRecord,
    val updatedState: AppState,
    val event: CompensationEvent
)

/**
 * Symmetrical Penalty & Recovery Engine aligned with India MVAG 2025 rules:
 * - Cancellation fees strictly capped at 10% of fare (max ₹100).
 * - Anti-collusion GPS guard blocks any credit/coupon minting if GPS moved <100m
 *   or repeat same-pair cancels occur.
 * - No pre-ride tipping prompts/sliders anywhere (MVAG 2025 Clause 14.15).
 */
object PenaltyEngine {

    const val GRACE_WINDOW_SECONDS = 120
    const val CANCEL_FEE_PCT = 0.10
    const val MAX_CANCEL_FEE_INR = 100
    const val ANTI_COLLUSION_MIN_MOVE_METERS = 100.0
    const val SAME_PAIR_COLLUSION_THRESHOLD = 2
    const val WAIT_FEE_PER_MIN_INR = 5

    fun cappedCancelFee(fareInr: Int): Int =
        (fareInr.coerceAtLeast(0) * CANCEL_FEE_PCT).roundToInt().coerceIn(0, MAX_CANCEL_FEE_INR)

    private fun shouldBlockForCollusion(
        scenario: PenaltyScenario,
        context: PenaltyContext
    ): Boolean {
        val mintsCredit = scenario in setOf(
            PenaltyScenario.LATE_RIDER_CANCEL,
            PenaltyScenario.RIDER_NO_SHOW,
            PenaltyScenario.LATE_DRIVER_CANCEL,
            PenaltyScenario.DRIVER_DELAY_OVER_10M,
            PenaltyScenario.DRIVER_NO_SHOW_WRONG_GATE
        )
        if (!mintsCredit) return false

        val tooLittleMovement = context.gpsMovedMeters != null &&
            context.gpsMovedMeters < ANTI_COLLUSION_MIN_MOVE_METERS
        val repeatPairAbuse = context.samePairCancelCount >= SAME_PAIR_COLLUSION_THRESHOLD
        return tooLittleMovement || repeatPairAbuse
    }

    fun evaluate(
        state: AppState,
        scenario: PenaltyScenario,
        context: PenaltyContext = PenaltyContext()
    ): PenaltyResult {
        val id = "pen-${UUID.randomUUID().toString().take(8)}"

        // Anti-Gaming / Collusion guard runs BEFORE minting any compensation credit or coupon.
        if (scenario == PenaltyScenario.ANTI_GAMING_COLLUSION_FLAG || shouldBlockForCollusion(scenario, context)) {
            val movedLabel = context.gpsMovedMeters?.let { "${it.roundToInt()}m moved" } ?: "repeat pair"
            val summary = "Credit minting blocked ($movedLabel, pair cancels=${context.samePairCancelCount}). Wallet bonus frozen for review."
            val record = PenaltyRecord(
                id = id,
                scenario = PenaltyScenario.ANTI_GAMING_COLLUSION_FLAG,
                actorRole = "SYSTEM",
                antiCollusionBlocked = true,
                gpsDistanceMovedMeters = context.gpsMovedMeters,
                reliabilityDelta = -2f,
                summary = summary
            )
            val event = CompensationEvent(
                title = "Anti-Collusion Flag Triggered",
                detail = summary,
                badge = "BLOCKED"
            )
            val next = state.copy(
                reliabilityScore = (state.reliabilityScore - 2f).coerceIn(0f, 100f),
                walletBonusFrozen = true,
                samePairCancelCount = state.samePairCancelCount + 1,
                lastEvent = event,
                ledger = listOf(event) + state.ledger,
                penaltyHistory = listOf(record) + state.penaltyHistory
            )
            return PenaltyResult(record, next, event)
        }

        val cappedFee = cappedCancelFee(context.fareInr)

        return when (scenario) {
            // 1) Grace-Window Cancel (<2m)
            PenaltyScenario.GRACE_WINDOW_CANCEL -> {
                val summary = "Cancelled within 2-min grace window (${context.elapsedSinceAcceptSec}s). ₹0 fee, no reliability hit."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "RIDER",
                    feeChargedInr = 0,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Grace-Window Cancel (<2m)",
                    detail = summary,
                    badge = "₹0 FEE"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        activeRide = null,
                        activeBeacon = null,
                        activeRideStartedAtMs = null,
                        tripStartLat = null,
                        tripStartLng = null,
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 2) Late Rider Cancel
            PenaltyScenario.LATE_RIDER_CANCEL -> {
                val summary = "Rider fee ₹$cappedFee (10% cap, max ₹100 MVAG 2025). Driver gets ₹30 fuel credit + 6h 0%-comm pass + re-fill queue."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "RIDER",
                    feeChargedInr = cappedFee,
                    driverFuelCreditInr = 30,
                    passBonusHours = 6,
                    reliabilityDelta = -1.5f,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Late Rider Cancel (FR-C3)",
                    detail = summary,
                    badge = "₹$cappedFee / +6h"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        activeRide = null,
                        activeBeacon = null,
                        activeRideStartedAtMs = null,
                        tripStartLat = null,
                        tripStartLng = null,
                        fuelCreditInr = state.fuelCreditInr + 30,
                        passBonusHours = state.passBonusHours + 6,
                        samePairCancelCount = state.samePairCancelCount + 1,
                        reliabilityScore = (state.reliabilityScore - 1.5f).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 3) Rider No-Show (wait timer 00:00 + GPS confirms driver at gate)
            PenaltyScenario.RIDER_NO_SHOW -> {
                val verified = context.waitTimerRemainingSec <= 0 && context.driverAtGateConfirmed
                val fee = if (verified) cappedFee else 0
                val fuel = if (verified) 30 else 0
                val passHrs = if (verified) 6 else 0
                val relDelta = if (verified) -3f else 0f
                val summary = if (verified) {
                    "Timer 00:00 & GPS confirmed driver at gate. Rider fee ₹$fee + strike. Driver gets FR-C3 (₹30 fuel + 6h pass)."
                } else {
                    "No-show pending verification (wait=${context.waitTimerRemainingSec}s, atGate=${context.driverAtGateConfirmed}). No penalty applied yet."
                }
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "RIDER",
                    feeChargedInr = fee,
                    driverFuelCreditInr = fuel,
                    passBonusHours = passHrs,
                    reliabilityDelta = relDelta,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = if (verified) "Rider No-Show Verified" else "No-Show Unverified",
                    detail = summary,
                    badge = if (verified) "STRIKE • ₹$fee" else "PENDING"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        captainActiveRequest = if (verified) null else state.captainActiveRequest,
                        captainArrived = if (verified) false else state.captainArrived,
                        activeRide = if (verified) null else state.activeRide,
                        activeBeacon = if (verified) null else state.activeBeacon,
                        fuelCreditInr = state.fuelCreditInr + fuel,
                        passBonusHours = state.passBonusHours + passHrs,
                        reliabilityScore = (state.reliabilityScore + relDelta).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 4) Rider Delays Pickup (boards late)
            PenaltyScenario.RIDER_DELAYS_PICKUP -> {
                val billableMins = context.riderLateMinutes.coerceAtLeast(1)
                val waitCredit = (billableMins * WAIT_FEE_PER_MIN_INR).coerceAtMost(50)
                val summary = "Rider boarded ${billableMins}m late. ₹$waitCredit wait fee (₹$WAIT_FEE_PER_MIN_INR/min) credited to driver."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "RIDER",
                    feeChargedInr = waitCredit,
                    driverWaitCreditInr = waitCredit,
                    reliabilityDelta = -0.5f,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Pickup Wait Credit",
                    detail = summary,
                    badge = "+₹$waitCredit WAIT"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        driverWaitCreditInr = state.driverWaitCreditInr + waitCredit,
                        reliabilityScore = (state.reliabilityScore - 0.5f).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 5) Late Driver Cancel (non-emergency)
            PenaltyScenario.LATE_DRIVER_CANCEL -> {
                val relDelta = if (context.isNonEmergency) -4f else 0f
                val cooldown = if (context.isNonEmergency) 30 else 0
                val summary = "Rider gets ₹40 coupon + Streak Freeze protected + auto re-match. Driver: ${cooldown}m cooldown & reliability ${relDelta}."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "CAPTAIN",
                    riderCouponInr = 40,
                    streakFreezeProtected = true,
                    reliabilityDelta = relDelta,
                    cooldownMinutes = cooldown,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Driver Cancelled (FR-C2)",
                    detail = summary,
                    badge = "₹40 COUPON"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        activeRide = null,
                        activeBeacon = null,
                        activeRideStartedAtMs = null,
                        tripStartLat = null,
                        tripStartLng = null,
                        couponsCount = state.couponsCount + 1,
                        driverCooldownMinutes = maxOf(state.driverCooldownMinutes, cooldown),
                        reliabilityScore = (state.reliabilityScore + relDelta).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 6) Driver Delay >10m
            PenaltyScenario.DRIVER_DELAY_OVER_10M -> {
                val relDelta = if (context.heavyTrafficOrRainConfirmed) 0f else -1.5f
                val waiverNote = if (context.heavyTrafficOrRainConfirmed) {
                    "Driver penalty waived (GPS confirmed heavy traffic/rain)."
                } else {
                    "Driver reliability ${relDelta}."
                }
                val summary = "Delay ${context.driverDelayMinutes}m (>10m): Rider gets Free Express Matchmaking Token. $waiverNote"
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "CAPTAIN",
                    expressTokensIssued = 1,
                    reliabilityDelta = relDelta,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Delay >10m (FR-C1)",
                    detail = summary,
                    badge = "EXPRESS TOKEN"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        expressTokens = state.expressTokens + 1,
                        reliabilityScore = (state.reliabilityScore + relDelta).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 7) Driver No-Show / Wrong Gate
            PenaltyScenario.DRIVER_NO_SHOW_WRONG_GATE -> {
                val summary = "Driver ₹50 penalty + 60m cooldown + reliability -5. Rider gets Express re-match + ₹40 coupon + Streak Freeze."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "CAPTAIN",
                    feeChargedInr = 50,
                    riderCouponInr = 40,
                    expressTokensIssued = 1,
                    streakFreezeProtected = true,
                    reliabilityDelta = -5f,
                    cooldownMinutes = 60,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Driver No-Show / Wrong Gate",
                    detail = summary,
                    badge = "₹40 + FREEZE"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        activeRide = null,
                        activeBeacon = null,
                        activeRideStartedAtMs = null,
                        tripStartLat = null,
                        tripStartLng = null,
                        couponsCount = state.couponsCount + 1,
                        expressTokens = state.expressTokens + 1,
                        driverCooldownMinutes = maxOf(state.driverCooldownMinutes, 60),
                        reliabilityScore = (state.reliabilityScore - 5f).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 8) Mid-Trip Breakdown / Rain Abort (verified)
            PenaltyScenario.MID_TRIP_BREAKDOWN_RAIN -> {
                val proRated = (context.fareInr * context.tripProgressFraction.coerceIn(0f, 1f)).roundToInt()
                val summary = "Verified breakdown/rain abort: ₹0 penalty, both streaks protected. Pro-rated cost-share: ₹$proRated (${(context.tripProgressFraction * 100).roundToInt()}% covered)."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "SYSTEM",
                    feeChargedInr = proRated,
                    streakFreezeProtected = true,
                    reliabilityDelta = 0f,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Breakdown / Rain Abort",
                    detail = summary,
                    badge = "₹0 PENALTY"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        activeRide = null,
                        activeBeacon = null,
                        captainActiveRequest = null,
                        captainArrived = false,
                        activeRideStartedAtMs = null,
                        tripStartLat = null,
                        tripStartLng = null,
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 9) Missing 2nd Helmet (Bike marked "Extra Helmet Ready")
            PenaltyScenario.MISSING_SECOND_HELMET -> {
                val badgeHours = if (context.bikeMarkedExtraHelmetReady) 24 else 0
                val summary = "Bike marked Extra Helmet Ready but missing 2nd helmet: driver loses priority badge for ${badgeHours}h. Rider gets ₹0 cancel + instant helmet-verified re-match."
                val record = PenaltyRecord(
                    id = id,
                    scenario = scenario,
                    actorRole = "CAPTAIN",
                    feeChargedInr = 0,
                    expressTokensIssued = 1,
                    priorityBadgeLostHours = badgeHours,
                    reliabilityDelta = -2.5f,
                    gpsDistanceMovedMeters = context.gpsMovedMeters,
                    summary = summary
                )
                val event = CompensationEvent(
                    title = "Missing 2nd Helmet",
                    detail = summary,
                    badge = "₹0 RE-MATCH"
                )
                PenaltyResult(
                    record,
                    state.copy(
                        activeRide = null,
                        activeBeacon = null,
                        activeRideStartedAtMs = null,
                        tripStartLat = null,
                        tripStartLng = null,
                        expressTokens = state.expressTokens + 1,
                        priorityBadgeSuspendedHours = maxOf(state.priorityBadgeSuspendedHours, badgeHours),
                        reliabilityScore = (state.reliabilityScore - 2.5f).coerceIn(0f, 100f),
                        lastEvent = event,
                        ledger = listOf(event) + state.ledger,
                        penaltyHistory = listOf(record) + state.penaltyHistory
                    ),
                    event
                )
            }

            // 10) handled by anti-collusion guard above, unreachable
            PenaltyScenario.ANTI_GAMING_COLLUSION_FLAG -> error("Handled by anti-collusion guard")
        }
    }
}
