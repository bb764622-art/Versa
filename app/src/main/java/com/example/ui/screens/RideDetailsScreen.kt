package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BookingStatus
import com.example.model.RideStatus
import com.example.model.UnifiedRide
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.RideStatusPill
import com.example.ui.components.SimulatedRouteMapCanvas
import com.example.ui.components.VehicleTypeBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCurrency
import com.example.ui.theme.VersaAmber
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaEmerald
import com.example.ui.theme.VersaMuted
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaRed
import com.example.ui.theme.VersaRedContainer
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer
import java.util.Locale

@Composable
fun RideDetailsScreen(
    ride: UnifiedRide?,
    currentUserId: String,
    busy: Boolean,
    onBack: () -> Unit,
    onRequestJoin: (seatsRequested: Int, pickupNote: String) -> Unit,
    onReportDriver: (driverId: String, driverName: String, rideId: String) -> Unit,
    onOpenMyTrips: () -> Unit
) {
    if (ride == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(VersaObsidian),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ride not found or no longer active", style = MaterialTheme.typography.titleMedium, color = VersaWhite)
                OutlinedButton(onClick = onBack) { Text("Back", color = VersaYellow) }
            }
        }
        return
    }

    val isOwnRide = ride.driverId == currentUserId
    val maxRequestable = ride.availableSeats.coerceAtLeast(0)
    var seatsToBook by remember(ride.id, maxRequestable) {
        mutableIntStateOf(if (maxRequestable >= 1) 1 else 0)
    }
    var pickupNote by remember { mutableStateOf("") }

    val alreadyRequested = ride.userBookingStatus != BookingStatus.NONE &&
        ride.userBookingStatus != BookingStatus.CANCELLED &&
        ride.userBookingStatus != BookingStatus.REJECTED

    Box(modifier = Modifier.fillMaxSize().background(VersaObsidian)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("details_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = VersaWhite)
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Ride Details", style = MaterialTheme.typography.headlineMedium, color = VersaWhite)
                    }
                    RideStatusPill(status = ride.rideStatus)
                }
            }

            // Simulated Map
            item {
                SimulatedRouteMapCanvas(
                    pickupName = ride.pickupName,
                    destinationName = ride.destinationName,
                    distanceKm = ride.distanceKm,
                    pickupLat = ride.pickupLat,
                    pickupLng = ride.pickupLng,
                    destinationLat = ride.destinationLat,
                    destinationLng = ride.destinationLng,
                    pickupAddress = ride.pickupAddress,
                    destinationAddress = ride.destinationAddress,
                    vehicleType = ride.vehicleType
                )
            }

            // Driver Profile & Vehicle Card
            item {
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
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AvatarBadge(name = ride.driverName, photoUrl = ride.driverPhotoUrl, size = 50.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ride.driverName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = VersaWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Rounded.Star, null, tint = VersaYellow, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1f", ride.driverRating),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VersaYellow
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    VerifiedBadge(verified = ride.driverVerified)
                                }
                            }
                            VehicleTypeBadge(vehicleType = ride.vehicleType)
                        }

                        Surface(shape = RoundedCornerShape(12.dp), color = VersaCharcoal) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("VEHICLE", style = MaterialTheme.typography.labelSmall, color = VersaMuted)
                                    Text("${ride.vehicleModel} (${ride.vehicleColor})", style = MaterialTheme.typography.bodyLarge, color = VersaWhite)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("PLATE", style = MaterialTheme.typography.labelSmall, color = VersaMuted)
                                    Text(ride.vehiclePlate, style = MaterialTheme.typography.labelMedium, color = VersaYellow)
                                }
                            }
                        }

                        if (!isOwnRide) {
                            OutlinedButton(
                                onClick = { onReportDriver(ride.driverId, ride.driverName, ride.id) },
                                border = BorderStroke(1.dp, VersaOutline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("details_report_button")
                            ) {
                                Icon(Icons.Rounded.ReportProblem, null, tint = VersaAmber, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Report or Block Driver", color = VersaSilver)
                            }
                        }
                    }
                }
            }

            // Pickup, Dropoff, Departure & Seats
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("ITINERARY", style = MaterialTheme.typography.labelSmall, color = VersaYellow)

                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 5.dp).size(10.dp).clip(RoundedCornerShape(5.dp)).background(VersaEmerald))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Pickup • ${ride.pickupName}", style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                                Text(ride.pickupAddress, style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                            }
                        }

                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 5.dp).size(10.dp).clip(RoundedCornerShape(5.dp)).background(VersaYellow))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Destination • ${ride.destinationName}", style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                                Text(ride.destinationAddress, style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, null, tint = VersaSilver, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ride.departureLabel, style = MaterialTheme.typography.labelMedium, color = VersaWhite)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AirlineSeatReclineNormal,
                                    null,
                                    tint = if (ride.availableSeats > 0) VersaEmerald else VersaRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${ride.availableSeats}/${ride.totalSeats} seats left",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ride.availableSeats > 0) VersaEmerald else VersaRed
                                )
                            }
                        }

                        if (ride.notes.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = VersaCharcoal) {
                                Text(
                                    text = "Driver note: ${ride.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VersaSilver,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Shared Fuel Cost Transparency Card
            item {
                val selectedTotalShare = ride.fuelContributionPerSeat * seatsToBook.coerceAtLeast(1)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaYellowContainer,
                    border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LocalGasStation, null, tint = VersaYellow)
                                Spacer(Modifier.width(8.dp))
                                Text("ESTIMATED FUEL CONTRIBUTION", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatCurrency(selectedTotalShare),
                                style = MaterialTheme.typography.headlineMedium,
                                color = VersaYellow
                            )
                        }
                        Text(
                            text = "Trip fuel estimate: ${formatCurrency(ride.estimatedFuelTotal)} (${formatCurrency(ride.fuelContributionPerSeat)}/seat). Platform fee & profit markup: $0.00.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaWhite
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, null, tint = VersaEmerald, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Prototype mode: No online payment is processed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaEmerald
                            )
                        }
                    }
                }
            }

            // Booking Action Section
            item {
                when {
                    isOwnRide -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VersaSurfaceElevated,
                            border = BorderStroke(1.dp, VersaOutline)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("This is your offered ride", style = MaterialTheme.typography.titleMedium, color = VersaYellow)
                                Text(
                                    "Manage passenger requests, accept/reject seats, or simulate a passenger request in My Trips.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VersaSilver
                                )
                                Button(
                                    onClick = onOpenMyTrips,
                                    colors = ButtonDefaults.buttonColors(containerColor = VersaYellow, contentColor = VersaObsidian),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Manage in My Trips", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    alreadyRequested -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VersaSurfaceElevated,
                            border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Booking Status", style = MaterialTheme.typography.titleMedium, color = VersaWhite)
                                    BookingStatusPill(status = ride.userBookingStatus)
                                }
                                Text(
                                    text = "You requested ${ride.userSeatsBooked} seat(s). View status updates or cancel in My Trips.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VersaSilver
                                )
                                Button(
                                    onClick = onOpenMyTrips,
                                    colors = ButtonDefaults.buttonColors(containerColor = VersaYellow, contentColor = VersaObsidian),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Go to My Trips", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    ride.rideStatus == RideStatus.COMPLETED || ride.rideStatus == RideStatus.CANCELLED -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VersaRedContainer,
                            border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "This ride is ${ride.rideStatus.label.lowercase()} and no longer accepting bookings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VersaRed,
                                modifier = Modifier.fillMaxWidth().padding(16.dp)
                            )
                        }
                    }

                    ride.availableSeats <= 0 -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VersaRedContainer,
                            border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "This ride is FULL (0 seats left). Overbooking is blocked to keep every rider safe.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VersaRed,
                                modifier = Modifier.fillMaxWidth().padding(16.dp)
                            )
                        }
                    }

                    else -> {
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Seats to Request", style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                                        Text("Max $maxRequestable available", style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(
                                            onClick = { if (seatsToBook > 1) seatsToBook-- },
                                            enabled = seatsToBook > 1,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(VersaSurfaceHighest).testTag("details_seats_minus")
                                        ) {
                                            Icon(Icons.Rounded.Remove, "Fewer seats", tint = VersaWhite)
                                        }
                                        Text("$seatsToBook", style = MaterialTheme.typography.titleLarge, color = VersaYellow)
                                        IconButton(
                                            onClick = { if (seatsToBook < maxRequestable) seatsToBook++ },
                                            enabled = seatsToBook < maxRequestable,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(VersaSurfaceHighest).testTag("details_seats_plus")
                                        ) {
                                            Icon(Icons.Rounded.Add, "More seats", tint = VersaWhite)
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = pickupNote,
                                    onValueChange = { pickupNote = it },
                                    label = { Text("Pickup Note for Driver (optional)") },
                                    placeholder = { Text("e.g. Wearing yellow jacket near Gate B") },
                                    singleLine = true,
                                    colors = versaTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("details_pickup_note")
                                )

                                Button(
                                    onClick = { onRequestJoin(seatsToBook, pickupNote) },
                                    enabled = !busy && seatsToBook in 1..maxRequestable,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VersaYellow,
                                        contentColor = VersaObsidian
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("details_request_ride_button")
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(Modifier.size(22.dp), color = VersaObsidian, strokeWidth = 2.5.dp)
                                    } else {
                                        Text(
                                            text = "Request to Join • ${formatCurrency(ride.fuelContributionPerSeat * seatsToBook)}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
