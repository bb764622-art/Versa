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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SampleDataCatalog
import com.example.model.UserProfile
import com.example.model.VehicleType
import com.example.ui.components.SimulatedRouteMapCanvas
import com.example.ui.components.formatCurrency
import com.example.ui.theme.VersaAmber
import com.example.ui.theme.VersaCharcoal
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
import java.util.Calendar
import java.util.Locale

@Composable
fun OfferRideScreen(
    profile: UserProfile?,
    busy: Boolean,
    onBack: () -> Unit,
    onPublishRide: (
        vehicleType: VehicleType,
        vehicleModel: String,
        vehiclePlate: String,
        vehicleColor: String,
        pickup: com.example.model.SampleLocation,
        destination: com.example.model.SampleLocation,
        departureTimeMillis: Long,
        departureLabel: String,
        totalSeats: Int,
        estimatedFuelTotal: Double,
        notes: String
    ) -> Unit
) {
    val locations = SampleDataCatalog.locations
    val initialVehicle = when (profile?.vehicleTypeEnum) {
        VehicleType.BIKE -> VehicleType.BIKE
        else -> VehicleType.CAR
    }

    var vehicleType by remember { mutableStateOf(initialVehicle) }
    var vehicleModel by remember {
        mutableStateOf(
            profile?.vehicleModel?.takeIf { it.isNotBlank() }
                ?: if (initialVehicle == VehicleType.BIKE) "Yamaha FZ-S" else "Honda Civic"
        )
    }
    var vehiclePlate by remember {
        mutableStateOf(profile?.vehiclePlate?.takeIf { it.isNotBlank() } ?: "VRS-1042")
    }
    var vehicleColor by remember {
        mutableStateOf(profile?.vehicleColor?.takeIf { it.isNotBlank() } ?: "Obsidian Black")
    }
    var pickup by remember { mutableStateOf(locations[0]) }
    var destination by remember { mutableStateOf(locations[1]) }

    val dayOptions = listOf("Today" to 0, "Tomorrow" to 1, "In 2 Days" to 2)
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val timeSlots = listOf(
        "08:30 AM" to 8,
        "10:00 AM" to 10,
        "01:30 PM" to 13,
        "05:30 PM" to 17,
        "07:30 PM" to 19
    )
    var selectedTimeIdx by remember { mutableIntStateOf(0) }

    var seats by remember {
        mutableIntStateOf(if (initialVehicle == VehicleType.BIKE) 1 else 3)
    }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val distanceKm = remember(pickup, destination) {
        SampleDataCatalog.estimateDistanceKm(pickup, destination)
    }
    val recommendedFuel = remember(distanceKm, vehicleType) {
        SampleDataCatalog.estimateFuelTotal(distanceKm, vehicleType)
    }
    var fuelTotal by remember { mutableDoubleStateOf(recommendedFuel) }

    LaunchedEffect(recommendedFuel) {
        fuelTotal = recommendedFuel
    }

    val perSeat = remember(fuelTotal, seats) {
        SampleDataCatalog.fuelSharePerSeat(fuelTotal, seats)
    }

    val departureMillis = remember(selectedDayOffset, selectedTimeIdx) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, selectedDayOffset)
            set(Calendar.HOUR_OF_DAY, timeSlots[selectedTimeIdx].second)
            set(Calendar.MINUTE, if (timeSlots[selectedTimeIdx].first.contains("30")) 30 else 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        cal.timeInMillis
    }
    val departureLabel = "${dayOptions[selectedDayOffset].first}, ${timeSlots[selectedTimeIdx].first}"

    Box(modifier = Modifier.fillMaxSize().background(VersaObsidian)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("offer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = VersaWhite)
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Offer a Ride", style = MaterialTheme.typography.headlineMedium, color = VersaWhite)
                        Text("Share empty seats & split fuel costs only", style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                    }
                }
            }

            // Vehicle Type Selection (Bike / Car)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("VEHICLE & CAPACITY", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(VehicleType.CAR, VehicleType.BIKE).forEach { type ->
                                val selected = vehicleType == type
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            vehicleType = type
                                            seats = if (type == VehicleType.BIKE) 1 else seats.coerceIn(1, 4)
                                            if (type == VehicleType.BIKE && vehicleModel == "Honda Civic") {
                                                vehicleModel = "Yamaha MT-03"
                                            } else if (type == VehicleType.CAR && vehicleModel == "Yamaha MT-03") {
                                                vehicleModel = "Honda Civic"
                                            }
                                        }
                                        .testTag("offer_vehicle_${type.name.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) VersaYellowContainer else VersaCharcoal,
                                    border = BorderStroke(1.5.dp, if (selected) VersaYellow else VersaOutline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (type == VehicleType.BIKE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                            contentDescription = type.label,
                                            tint = if (selected) VersaYellow else VersaSilver
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) VersaYellow else VersaWhite
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = vehicleModel,
                                onValueChange = { vehicleModel = it },
                                label = { Text("Model") },
                                singleLine = true,
                                colors = versaTextFieldColors(),
                                modifier = Modifier.weight(1.3f).testTag("offer_vehicle_model")
                            )
                            OutlinedTextField(
                                value = vehiclePlate,
                                onValueChange = { vehiclePlate = it },
                                label = { Text("Plate") },
                                singleLine = true,
                                colors = versaTextFieldColors(),
                                modifier = Modifier.weight(1f).testTag("offer_vehicle_plate")
                            )
                        }

                        OutlinedTextField(
                            value = vehicleColor,
                            onValueChange = { vehicleColor = it },
                            label = { Text("Vehicle Color") },
                            singleLine = true,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("offer_vehicle_color")
                        )

                        // Seat Stepper (1 max for Bike, 1..4 for Car)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Available Seats", style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                                Text(
                                    text = if (vehicleType == VehicleType.BIKE) "Bike capped at 1 pillion seat"
                                    else "Select 1 to 4 passenger seats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VersaSilver
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = { if (seats > 1) seats-- },
                                    enabled = vehicleType == VehicleType.CAR && seats > 1,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(VersaSurfaceHighest).testTag("offer_seats_minus")
                                ) {
                                    Icon(Icons.Rounded.Remove, "Decrease seats", tint = VersaWhite)
                                }
                                Text(
                                    text = "$seats",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = VersaYellow,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { if (vehicleType == VehicleType.CAR && seats < 4) seats++ },
                                    enabled = vehicleType == VehicleType.CAR && seats < 4,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(VersaSurfaceHighest).testTag("offer_seats_plus")
                                ) {
                                    Icon(Icons.Rounded.Add, "Increase seats", tint = VersaWhite)
                                }
                            }
                        }
                    }
                }
            }

            // Route & Departure Date/Time
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("ROUTE & DEPARTURE", style = MaterialTheme.typography.labelSmall, color = VersaYellow)

                        LocationDropdownField(
                            label = "Starting Point",
                            selected = pickup,
                            locations = locations,
                            icon = Icons.Rounded.MyLocation,
                            onSelected = { pickup = it },
                            testTag = "offer_pickup_selector"
                        )
                        LocationDropdownField(
                            label = "Destination",
                            selected = destination,
                            locations = locations,
                            icon = Icons.Rounded.Place,
                            onSelected = { destination = it },
                            testTag = "offer_destination_selector"
                        )

                        if (pickup.id == destination.id) {
                            Text(
                                text = "Starting point and destination must be different hubs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VersaRed
                            )
                        }

                        SimulatedRouteMapCanvas(
                            pickupName = pickup.name,
                            destinationName = destination.name,
                            distanceKm = distanceKm,
                            pickupLat = pickup.lat,
                            pickupLng = pickup.lng,
                            destinationLat = destination.lat,
                            destinationLng = destination.lng,
                            pickupAddress = pickup.address,
                            destinationAddress = destination.address,
                            vehicleType = vehicleType
                        )

                        Text("Departure Date", style = MaterialTheme.typography.labelSmall, color = VersaSilver)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dayOptions) { (label, offset) ->
                                FilterChip(
                                    selected = selectedDayOffset == offset,
                                    onClick = { selectedDayOffset = offset },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VersaYellow,
                                        selectedLabelColor = VersaObsidian,
                                        containerColor = VersaCharcoal,
                                        labelColor = VersaSilver
                                    )
                                )
                            }
                        }

                        Text("Departure Time", style = MaterialTheme.typography.labelSmall, color = VersaSilver)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(timeSlots.indices.toList()) { idx ->
                                FilterChip(
                                    selected = selectedTimeIdx == idx,
                                    onClick = { selectedTimeIdx = idx },
                                    label = { Text(timeSlots[idx].first, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VersaYellowContainer,
                                        selectedLabelColor = VersaYellow,
                                        containerColor = VersaCharcoal,
                                        labelColor = VersaSilver
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Shared Fuel Cost Estimator (Non-Profit Guardrails)
            item {
                val minFuel = (recommendedFuel * 0.7).coerceAtLeast(1.0)
                val maxFuel = (recommendedFuel * 1.25).coerceAtLeast(minFuel + 0.5)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaYellowContainer,
                    border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalGasStation, null, tint = VersaYellow)
                                Spacer(Modifier.width(8.dp))
                                Text("SHARED FUEL COST ONLY", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                            }
                            Text(
                                text = "${formatCurrency(perSeat)} / seat",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = VersaYellow
                            )
                        }

                        Text(
                            text = "Estimated trip fuel: ${formatCurrency(fuelTotal)} for ${String.format(Locale.US, "%.1f", distanceKm)} km • Split evenly across driver + $seats seat(s).",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaWhite
                        )

                        Slider(
                            value = fuelTotal.toFloat().coerceIn(minFuel.toFloat(), maxFuel.toFloat()),
                            onValueChange = { fuelTotal = ((it * 20).toInt() / 20.0) },
                            valueRange = minFuel.toFloat()..maxFuel.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = VersaYellow,
                                activeTrackColor = VersaYellow,
                                inactiveTrackColor = VersaCharcoal
                            )
                        )

                        Text(
                            text = "Capped strictly at fuel-cost recovery — profit-based taxi pricing is disabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaAmber
                        )
                    }
                }
            }

            // Notes & Publish
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Trip Notes (optional)") },
                    placeholder = { Text("e.g. Spare helmet available, meeting at North Gate") },
                    maxLines = 3,
                    colors = versaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("offer_notes_input")
                )

                if (validationError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(validationError ?: "", style = MaterialTheme.typography.bodySmall, color = VersaRed)
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        when {
                            pickup.id == destination.id -> validationError = "Choose different pickup and destination points."
                            vehicleModel.isBlank() || vehiclePlate.isBlank() -> validationError = "Enter vehicle model and license plate."
                            else -> {
                                validationError = null
                                onPublishRide(
                                    vehicleType,
                                    vehicleModel,
                                    vehiclePlate,
                                    vehicleColor,
                                    pickup,
                                    destination,
                                    departureMillis,
                                    departureLabel,
                                    seats,
                                    fuelTotal,
                                    notes
                                )
                            }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VersaYellow,
                        contentColor = VersaObsidian
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("offer_publish_button")
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = VersaObsidian, strokeWidth = 2.5.dp)
                    } else {
                        Text(
                            text = "Publish Ride • ${formatCurrency(perSeat)}/seat",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun versaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VersaYellow,
    unfocusedBorderColor = VersaOutline,
    focusedTextColor = VersaWhite,
    unfocusedTextColor = VersaWhite,
    focusedLabelColor = VersaYellow,
    unfocusedLabelColor = VersaSilver,
    focusedContainerColor = VersaCharcoal,
    unfocusedContainerColor = VersaCharcoal
)
