package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddRoad
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.SampleDataCatalog
import com.example.model.SampleLocation
import com.example.model.TimeSlotFilter
import com.example.model.UnifiedRide
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.example.ui.components.RoleTogglePill
import com.example.ui.components.SimulatedRouteMapCanvas
import com.example.ui.components.VerificationStatusPill
import com.example.ui.components.VersaWordmark
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer

@Composable
fun HomeScreen(
    profile: UserProfile?,
    rides: List<UnifiedRide>,
    onSwitchRole: (UserRole) -> Unit,
    onFindRide: (pickup: String, destination: String, day: String, timeSlot: TimeSlotFilter) -> Unit,
    onOfferRide: () -> Unit,
    onOpenSafety: () -> Unit,
    onOpenRideDetails: (String) -> Unit
) {
    val activeRole = profile?.roleEnum ?: UserRole.PASSENGER
    val locations = SampleDataCatalog.locations
    var pickup by remember { mutableStateOf(locations[0]) }
    var destination by remember { mutableStateOf(locations[1]) }
    var selectedDay by remember { mutableStateOf("Today") }
    var selectedTimeSlot by remember { mutableStateOf(TimeSlotFilter.ANY) }
    var previewVehicle by remember(profile?.vehicleTypeEnum) {
        mutableStateOf(
            profile?.vehicleTypeEnum?.takeIf { it != VehicleType.NONE } ?: VehicleType.CAR
        )
    }

    val carCount = rides.count { it.vehicleType == VehicleType.CAR && it.availableSeats > 0 }
    val bikeCount = rides.count { it.vehicleType == VehicleType.BIKE && it.availableSeats > 0 }
    val previewDist = remember(pickup, destination) {
        SampleDataCatalog.estimateDistanceKm(pickup, destination)
    }

    Box(modifier = Modifier.fillMaxSize().background(VersaObsidian)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VersaWordmark(
                            showTagline = false,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoleTogglePill(
                                activeRole = activeRole,
                                onRoleSelected = onSwitchRole
                            )
                            IconButton(
                                onClick = onOpenSafety,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(VersaSurfaceHighest)
                                    .testTag("home_safety_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Open Safety Center",
                                    tint = VersaYellow
                                )
                            }
                        }
                    }
                    Text(
                        text = "Ride Together. Share the Journey.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VersaYellow
                    )
                }
            }

            // Greeting + Verification Prompt
            item {
                val verStatus = profile?.verificationEnum ?: VerificationStatus.UNVERIFIED
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VersaCharcoal,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSafety)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Welcome, ${profile?.displayName?.ifBlank { "Rider" } ?: "Rider"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = VersaWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (verStatus == VerificationStatus.VERIFIED)
                                    "Active as ${activeRole.label} • Ready to share journeys"
                                else
                                    "Complete ID verification in Safety before real trips",
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaSilver
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        VerificationStatusPill(status = verStatus)
                    }
                }
            }

            // Dual Hero Action Cards: Find a Ride / Offer a Ride
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Find a Ride (Primary Yellow Card)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onFindRide("", "", "Any Date", TimeSlotFilter.ANY) }
                            .testTag("home_find_ride_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = VersaYellow
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(VersaObsidian),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Find a Ride",
                                        tint = VersaYellow
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = VersaObsidian
                                )
                            }
                            Text(
                                text = "Find a Ride",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = VersaObsidian
                            )
                            Text(
                                text = "${rides.count { it.availableSeats > 0 }} open rides • Car & Bike",
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaObsidian.copy(alpha = 0.8f)
                            )
                        }
                    }

                    // Offer a Ride (Obsidian Elevated Card)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOfferRide)
                            .testTag("home_offer_ride_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = VersaSurfaceElevated,
                        border = BorderStroke(1.5.dp, VersaYellow.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(VersaYellowContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddRoad,
                                        contentDescription = "Offer a Ride",
                                        tint = VersaYellow
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = VersaYellow
                                )
                            }
                            Text(
                                text = "Offer a Ride",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = VersaWhite
                            )
                            Text(
                                text = "Share empty seats & fuel",
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaSilver
                            )
                        }
                    }
                }
            }

            // Quick Trip Planner (Pickup, Destination, Date & Time)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PLAN YOUR COMMUTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VersaYellow
                        )

                        LocationDropdownField(
                            label = "Pickup Point",
                            selected = pickup,
                            locations = locations,
                            icon = Icons.Rounded.MyLocation,
                            onSelected = { pickup = it },
                            testTag = "home_pickup_selector"
                        )

                        LocationDropdownField(
                            label = "Destination",
                            selected = destination,
                            locations = locations,
                            icon = Icons.Rounded.Place,
                            onSelected = { destination = it },
                            testTag = "home_destination_selector"
                        )

                        // Date Chips
                        LazyRow(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "Date",
                                    tint = VersaSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            items(listOf("Any Date", "Today", "Tomorrow")) { day ->
                                FilterChip(
                                    selected = selectedDay == day,
                                    onClick = { selectedDay = day },
                                    label = { Text(day, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VersaYellow,
                                        selectedLabelColor = VersaObsidian,
                                        containerColor = VersaCharcoal,
                                        labelColor = VersaSilver
                                    ),
                                    modifier = Modifier.testTag("home_day_${day.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

                        // Time Window Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TimeSlotFilter.entries) { slot ->
                                FilterChip(
                                    selected = selectedTimeSlot == slot,
                                    onClick = { selectedTimeSlot = slot },
                                    label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VersaYellowContainer,
                                        selectedLabelColor = VersaYellow,
                                        containerColor = VersaCharcoal,
                                        labelColor = VersaSilver
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onFindRide(pickup.name, destination.name, selectedDay, selectedTimeSlot)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VersaYellow,
                                contentColor = VersaObsidian
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_search_matching_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Search Matching Rides",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Simulated Corridor Map Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CORRIDOR PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = VersaSilver
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val carSelected = previewVehicle == VehicleType.CAR
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (carSelected) VersaYellowContainer else VersaCharcoal,
                                border = BorderStroke(1.dp, if (carSelected) VersaYellow else VersaOutline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { previewVehicle = VehicleType.CAR }
                                    .testTag("home_preview_vehicle_car")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DirectionsCar,
                                        contentDescription = "Preview car route",
                                        tint = if (carSelected) VersaYellow else VersaSilver,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$carCount Cars",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (carSelected) VersaYellow else VersaWhite
                                    )
                                }
                            }

                            val bikeSelected = previewVehicle == VehicleType.BIKE
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (bikeSelected) VersaYellowContainer else VersaCharcoal,
                                border = BorderStroke(1.dp, if (bikeSelected) VersaYellow else VersaOutline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { previewVehicle = VehicleType.BIKE }
                                    .testTag("home_preview_vehicle_bike")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.TwoWheeler,
                                        contentDescription = "Preview bike route",
                                        tint = if (bikeSelected) VersaYellow else VersaSilver,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$bikeCount Bikes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bikeSelected) VersaYellow else VersaWhite
                                    )
                                }
                            }
                        }
                    }

                    SimulatedRouteMapCanvas(
                        pickupName = pickup.name,
                        destinationName = destination.name,
                        distanceKm = previewDist,
                        pickupLat = pickup.lat,
                        pickupLng = pickup.lng,
                        destinationLat = destination.lat,
                        destinationLng = destination.lng,
                        pickupAddress = pickup.address,
                        destinationAddress = destination.address,
                        vehicleType = previewVehicle
                    )
                }
            }

            // Featured Nearby Rides Snapshot
            if (rides.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NEXT DEPARTING RIDES",
                            style = MaterialTheme.typography.labelSmall,
                            color = VersaYellow
                        )
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelMedium,
                            color = VersaYellow,
                            modifier = Modifier
                                .clickable { onFindRide("", "", "Any Date", TimeSlotFilter.ANY) }
                                .padding(4.dp)
                        )
                    }
                }
                items(rides.take(2), key = { it.id }) { ride ->
                    CompactRideCard(ride = ride, onClick = { onOpenRideDetails(ride.id) })
                }
            }

            // Fuel-Only Charter Banner
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VersaYellowContainer,
                    border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = "Shared fuel cost",
                            tint = VersaYellow,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Shared Fuel Cost Only — Zero Profit Fares",
                                style = MaterialTheme.typography.titleSmall,
                                color = VersaYellow
                            )
                            Text(
                                text = "Estimated fuel contributions are split across riders transparently before you request. No in-app payments are processed in this prototype.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun LocationDropdownField(
    label: String,
    selected: SampleLocation,
    locations: List<SampleLocation>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onSelected: (SampleLocation) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            color = VersaCharcoal,
            border = BorderStroke(1.dp, VersaOutline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = VersaYellow,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = VersaSilver
                    )
                    Text(
                        text = "${selected.name} (${selected.corridorZone})",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = VersaWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelSmall,
                    color = VersaYellow
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(VersaSurfaceHighest)
        ) {
            locations.forEach { loc ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(loc.name, style = MaterialTheme.typography.bodyLarge, color = VersaWhite)
                            Text("${loc.address} • ${loc.corridorZone}", style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                        }
                    },
                    onClick = {
                        onSelected(loc)
                        expanded = false
                    },
                    modifier = Modifier.testTag("${testTag}_option_${loc.id}")
                )
            }
        }
    }
}

@Composable
private fun CompactRideCard(
    ride: UnifiedRide,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = VersaSurfaceElevated,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${ride.pickupName} → ${ride.destinationName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = VersaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${ride.departureLabel} • ${ride.vehicleType.label} (${ride.vehicleModel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = VersaSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(java.util.Locale.US, "$%.2f", ride.fuelContributionPerSeat),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VersaYellow
                )
                Text(
                    text = "${ride.availableSeats} left",
                    style = MaterialTheme.typography.labelSmall,
                    color = VersaSilver
                )
            }
        }
    }
}
