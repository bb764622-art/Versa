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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContactEmergency
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.example.ui.components.AvatarBadge
import com.example.ui.components.RoleTogglePill
import com.example.ui.components.VerificationStatusPill
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaRed
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    busy: Boolean,
    onSaveProfile: (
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
    ) -> Unit,
    onOpenSafety: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var displayName by remember { mutableStateOf(profile?.displayName ?: "") }
    var phone by remember { mutableStateOf(profile?.phone ?: "") }
    var activeRole by remember { mutableStateOf(profile?.roleEnum ?: UserRole.PASSENGER) }
    var vehicleType by remember { mutableStateOf(profile?.vehicleTypeEnum ?: VehicleType.NONE) }
    var vehicleModel by remember { mutableStateOf(profile?.vehicleModel ?: "") }
    var vehiclePlate by remember { mutableStateOf(profile?.vehiclePlate ?: "") }
    var vehicleColor by remember { mutableStateOf(profile?.vehicleColor ?: "") }
    var vehicleSeats by remember { mutableIntStateOf(profile?.vehicleSeats?.toInt() ?: 3) }
    var emergencyName by remember { mutableStateOf(profile?.emergencyContactName ?: "") }
    var emergencyPhone by remember { mutableStateOf(profile?.emergencyContactPhone ?: "") }
    var emergencyRelation by remember { mutableStateOf(profile?.emergencyContactRelation ?: "") }

    LaunchedEffect(profile?.updatedAt, profile?.userId) {
        if (profile != null) {
            displayName = profile.displayName
            phone = profile.phone
            activeRole = profile.roleEnum
            vehicleType = profile.vehicleTypeEnum
            vehicleModel = profile.vehicleModel
            vehiclePlate = profile.vehiclePlate
            vehicleColor = profile.vehicleColor
            vehicleSeats = profile.vehicleSeats.toInt()
            emergencyName = profile.emergencyContactName
            emergencyPhone = profile.emergencyContactPhone
            emergencyRelation = profile.emergencyContactRelation
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(VersaObsidian)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity Header
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AvatarBadge(
                                    name = displayName.ifBlank { "VERSA" },
                                    photoUrl = profile?.photoUrl,
                                    size = 58.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = displayName.ifBlank { "VERSA Member" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = VersaWhite
                                    )
                                    Text(
                                        text = profile?.email?.ifBlank { "Google Account" } ?: "Google Account",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VersaSilver
                                    )
                                }
                            }
                            VerificationStatusPill(status = profile?.verificationEnum ?: VerificationStatus.UNVERIFIED)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Active Mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = VersaSilver,
                                modifier = Modifier.weight(1f)
                            )
                            RoleTogglePill(
                                activeRole = activeRole,
                                onRoleSelected = { activeRole = it }
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSafety)
                                .testTag("profile_safety_shortcut"),
                            shape = RoundedCornerShape(12.dp),
                            color = VersaCharcoal
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Shield, null, tint = VersaYellow, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Safety & Identity Verification Center", style = MaterialTheme.typography.labelLarge, color = VersaWhite)
                                }
                                Text("Open", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                            }
                        }
                    }
                }
            }

            // Personal Info
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, null, tint = VersaYellow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("PERSONAL DETAILS", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile Number (Private)") },
                            placeholder = { Text("+1 555 0140") },
                            singleLine = true,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                        )
                    }
                }
            }

            // Vehicle Details (Bike or Car)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DirectionsCar, null, tint = VersaYellow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("MY VEHICLE (FOR OFFERING RIDES)", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VehicleType.entries) { type ->
                                FilterChip(
                                    selected = vehicleType == type,
                                    onClick = {
                                        vehicleType = type
                                        vehicleSeats = when (type) {
                                            VehicleType.NONE -> 0
                                            VehicleType.BIKE -> 1
                                            VehicleType.CAR -> if (vehicleSeats in 1..4) vehicleSeats else 3
                                        }
                                    },
                                    leadingIcon = when (type) {
                                        VehicleType.BIKE -> ({ Icon(Icons.Rounded.TwoWheeler, null, modifier = Modifier.size(16.dp)) })
                                        VehicleType.CAR -> ({ Icon(Icons.Rounded.DirectionsCar, null, modifier = Modifier.size(16.dp)) })
                                        VehicleType.NONE -> null
                                    },
                                    label = { Text(type.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VersaYellow,
                                        selectedLabelColor = VersaObsidian,
                                        selectedLeadingIconColor = VersaObsidian,
                                        containerColor = VersaSurfaceHighest,
                                        labelColor = VersaSilver
                                    ),
                                    modifier = Modifier.testTag("profile_vehicle_${type.name.lowercase()}")
                                )
                            }
                        }

                        if (vehicleType != VehicleType.NONE) {
                            OutlinedTextField(
                                value = vehicleModel,
                                onValueChange = { vehicleModel = it },
                                label = { Text(if (vehicleType == VehicleType.BIKE) "Bike Model" else "Car Model") },
                                placeholder = { Text(if (vehicleType == VehicleType.BIKE) "Yamaha MT-03" else "Honda Civic") },
                                singleLine = true,
                                colors = versaTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("profile_vehicle_model")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = vehiclePlate,
                                    onValueChange = { vehiclePlate = it },
                                    label = { Text("License Plate") },
                                    singleLine = true,
                                    colors = versaTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("profile_vehicle_plate")
                                )
                                OutlinedTextField(
                                    value = vehicleColor,
                                    onValueChange = { vehicleColor = it },
                                    label = { Text("Color") },
                                    singleLine = true,
                                    colors = versaTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("profile_vehicle_color")
                                )
                            }
                        }
                    }
                }
            }

            // Emergency Contact
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ContactEmergency, null, tint = VersaRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("EMERGENCY CONTACT (PRIVATE)", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                        OutlinedTextField(
                            value = emergencyName,
                            onValueChange = { emergencyName = it },
                            label = { Text("Contact Name") },
                            singleLine = true,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("profile_emergency_name")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = emergencyPhone,
                                onValueChange = { emergencyPhone = it },
                                label = { Text("Contact Phone") },
                                singleLine = true,
                                colors = versaTextFieldColors(),
                                modifier = Modifier.weight(1.2f).testTag("profile_emergency_phone")
                            )
                            OutlinedTextField(
                                value = emergencyRelation,
                                onValueChange = { emergencyRelation = it },
                                label = { Text("Relation") },
                                placeholder = { Text("Partner / Parent") },
                                singleLine = true,
                                colors = versaTextFieldColors(),
                                modifier = Modifier.weight(1f).testTag("profile_emergency_relation")
                            )
                        }
                    }
                }
            }

            // Save + Sign Out
            item {
                Button(
                    onClick = {
                        onSaveProfile(
                            displayName,
                            phone,
                            activeRole,
                            vehicleType,
                            vehicleModel,
                            vehiclePlate,
                            vehicleColor,
                            vehicleSeats,
                            emergencyName,
                            emergencyPhone,
                            emergencyRelation
                        )
                    },
                    enabled = !busy && displayName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VersaYellow,
                        contentColor = VersaObsidian
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_save_button")
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = VersaObsidian, strokeWidth = 2.5.dp)
                    } else {
                        Text("Save Profile", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                    },
                    border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = VersaRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = VersaRed, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
