package com.example.data

import com.example.model.BookingStatus
import com.example.model.RideListing
import com.example.model.RideRequest
import com.example.model.RideStatus
import com.example.model.SafetyReport
import com.example.model.SampleDataCatalog
import com.example.model.SampleDriverRequest
import com.example.model.SampleLocation
import com.example.model.SampleRide
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.min

class VersaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun handleStreamError(error: Throwable, operationType: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeDiscoverableRides(userId: String): Flow<List<RideListing>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "rides"
        emitAll(
            db.collection("rides")
                .whereIn("status", listOf(RideStatus.OPEN.name, RideStatus.FULL.name))
                .snapshots()
                .map { snap -> snap.toObjects(RideListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDriverRides(driverId: String): Flow<List<RideListing>> = flow {
        val uid = requireUserId()
        check(uid == driverId)
        val path = "rides"
        emitAll(
            db.collection("rides")
                .whereEqualTo("driverId", driverId)
                .snapshots()
                .map { snap -> snap.toObjects(RideListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSampleRides(userId: String): Flow<List<SampleRide>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$userId/sample_rides"
        emitAll(
            db.collection("users").document(userId).collection("sample_rides")
                .snapshots()
                .map { snap -> snap.toObjects(SampleRide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePassengerRequests(passengerId: String): Flow<List<RideRequest>> = flow {
        val uid = requireUserId()
        check(uid == passengerId)
        val path = "ride_requests"
        emitAll(
            db.collection("ride_requests")
                .whereEqualTo("passengerId", passengerId)
                .snapshots()
                .map { snap -> snap.toObjects(RideRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDriverRequests(driverId: String): Flow<List<RideRequest>> = flow {
        val uid = requireUserId()
        check(uid == driverId)
        val path = "ride_requests"
        emitAll(
            db.collection("ride_requests")
                .whereEqualTo("driverId", driverId)
                .snapshots()
                .map { snap -> snap.toObjects(RideRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSampleDriverRequests(userId: String): Flow<List<SampleDriverRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$userId/sample_driver_requests"
        emitAll(
            db.collection("users").document(userId).collection("sample_driver_requests")
                .snapshots()
                .map { snap -> snap.toObjects(SampleDriverRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSafetyReports(userId: String): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "safety_reports"
        emitAll(
            db.collection("safety_reports")
                .whereEqualTo("reporterId", userId)
                .snapshots()
                .map { snap -> snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureProfileAndSeedData(preferredRole: UserRole): Result<Unit> {
        var docPath = "users"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google.")
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val existing = userRef.get().await()
            if (!existing.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "VERSA Rider").take(80)
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user.email?.take(120),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "activeRole" to preferredRole.name,
                    "vehicleType" to if (preferredRole == UserRole.DRIVER) VehicleType.CAR.name else VehicleType.NONE.name,
                    "vehicleSeats" to if (preferredRole == UserRole.DRIVER) 3L else 0L,
                    "verificationStatus" to VerificationStatus.UNVERIFIED.name,
                    "blockedUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }

            // Seed sample test rides once per user if sample_rides subcollection is empty
            val sampleCol = userRef.collection("sample_rides")
            docPath = sampleCol.path
            val existingSamples = sampleCol.limit(1).get().await()
            if (existingSamples.isEmpty) {
                val batch = db.batch()
                SampleDataCatalog.buildSeedSampleRides(uid).forEach { (id, fields) ->
                    val full = fields.toMutableMap().apply {
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    batch.set(sampleCol.document(id), full)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun switchActiveRole(role: UserRole): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "activeRole" to role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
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
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val trimmedName = displayName.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Display name is required" }
            val boundedSeats = when (vehicleType) {
                VehicleType.NONE -> 0L
                VehicleType.BIKE -> 1L
                VehicleType.CAR -> vehicleSeats.coerceIn(1, 6).toLong()
            }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = mapOf<String, Any?>(
                "displayName" to trimmedName,
                "phone" to phone.trim().take(30),
                "activeRole" to activeRole.name,
                "vehicleType" to vehicleType.name,
                "vehicleModel" to vehicleModel.trim().take(60),
                "vehiclePlate" to vehiclePlate.trim().uppercase().take(20),
                "vehicleColor" to vehicleColor.trim().take(30),
                "vehicleSeats" to boundedSeats,
                "emergencyContactName" to emergencyContactName.trim().take(60),
                "emergencyContactPhone" to emergencyContactPhone.trim().take(30),
                "emergencyContactRelation" to emergencyContactRelation.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVerification(
        status: VerificationStatus,
        idDocType: String,
        idDocLast4: String,
        driverLicenseNumber: String
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "verificationStatus" to status.name,
                    "idDocType" to idDocType.trim().take(40),
                    "idDocLast4" to idDocLast4.trim().take(10),
                    "driverLicenseNumber" to driverLicenseNumber.trim().uppercase().take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createRide(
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
        notes: String
    ): Result<String> {
        var docPath = "rides"
        return try {
            val uid = requireUserId()
            require(vehicleType == VehicleType.BIKE || vehicleType == VehicleType.CAR) {
                "Select Bike or Car to offer a ride."
            }
            require(pickup.id != destination.id) { "Pickup and destination must be different." }
            val cleanModel = vehicleModel.trim().take(60)
            val cleanPlate = vehiclePlate.trim().uppercase().take(20)
            require(cleanModel.isNotEmpty() && cleanPlate.isNotEmpty()) {
                "Vehicle model and plate number are required."
            }
            val safeSeats = if (vehicleType == VehicleType.BIKE) 1 else totalSeats.coerceIn(1, 4)
            val distanceKm = SampleDataCatalog.estimateDistanceKm(pickup, destination)
            val safeFuelTotal = estimatedFuelTotal.coerceIn(1.0, 500.0)
            val perSeat = SampleDataCatalog.fuelSharePerSeat(safeFuelTotal, safeSeats)

            val rideRef = db.collection("rides").document()
            docPath = rideRef.path

            val payload = mapOf<String, Any?>(
                "driverId" to uid,
                "driverName" to profile.displayName.ifBlank { "VERSA Driver" }.take(80),
                "driverPhotoUrl" to profile.photoUrl.takeIf { it.isNotBlank() }?.take(500),
                "driverVerified" to (profile.verificationEnum == VerificationStatus.VERIFIED),
                "vehicleType" to vehicleType.name,
                "vehicleModel" to cleanModel,
                "vehiclePlate" to cleanPlate,
                "vehicleColor" to vehicleColor.trim().take(30).ifBlank { "Charcoal" },
                "pickupName" to pickup.name,
                "pickupAddress" to pickup.address,
                "pickupLat" to pickup.lat,
                "pickupLng" to pickup.lng,
                "destinationName" to destination.name,
                "destinationAddress" to destination.address,
                "destinationLat" to destination.lat,
                "destinationLng" to destination.lng,
                "routeCorridor" to "${pickup.corridorZone} → ${destination.corridorZone}",
                "departureTimeMillis" to departureTimeMillis,
                "departureLabel" to departureLabel.take(60),
                "distanceKm" to distanceKm,
                "totalSeats" to safeSeats.toLong(),
                "availableSeats" to safeSeats.toLong(),
                "estimatedFuelTotal" to safeFuelTotal,
                "fuelContributionPerSeat" to perSeat,
                "notes" to notes.trim().take(240),
                "status" to RideStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            rideRef.set(payload).await()
            Result.success(rideRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestSampleRide(
        sampleRideId: String,
        seatsRequested: Int,
        pickupNote: String
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sample_rides").document(sampleRideId)
            docPath = ref.path
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val ride = snap.toObject(SampleRide::class.java)
                    ?: throw IllegalStateException("Ride not found.")
                val available = ride.availableSeats.toInt()
                require(ride.bookingStatus == BookingStatus.NONE.name || ride.bookingStatus == BookingStatus.CANCELLED.name) {
                    "You already have an active request for this ride."
                }
                require(available >= seatsRequested && seatsRequested >= 1) {
                    "Overbooking prevented: only $available seat(s) available."
                }
                tx.update(
                    ref,
                    mapOf(
                        "bookingStatus" to BookingStatus.PENDING.name,
                        "seatsBooked" to seatsRequested.toLong(),
                        "pickupNote" to pickupNote.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun simulateAcceptSampleRide(sampleRideId: String): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sample_rides").document(sampleRideId)
            docPath = ref.path
            db.runTransaction { tx ->
                val ride = tx.get(ref).toObject(SampleRide::class.java)
                    ?: throw IllegalStateException("Ride not found.")
                require(ride.bookingStatus == BookingStatus.PENDING.name) {
                    "Only pending requests can be accepted."
                }
                val seatsNeeded = ride.seatsBooked.coerceAtLeast(1L)
                require(ride.availableSeats >= seatsNeeded) {
                    "Overbooking blocked: not enough remaining seats (${ride.availableSeats} left)."
                }
                val remaining = ride.availableSeats - seatsNeeded
                val nextRideStatus = if (remaining == 0L) RideStatus.FULL.name else RideStatus.OPEN.name
                tx.update(
                    ref,
                    mapOf(
                        "availableSeats" to remaining,
                        "rideStatus" to nextRideStatus,
                        "bookingStatus" to BookingStatus.ACCEPTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelSampleRideBooking(sampleRideId: String): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sample_rides").document(sampleRideId)
            docPath = ref.path
            db.runTransaction { tx ->
                val ride = tx.get(ref).toObject(SampleRide::class.java)
                    ?: throw IllegalStateException("Ride not found.")
                val wasAccepted = ride.bookingStatus == BookingStatus.ACCEPTED.name
                val restoredSeats = if (wasAccepted) {
                    min(ride.totalSeats, ride.availableSeats + ride.seatsBooked)
                } else {
                    ride.availableSeats
                }
                val nextRideStatus = if (restoredSeats > 0L) RideStatus.OPEN.name else RideStatus.FULL.name
                tx.update(
                    ref,
                    mapOf(
                        "availableSeats" to restoredSeats,
                        "rideStatus" to nextRideStatus,
                        "bookingStatus" to BookingStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeSampleRideBooking(sampleRideId: String): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sample_rides").document(sampleRideId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "bookingStatus" to BookingStatus.COMPLETED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestCommunityRide(
        ride: RideListing,
        profile: UserProfile,
        seatsRequested: Int,
        pickupNote: String
    ): Result<Unit> {
        var docPath = "ride_requests"
        return try {
            val uid = requireUserId()
            require(ride.driverId != uid) { "Drivers cannot request their own ride." }
            require(ride.availableSeats >= seatsRequested && seatsRequested >= 1) {
                "Overbooking prevented: only ${ride.availableSeats} seat(s) left."
            }
            val requestId = "${ride.id}_$uid"
            val reqRef = db.collection("ride_requests").document(requestId)
            docPath = reqRef.path
            val cleanNote = pickupNote.trim().take(200)
            val cleanFuel = ride.fuelContributionPerSeat * seatsRequested

            db.runTransaction { tx ->
                val existingSnap = tx.get(reqRef)
                if (!existingSnap.exists()) {
                    val payload = mapOf<String, Any?>(
                        "rideId" to ride.id,
                        "driverId" to ride.driverId,
                        "passengerId" to uid,
                        "passengerName" to profile.displayName.ifBlank { "VERSA Rider" }.take(80),
                        "passengerPhotoUrl" to profile.photoUrl.takeIf { it.isNotBlank() }?.take(500),
                        "passengerVerified" to (profile.verificationEnum == VerificationStatus.VERIFIED),
                        "driverName" to ride.driverName.take(80),
                        "vehicleType" to ride.vehicleType,
                        "vehicleModel" to ride.vehicleModel.take(60),
                        "pickupName" to ride.pickupName.take(100),
                        "destinationName" to ride.destinationName.take(100),
                        "departureLabel" to ride.departureLabel.take(60),
                        "departureTimeMillis" to ride.departureTimeMillis,
                        "seatsRequested" to seatsRequested.toLong(),
                        "fuelContribution" to cleanFuel,
                        "pickupNote" to cleanNote,
                        "status" to BookingStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    tx.set(reqRef, payload)
                } else {
                    val existingReq = existingSnap.toObject(RideRequest::class.java)
                    require(existingReq?.status == BookingStatus.CANCELLED.name) {
                        "You already have an active or closed request for this ride."
                    }
                    tx.update(
                        reqRef,
                        mapOf(
                            "seatsRequested" to seatsRequested.toLong(),
                            "fuelContribution" to cleanFuel,
                            "pickupNote" to cleanNote,
                            "status" to BookingStatus.PENDING.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptCommunityRequest(request: RideRequest): Result<Unit> {
        var docPath = "ride_requests/${request.id}"
        return try {
            val uid = requireUserId()
            require(request.driverId == uid) { "Only the driver can accept requests." }
            val reqRef = db.collection("ride_requests").document(request.id)
            val rideRef = db.collection("rides").document(request.rideId)
            docPath = reqRef.path

            db.runTransaction { tx ->
                val latestReq = tx.get(reqRef).toObject(RideRequest::class.java)
                    ?: throw IllegalStateException("Request not found.")
                val latestRide = tx.get(rideRef).toObject(RideListing::class.java)
                    ?: throw IllegalStateException("Ride not found.")
                require(latestReq.status == BookingStatus.PENDING.name) {
                    "Request is no longer pending."
                }
                require(latestRide.availableSeats >= latestReq.seatsRequested) {
                    "Overbooking prevented: only ${latestRide.availableSeats} seat(s) left."
                }
                val newAvailable = latestRide.availableSeats - latestReq.seatsRequested
                val newStatus = if (newAvailable == 0L) RideStatus.FULL.name else RideStatus.OPEN.name
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to BookingStatus.ACCEPTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    rideRef,
                    mapOf(
                        "availableSeats" to newAvailable,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectCommunityRequest(request: RideRequest): Result<Unit> {
        var docPath = "ride_requests/${request.id}"
        return try {
            val uid = requireUserId()
            require(request.driverId == uid)
            val reqRef = db.collection("ride_requests").document(request.id)
            docPath = reqRef.path
            reqRef.update(
                mapOf(
                    "status" to BookingStatus.REJECTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelCommunityRequest(request: RideRequest): Result<Unit> {
        var docPath = "ride_requests/${request.id}"
        return try {
            val uid = requireUserId()
            require(request.passengerId == uid)
            val reqRef = db.collection("ride_requests").document(request.id)
            val rideRef = db.collection("rides").document(request.rideId)
            docPath = reqRef.path

            db.runTransaction { tx ->
                val latestReq = tx.get(reqRef).toObject(RideRequest::class.java)
                    ?: throw IllegalStateException("Request not found.")
                if (latestReq.status == BookingStatus.ACCEPTED.name) {
                    val latestRide = tx.get(rideRef).toObject(RideListing::class.java)
                        ?: throw IllegalStateException("Ride not found.")
                    val restored = min(latestRide.totalSeats, latestRide.availableSeats + latestReq.seatsRequested)
                    tx.update(
                        rideRef,
                        mapOf(
                            "availableSeats" to restored,
                            "status" to RideStatus.OPEN.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to BookingStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDriverRideStatus(
        rideId: String,
        status: RideStatus,
        relatedRequests: List<RideRequest> = emptyList()
    ): Result<Unit> {
        var docPath = "rides/$rideId"
        return try {
            requireUserId()
            val ref = db.collection("rides").document(rideId)
            docPath = ref.path
            val batch = db.batch()
            batch.update(
                ref,
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (status == RideStatus.COMPLETED || status == RideStatus.CANCELLED) {
                relatedRequests.forEach { req ->
                    val reqStatus = BookingStatus.fromRaw(req.status)
                    val targetReqStatus = when {
                        reqStatus == BookingStatus.PENDING -> BookingStatus.REJECTED.name
                        reqStatus == BookingStatus.ACCEPTED && status == RideStatus.COMPLETED -> BookingStatus.COMPLETED.name
                        reqStatus == BookingStatus.ACCEPTED && status == RideStatus.CANCELLED -> BookingStatus.CANCELLED.name
                        else -> null
                    }
                    if (targetReqStatus != null) {
                        batch.update(
                            db.collection("ride_requests").document(req.id),
                            mapOf(
                                "status" to targetReqStatus,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun simulateIncomingPassengerRequest(ride: RideListing, indexSeed: Int): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            require(ride.driverId == uid)
            val col = db.collection("users").document(uid).collection("sample_driver_requests")
            val docRef = col.document()
            docPath = docRef.path
            val samplePerson = SampleDataCatalog.simulatedPassengerProfiles[
                indexSeed % SampleDataCatalog.simulatedPassengerProfiles.size
            ]
            val payload = mapOf(
                "userId" to uid,
                "rideId" to ride.id,
                "passengerName" to samplePerson.first,
                "passengerVerified" to samplePerson.second,
                "seatsRequested" to 1L,
                "fuelContribution" to ride.fuelContributionPerSeat,
                "pickupNote" to samplePerson.third,
                "status" to BookingStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptSimulatedDriverRequest(req: SampleDriverRequest): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val reqRef = db.collection("users").document(uid)
                .collection("sample_driver_requests").document(req.id)
            val rideRef = db.collection("rides").document(req.rideId)
            docPath = reqRef.path

            db.runTransaction { tx ->
                val latestReq = tx.get(reqRef).toObject(SampleDriverRequest::class.java)
                    ?: throw IllegalStateException("Request not found.")
                val latestRide = tx.get(rideRef).toObject(RideListing::class.java)
                    ?: throw IllegalStateException("Ride not found.")
                require(latestReq.status == BookingStatus.PENDING.name) {
                    "Request already handled."
                }
                require(latestRide.availableSeats >= latestReq.seatsRequested) {
                    "Overbooking prevented: 0 seats remaining on this ride."
                }
                val newAvailable = latestRide.availableSeats - latestReq.seatsRequested
                val newStatus = if (newAvailable == 0L) RideStatus.FULL.name else RideStatus.OPEN.name
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to BookingStatus.ACCEPTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    rideRef,
                    mapOf(
                        "availableSeats" to newAvailable,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectSimulatedDriverRequest(req: SampleDriverRequest): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val reqRef = db.collection("users").document(uid)
                .collection("sample_driver_requests").document(req.id)
            docPath = reqRef.path
            reqRef.update(
                mapOf(
                    "status" to BookingStatus.REJECTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitSafetyAction(
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        details: String,
        rideId: String,
        actionType: String,
        alsoBlock: Boolean,
        currentBlockedIds: List<String>
    ): Result<Unit> {
        var docPath = "safety_reports"
        return try {
            val uid = requireUserId()
            val reportRef = db.collection("safety_reports").document()
            docPath = reportRef.path
            val payload = mapOf<String, Any?>(
                "reporterId" to uid,
                "reportedUserId" to reportedUserId.take(128),
                "reportedUserName" to reportedUserName.take(80),
                "reason" to reason.trim().take(100),
                "details" to details.trim().take(500).takeIf { it.isNotBlank() },
                "rideId" to rideId.takeIf { it.isNotBlank() }?.take(128),
                "actionType" to actionType,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(reportRef, payload)
            if (alsoBlock && reportedUserId.isNotBlank() && reportedUserId != uid) {
                val updatedBlocked = (currentBlockedIds + reportedUserId).distinct().take(50)
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "blockedUserIds" to updatedBlocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUserId: String, currentBlockedIds: List<String>): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "blockedUserIds" to currentBlockedIds.filterNot { it == targetUserId },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
