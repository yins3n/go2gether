package com.yugmora.go2gether

import com.yugmora.go2gether.ui.theme.YugmoraColors

object MockData {
    // ── MATCHES (Kondapur ↔ Mindspace Corridor) ─────────────
    val matches = listOf(
        MatchOption(
            id = "m1",
            driverName = "Aarav K.",
            org = "Mindspace • TechPark B",
            vehicle = "Ather 450X (EV Bike)",
            vehicleType = VehicleType.BIKE,
            plateNumber = "TS 09 EV 4501",
            isEv = true,
            femaleOnly = false,
            helmetProvided = true,
            seatsAvailable = 1,
            routeOverlapPct = 94,
            reliabilityPct = 98,
            habitFitScore = 95,
            baseFare = 45,
            etaMinutes = 14,
            co2SavedKg = 1.4,
            departureTime = "08:30 AM",
            pickupHub = "Kondapur Signal"
        ),
        MatchOption(
            id = "m2",
            driverName = "Ananya R.",
            org = "CMRTC Alum • Gachibowli",
            vehicle = "Tata Nexon EV (Car)",
            vehicleType = VehicleType.CAR,
            plateNumber = "TS 07 NE 8820",
            isEv = true,
            femaleOnly = true,
            helmetProvided = false,
            seatsAvailable = 3,
            routeOverlapPct = 89,
            reliabilityPct = 97,
            habitFitScore = 92,
            baseFare = 70,
            etaMinutes = 28,
            co2SavedKg = 2.1,
            departureTime = "08:35 AM",
            pickupHub = "Botanical Garden Gate"
        ),
        MatchOption(
            id = "m3",
            driverName = "Rohan M.",
            org = "Cyber Towers • Morning Pod",
            vehicle = "Honda Activa",
            vehicleType = VehicleType.BIKE,
            plateNumber = "TS 08 AC 3194",
            isEv = false,
            femaleOnly = false,
            helmetProvided = true,
            seatsAvailable = 1,
            routeOverlapPct = 82,
            reliabilityPct = 91,
            habitFitScore = 84,
            baseFare = 35,
            etaMinutes = 16,
            co2SavedKg = 0.7,
            departureTime = "08:40 AM",
            pickupHub = "Kothaguda Junction"
        ),
        MatchOption(
            id = "m4",
            driverName = "Sneha V.",
            org = "Mindspace • Building 12",
            vehicle = "Maruti Baleno (Car)",
            vehicleType = VehicleType.CAR,
            plateNumber = "TS 09 MB 7742",
            isEv = false,
            femaleOnly = true,
            helmetProvided = false,
            seatsAvailable = 2,
            routeOverlapPct = 88,
            reliabilityPct = 95,
            habitFitScore = 90,
            baseFare = 65,
            etaMinutes = 26,
            co2SavedKg = 1.6,
            departureTime = "08:45 AM",
            pickupHub = "Hitec City Metro"
        )
    )

    val trafficCutComparison = BikeVsCarOption(
        bikeEtaMin = 14,
        carEtaMin = 28,
        bikeFare = 45,
        carFare = 70,
        bikeSeats = 1,
        carSeats = 3
    )

    // ── MAGNETIC LANDMARK GATES (for UniversalMapSheet) ─────
    val landmarks = listOf(
        LandmarkGate(
            id = "lm1",
            name = "Botanical Garden Main Gate",
            roadSide = "East Side",
            oppositeSide = "West Side",
            directionHint = "towards Madhapur",
            offsetX = 0.30f,
            offsetY = 0.38f,
            latitude = 17.4567,
            longitude = 78.3612
        ),
        LandmarkGate(
            id = "lm2",
            name = "Kondapur Signal Flyover",
            roadSide = "North Side",
            oppositeSide = "South Side",
            directionHint = "towards Mindspace",
            offsetX = 0.52f,
            offsetY = 0.28f,
            latitude = 17.4622,
            longitude = 78.3568
        ),
        LandmarkGate(
            id = "lm3",
            name = "Hitec City Metro Exit B",
            roadSide = "East Side",
            oppositeSide = "West Side",
            directionHint = "towards Cyber Towers",
            offsetX = 0.72f,
            offsetY = 0.56f,
            latitude = 17.4483,
            longitude = 78.3806
        ),
        LandmarkGate(
            id = "lm4",
            name = "Kothaguda Junction Bus Stop",
            roadSide = "South Side",
            oppositeSide = "North Side",
            directionHint = "towards Gachibowli",
            offsetX = 0.42f,
            offsetY = 0.66f,
            latitude = 17.4582,
            longitude = 78.3688
        )
    )

    // ── H3 HOT ZONES (FR-H) ─────────────────────────────────
    val zones = listOf(
        ZoneCell("z1", "Kondapur Cross", "Mindspace IT Park", 18, 5, "Walk 200m to Kothaguda or offer seats here", 17.4622, 78.3568),
        ZoneCell("z2", "Kothaguda Hub", "Gachibowli Fin. Dist", 10, 11, "Balanced corridor — fast matching", 17.4582, 78.3688),
        ZoneCell("z3", "Botanical Gate", "Mindspace IT Park", 4, 10, "High supply — ₹10 Eco hub discount active", 17.4567, 78.3612),
        ZoneCell("z4", "Hitec Metro", "Waverock / Nanakramguda", 15, 6, "Peak office surge — priority pass bonus", 17.4483, 78.3806)
    )

    // ── CAPTAIN INCOMING REQUESTS ───────────────────────────
    val captainRequests = listOf(
        CaptainRequest(
            id = "cr1",
            riderName = "Priya S.",
            type = CaptainRequestType.BIKE,
            netEarningsInr = 85,
            pickupDistanceMeters = 400,
            dropArea = "Mindspace Bldg 12",
            isHighTipOrShortPickup = true,
            otp = "4829",
            beaconColor = YugmoraColors.BeaconSpotLime
        ),
        CaptainRequest(
            id = "cr2",
            riderName = "Vikram D.",
            type = CaptainRequestType.CAR,
            netEarningsInr = 140,
            pickupDistanceMeters = 650,
            dropArea = "Financial District",
            isHighTipOrShortPickup = false,
            otp = "7314",
            beaconColor = YugmoraColors.BeaconSpotCyan
        )
    )

    // ── HUB: COUPONS, PASSES & COMMUTE PODS ─────────────────
    val coupons = listOf(
        CouponItem("c1", "Next-Ride Recovery", "Auto-credited on driver cancel", "YUG40", "₹40 OFF"),
        CouponItem("c2", "Hub Chai / Coffee", "Near Hitec Metro Exit B", "CHAI20", "₹20 OFF"),
        CouponItem("c3", "HPCL Fuel Cashback", "Unlocked via 5-day streak", "FUEL50", "₹50 CB")
    )

    val passes = listOf(
        PassOption("p1", "Daily Commuter", "24 Hours", 19, "0% commission • Priority matching"),
        PassOption("p2", "Weekly Routine", "7 Days", 79, "0% commission • 1 bonus streak freeze"),
        PassOption("p3", "Monthly Pro", "30 Days", 249, "0% commission • Express tokens + ESG badge")
    )

    val commutePods = listOf(
        CommutePod("pod1", "Kondapur ↔ Mindspace", "08:30 AM", "Mon–Fri", 4, RouteTier.ECO),
        CommutePod("pod2", "Gachibowli ↔ Hitec Metro", "06:15 PM", "Mon–Fri", 3, RouteTier.GROUPING)
    )
}