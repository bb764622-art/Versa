package com.example

import com.example.model.BookingStatus
import com.example.model.RideStatus
import com.example.model.SampleDataCatalog
import com.example.model.TimeSlotFilter
import com.example.model.UnifiedRide
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.example.viewmodel.RideSearchFilters
import com.example.viewmodel.VersaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun `fuel estimator scales by vehicle type and splits per seat`() {
        val from = SampleDataCatalog.locations[0]
        val to = SampleDataCatalog.locations[1]
        val distanceKm = SampleDataCatalog.estimateDistanceKm(from, to)
        assertTrue(distanceKm > 5.0)
        assertEquals(2.5, SampleDataCatalog.estimateDistanceKm(from, from), 0.01)

        val carFuel = SampleDataCatalog.estimateFuelTotal(distanceKm, VehicleType.CAR)
        val bikeFuel = SampleDataCatalog.estimateFuelTotal(distanceKm, VehicleType.BIKE)
        assertTrue(carFuel > bikeFuel)

        val perSeat = SampleDataCatalog.fuelSharePerSeat(carFuel, passengerSeats = 3)
        assertEquals((carFuel / 4.0), perSeat, 0.02)
    }

    @Test
    fun `bike vehicle type restricts max seats to 1`() {
        assertEquals(1, VehicleType.BIKE.maxSeats)
        assertEquals(4, VehicleType.CAR.maxSeats)
        assertEquals(0, VehicleType.NONE.maxSeats)
    }

    @Test
    fun `seed sample catalog contains valid car and bike rides`() {
        val seeds = SampleDataCatalog.buildSeedSampleRides("user_123", baseNowMillis = 1_700_000_000_000L)
        assertEquals(5, seeds.size)
        val cars = seeds.count { it.second["vehicleType"] == VehicleType.CAR.name }
        val bikes = seeds.count { it.second["vehicleType"] == VehicleType.BIKE.name }
        assertEquals(3, cars)
        assertEquals(2, bikes)
        seeds.forEach { (_, fields) ->
            val total = fields["totalSeats"] as Long
            val avail = fields["availableSeats"] as Long
            assertTrue(avail in 0..total)
            if (fields["vehicleType"] == VehicleType.BIKE.name) {
                assertEquals(1L, total)
            }
        }
    }

    @Test
    fun `enum fromRaw falls back safely on unknown values`() {
        assertEquals(UserRole.PASSENGER, UserRole.fromRaw("UNKNOWN"))
        assertEquals(VehicleType.NONE, VehicleType.fromRaw(null))
        assertEquals(RideStatus.OPEN, RideStatus.fromRaw("INVALID"))
        assertEquals(BookingStatus.NONE, BookingStatus.fromRaw("INVALID"))
        assertEquals(VerificationStatus.UNVERIFIED, VerificationStatus.fromRaw("INVALID"))
    }

    @Test
    fun `matchesRideFilters filters by vehicle, corridor query, date label, and time slot`() {
        val morningCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
        val eveningCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
        }

        val carMorningToday = sampleUnifiedRide(
            id = "r1",
            vehicleType = VehicleType.CAR,
            pickupName = "Downtown Hub",
            destinationName = "North Tech Park",
            departureLabel = "Today, 09:00 AM",
            departureMillis = morningCal.timeInMillis
        )
        val bikeEveningTomorrow = sampleUnifiedRide(
            id = "r2",
            vehicleType = VehicleType.BIKE,
            pickupName = "Harbor District",
            destinationName = "Eastgate Commons",
            departureLabel = "Tomorrow, 07:00 PM",
            departureMillis = eveningCal.timeInMillis
        )

        assertTrue(VersaViewModel.matchesRideFilters(carMorningToday, RideSearchFilters()))
        assertTrue(VersaViewModel.matchesRideFilters(bikeEveningTomorrow, RideSearchFilters(vehicleFilter = VehicleType.BIKE)))
        assertFalse(VersaViewModel.matchesRideFilters(carMorningToday, RideSearchFilters(vehicleFilter = VehicleType.BIKE)))

        assertTrue(VersaViewModel.matchesRideFilters(carMorningToday, RideSearchFilters(pickupQuery = "downtown", destinationQuery = "tech")))
        assertFalse(VersaViewModel.matchesRideFilters(bikeEveningTomorrow, RideSearchFilters(pickupQuery = "downtown")))

        assertTrue(VersaViewModel.matchesRideFilters(carMorningToday, RideSearchFilters(selectedDayLabel = "Today", timeSlot = TimeSlotFilter.MORNING)))
        assertFalse(VersaViewModel.matchesRideFilters(bikeEveningTomorrow, RideSearchFilters(selectedDayLabel = "Today")))
        assertTrue(VersaViewModel.matchesRideFilters(bikeEveningTomorrow, RideSearchFilters(selectedDayLabel = "Tomorrow", timeSlot = TimeSlotFilter.EVENING)))
    }

    @Test
    fun `travel time estimator scales by vehicle type and formats durations cleanly`() {
        val carMinutes = SampleDataCatalog.estimateTravelMinutes(distanceKm = 14.8, vehicleType = VehicleType.CAR)
        val bikeMinutes = SampleDataCatalog.estimateTravelMinutes(distanceKm = 14.8, vehicleType = VehicleType.BIKE)
        assertEquals(34, carMinutes)
        assertEquals(28, bikeMinutes)
        assertTrue(bikeMinutes < carMinutes)

        // Floor bounds for very short routes
        assertEquals(8, SampleDataCatalog.estimateTravelMinutes(distanceKm = 1.0, vehicleType = VehicleType.CAR))
        assertEquals(6, SampleDataCatalog.estimateTravelMinutes(distanceKm = 1.0, vehicleType = VehicleType.BIKE))

        // Duration formatting
        assertEquals("1 min", SampleDataCatalog.formatDuration(0))
        assertEquals("34 min", SampleDataCatalog.formatDuration(34))
        assertEquals("1h", SampleDataCatalog.formatDuration(60))
        assertEquals("1h 12m", SampleDataCatalog.formatDuration(72))
    }

    private fun sampleUnifiedRide(
        id: String,
        vehicleType: VehicleType,
        pickupName: String,
        destinationName: String,
        departureLabel: String,
        departureMillis: Long
    ) = UnifiedRide(
        id = id,
        isSampleRide = true,
        driverId = "drv_1",
        driverName = "Test Driver",
        driverPhotoUrl = "",
        driverVerified = true,
        driverRating = 4.9,
        vehicleType = vehicleType,
        vehicleModel = "Test Model",
        vehiclePlate = "VRS-001",
        vehicleColor = "Black",
        pickupName = pickupName,
        pickupAddress = "100 Main St",
        pickupLat = 37.77,
        pickupLng = -122.41,
        destinationName = destinationName,
        destinationAddress = "200 Dest Ave",
        destinationLat = 37.85,
        destinationLng = -122.48,
        routeCorridor = "Central -> North",
        departureTimeMillis = departureMillis,
        departureLabel = departureLabel,
        distanceKm = 12.0,
        totalSeats = if (vehicleType == VehicleType.BIKE) 1 else 3,
        availableSeats = 1,
        estimatedFuelTotal = 4.0,
        fuelContributionPerSeat = 1.0,
        notes = "",
        rideStatus = RideStatus.OPEN
    )
}
