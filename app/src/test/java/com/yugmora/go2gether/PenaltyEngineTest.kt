package com.yugmora.go2gether

import com.yugmora.go2gether.location.HyderabadCorridor
import com.yugmora.go2gether.location.LocationPoint
import com.yugmora.go2gether.logic.PenaltyContext
import com.yugmora.go2gether.logic.PenaltyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PenaltyEngineTest {

    private fun activeRideState(): AppState = AppState(
        activeRide = MockData.matches.first(),
        activeBeacon = SpotMeBeacon("4829", "TS 09 EV 4501", "Aarav K."),
        reliabilityScore = 100f,
        couponsCount = 1,
        expressTokens = 0,
        fuelCreditInr = 0,
        passBonusHours = 0,
        driverWaitCreditInr = 0,
        samePairCancelCount = 0
    )

    // ── MVAG 2025 10% / ₹100 FEE CAP ────────────────────────

    @Test
    fun cappedCancelFee_enforcesTenPercentAndHundredRupeeCap() {
        assertEquals(0, PenaltyEngine.cappedCancelFee(-50))
        assertEquals(0, PenaltyEngine.cappedCancelFee(0))
        assertEquals(5, PenaltyEngine.cappedCancelFee(45)) // 4.5 rounds to 5
        assertEquals(7, PenaltyEngine.cappedCancelFee(70))
        assertEquals(100, PenaltyEngine.cappedCancelFee(1000))
        assertEquals(100, PenaltyEngine.cappedCancelFee(2500)) // capped at ₹100
    }

    // ── ALL 10 SYMMETRICAL SCENARIOS ────────────────────────

    @Test
    fun scenario1_graceWindowCancel_chargesZeroAndKeepsReliability() {
        val res = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.GRACE_WINDOW_CANCEL,
            context = PenaltyContext(fareInr = 70, elapsedSinceAcceptSec = 45)
        )
        assertEquals(0, res.record.feeChargedInr)
        assertEquals(0f, res.record.reliabilityDelta, 0.001f)
        assertEquals(100f, res.updatedState.reliabilityScore, 0.001f)
        assertNull(res.updatedState.activeRide)
        assertFalse(res.record.antiCollusionBlocked)
    }

    @Test
    fun scenario2_lateRiderCancel_capsFeeAndRewardsDriverFR_C3() {
        val res = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.LATE_RIDER_CANCEL,
            context = PenaltyContext(fareInr = 1500, elapsedSinceAcceptSec = 240, gpsMovedMeters = 250.0)
        )
        assertEquals(100, res.record.feeChargedInr)
        assertEquals(30, res.updatedState.fuelCreditInr)
        assertEquals(6, res.updatedState.passBonusHours)
        assertEquals(98.5f, res.updatedState.reliabilityScore, 0.001f)
        assertEquals(1, res.updatedState.samePairCancelCount)
        assertNull(res.updatedState.activeRide)
    }

    @Test
    fun scenario3_riderNoShow_verifiedVsUnverified() {
        val unverified = PenaltyEngine.evaluate(
            state = activeRideState().copy(captainActiveRequest = MockData.captainRequests.first()),
            scenario = PenaltyScenario.RIDER_NO_SHOW,
            context = PenaltyContext(
                fareInr = 85,
                waitTimerRemainingSec = 30,
                driverAtGateConfirmed = false,
                gpsMovedMeters = 200.0
            )
        )
        assertEquals(0, unverified.record.feeChargedInr)
        assertEquals(0, unverified.updatedState.fuelCreditInr)
        assertEquals(100f, unverified.updatedState.reliabilityScore, 0.001f)

        val verified = PenaltyEngine.evaluate(
            state = activeRideState().copy(captainActiveRequest = MockData.captainRequests.first()),
            scenario = PenaltyScenario.RIDER_NO_SHOW,
            context = PenaltyContext(
                fareInr = 85,
                waitTimerRemainingSec = 0,
                driverAtGateConfirmed = true,
                gpsMovedMeters = 200.0
            )
        )
        assertEquals(9, verified.record.feeChargedInr) // 10% of 85 = 8.5 -> 9
        assertEquals(30, verified.updatedState.fuelCreditInr)
        assertEquals(6, verified.updatedState.passBonusHours)
        assertEquals(97f, verified.updatedState.reliabilityScore, 0.001f)
        assertNull(verified.updatedState.captainActiveRequest)
    }

    @Test
    fun scenario4_riderDelaysPickup_creditsDriverWaitFeeCappedAt50() {
        val normal = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.RIDER_DELAYS_PICKUP,
            context = PenaltyContext(riderLateMinutes = 4)
        )
        assertEquals(20, normal.record.driverWaitCreditInr)
        assertEquals(20, normal.updatedState.driverWaitCreditInr)

        val capped = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.RIDER_DELAYS_PICKUP,
            context = PenaltyContext(riderLateMinutes = 25)
        )
        assertEquals(50, capped.record.driverWaitCreditInr)
    }

    @Test
    fun scenario5_lateDriverCancel_givesCouponAndCooldownForNonEmergency() {
        val nonEmergency = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.LATE_DRIVER_CANCEL,
            context = PenaltyContext(isNonEmergency = true, gpsMovedMeters = 300.0)
        )
        assertEquals(2, nonEmergency.updatedState.couponsCount)
        assertTrue(nonEmergency.record.streakFreezeProtected)
        assertEquals(30, nonEmergency.updatedState.driverCooldownMinutes)
        assertEquals(96f, nonEmergency.updatedState.reliabilityScore, 0.001f)

        val emergency = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.LATE_DRIVER_CANCEL,
            context = PenaltyContext(isNonEmergency = false, gpsMovedMeters = 300.0)
        )
        assertEquals(0, emergency.updatedState.driverCooldownMinutes)
        assertEquals(100f, emergency.updatedState.reliabilityScore, 0.001f)
    }

    @Test
    fun scenario6_driverDelayOver10m_waivesDriverDipWhenRainOrTrafficConfirmed() {
        val penalized = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.DRIVER_DELAY_OVER_10M,
            context = PenaltyContext(driverDelayMinutes = 14, heavyTrafficOrRainConfirmed = false, gpsMovedMeters = 400.0)
        )
        assertEquals(1, penalized.updatedState.expressTokens)
        assertEquals(98.5f, penalized.updatedState.reliabilityScore, 0.001f)

        val waived = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.DRIVER_DELAY_OVER_10M,
            context = PenaltyContext(driverDelayMinutes = 14, heavyTrafficOrRainConfirmed = true, gpsMovedMeters = 400.0)
        )
        assertEquals(1, waived.updatedState.expressTokens)
        assertEquals(100f, waived.updatedState.reliabilityScore, 0.001f)
    }

    @Test
    fun scenario7_driverNoShowWrongGate_penalizesDriverAndProtectsRider() {
        val res = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.DRIVER_NO_SHOW_WRONG_GATE,
            context = PenaltyContext(gpsMovedMeters = 250.0)
        )
        assertEquals(50, res.record.feeChargedInr)
        assertEquals(60, res.updatedState.driverCooldownMinutes)
        assertEquals(2, res.updatedState.couponsCount)
        assertEquals(1, res.updatedState.expressTokens)
        assertTrue(res.record.streakFreezeProtected)
        assertEquals(95f, res.updatedState.reliabilityScore, 0.001f)
        assertNull(res.updatedState.activeRide)
    }

    @Test
    fun scenario8_midTripBreakdownRain_proRatesFareWithZeroPenalty() {
        val res = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.MID_TRIP_BREAKDOWN_RAIN,
            context = PenaltyContext(fareInr = 100, tripProgressFraction = 0.45f, verifiedBreakdownOrRain = true)
        )
        assertEquals(45, res.record.feeChargedInr)
        assertTrue(res.record.streakFreezeProtected)
        assertEquals(0f, res.record.reliabilityDelta, 0.001f)
        assertEquals(100f, res.updatedState.reliabilityScore, 0.001f)
        assertNull(res.updatedState.activeRide)
    }

    @Test
    fun scenario9_missingSecondHelmet_suspendsPriorityBadge24hAndRematches() {
        val res = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.MISSING_SECOND_HELMET,
            context = PenaltyContext(bikeMarkedExtraHelmetReady = true)
        )
        assertEquals(0, res.record.feeChargedInr)
        assertEquals(24, res.updatedState.priorityBadgeSuspendedHours)
        assertEquals(1, res.updatedState.expressTokens)
        assertEquals(97.5f, res.updatedState.reliabilityScore, 0.001f)
        assertNull(res.updatedState.activeRide)
    }

    @Test
    fun scenario10_antiCollusion_blocksCreditsOnLowGpsMovementOrRepeatPair() {
        val lowMove = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.LATE_RIDER_CANCEL,
            context = PenaltyContext(fareInr = 80, gpsMovedMeters = 42.0, samePairCancelCount = 0)
        )
        assertEquals(PenaltyScenario.ANTI_GAMING_COLLUSION_FLAG, lowMove.record.scenario)
        assertTrue(lowMove.record.antiCollusionBlocked)
        assertTrue(lowMove.updatedState.walletBonusFrozen)
        assertEquals(0, lowMove.updatedState.fuelCreditInr)
        assertEquals(0, lowMove.updatedState.passBonusHours)

        val repeatPair = PenaltyEngine.evaluate(
            state = activeRideState(),
            scenario = PenaltyScenario.LATE_DRIVER_CANCEL,
            context = PenaltyContext(fareInr = 80, gpsMovedMeters = 500.0, samePairCancelCount = 2)
        )
        assertEquals(PenaltyScenario.ANTI_GAMING_COLLUSION_FLAG, repeatPair.record.scenario)
        assertTrue(repeatPair.record.antiCollusionBlocked)
        assertTrue(repeatPair.updatedState.walletBonusFrozen)
        assertEquals(1, repeatPair.updatedState.couponsCount) // no coupon minted
    }

    // ── HYDERABAD CORRIDOR GEOSPATIAL HELPERS ───────────────

    @Test
    fun hyderabadCorridor_distanceMeters_calculatesCorridorDistance() {
        val zero = HyderabadCorridor.distanceMeters(
            HyderabadCorridor.KONDAPUR_DEFAULT,
            HyderabadCorridor.KONDAPUR_DEFAULT
        )
        assertEquals(0.0, zero, 0.001)

        val dist = HyderabadCorridor.distanceMeters(
            HyderabadCorridor.KONDAPUR_DEFAULT,
            HyderabadCorridor.MINDSPACE_DESTINATION
        )
        // Botanical Garden Gate (17.4567, 78.3612) -> Mindspace Bldg 12 (17.4435, 78.3772) ≈ 2.24 km
        assertTrue("Expected ~2240m, got $dist", dist in 2100.0..2400.0)
    }

    @Test
    fun hyderabadCorridor_wrongSideAndAtGateChecks() {
        val gateLat = 17.4567
        val gateLng = 78.3612

        val fallback = LocationPoint(gateLat, gateLng, isFallback = true)
        assertFalse(HyderabadCorridor.isLikelyWrongSideOfRoad(fallback, gateLat, gateLng))
        assertTrue(HyderabadCorridor.isDriverAtGate(fallback, gateLat, gateLng))

        val exact = LocationPoint(gateLat, gateLng, isFallback = false)
        assertFalse(HyderabadCorridor.isLikelyWrongSideOfRoad(exact, gateLat, gateLng))
        assertTrue(HyderabadCorridor.isDriverAtGate(exact, gateLat, gateLng))

        // ~55m north -> wrong-side heuristic triggers, still within 100m gate threshold
        val acrossRoad = LocationPoint(gateLat + 0.0005, gateLng, isFallback = false)
        assertTrue(HyderabadCorridor.isLikelyWrongSideOfRoad(acrossRoad, gateLat, gateLng))
        assertTrue(HyderabadCorridor.isDriverAtGate(acrossRoad, gateLat, gateLng))

        // ~555m north -> outside 100m gate threshold and outside wrong-side band
        val farAway = LocationPoint(gateLat + 0.005, gateLng, isFallback = false)
        assertFalse(HyderabadCorridor.isLikelyWrongSideOfRoad(farAway, gateLat, gateLng))
        assertFalse(HyderabadCorridor.isDriverAtGate(farAway, gateLat, gateLng))
    }
}
