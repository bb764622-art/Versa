package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    PASSENGER("Passenger"),
    DRIVER("Driver");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PASSENGER
    }
}

enum class VehicleType(val label: String, val maxSeats: Int) {
    NONE("None", 0),
    BIKE("Bike", 1),
    CAR("Car", 4);

    companion object {
        fun fromRaw(raw: String?): VehicleType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class RideStatus(val label: String) {
    OPEN("Open"),
    FULL("Full"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): RideStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class BookingStatus(val label: String) {
    NONE("None"),
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class VerificationStatus(val label: String) {
    UNVERIFIED("Unverified"),
    PENDING("Pending Review"),
    VERIFIED("Verified");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

enum class TimeSlotFilter(val label: String) {
    ANY("Any Time"),
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val activeRole: String = UserRole.PASSENGER.name,
    val vehicleType: String = VehicleType.NONE.name,
    val vehicleModel: String = "",
    val vehiclePlate: String = "",
    val vehicleColor: String = "",
    val vehicleSeats: Long = 0L,
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val emergencyContactRelation: String = "",
    val verificationStatus: String = VerificationStatus.UNVERIFIED.name,
    val idDocType: String = "",
    val idDocLast4: String = "",
    val driverLicenseNumber: String = "",
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(activeRole)
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromRaw(vehicleType)
    val verificationEnum: VerificationStatus get() = VerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class RideListing(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhotoUrl: String = "",
    val driverVerified: Boolean = false,
    val vehicleType: String = VehicleType.CAR.name,
    val vehicleModel: String = "",
    val vehiclePlate: String = "",
    val vehicleColor: String = "",
    val pickupName: String = "",
    val pickupAddress: String = "",
    val pickupLat: Double = 0.0,
    val pickupLng: Double = 0.0,
    val destinationName: String = "",
    val destinationAddress: String = "",
    val destinationLat: Double = 0.0,
    val destinationLng: Double = 0.0,
    val routeCorridor: String = "",
    val departureTimeMillis: Long = 0L,
    val departureLabel: String = "",
    val distanceKm: Double = 0.0,
    val totalSeats: Long = 1L,
    val availableSeats: Long = 1L,
    val estimatedFuelTotal: Double = 0.0,
    val fuelContributionPerSeat: Double = 0.0,
    val notes: String = "",
    val status: String = RideStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RideRequest(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val driverId: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val passengerPhotoUrl: String = "",
    val passengerVerified: Boolean = false,
    val driverName: String = "",
    val vehicleType: String = VehicleType.CAR.name,
    val vehicleModel: String = "",
    val pickupName: String = "",
    val destinationName: String = "",
    val departureLabel: String = "",
    val departureTimeMillis: Long = 0L,
    val seatsRequested: Long = 1L,
    val fuelContribution: Double = 0.0,
    val pickupNote: String = "",
    val status: String = BookingStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SampleRide(
    @DocumentId val id: String = "",
    val userId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverVerified: Boolean = true,
    val driverRating: Double = 4.8,
    val vehicleType: String = VehicleType.CAR.name,
    val vehicleModel: String = "",
    val vehiclePlate: String = "",
    val vehicleColor: String = "",
    val pickupName: String = "",
    val pickupAddress: String = "",
    val pickupLat: Double = 0.0,
    val pickupLng: Double = 0.0,
    val destinationName: String = "",
    val destinationAddress: String = "",
    val destinationLat: Double = 0.0,
    val destinationLng: Double = 0.0,
    val routeCorridor: String = "",
    val departureTimeMillis: Long = 0L,
    val departureLabel: String = "",
    val distanceKm: Double = 0.0,
    val totalSeats: Long = 1L,
    val availableSeats: Long = 1L,
    val estimatedFuelTotal: Double = 0.0,
    val fuelContributionPerSeat: Double = 0.0,
    val notes: String = "",
    val rideStatus: String = RideStatus.OPEN.name,
    val bookingStatus: String = BookingStatus.NONE.name,
    val seatsBooked: Long = 0L,
    val pickupNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SampleDriverRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rideId: String = "",
    val passengerName: String = "",
    val passengerVerified: Boolean = true,
    val seatsRequested: Long = 1L,
    val fuelContribution: Double = 0.0,
    val pickupNote: String = "",
    val status: String = BookingStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val reportedUserName: String = "",
    val reason: String = "",
    val details: String = "",
    val rideId: String = "",
    val actionType: String = "REPORT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Unified UI model combining live community Firestore rides and persisted sample rides.
 */
data class UnifiedRide(
    val id: String,
    val isSampleRide: Boolean,
    val driverId: String,
    val driverName: String,
    val driverPhotoUrl: String,
    val driverVerified: Boolean,
    val driverRating: Double,
    val vehicleType: VehicleType,
    val vehicleModel: String,
    val vehiclePlate: String,
    val vehicleColor: String,
    val pickupName: String,
    val pickupAddress: String,
    val pickupLat: Double,
    val pickupLng: Double,
    val destinationName: String,
    val destinationAddress: String,
    val destinationLat: Double,
    val destinationLng: Double,
    val routeCorridor: String,
    val departureTimeMillis: Long,
    val departureLabel: String,
    val distanceKm: Double,
    val totalSeats: Int,
    val availableSeats: Int,
    val estimatedFuelTotal: Double,
    val fuelContributionPerSeat: Double,
    val notes: String,
    val rideStatus: RideStatus,
    val userBookingStatus: BookingStatus = BookingStatus.NONE,
    val userSeatsBooked: Int = 0
)

data class SampleLocation(
    val id: String,
    val name: String,
    val address: String,
    val corridorZone: String,
    val lat: Double,
    val lng: Double
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
