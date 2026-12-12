package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BookingStatus
import com.example.model.RideListing
import com.example.model.RideRequest
import com.example.model.RideStatus
import com.example.model.SampleDriverRequest
import com.example.model.UnifiedRide
import com.example.model.VehicleType
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.RideStatusPill
import com.example.ui.components.VehicleTypeBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCurrency
import com.example.ui.theme.VersaAmber
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaEmerald
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaRed
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer

private enum class TripStatusTab(val label: String) {
    UPCOMING("Upcoming"),
    ACCEPTED("Accepted"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

private enum class TripRoleMode(val label: String) {
    JOINED("Joined Rides"),
    OFFERED("Offered Rides")
}

@Composable
fun MyTripsScreen(
    allRides: List<UnifiedRide>,
    passengerRequests: List<RideRequest>,
    driverRides: List<RideListing>,
    driverRequests: List<RideRequest>,
    sampleDriverRequests: List<SampleDriverRequest>,
    busy: Boolean,
    onSimulateAcceptSampleRide: (String) -> Unit,
    onCancelSampleRide: (String) -> Unit,
    onCompleteSampleRide: (String) -> Unit,
    onCancelCommunityRequest: (RideRequest) -> Unit,
    onAcceptCommunityRequest: (RideRequest) -> Unit,
    onRejectCommunityRequest: (RideRequest) -> Unit,
    onUpdateDriverRideStatus: (String, RideStatus) -> Unit,
    onSimulateIncomingRequest: (RideListing, Int) -> Unit,
    onAcceptSimulatedRequest: (SampleDriverRequest) -> Unit,
    onRejectSimulatedRequest: (SampleDriverRequest) -> Unit,
    onShareTrip: (summary: String) -> Unit,
    onOpenFindRide: () -> Unit,
    onOpenOfferRide: () -> Unit
) {
    var roleMode by remember { mutableStateOf(TripRoleMode.JOINED) }
    var statusTab by remember { mutableStateOf(TripStatusTab.UPCOMING) }
    var simSeed by remember { mutableIntStateOf(0) }

    val sampleBookings = remember(allRides) {
        allRides.filter { it.isSampleRide && it.userBookingStatus != BookingStatus.NONE }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VersaObsidian)
    ) {
        // Header + Mode Switcher
        Surface(color = VersaCharcoal, border = BorderStroke(1.dp, VersaOutline)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("My Trips", style = MaterialTheme.typography.headlineMedium, color = VersaWhite)

                // Joined Rides vs Offered Rides
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VersaObsidian,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                        TripRoleMode.entries.forEach { mode ->
                            val selected = roleMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) VersaYellow else Color.Transparent)
                                    .clickable { roleMode = mode }
                                    .padding(vertical = 9.dp)
                                    .testTag("trips_mode_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) VersaObsidian else VersaSilver
                                )
                            }
                        }
                    }
                }

                // Status Filter Tabs: Upcoming, Accepted, Completed, Cancelled
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TripStatusTab.entries) { tab ->
                        FilterChip(
                            selected = statusTab == tab,
                            onClick = { statusTab = tab },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VersaYellowContainer,
                                selectedLabelColor = VersaYellow,
                                containerColor = VersaSurfaceHighest,
                                labelColor = VersaSilver
                            ),
                            modifier = Modifier.testTag("trips_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Content List
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (roleMode == TripRoleMode.JOINED) {
                    val filteredSamples = sampleBookings.filter { ride ->
                        when (statusTab) {
                            TripStatusTab.UPCOMING -> ride.userBookingStatus == BookingStatus.PENDING
                            TripStatusTab.ACCEPTED -> ride.userBookingStatus == BookingStatus.ACCEPTED
                            TripStatusTab.COMPLETED -> ride.userBookingStatus == BookingStatus.COMPLETED
                            TripStatusTab.CANCELLED -> ride.userBookingStatus == BookingStatus.CANCELLED || ride.userBookingStatus == BookingStatus.REJECTED
                        }
                    }
                    val filteredCommunity = passengerRequests.filter { req ->
                        val st = BookingStatus.fromRaw(req.status)
                        when (statusTab) {
                            TripStatusTab.UPCOMING -> st == BookingStatus.PENDING
                            TripStatusTab.ACCEPTED -> st == BookingStatus.ACCEPTED
                            TripStatusTab.COMPLETED -> st == BookingStatus.COMPLETED
                            TripStatusTab.CANCELLED -> st == BookingStatus.CANCELLED || st == BookingStatus.REJECTED
                        }
                    }

                    if (filteredSamples.isEmpty() && filteredCommunity.isEmpty()) {
                        item {
                            EmptyTripsCard(
                                title = "No ${statusTab.label.lowercase()} passenger trips",
                                subtitle = "Browse available bike and car commutes in Find a Ride and send a join request.",
                                actionLabel = "Find a Ride",
                                onAction = onOpenFindRide
                            )
                        }
                    } else {
                        items(filteredCommunity, key = { "comm_${it.id}" }) { req ->
                            JoinedCommunityTripCard(
                                request = req,
                                busy = busy,
                                onCancel = { onCancelCommunityRequest(req) },
                                onShare = {
                                    onShareTrip("VERSA Trip: ${req.pickupName} to ${req.destinationName} at ${req.departureLabel} with driver ${req.driverName} (${req.vehicleModel}).")
                                }
                            )
                        }
                        items(filteredSamples, key = { "samp_${it.id}" }) { ride ->
                            JoinedSampleTripCard(
                                ride = ride,
                                busy = busy,
                                onSimulateAccept = { onSimulateAcceptSampleRide(ride.id) },
                                onComplete = { onCompleteSampleRide(ride.id) },
                                onCancel = { onCancelSampleRide(ride.id) },
                                onShare = {
                                    onShareTrip("VERSA Trip: ${ride.pickupName} to ${ride.destinationName} at ${ride.departureLabel} with driver ${ride.driverName} (${ride.vehicleModel}, ${ride.vehiclePlate}).")
                                }
                            )
                        }
                    }
                } else {
                    // OFFERED RIDES (Driver view)
                    val filteredOffered = driverRides.filter { ride ->
                        val st = RideStatus.fromRaw(ride.status)
                        when (statusTab) {
                            TripStatusTab.UPCOMING -> st == RideStatus.OPEN || st == RideStatus.FULL
                            TripStatusTab.ACCEPTED -> st == RideStatus.IN_PROGRESS || (st == RideStatus.OPEN && ride.availableSeats < ride.totalSeats) || st == RideStatus.FULL
                            TripStatusTab.COMPLETED -> st == RideStatus.COMPLETED
                            TripStatusTab.CANCELLED -> st == RideStatus.CANCELLED
                        }
                    }

                    if (filteredOffered.isEmpty()) {
                        item {
                            EmptyTripsCard(
                                title = "No ${statusTab.label.lowercase()} offered rides",
                                subtitle = "Offer empty seats on your car or bike commute to share fuel costs.",
                                actionLabel = "Offer a Ride",
                                onAction = onOpenOfferRide
                            )
                        }
                    } else {
                        items(filteredOffered, key = { "drv_${it.id}" }) { ride ->
                            val realReqs = driverRequests.filter { it.rideId == ride.id }
                            val simReqs = sampleDriverRequests.filter { it.rideId == ride.id }
                            OfferedRideManagementCard(
                                ride = ride,
                                realRequests = realReqs,
                                simulatedRequests = simReqs,
                                busy = busy,
                                onSimulateRequest = {
                                    simSeed++
                                    onSimulateIncomingRequest(ride, simSeed)
                                },
                                onAcceptReal = onAcceptCommunityRequest,
                                onRejectReal = onRejectCommunityRequest,
                                onAcceptSim = onAcceptSimulatedRequest,
                                onRejectSim = onRejectSimulatedRequest,
                                onCompleteRide = { onUpdateDriverRideStatus(ride.id, RideStatus.COMPLETED) },
                                onCancelRide = { onUpdateDriverRideStatus(ride.id, RideStatus.CANCELLED) }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun JoinedCommunityTripCard(
    request: RideRequest,
    busy: Boolean,
    onCancel: () -> Unit,
    onShare: () -> Unit
) {
    val status = BookingStatus.fromRaw(request.status)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VersaSurfaceElevated,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VehicleTypeBadge(vehicleType = VehicleType.fromRaw(request.vehicleType))
                BookingStatusPill(status = status)
            }
            Text("${request.pickupName} → ${request.destinationName}", style = MaterialTheme.typography.titleMedium, color = VersaWhite)
            Text(
                text = "Driver: ${request.driverName} • ${request.vehicleModel} • ${request.departureLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = VersaSilver
            )
            Text(
                text = "${request.seatsRequested} seat(s) • Est. fuel share ${formatCurrency(request.fuelContribution)}",
                style = MaterialTheme.typography.labelMedium,
                color = VersaYellow
            )
            if (status == BookingStatus.PENDING || status == BookingStatus.ACCEPTED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == BookingStatus.ACCEPTED) {
                        OutlinedButton(
                            onClick = onShare,
                            border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, null, tint = VersaYellow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Trip", color = VersaYellow)
                        }
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !busy,
                        border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = VersaRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinedSampleTripCard(
    ride: UnifiedRide,
    busy: Boolean,
    onSimulateAccept: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VersaSurfaceElevated,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    VehicleTypeBadge(vehicleType = ride.vehicleType)
                    Surface(shape = RoundedCornerShape(6.dp), color = VersaSurfaceHighest) {
                        Text("SAMPLE", style = MaterialTheme.typography.labelSmall, color = VersaSilver, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                BookingStatusPill(status = ride.userBookingStatus)
            }

            Text("${ride.pickupName} → ${ride.destinationName}", style = MaterialTheme.typography.titleMedium, color = VersaWhite)
            Text(
                text = "Driver: ${ride.driverName} • ${ride.vehicleModel} (${ride.vehiclePlate}) • ${ride.departureLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = VersaSilver
            )
            Text(
                text = "${ride.userSeatsBooked} seat(s) • Fuel share ${formatCurrency(ride.fuelContributionPerSeat * ride.userSeatsBooked)} • ${ride.availableSeats}/${ride.totalSeats} seats open",
                style = MaterialTheme.typography.labelMedium,
                color = VersaYellow
            )

            when (ride.userBookingStatus) {
                BookingStatus.PENDING -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSimulateAccept,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = VersaYellow, contentColor = VersaObsidian),
                            modifier = Modifier.weight(1.3f).testTag("sample_accept_${ride.id}")
                        ) {
                            Text("Simulate Driver Accept", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !busy,
                            border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(0.7f)
                        ) {
                            Text("Cancel", color = VersaRed, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                BookingStatus.ACCEPTED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onComplete,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = VersaEmerald, contentColor = VersaObsidian),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Complete", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onShare,
                            border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share", color = VersaYellow, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !busy,
                            border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = VersaRed, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun OfferedRideManagementCard(
    ride: RideListing,
    realRequests: List<RideRequest>,
    simulatedRequests: List<SampleDriverRequest>,
    busy: Boolean,
    onSimulateRequest: () -> Unit,
    onAcceptReal: (RideRequest) -> Unit,
    onRejectReal: (RideRequest) -> Unit,
    onAcceptSim: (SampleDriverRequest) -> Unit,
    onRejectSim: (SampleDriverRequest) -> Unit,
    onCompleteRide: () -> Unit,
    onCancelRide: () -> Unit
) {
    val rideStatus = RideStatus.fromRaw(ride.status)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VersaSurfaceElevated,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VehicleTypeBadge(vehicleType = VehicleType.fromRaw(ride.vehicleType))
                RideStatusPill(status = rideStatus)
            }

            Text("${ride.pickupName} → ${ride.destinationName}", style = MaterialTheme.typography.titleMedium, color = VersaWhite)
            Text(
                text = "${ride.departureLabel} • ${ride.availableSeats}/${ride.totalSeats} seats available • ${formatCurrency(ride.fuelContributionPerSeat)}/seat",
                style = MaterialTheme.typography.bodySmall,
                color = VersaSilver
            )

            // Incoming Real Requests
            realRequests.forEach { req ->
                val reqStatus = BookingStatus.fromRaw(req.status)
                IncomingRequestRow(
                    passengerName = req.passengerName,
                    verified = req.passengerVerified,
                    seatsRequested = req.seatsRequested.toInt(),
                    pickupNote = req.pickupNote,
                    status = reqStatus,
                    canAccept = reqStatus == BookingStatus.PENDING && ride.availableSeats >= req.seatsRequested && !busy,
                    onAccept = { onAcceptReal(req) },
                    onReject = { onRejectReal(req) }
                )
            }

            // Incoming Simulated Requests (for solo prototype testing)
            simulatedRequests.forEach { req ->
                val reqStatus = BookingStatus.fromRaw(req.status)
                IncomingRequestRow(
                    passengerName = "${req.passengerName} (Demo)",
                    verified = req.passengerVerified,
                    seatsRequested = req.seatsRequested.toInt(),
                    pickupNote = req.pickupNote,
                    status = reqStatus,
                    canAccept = reqStatus == BookingStatus.PENDING && ride.availableSeats >= req.seatsRequested && !busy,
                    onAccept = { onAcceptSim(req) },
                    onReject = { onRejectSim(req) }
                )
            }

            if (rideStatus == RideStatus.OPEN || rideStatus == RideStatus.FULL) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ride.availableSeats > 0) {
                        OutlinedButton(
                            onClick = onSimulateRequest,
                            enabled = !busy,
                            border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1.2f).testTag("simulate_request_${ride.id}")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, null, tint = VersaYellow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Test Request", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                    }
                    Button(
                        onClick = onCompleteRide,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = VersaEmerald, contentColor = VersaObsidian),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Complete", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCancelRide,
                        enabled = !busy,
                        border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelSmall, color = VersaRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingRequestRow(
    passengerName: String,
    verified: Boolean,
    seatsRequested: Int,
    pickupNote: String,
    status: BookingStatus,
    canAccept: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VersaCharcoal,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(passengerName, style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        VerifiedBadge(verified = verified)
                        Text("$seatsRequested seat(s)", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                    }
                }
                BookingStatusPill(status = status)
            }
            if (pickupNote.isNotBlank()) {
                Text("\"$pickupNote\"", style = MaterialTheme.typography.bodySmall, color = VersaSilver)
            }
            if (status == BookingStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAccept,
                        enabled = canAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = VersaYellow, contentColor = VersaObsidian),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (canAccept) "Accept" else "No Seats Left", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = VersaRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", style = MaterialTheme.typography.labelSmall, color = VersaRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTripsCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VersaSurfaceElevated,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_rides_1797000196516),
                contentDescription = "Empty trips illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(title, style = MaterialTheme.typography.titleMedium, color = VersaWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VersaSilver)
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = VersaYellow, contentColor = VersaObsidian)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
