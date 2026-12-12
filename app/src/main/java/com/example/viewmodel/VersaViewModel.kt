package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VersaRepository
import com.example.model.BookingStatus
import com.example.model.RideListing
import com.example.model.RideRequest
import com.example.model.RideStatus
import com.example.model.SafetyReport
import com.example.model.SampleDataCatalog
import com.example.model.SampleDriverRequest
import com.example.model.SampleLocation
import com.example.model.SampleRide
import com.example.model.TimeSlotFilter
import com.example.model.UiState
import com.example.model.UnifiedRide
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class RideSearchFilters(
    val pickupQuery: String = "",
    val destinationQuery: String = "",
    val vehicleFilter: VehicleType? = null, // null = All
    val timeSlot: TimeSlotFilter = TimeSlotFilter.ANY,
    val selectedDayLabel: String = "Any Date"
)

class VersaViewModel(
    private val repository: VersaRepository,
    val currentUserId: String,
    initialRole: UserRole
) : ViewModel() {

    private val _searchFilters = MutableStateFlow(RideSearchFilters())
    val searchFilters: StateFlow<RideSearchFilters> = _searchFilters.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error in $tag", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    private val discoverableRidesFlow = repository.observeDiscoverableRides(currentUserId)
    private val sampleRidesFlow = repository.observeSampleRides(currentUserId)
    val passengerRequestsState: StateFlow<UiState<List<RideRequest>>> =
        repository.observePassengerRequests(currentUserId).toUiState("passenger_requests")

    val driverRidesState: StateFlow<UiState<List<RideListing>>> =
        repository.observeDriverRides(currentUserId).toUiState("driver_rides")

    val driverRequestsState: StateFlow<UiState<List<RideRequest>>> =
        repository.observeDriverRequests(currentUserId).toUiState("driver_requests")

    val sampleDriverRequestsState: StateFlow<UiState<List<SampleDriverRequest>>> =
        repository.observeSampleDriverRequests(currentUserId).toUiState("sample_driver_requests")

    val safetyReportsState: StateFlow<UiState<List<SafetyReport>>> =
        repository.observeSafetyReports(currentUserId).toUiState("safety_reports")

    val allRidesState: StateFlow<UiState<List<UnifiedRide>>> = combine(
        discoverableRidesFlow,
        sampleRidesFlow,
        repository.observePassengerRequests(currentUserId),
        repository.observeUserProfile(currentUserId)
    ) { communityRides, sampleRides, myRequests, profile ->
        val blocked = profile?.blockedUserIds?.toSet().orEmpty()
        val reqByRideId = myRequests.associateBy { it.rideId }

        val mappedCommunity = communityRides
            .filter { it.driverId !in blocked }
            .map { ride ->
                val req = reqByRideId[ride.id]
                UnifiedRide(
                    id = ride.id,
                    isSampleRide = false,
                    driverId = ride.driverId,
                    driverName = ride.driverName,
                    driverPhotoUrl = ride.driverPhotoUrl,
                    driverVerified = ride.driverVerified,
                    driverRating = 4.9,
                    vehicleType = VehicleType.fromRaw(ride.vehicleType),
                    vehicleModel = ride.vehicleModel,
                    vehiclePlate = ride.vehiclePlate,
                    vehicleColor = ride.vehicleColor,
                    pickupName = ride.pickupName,
                    pickupAddress = ride.pickupAddress,
                    pickupLat = ride.pickupLat,
                    pickupLng = ride.pickupLng,
                    destinationName = ride.destinationName,
                    destinationAddress = ride.destinationAddress,
                    destinationLat = ride.destinationLat,
                    destinationLng = ride.destinationLng,
                    routeCorridor = ride.routeCorridor,
                    departureTimeMillis = ride.departureTimeMillis,
                    departureLabel = ride.departureLabel,
                    distanceKm = ride.distanceKm,
                    totalSeats = ride.totalSeats.toInt(),
                    availableSeats = ride.availableSeats.toInt(),
                    estimatedFuelTotal = ride.estimatedFuelTotal,
                    fuelContributionPerSeat = ride.fuelContributionPerSeat,
                    notes = ride.notes,
                    rideStatus = RideStatus.fromRaw(ride.status),
                    userBookingStatus = BookingStatus.fromRaw(req?.status),
                    userSeatsBooked = req?.seatsRequested?.toInt() ?: 0
                )
            }

        val mappedSamples = sampleRides
            .filter { it.driverId !in blocked }
            .map { s ->
                UnifiedRide(
                    id = s.id,
                    isSampleRide = true,
                    driverId = s.driverId,
                    driverName = s.driverName,
                    driverPhotoUrl = "",
                    driverVerified = s.driverVerified,
                    driverRating = s.driverRating,
                    vehicleType = VehicleType.fromRaw(s.vehicleType),
                    vehicleModel = s.vehicleModel,
                    vehiclePlate = s.vehiclePlate,
                    vehicleColor = s.vehicleColor,
                    pickupName = s.pickupName,
                    pickupAddress = s.pickupAddress,
                    pickupLat = s.pickupLat,
                    pickupLng = s.pickupLng,
                    destinationName = s.destinationName,
                    destinationAddress = s.destinationAddress,
                    destinationLat = s.destinationLat,
                    destinationLng = s.destinationLng,
                    routeCorridor = s.routeCorridor,
                    departureTimeMillis = s.departureTimeMillis,
                    departureLabel = s.departureLabel,
                    distanceKm = s.distanceKm,
                    totalSeats = s.totalSeats.toInt(),
                    availableSeats = s.availableSeats.toInt(),
                    estimatedFuelTotal = s.estimatedFuelTotal,
                    fuelContributionPerSeat = s.fuelContributionPerSeat,
                    notes = s.notes,
                    rideStatus = RideStatus.fromRaw(s.rideStatus),
                    userBookingStatus = BookingStatus.fromRaw(s.bookingStatus),
                    userSeatsBooked = s.seatsBooked.toInt()
                )
            }

        (mappedCommunity + mappedSamples).sortedBy { it.departureTimeMillis }
    }.toUiState("rides")

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileAndSeedData(initialRole)
            result.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Failed to initialize profile")
            }
        }
    }

    fun updateFilters(transform: (RideSearchFilters) -> RideSearchFilters) {
        _searchFilters.value = transform(_searchFilters.value)
    }

    fun clearFilters() {
        _searchFilters.value = RideSearchFilters()
    }

    fun switchRole(role: UserRole) {
        runAction("Switched to ${role.label} mode") {
            repository.switchActiveRole(role)
        }
    }

    fun saveProfile(
        displayName: String,
        phone: String,
        activeRole: UserRole,
        vehicleType: VehicleType,
        vehicleModel: String,
        vehiclePlate: String,
        vehicleColor: String,
        vehicleSeats: Int,
        emergencyContactName: String,
        emergencyContactPhone: String,
        emergencyContactRelation: String
    ) {
        runAction("Profile updated") {
            repository.updateProfile(
                displayName = displayName,
                phone = phone,
                activeRole = activeRole,
                vehicleType = vehicleType,
                vehicleModel = vehicleModel,
                vehiclePlate = vehiclePlate,
                vehicleColor = vehicleColor,
                vehicleSeats = vehicleSeats,
                emergencyContactName = emergencyContactName,
                emergencyContactPhone = emergencyContactPhone,
                emergencyContactRelation = emergencyContactRelation
            )
        }
    }

    fun submitVerificationStep(
        status: VerificationStatus,
        idDocType: String,
        idDocLast4: String,
        driverLicenseNumber: String
    ) {
        val msg = when (status) {
            VerificationStatus.PENDING -> "ID submitted for prototype verification"
            VerificationStatus.VERIFIED -> "Identity verification approved"
            VerificationStatus.UNVERIFIED -> "Verification reset"
        }
        runAction(msg) {
            repository.updateVerification(status, idDocType, idDocLast4, driverLicenseNumber)
        }
    }

    fun publishRide(
        profile: UserProfile,
        vehicleType: VehicleType,
        vehicleModel: String,
        vehiclePlate: String,
        vehicleColor: String,
        pickup: SampleLocation,
        destination: SampleLocation,
        departureTimeMillis: Long,
        departureLabel: String,
        totalSeats: Int,
        estimatedFuelTotal: Double,
        notes: String,
        onPublished: () -> Unit
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = repository.createRide(
                profile = profile,
                vehicleType = vehicleType,
                vehicleModel = vehicleModel,
                vehiclePlate = vehiclePlate,
                vehicleColor = vehicleColor,
                pickup = pickup,
                destination = destination,
                departureTimeMillis = departureTimeMillis,
                departureLabel = departureLabel,
                totalSeats = totalSeats,
                estimatedFuelTotal = estimatedFuelTotal,
                notes = notes
            )
            _busyAction.value = false
            res.onSuccess {
                _feedback.tryEmit("Ride published! View it in My Trips.")
                onPublished()
            }.onFailure {
                _feedback.tryEmit(it.localizedMessage ?: "Unable to publish ride")
            }
        }
    }

    fun requestJoinRide(
        ride: UnifiedRide,
        profile: UserProfile,
        seatsRequested: Int,
        pickupNote: String,
        communityBackingRide: RideListing?
    ) {
        if (ride.isSampleRide) {
            runAction("Ride request sent! Confirm or manage it in My Trips.") {
                repository.requestSampleRide(ride.id, seatsRequested, pickupNote)
            }
        } else if (communityBackingRide != null) {
            runAction("Join request sent to ${ride.driverName}") {
                repository.requestCommunityRide(communityBackingRide, profile, seatsRequested, pickupNote)
            }
        } else {
            _feedback.tryEmit("Ride is no longer available.")
        }
    }

    fun simulateAcceptSampleRide(sampleRideId: String) {
        runAction("Request accepted and seat reserved!") {
            repository.simulateAcceptSampleRide(sampleRideId)
        }
    }

    fun cancelSampleRide(sampleRideId: String) {
        runAction("Trip cancelled and seat updated") {
            repository.cancelSampleRideBooking(sampleRideId)
        }
    }

    fun completeSampleRide(sampleRideId: String) {
        runAction("Trip marked completed") {
            repository.completeSampleRideBooking(sampleRideId)
        }
    }

    fun acceptCommunityRequest(req: RideRequest) {
        runAction("Passenger request accepted") {
            repository.acceptCommunityRequest(req)
        }
    }

    fun rejectCommunityRequest(req: RideRequest) {
        runAction("Passenger request declined") {
            repository.rejectCommunityRequest(req)
        }
    }

    fun cancelCommunityRequest(req: RideRequest) {
        runAction("Booking cancelled") {
            repository.cancelCommunityRequest(req)
        }
    }

    fun updateDriverRideStatus(rideId: String, status: RideStatus) {
        val related = (driverRequestsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.rideId == rideId }
        runAction("Ride status updated to ${status.label}") {
            repository.updateDriverRideStatus(rideId, status, related)
        }
    }

    fun simulateIncomingRequestForRide(ride: RideListing, seed: Int) {
        runAction("Simulated passenger join request added") {
            repository.simulateIncomingPassengerRequest(ride, seed)
        }
    }

    fun acceptSimulatedDriverRequest(req: SampleDriverRequest) {
        runAction("Accepted simulated passenger and updated seats") {
            repository.acceptSimulatedDriverRequest(req)
        }
    }

    fun rejectSimulatedDriverRequest(req: SampleDriverRequest) {
        runAction("Declined simulated passenger request") {
            repository.rejectSimulatedDriverRequest(req)
        }
    }

    fun submitSafetyReport(
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        details: String,
        rideId: String,
        actionType: String,
        alsoBlock: Boolean,
        currentBlockedIds: List<String>
    ) {
        val msg = when {
            actionType == "SOS_LOG" -> "Emergency alert logged"
            alsoBlock -> "Report submitted and $reportedUserName blocked"
            else -> "Safety report submitted"
        }
        runAction(msg) {
            repository.submitSafetyAction(
                reportedUserId = reportedUserId,
                reportedUserName = reportedUserName,
                reason = reason,
                details = details,
                rideId = rideId,
                actionType = actionType,
                alsoBlock = alsoBlock,
                currentBlockedIds = currentBlockedIds
            )
        }
    }

    fun unblockUser(targetUserId: String, currentBlockedIds: List<String>) {
        runAction("User unblocked") {
            repository.unblockUser(targetUserId, currentBlockedIds)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = block()
            _busyAction.value = false
            result.onSuccess {
                _feedback.tryEmit(successMessage)
            }.onFailure { err ->
                _feedback.tryEmit(err.localizedMessage ?: "Action failed")
            }
        }
    }

    fun matchesFilters(ride: UnifiedRide, filters: RideSearchFilters): Boolean =
        matchesRideFilters(ride, filters)

    companion object {
        private const val TAG = "VersaVM"

        fun matchesRideFilters(ride: UnifiedRide, filters: RideSearchFilters): Boolean {
            if (filters.vehicleFilter != null && ride.vehicleType != filters.vehicleFilter) return false
            if (filters.pickupQuery.isNotBlank()) {
                val q = filters.pickupQuery.trim().lowercase()
                if (!ride.pickupName.lowercase().contains(q) &&
                    !ride.pickupAddress.lowercase().contains(q) &&
                    !ride.routeCorridor.lowercase().contains(q)
                ) return false
            }
            if (filters.destinationQuery.isNotBlank()) {
                val q = filters.destinationQuery.trim().lowercase()
                if (!ride.destinationName.lowercase().contains(q) &&
                    !ride.destinationAddress.lowercase().contains(q) &&
                    !ride.routeCorridor.lowercase().contains(q)
                ) return false
            }
            if (filters.selectedDayLabel != "Any Date") {
                if (!ride.departureLabel.startsWith(filters.selectedDayLabel, ignoreCase = true)) {
                    return false
                }
            }
            if (filters.timeSlot != TimeSlotFilter.ANY) {
                val cal = Calendar.getInstance().apply { timeInMillis = ride.departureTimeMillis }
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val matchesSlot = when (filters.timeSlot) {
                    TimeSlotFilter.ANY -> true
                    TimeSlotFilter.MORNING -> hour in 5..11
                    TimeSlotFilter.AFTERNOON -> hour in 12..16
                    TimeSlotFilter.EVENING -> hour >= 17 || hour < 5
                }
                if (!matchesSlot) return false
            }
            return true
        }
    }
}
