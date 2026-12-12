package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.onGoogleSignInClicked
import com.example.model.BookingStatus
import com.example.model.RideStatus
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.example.ui.theme.VersaAmber
import com.example.ui.theme.VersaAmberContainer
import com.example.ui.theme.VersaEmerald
import com.example.ui.theme.VersaEmeraldContainer
import com.example.ui.theme.VersaMuted
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaRed
import com.example.ui.theme.VersaRedContainer
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSky
import com.example.ui.theme.VersaSkyContainer
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer
import java.util.Locale

fun formatCurrency(amount: Double): String =
    String.format(Locale.US, "$%.2f", amount)

@Composable
fun VersaWordmark(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VersaYellow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "V",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VersaObsidian
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "VERSA",
                style = MaterialTheme.typography.headlineMedium,
                color = VersaWhite
            )
        }
        if (showTagline) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Ride Together. Share the Journey.",
                style = MaterialTheme.typography.bodySmall,
                color = VersaYellow
            )
        }
    }
}

@Composable
fun RoleTogglePill(
    activeRole: UserRole,
    onRoleSelected: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = VersaSurfaceHighest,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserRole.entries.forEach { role ->
                val selected = role == activeRole
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) VersaYellow else Color.Transparent)
                        .clickable { onRoleSelected(role) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("role_toggle_${role.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = role.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) VersaObsidian else VersaSilver
                    )
                }
            }
        }
    }
}

@Composable
fun VehicleTypeBadge(
    vehicleType: VehicleType,
    modifier: Modifier = Modifier
) {
    val isBike = vehicleType == VehicleType.BIKE
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (isBike) VersaSkyContainer else VersaYellowContainer,
        border = BorderStroke(1.dp, if (isBike) VersaSky.copy(alpha = 0.4f) else VersaYellow.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isBike) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                contentDescription = vehicleType.label,
                tint = if (isBike) VersaSky else VersaYellow,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = vehicleType.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (isBike) VersaSky else VersaYellow
            )
        }
    }
}

@Composable
fun VerifiedBadge(
    verified: Boolean,
    modifier: Modifier = Modifier
) {
    if (verified) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(8.dp),
            color = VersaEmeraldContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "Verified user",
                    tint = VersaEmerald,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Verified",
                    style = MaterialTheme.typography.labelSmall,
                    color = VersaEmerald
                )
            }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(8.dp),
            color = VersaSurfaceHighest
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Unverified user",
                    tint = VersaMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "ID Unverified",
                    style = MaterialTheme.typography.labelSmall,
                    color = VersaMuted
                )
            }
        }
    }
}

@Composable
fun VerificationStatusPill(status: VerificationStatus) {
    val (bg, fg, label) = when (status) {
        VerificationStatus.VERIFIED -> Triple(VersaEmeraldContainer, VersaEmerald, "ID VERIFIED")
        VerificationStatus.PENDING -> Triple(VersaAmberContainer, VersaAmber, "REVIEW PENDING")
        VerificationStatus.UNVERIFIED -> Triple(VersaRedContainer, VersaRed, "ACTION NEEDED")
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun BookingStatusPill(status: BookingStatus) {
    val (bg, fg) = when (status) {
        BookingStatus.ACCEPTED -> VersaEmeraldContainer to VersaEmerald
        BookingStatus.PENDING -> VersaAmberContainer to VersaAmber
        BookingStatus.COMPLETED -> VersaSkyContainer to VersaSky
        BookingStatus.CANCELLED, BookingStatus.REJECTED -> VersaRedContainer to VersaRed
        BookingStatus.NONE -> VersaSurfaceHighest to VersaSilver
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RideStatusPill(status: RideStatus) {
    val (bg, fg) = when (status) {
        RideStatus.OPEN -> VersaEmeraldContainer to VersaEmerald
        RideStatus.FULL -> VersaAmberContainer to VersaAmber
        RideStatus.IN_PROGRESS -> VersaSkyContainer to VersaSky
        RideStatus.COMPLETED -> VersaSurfaceHighest to VersaWhite
        RideStatus.CANCELLED -> VersaRedContainer to VersaRed
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun FuelShareBadge(
    amountPerSeat: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = VersaYellowContainer,
        border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalGasStation,
                contentDescription = "Fuel share",
                tint = VersaYellow,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "${formatCurrency(amountPerSeat)}/seat",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = VersaYellow
            )
        }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    photoUrl: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val initials = name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "V" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(VersaSurfaceHighest)
            .border(1.5.dp, VersaYellow.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$name avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = VersaYellow
            )
        }
    }
}

/**
 * Drop-in route map wrapper delegating to [InteractiveSimulatedMap].
 */
@Composable
fun SimulatedRouteMapCanvas(
    pickupName: String,
    destinationName: String,
    distanceKm: Double,
    pickupLat: Double = 37.7749,
    pickupLng: Double = -122.4194,
    destinationLat: Double = 37.8520,
    destinationLng: Double = -122.4820,
    pickupAddress: String = "",
    destinationAddress: String = "",
    vehicleType: VehicleType = VehicleType.CAR,
    modifier: Modifier = Modifier
) {
    InteractiveSimulatedMap(
        pickupName = pickupName,
        destinationName = destinationName,
        distanceKm = distanceKm,
        pickupLat = pickupLat,
        pickupLng = pickupLng,
        destinationLat = destinationLat,
        destinationLng = destinationLng,
        pickupAddress = pickupAddress,
        destinationAddress = destinationAddress,
        vehicleType = vehicleType,
        modifier = modifier
    )
}

@Composable
fun GoogleSignInButton(
    text: String = "Continue with Google",
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = VersaYellow,
            contentColor = VersaObsidian,
            disabledContainerColor = VersaYellow.copy(alpha = 0.5f),
            disabledContentColor = VersaObsidian
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = VersaObsidian,
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Signing in...",
                style = MaterialTheme.typography.labelLarge
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
