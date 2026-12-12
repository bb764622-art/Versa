package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BookingStatus
import com.example.model.SafetyReport
import com.example.model.SampleDataCatalog
import com.example.model.UnifiedRide
import com.example.model.UserProfile
import com.example.model.VerificationStatus
import com.example.ui.components.VerificationStatusPill
import com.example.ui.theme.VersaAmber
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaEmerald
import com.example.ui.theme.VersaEmeraldContainer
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

@Composable
fun SafetyScreen(
    profile: UserProfile?,
    activeTrips: List<UnifiedRide>,
    reports: List<SafetyReport>,
    prefillReportTarget: Triple<String, String, String>? = null, // (userId, name, rideId)
    busy: Boolean,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onUpdateVerification: (VerificationStatus, String, String, String) -> Unit,
    onSubmitReport: (
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        details: String,
        rideId: String,
        actionType: String,
        alsoBlock: Boolean
    ) -> Unit,
    onUnblockUser: (String) -> Unit,
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val verStatus = profile?.verificationEnum ?: VerificationStatus.UNVERIFIED

    var idDocType by remember(profile?.idDocType) {
        mutableStateOf(profile?.idDocType?.ifBlank { "Driver's License" } ?: "Driver's License")
    }
    var idDocLast4 by remember(profile?.idDocLast4) { mutableStateOf(profile?.idDocLast4 ?: "") }
    var licenseNumber by remember(profile?.driverLicenseNumber) { mutableStateOf(profile?.driverLicenseNumber ?: "") }

    var reportTargetId by remember(prefillReportTarget) {
        mutableStateOf(prefillReportTarget?.first ?: "sample_driver_marcus")
    }
    var reportTargetName by remember(prefillReportTarget) {
        mutableStateOf(prefillReportTarget?.second ?: "Marcus Chen")
    }
    var reportRideId by remember(prefillReportTarget) {
        mutableStateOf(prefillReportTarget?.third ?: "")
    }
    var reportReason by remember { mutableStateOf("Unsafe driving / route mismatch") }
    var reportDetails by remember { mutableStateOf("") }
    var alsoBlock by remember { mutableStateOf(false) }

    var showSosConfirm by remember { mutableStateOf(false) }

    if (showSosConfirm) {
        val emergencyPhone = profile?.emergencyContactPhone?.takeIf { it.isNotBlank() }
        val emergencyName = profile?.emergencyContactName?.takeIf { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { showSosConfirm = false },
            containerColor = VersaSurfaceElevated,
            title = { Text("Emergency Assistance (SOS)", color = VersaRed) },
            text = {
                val contactText = if (emergencyPhone != null) {
                    "Dial emergency services (911) or call your emergency contact ${emergencyName ?: "saved contact"} ($emergencyPhone)."
                } else {
                    "Dial emergency services (911). Tip: add a personal emergency contact in Profile."
                }
                Text(contactText, color = VersaWhite)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSosConfirm = false
                        onSubmitReport(
                            profile?.userId ?: "self",
                            profile?.displayName ?: "Rider",
                            "SOS Emergency Assistance Triggered",
                            "User initiated SOS dial action from Safety Center",
                            activeTrips.firstOrNull()?.id ?: "",
                            "SOS_LOG",
                            false
                        )
                        val dialNumber = emergencyPhone ?: "911"
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNumber"))
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            onFeedback("No phone dialer app available on this device.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VersaRed, contentColor = VersaObsidian),
                    modifier = Modifier.testTag("safety_sos_confirm_button")
                ) {
                    Text("Call Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSosConfirm = false }) {
                    Text("Dismiss", color = VersaSilver)
                }
            }
        )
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
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = VersaWhite)
                        }
                    }
                    Column {
                        Text("Safety Center", style = MaterialTheme.typography.headlineMedium, color = VersaWhite)
                        Text("Identity checks, live sharing, SOS & reporting", style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                    }
                }
            }

            // 1. Emergency SOS Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaRedContainer,
                    border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sos, null, tint = VersaRed, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Emergency Assistance", style = MaterialTheme.typography.titleMedium, color = VersaWhite)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { showSosConfirm = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VersaRed, contentColor = VersaObsidian),
                                modifier = Modifier.testTag("safety_sos_button")
                            ) {
                                Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SOS", fontWeight = FontWeight.Bold)
                            }
                        }
                        val savedEmergencyName = profile?.emergencyContactName?.takeIf { it.isNotBlank() }
                        val savedEmergencyPhone = profile?.emergencyContactPhone?.takeIf { it.isNotBlank() }
                        Text(
                            text = if (savedEmergencyName != null)
                                "Emergency Contact: $savedEmergencyName (${savedEmergencyPhone ?: "No phone"})"
                            else
                                "No emergency contact saved yet. Add one in your Profile tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // 2. Identity Verification Workflow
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VerifiedUser, null, tint = VersaYellow, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("IDENTITY VERIFICATION", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                            }
                            VerificationStatusPill(status = verStatus)
                        }

                        if (verStatus == VerificationStatus.VERIFIED) {
                            Surface(shape = RoundedCornerShape(12.dp), color = VersaEmeraldContainer) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = VersaEmerald)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Prototype ID Check Completed ($idDocType •••• $idDocLast4). Full KYC & background checks remain required before live launch.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VersaWhite
                                    )
                                }
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("Driver's License", "National ID", "Passport")) { doc ->
                                    FilterChip(
                                        selected = idDocType == doc,
                                        onClick = { idDocType = doc },
                                        label = { Text(doc, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VersaYellowContainer,
                                            selectedLabelColor = VersaYellow,
                                            containerColor = VersaSurfaceHighest,
                                            labelColor = VersaSilver
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = idDocLast4,
                                    onValueChange = { if (it.length <= 6) idDocLast4 = it },
                                    label = { Text("Last 4 Digits") },
                                    placeholder = { Text("4821") },
                                    singleLine = true,
                                    colors = versaTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("safety_id_last4")
                                )
                                OutlinedTextField(
                                    value = licenseNumber,
                                    onValueChange = { licenseNumber = it },
                                    label = { Text("License # (Drivers)") },
                                    singleLine = true,
                                    colors = versaTextFieldColors(),
                                    modifier = Modifier.weight(1.3f).testTag("safety_license_input")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (verStatus == VerificationStatus.UNVERIFIED) {
                                    Button(
                                        onClick = {
                                            onUpdateVerification(
                                                VerificationStatus.PENDING,
                                                idDocType,
                                                idDocLast4.ifBlank { "0000" },
                                                licenseNumber
                                            )
                                        },
                                        enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(containerColor = VersaYellow, contentColor = VersaObsidian),
                                        modifier = Modifier.weight(1f).testTag("safety_submit_id_button")
                                    ) {
                                        Text("Submit ID Check", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onUpdateVerification(
                                                VerificationStatus.VERIFIED,
                                                idDocType,
                                                idDocLast4.ifBlank { "0000" },
                                                licenseNumber
                                            )
                                        },
                                        enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(containerColor = VersaEmerald, contentColor = VersaObsidian),
                                        modifier = Modifier.weight(1f).testTag("safety_complete_verification_button")
                                    ) {
                                        Text("Complete Prototype Verification", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Trip Sharing
            item {
                val shareableTrip = activeTrips.firstOrNull {
                    it.userBookingStatus == BookingStatus.ACCEPTED || it.userBookingStatus == BookingStatus.PENDING
                } ?: activeTrips.firstOrNull()

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Share, null, tint = VersaYellow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("LIVE TRIP SHARING", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                        Text(
                            text = if (shareableTrip != null)
                                "Ready to share: ${shareableTrip.pickupName} → ${shareableTrip.destinationName} (${shareableTrip.departureLabel}) with ${shareableTrip.driverName} • ${shareableTrip.vehicleModel} [${shareableTrip.vehiclePlate}]"
                            else
                                "Share your active ride route, driver plate, and departure time with a trusted contact.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaSilver
                        )
                        Button(
                            onClick = {
                                val text = if (shareableTrip != null) {
                                    "VERSA Live Trip Share: ${shareableTrip.pickupName} to ${shareableTrip.destinationName} on ${shareableTrip.departureLabel}. Driver: ${shareableTrip.driverName} (${shareableTrip.vehicleModel}, Plate ${shareableTrip.vehiclePlate})."
                                } else {
                                    "VERSA Safety Check-In from ${profile?.displayName ?: "Rider"}: Checking in via VERSA."
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Trip Details"))
                                } catch (_: Exception) {
                                    onFeedback("No sharing app available on this device.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VersaYellowContainer, contentColor = VersaYellow),
                            modifier = Modifier.fillMaxWidth().testTag("safety_share_trip_button")
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Share Trip Status", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 4. Report & Block User
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ReportProblem, null, tint = VersaAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("REPORT OR BLOCK USER", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                        OutlinedTextField(
                            value = reportTargetName,
                            onValueChange = { reportTargetName = it },
                            label = { Text("Driver / Rider Name") },
                            singleLine = true,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("safety_report_name")
                        )
                        OutlinedTextField(
                            value = reportReason,
                            onValueChange = { reportReason = it },
                            label = { Text("Reason") },
                            singleLine = true,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("safety_report_reason")
                        )
                        OutlinedTextField(
                            value = reportDetails,
                            onValueChange = { reportDetails = it },
                            label = { Text("Details (optional)") },
                            maxLines = 2,
                            colors = versaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = alsoBlock,
                                onCheckedChange = { alsoBlock = it },
                                colors = CheckboxDefaults.colors(checkedColor = VersaYellow, checkmarkColor = VersaObsidian)
                            )
                            Text("Also block this user from my ride listings", style = MaterialTheme.typography.bodySmall, color = VersaWhite)
                        }

                        Button(
                            onClick = {
                                onSubmitReport(
                                    reportTargetId.ifBlank { "user_unknown" },
                                    reportTargetName.ifBlank { "Reported User" },
                                    reportReason.ifBlank { "Safety concern" },
                                    reportDetails,
                                    reportRideId,
                                    if (alsoBlock) "BLOCK" else "REPORT",
                                    alsoBlock
                                )
                                reportDetails = ""
                            },
                            enabled = !busy && reportTargetName.isNotBlank() && reportReason.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = VersaAmber, contentColor = VersaObsidian),
                            modifier = Modifier.fillMaxWidth().testTag("safety_submit_report_button")
                        ) {
                            Text(if (alsoBlock) "Submit Report & Block" else "Submit Safety Report", fontWeight = FontWeight.Bold)
                        }

                        val blockedList = profile?.blockedUserIds.orEmpty()
                        if (blockedList.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Blocked Users (${blockedList.size})", style = MaterialTheme.typography.labelSmall, color = VersaSilver)
                            blockedList.forEach { blockedId ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Block, null, tint = VersaRed, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(blockedId, style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                                    }
                                    OutlinedButton(onClick = { onUnblockUser(blockedId) }) {
                                        Text("Unblock", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                                    }
                                }
                            }
                        }

                        if (reports.isNotEmpty()) {
                            Text("Recent Logged Reports: ${reports.size}", style = MaterialTheme.typography.bodySmall, color = VersaEmerald)
                        }
                    }
                }
            }

            // 5. Safety Guidelines & Legal Notice
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VersaCharcoal,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Gavel, null, tint = VersaYellow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("SAFETY GUIDELINES & LEGAL NOTICE", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                        }
                        SampleDataCatalog.safetyGuidelines.forEach { (title, body) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = VersaWhite)
                                Text(body, style = MaterialTheme.typography.bodySmall, color = VersaSilver)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
