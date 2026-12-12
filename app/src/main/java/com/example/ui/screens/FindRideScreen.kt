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
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BookingStatus
import com.example.model.TimeSlotFilter
import com.example.model.UnifiedRide
import com.example.model.VehicleType
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.FuelShareBadge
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
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer
import com.example.viewmodel.RideSearchFilters
import java.util.Locale

@Composable
fun FindRideScreen(
    allRides: List<UnifiedRide>,
    filteredRides: List<UnifiedRide>,
    filters: RideSearchFilters,
    onUpdateFilters: ((RideSearchFilters) -> RideSearchFilters) -> Unit,
    onClearFilters: () -> Unit,
    onRideSelected: (String) -> Unit,
    onOfferRide: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VersaObsidian)
    ) {
        // Search & Filter Panel
        Surface(
            color = VersaCharcoal,
            border = BorderStroke(1.dp, VersaOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Find a Ride",
                            style = MaterialTheme.typography.headlineMedium,
                            color = VersaWhite
                        )
                        Text(
                            text = "${filteredRides.size} of ${allRides.size} corridor matches",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaSilver
                        )
                    }
                    if (filters.pickupQuery.isNotBlank() ||
                        filters.destinationQuery.isNotBlank() ||
                        filters.vehicleFilter != null ||
                        filters.timeSlot != TimeSlotFilter.ANY ||
                        filters.selectedDayLabel != "Any Date"
                    ) {
                        OutlinedButton(
                            onClick = onClearFilters,
                            border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("find_clear_filters_button")
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                    }
                }

                // Pickup & Destination Route Matching Fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filters.pickupQuery,
                        onValueChange = { q -> onUpdateFilters { it.copy(pickupQuery = q) } },
                        placeholder = { Text("Pickup / zone", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = {
                            Icon(Icons.Rounded.MyLocation, null, tint = VersaEmerald, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (filters.pickupQuery.isNotBlank()) {
                                IconButton(onClick = { onUpdateFilters { it.copy(pickupQuery = "") } }) {
                                    Icon(Icons.Rounded.Clear, "Clear pickup", tint = VersaMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VersaYellow,
                            unfocusedBorderColor = VersaOutline,
                            focusedTextColor = VersaWhite,
                            unfocusedTextColor = VersaWhite,
                            focusedContainerColor = VersaObsidian,
                            unfocusedContainerColor = VersaObsidian
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("find_pickup_input")
                    )

                    OutlinedTextField(
                        value = filters.destinationQuery,
                        onValueChange = { q -> onUpdateFilters { it.copy(destinationQuery = q) } },
                        placeholder = { Text("Destination", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Place, null, tint = VersaYellow, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (filters.destinationQuery.isNotBlank()) {
                                IconButton(onClick = { onUpdateFilters { it.copy(destinationQuery = "") } }) {
                                    Icon(Icons.Rounded.Clear, "Clear destination", tint = VersaMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VersaYellow,
                            unfocusedBorderColor = VersaOutline,
                            focusedTextColor = VersaWhite,
                            unfocusedTextColor = VersaWhite,
                            focusedContainerColor = VersaObsidian,
                            unfocusedContainerColor = VersaObsidian
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("find_destination_input")
                    )
                }

                // Vehicle Filters (All / Car / Bike) & Time Slot Filters
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filters.vehicleFilter == null,
                            onClick = { onUpdateFilters { it.copy(vehicleFilter = null) } },
                            label = { Text("All (${allRides.size})", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VersaYellow,
                                selectedLabelColor = VersaObsidian,
                                containerColor = VersaSurfaceHighest,
                                labelColor = VersaSilver
                            ),
                            modifier = Modifier.testTag("filter_vehicle_all")
                        )
                    }
                    item {
                        val cars = allRides.count { it.vehicleType == VehicleType.CAR }
                        FilterChip(
                            selected = filters.vehicleFilter == VehicleType.CAR,
                            onClick = { onUpdateFilters { it.copy(vehicleFilter = VehicleType.CAR) } },
                            leadingIcon = {
                                Icon(Icons.Rounded.DirectionsCar, null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Car ($cars)", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VersaYellow,
                                selectedLabelColor = VersaObsidian,
                                selectedLeadingIconColor = VersaObsidian,
                                containerColor = VersaSurfaceHighest,
                                labelColor = VersaSilver
                            ),
                            modifier = Modifier.testTag("filter_vehicle_car")
                        )
                    }
                    item {
                        val bikes = allRides.count { it.vehicleType == VehicleType.BIKE }
                        FilterChip(
                            selected = filters.vehicleFilter == VehicleType.BIKE,
                            onClick = { onUpdateFilters { it.copy(vehicleFilter = VehicleType.BIKE) } },
                            leadingIcon = {
                                Icon(Icons.Rounded.TwoWheeler, null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Bike ($bikes)", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VersaYellow,
                                selectedLabelColor = VersaObsidian,
                                selectedLeadingIconColor = VersaObsidian,
                                containerColor = VersaSurfaceHighest,
                                labelColor = VersaSilver
                            ),
                            modifier = Modifier.testTag("filter_vehicle_bike")
                        )
                    }
                    items(TimeSlotFilter.entries.filter { it != TimeSlotFilter.ANY }) { slot ->
                        FilterChip(
                            selected = filters.timeSlot == slot,
                            onClick = {
                                onUpdateFilters {
                                    it.copy(timeSlot = if (it.timeSlot == slot) TimeSlotFilter.ANY else slot)
                                }
                            },
                            label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VersaYellowContainer,
                                selectedLabelColor = VersaYellow,
                                containerColor = VersaSurfaceHighest,
                                labelColor = VersaSilver
                            )
                        )
                    }
                    items(listOf("Any Date", "Today", "Tomorrow")) { day ->
                        FilterChip(
                            selected = filters.selectedDayLabel == day,
                            onClick = { onUpdateFilters { it.copy(selectedDayLabel = day) } },
                            label = { Text(day, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VersaYellowContainer,
                                selectedLabelColor = VersaYellow,
                                containerColor = VersaSurfaceHighest,
                                labelColor = VersaSilver
                            ),
                            modifier = Modifier.testTag("filter_day_${day.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // Ride Results List
        Box(modifier = Modifier.fillMaxSize()) {
            if (filteredRides.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_rides_1797000196516),
                        contentDescription = "No matching rides illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Text(
                        text = "No rides match those filters",
                        style = MaterialTheme.typography.titleLarge,
                        color = VersaWhite
                    )
                    Text(
                        text = "Try broadening your route corridor or time window, or offer your own seat for others to join.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VersaSilver
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onClearFilters,
                            border = BorderStroke(1.dp, VersaOutline)
                        ) {
                            Text("Reset Filters", color = VersaWhite)
                        }
                        Button(
                            onClick = onOfferRide,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VersaYellow,
                                contentColor = VersaObsidian
                            )
                        ) {
                            Text("Offer a Ride", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredRides, key = { it.id }) { ride ->
                        RideListingCard(
                            ride = ride,
                            onClick = { onRideSelected(ride.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

@Composable
fun RideListingCard(
    ride: UnifiedRide,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("ride_card_${ride.id}"),
        shape = RoundedCornerShape(20.dp),
        color = VersaSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (ride.userBookingStatus != BookingStatus.NONE && ride.userBookingStatus != BookingStatus.CANCELLED)
                VersaYellow.copy(alpha = 0.6f) else VersaOutline
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Driver + Vehicle Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AvatarBadge(name = ride.driverName, photoUrl = ride.driverPhotoUrl, size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ride.driverName,
                                style = MaterialTheme.typography.titleMedium,
                                color = VersaWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Star, null, tint = VersaYellow, modifier = Modifier.size(14.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", ride.driverRating),
                                style = MaterialTheme.typography.labelSmall,
                                color = VersaYellow
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VerifiedBadge(verified = ride.driverVerified)
                            Text(
                                text = ride.vehicleModel,
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                VehicleTypeBadge(vehicleType = ride.vehicleType)
            }

            // Route Timeline
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VersaCharcoal
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(VersaEmerald))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ride.pickupName, style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                            Text(ride.pickupAddress, style = MaterialTheme.typography.bodySmall, color = VersaMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(VersaYellow))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ride.destinationName, style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                            Text(ride.destinationAddress, style = MaterialTheme.typography.bodySmall, color = VersaMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Schedule, Seats & Fuel Contribution
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, tint = VersaSilver, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${ride.departureLabel} • ${String.format(Locale.US, "%.1f", ride.distanceKm)} km",
                            style = MaterialTheme.typography.labelMedium,
                            color = VersaWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AirlineSeatReclineNormal,
                            null,
                            tint = if (ride.availableSeats > 0) VersaEmerald else VersaRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (ride.availableSeats > 0)
                                "${ride.availableSeats} of ${ride.totalSeats} seat(s) open"
                            else
                                "FULL • 0 seats left",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ride.availableSeats > 0) VersaEmerald else VersaRed
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FuelShareBadge(amountPerSeat = ride.fuelContributionPerSeat)
                    Text(
                        text = "Est. total ${formatCurrency(ride.estimatedFuelTotal)} fuel split",
                        style = MaterialTheme.typography.bodySmall,
                        color = VersaMuted
                    )
                }
            }

            if (ride.userBookingStatus != BookingStatus.NONE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your booking status (${ride.userSeatsBooked} seat)",
                        style = MaterialTheme.typography.bodySmall,
                        color = VersaAmber
                    )
                    BookingStatusPill(status = ride.userBookingStatus)
                }
            }
        }
    }
}
