package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.model.UserRole
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.VersaWordmark
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaMuted
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaRed
import com.example.ui.theme.VersaRedContainer
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer

@Composable
fun AuthWelcomeScreen(
    selectedRole: UserRole,
    onRoleChanged: (UserRole) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isLoginTab by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Scaffold(
        containerColor = VersaObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Atmospheric hero backdrop
            Image(
                painter = painterResource(id = R.drawable.img_welcome_hero_1797000195806),
                contentDescription = "VERSA city highway night banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VersaObsidian.copy(alpha = 0.45f),
                                VersaObsidian.copy(alpha = 0.80f),
                                VersaObsidian
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .widthIn(max = 560.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                VersaWordmark(showTagline = true)

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Commute smarter.\nSplit fuel, never fares.",
                    style = MaterialTheme.typography.displayLarge,
                    color = VersaWhite
                )

                Text(
                    text = "VERSA connects verified commuters heading along the same corridor on bikes and cars with zero profit markups.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = VersaSilver
                )

                // Signup / Login Mode Switcher
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VersaCharcoal,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                        listOf(false to "Create Account", true to "Sign In").forEach { (isLogin, title) ->
                            val active = isLoginTab == isLogin
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) VersaYellow else Color.Transparent)
                                    .clickable { isLoginTab = isLogin }
                                    .padding(vertical = 10.dp)
                                    .testTag(if (isLogin) "auth_tab_login" else "auth_tab_signup"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) VersaObsidian else VersaSilver
                                )
                            }
                        }
                    }
                }

                // Role Selector (Passenger vs Driver)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isLoginTab) "SIGN IN AS" else "CHOOSE YOUR PRIMARY ROLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = VersaYellow
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RoleChoiceCard(
                            title = "Passenger",
                            subtitle = "Find bike & car seats",
                            icon = Icons.Rounded.PersonSearch,
                            selected = selectedRole == UserRole.PASSENGER,
                            onClick = { onRoleChanged(UserRole.PASSENGER) },
                            modifier = Modifier.weight(1f).testTag("welcome_role_passenger")
                        )
                        RoleChoiceCard(
                            title = "Driver",
                            subtitle = "Offer seats & split fuel",
                            icon = Icons.Rounded.DirectionsCar,
                            selected = selectedRole == UserRole.DRIVER,
                            onClick = { onRoleChanged(UserRole.DRIVER) },
                            modifier = Modifier.weight(1f).testTag("welcome_role_driver")
                        )
                    }
                }

                // Core Value Highlights
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeaturePill(
                        icon = Icons.Rounded.TwoWheeler,
                        label = "Bike & Car",
                        modifier = Modifier.weight(1f)
                    )
                    FeaturePill(
                        icon = Icons.Rounded.LocalGasStation,
                        label = "Fuel Only",
                        modifier = Modifier.weight(1f)
                    )
                    FeaturePill(
                        icon = Icons.Rounded.Shield,
                        label = "ID Safety",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (authError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VersaRedContainer,
                        border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = authError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                GoogleSignInButton(
                    text = if (isLoginTab) "Sign in with Google (${selectedRole.label})"
                    else "Continue with Google as ${selectedRole.label}",
                    onAuthSuccess = {
                        authError = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> authError = msg }
                )

                // Mandatory Prototype & Legal Safety Notice
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VersaSurfaceElevated,
                    border = BorderStroke(1.dp, VersaOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Safety notice",
                            tint = VersaYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Prototype Notice: Uses sample locations, simulated maps, and shared fuel estimates only. Do not arrange real rides until safety, identity verification, privacy, and legal requirements are satisfied.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun RoleChoiceCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) VersaYellowContainer else VersaSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) VersaYellow else VersaOutline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) VersaYellow else VersaSilver,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) VersaYellow else VersaWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VersaSilver
            )
        }
    }
}

@Composable
private fun FeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = VersaCharcoal,
        border = BorderStroke(1.dp, VersaOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = VersaYellow,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VersaWhite
            )
        }
    }
}
