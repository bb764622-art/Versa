package com.example.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object SampleDataCatalog {

    val locations: List<SampleLocation> = listOf(
        SampleLocation("downtown_hub", "Downtown Hub", "100 Central Transit Plaza", "Central", 37.7749, -122.4194),
        SampleLocation("tech_park", "North Tech Park", "450 Innovation Parkway", "North", 37.8520, -122.4820),
        SampleLocation("central_station", "Central Rail Station", "220 Union Concourse", "Central", 37.7897, -122.3972),
        SampleLocation("west_university", "Westside University", "880 Campus Drive", "West", 37.7621, -122.4785),
        SampleLocation("airport_t2", "Metro Airport T2", "Terminal 2 Departures Bay", "South", 37.6213, -122.3790),
        SampleLocation("harbor_district", "Harbor District", "15 Pier Promenade", "East", 37.8080, -122.4098),
        SampleLocation("midtown_plaza", "Midtown Plaza", "610 Market Boulevard", "Central", 37.7792, -122.4410),
        SampleLocation("eastgate_mall", "Eastgate Commons", "340 Oakridge Ave", "East", 37.7495, -122.3650)
    )

    fun estimateDistanceKm(from: SampleLocation, to: SampleLocation): Double {
        if (from.id == to.id) return 2.5
        val r = 6371.0
        val dLat = Math.toRadians(to.lat - from.lat)
        val dLon = Math.toRadians(to.lng - from.lng)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(from.lat)) * cos(Math.toRadians(to.lat)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val roadFactor = 1.28 // Urban road routing factor
        val km = max(2.5, (r * c * roadFactor))
        return (km * 10.0).roundToInt() / 10.0
    }

    /**
     * Non-profit shared fuel formula:
     * Car: ~$0.18/km total fuel estimate; Bike: ~$0.07/km total fuel estimate.
     * Shared across driver + passengers (totalSeats + 1).
     */
    fun estimateFuelTotal(distanceKm: Double, vehicleType: VehicleType): Double {
        val ratePerKm = when (vehicleType) {
            VehicleType.BIKE -> 0.08
            VehicleType.CAR -> 0.19
            VehicleType.NONE -> 0.15
        }
        val raw = max(1.20, distanceKm * ratePerKm)
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun fuelSharePerSeat(totalFuel: Double, passengerSeats: Int): Double {
        val riders = max(2, passengerSeats + 1) // Driver + riders share equally
        val share = totalFuel / riders
        return (share * 100.0).roundToInt() / 100.0
    }

    /**
     * Estimates urban corridor travel time in minutes based on distance and vehicle type.
     * Bikes average ~32 km/h in city corridors; Cars average ~26 km/h.
     */
    fun estimateTravelMinutes(distanceKm: Double, vehicleType: VehicleType): Int {
        val avgSpeedKmh = when (vehicleType) {
            VehicleType.BIKE -> 32.0
            VehicleType.CAR, VehicleType.NONE -> 26.0
        }
        val minFloor = if (vehicleType == VehicleType.BIKE) 6 else 8
        return max(minFloor, ((distanceKm / avgSpeedKmh) * 60.0).roundToInt())
    }

    fun formatDuration(minutes: Int): String {
        val safe = max(1, minutes)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "$safe min"
        }
    }

    fun buildSeedSampleRides(userId: String, baseNowMillis: Long = System.currentTimeMillis()): List<Pair<String, Map<String, Any>>> {
        val hour = 3_600_000L
        return listOf(
            "sample_car_1" to mapOf(
                "userId" to userId,
                "driverId" to "sample_driver_arjun",
                "driverName" to "Arjun Mehta",
                "driverVerified" to true,
                "driverRating" to 4.9,
                "vehicleType" to VehicleType.CAR.name,
                "vehicleModel" to "Hyundai Ioniq 5",
                "vehiclePlate" to "VRS-9042",
                "vehicleColor" to "Matte Graphite",
                "pickupName" to "Downtown Hub",
                "pickupAddress" to "100 Central Transit Plaza",
                "pickupLat" to 37.7749,
                "pickupLng" to -122.4194,
                "destinationName" to "North Tech Park",
                "destinationAddress" to "450 Innovation Parkway",
                "destinationLat" to 37.8520,
                "destinationLng" to -122.4820,
                "routeCorridor" to "Central → North Express",
                "departureTimeMillis" to (baseNowMillis + 2 * hour),
                "departureLabel" to "Today, 09:00 AM",
                "distanceKm" to 14.8,
                "totalSeats" to 3L,
                "availableSeats" to 2L,
                "estimatedFuelTotal" to 5.60,
                "fuelContributionPerSeat" to 1.40,
                "notes" to "Daily office commute. AC on, quick coffee stop optional.",
                "rideStatus" to RideStatus.OPEN.name,
                "bookingStatus" to BookingStatus.NONE.name,
                "seatsBooked" to 0L
            ),
            "sample_bike_1" to mapOf(
                "userId" to userId,
                "driverId" to "sample_driver_kabir",
                "driverName" to "Kabir Rao",
                "driverVerified" to true,
                "driverRating" to 4.8,
                "vehicleType" to VehicleType.BIKE.name,
                "vehicleModel" to "Yamaha MT-03",
                "vehiclePlate" to "VRS-218B",
                "vehicleColor" to "Obsidian Yellow",
                "pickupName" to "Central Rail Station",
                "pickupAddress" to "220 Union Concourse",
                "pickupLat" to 37.7897,
                "pickupLng" to -122.3972,
                "destinationName" to "Westside University",
                "destinationAddress" to "880 Campus Drive",
                "destinationLat" to 37.7621,
                "destinationLng" to -122.4785,
                "routeCorridor" to "Central → West Corridor",
                "departureTimeMillis" to (baseNowMillis + 3 * hour),
                "departureLabel" to "Today, 10:15 AM",
                "distanceKm" to 10.6,
                "totalSeats" to 1L,
                "availableSeats" to 1L,
                "estimatedFuelTotal" to 1.80,
                "fuelContributionPerSeat" to 0.90,
                "notes" to "Spare certified helmet provided for pillion rider.",
                "rideStatus" to RideStatus.OPEN.name,
                "bookingStatus" to BookingStatus.NONE.name,
                "seatsBooked" to 0L
            ),
            "sample_car_2" to mapOf(
                "userId" to userId,
                "driverId" to "sample_driver_elena",
                "driverName" to "Elena Vance",
                "driverVerified" to true,
                "driverRating" to 5.0,
                "vehicleType" to VehicleType.CAR.name,
                "vehicleModel" to "Toyota Corolla Hybrid",
                "vehiclePlate" to "VRS-7731",
                "vehicleColor" to "Pearl Silver",
                "pickupName" to "Midtown Plaza",
                "pickupAddress" to "610 Market Boulevard",
                "pickupLat" to 37.7792,
                "pickupLng" to -122.4410,
                "destinationName" to "Metro Airport T2",
                "destinationAddress" to "Terminal 2 Departures Bay",
                "destinationLat" to 37.6213,
                "destinationLng" to -122.3790,
                "routeCorridor" to "Midtown → Airport South",
                "departureTimeMillis" to (baseNowMillis + 6 * hour),
                "departureLabel" to "Today, 02:30 PM",
                "distanceKm" to 23.4,
                "totalSeats" to 3L,
                "availableSeats" to 3L,
                "estimatedFuelTotal" to 8.40,
                "fuelContributionPerSeat" to 2.10,
                "notes" to "Room for 1 cabin bag per passenger. Direct highway run.",
                "rideStatus" to RideStatus.OPEN.name,
                "bookingStatus" to BookingStatus.NONE.name,
                "seatsBooked" to 0L
            ),
            "sample_bike_2" to mapOf(
                "userId" to userId,
                "driverId" to "sample_driver_priya",
                "driverName" to "Priya Nair",
                "driverVerified" to true,
                "driverRating" to 4.9,
                "vehicleType" to VehicleType.BIKE.name,
                "vehicleModel" to "Honda CB300R",
                "vehiclePlate" to "VRS-552M",
                "vehicleColor" to "Charcoal Steel",
                "pickupName" to "Harbor District",
                "pickupAddress" to "15 Pier Promenade",
                "pickupLat" to 37.8080,
                "pickupLng" to -122.4098,
                "destinationName" to "Eastgate Commons",
                "destinationAddress" to "340 Oakridge Ave",
                "destinationLat" to 37.7495,
                "destinationLng" to -122.3650,
                "routeCorridor" to "East Bayfront Line",
                "departureTimeMillis" to (baseNowMillis + 9 * hour),
                "departureLabel" to "Today, 05:45 PM",
                "distanceKm" to 9.8,
                "totalSeats" to 1L,
                "availableSeats" to 1L,
                "estimatedFuelTotal" to 1.60,
                "fuelContributionPerSeat" to 0.80,
                "notes" to "Evening commute, helmet & reflective vest ready.",
                "rideStatus" to RideStatus.OPEN.name,
                "bookingStatus" to BookingStatus.NONE.name,
                "seatsBooked" to 0L
            ),
            "sample_car_3" to mapOf(
                "userId" to userId,
                "driverId" to "sample_driver_marcus",
                "driverName" to "Marcus Chen",
                "driverVerified" to false,
                "driverRating" to 4.7,
                "vehicleType" to VehicleType.CAR.name,
                "vehicleModel" to "Mazda3 Hatchback",
                "vehiclePlate" to "VRS-3109",
                "vehicleColor" to "Deep Obsidian",
                "pickupName" to "Westside University",
                "pickupAddress" to "880 Campus Drive",
                "pickupLat" to 37.7621,
                "pickupLng" to -122.4785,
                "destinationName" to "Downtown Hub",
                "destinationAddress" to "100 Central Transit Plaza",
                "destinationLat" to 37.7749,
                "destinationLng" to -122.4194,
                "routeCorridor" to "West → Central Express",
                "departureTimeMillis" to (baseNowMillis + 24 * hour),
                "departureLabel" to "Tomorrow, 08:15 AM",
                "distanceKm" to 8.4,
                "totalSeats" to 2L,
                "availableSeats" to 1L,
                "estimatedFuelTotal" to 3.60,
                "fuelContributionPerSeat" to 1.20,
                "notes" to "1 seat remaining. Pickup by North Library gate.",
                "rideStatus" to RideStatus.OPEN.name,
                "bookingStatus" to BookingStatus.NONE.name,
                "seatsBooked" to 0L
            )
        )
    }

    val simulatedPassengerProfiles = listOf(
        Triple("Maya Lin", true, "Waiting at main plaza entrance."),
        Triple("Devon Brooks", true, "Light backpack only, ready 5 mins early."),
        Triple("Sana Kapoor", false, "Could we meet near the east transit bay?")
    )

    val safetyGuidelines = listOf(
        "Verify Driver & Vehicle Match" to "Always confirm the license plate, vehicle model, and driver name match the Ride Details screen before boarding.",
        "Shared Fuel Cost Only" to "VERSA never charges profit fares or surge pricing. Contributions cover estimated fuel split only.",
        "Helmet & Seatbelt Policy" to "Bike pillion riders must wear a certified helmet; car riders must buckle seatbelts on all seats.",
        "Share Live Trip Details" to "Use the Trip Sharing tool before departure so your emergency contact knows your route and driver.",
        "Prototype Safety Disclaimer" to "Do not arrange real-world rides until full identity verification, background screening, insurance, privacy, and local legal requirements are completed."
    )
}
