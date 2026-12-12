package com.example.navigation

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Commute
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.VersaRepository
import com.example.model.BookingStatus
import com.example.model.RideListing
import com.example.model.RideRequest
import com.example.model.SafetyReport
import com.example.model.SampleDriverRequest
import com.example.model.UiState
import com.example.model.UnifiedRide
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.FindRideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyTripsScreen
import com.example.ui.screens.OfferRideScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RideDetailsScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaRed
import com.example.ui.theme.VersaRedContainer
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer
import com.example.viewmodel.VersaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object VersaRoutes {
    const val HOME = "home"
    const val FIND_RIDE = "find_ride"
    const val OFFER_RIDE = "offer_ride"
    const val RIDE_DETAILS = "ride_details/{rideId}"
    const val MY_TRIPS = "my_trips"
    const val PROFILE = "profile"
    const val SAFETY = "safety"

    fun rideDetails(rideId: String) = "ride_details/$rideId"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelTabs = listOf(
    BottomNavItem(VersaRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavItem(VersaRoutes.FIND_RIDE, "Find", Icons.Rounded.Search, Icons.Outlined.Search),
    BottomNavItem(VersaRoutes.MY_TRIPS, "Trips", Icons.Rounded.Commute, Icons.Outlined.Commute),
    BottomNavItem(VersaRoutes.SAFETY, "Safety", Icons.Rounded.Shield, Icons.Outlined.Shield),
    BottomNavItem(VersaRoutes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var selectedWelcomeRole by remember { mutableStateOf(UserRole.PASSENGER) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthWelcomeScreen(
            selectedRole = selectedWelcomeRole,
            onRoleChanged = { selectedWelcomeRole = it },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedVersaShell(
                currentUserId = uid,
                initialRole = selectedWelcomeRole,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedVersaShell(
    currentUserId: String,
    initialRole: UserRole,
    onSignedOut: () -> Unit
) {
    val viewModel: VersaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VersaViewModel(
                    repository = VersaRepository(db),
                    currentUserId = currentUserId,
                    initialRole = initialRole
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ridesState by viewModel.allRidesState.collectAsStateWithLifecycle()
    val filters by viewModel.searchFilters.collectAsStateWithLifecycle()
    val passengerRequestsState by viewModel.passengerRequestsState.collectAsStateWithLifecycle()
    val driverRidesState by viewModel.driverRidesState.collectAsStateWithLifecycle()
    val driverRequestsState by viewModel.driverRequestsState.collectAsStateWithLifecycle()
    val sampleDriverRequestsState by viewModel.sampleDriverRequestsState.collectAsStateWithLifecycle()
    val safetyReportsState by viewModel.safetyReportsState.collectAsStateWithLifecycle()
    val busy by viewModel.busyAction.collectAsStateWithLifecycle()

    var pendingReportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var dismissedErrorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data
    val allRides: List<UnifiedRide> = (ridesState as? UiState.Success)?.data.orEmpty()
    val filteredRides = remember(allRides, filters) {
        allRides.filter { viewModel.matchesFilters(it, filters) }
    }
    val passengerRequests: List<RideRequest> = (passengerRequestsState as? UiState.Success)?.data.orEmpty()
    val driverRides: List<RideListing> = (driverRidesState as? UiState.Success)?.data.orEmpty()
    val driverRequests: List<RideRequest> = (driverRequestsState as? UiState.Success)?.data.orEmpty()
    val sampleDriverRequests: List<SampleDriverRequest> = (sampleDriverRequestsState as? UiState.Success)?.data.orEmpty()
    val safetyReports: List<SafetyReport> = (safetyReportsState as? UiState.Success)?.data.orEmpty()

    val streamError: String? = listOf(
        profileState,
        ridesState,
        passengerRequestsState,
        driverRidesState,
        driverRequestsState,
        safetyReportsState
    ).firstNotNullOfOrNull { (it as? UiState.Error)?.message }

    LaunchedEffect(streamError) {
        if (streamError != null && streamError != dismissedErrorMessage) {
            dismissedErrorMessage = null
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = topLevelTabs.any { it.route == currentRoute }

    LaunchedEffect(currentRoute) {
        if (currentRoute != null && currentRoute != VersaRoutes.SAFETY) {
            pendingReportTarget = null
        }
    }

    Scaffold(
        containerColor = VersaObsidian,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = VersaCharcoal,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(tab.label, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VersaYellow,
                                selectedTextColor = VersaYellow,
                                indicatorColor = VersaYellowContainer,
                                unselectedIconColor = VersaSilver,
                                unselectedTextColor = VersaSilver
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier)
        ) {
            if (profileState is UiState.Loading && allRides.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VersaYellow)
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (streamError != null && streamError != dismissedErrorMessage) {
                        Surface(
                            color = VersaRedContainer,
                            border = BorderStroke(1.dp, VersaRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("app_stream_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Connection error",
                                    tint = VersaRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = streamError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VersaRed,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { dismissedErrorMessage = streamError }) {
                                    Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = VersaYellow)
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                    navController = navController,
                    startDestination = VersaRoutes.HOME
                ) {
                    composable(VersaRoutes.HOME) {
                        HomeScreen(
                            profile = profile,
                            rides = allRides,
                            onSwitchRole = viewModel::switchRole,
                            onFindRide = { pickup, dest, day, slot ->
                                viewModel.updateFilters {
                                    it.copy(
                                        pickupQuery = pickup,
                                        destinationQuery = dest,
                                        selectedDayLabel = day,
                                        timeSlot = slot
                                    )
                                }
                                navController.navigate(VersaRoutes.FIND_RIDE)
                            },
                            onOfferRide = { navController.navigate(VersaRoutes.OFFER_RIDE) },
                            onOpenSafety = { navController.navigate(VersaRoutes.SAFETY) },
                            onOpenRideDetails = { rideId ->
                                navController.navigate(VersaRoutes.rideDetails(rideId))
                            }
                        )
                    }

                    composable(VersaRoutes.FIND_RIDE) {
                        FindRideScreen(
                            allRides = allRides,
                            filteredRides = filteredRides,
                            filters = filters,
                            onUpdateFilters = viewModel::updateFilters,
                            onClearFilters = viewModel::clearFilters,
                            onRideSelected = { rideId ->
                                navController.navigate(VersaRoutes.rideDetails(rideId))
                            },
                            onOfferRide = { navController.navigate(VersaRoutes.OFFER_RIDE) }
                        )
                    }

                    composable(VersaRoutes.OFFER_RIDE) {
                        OfferRideScreen(
                            profile = profile,
                            busy = busy,
                            onBack = { navController.popBackStack() },
                            onPublishRide = { vehicleType, model, plate, color, pickup, dest, depMillis, depLabel, seats, fuelTotal, notes ->
                                val activeProfile = profile ?: UserProfile(userId = currentUserId, displayName = "VERSA Driver")
                                viewModel.publishRide(
                                    profile = activeProfile,
                                    vehicleType = vehicleType,
                                    vehicleModel = model,
                                    vehiclePlate = plate,
                                    vehicleColor = color,
                                    pickup = pickup,
                                    destination = dest,
                                    departureTimeMillis = depMillis,
                                    departureLabel = depLabel,
                                    totalSeats = seats,
                                    estimatedFuelTotal = fuelTotal,
                                    notes = notes,
                                    onPublished = {
                                        navController.navigate(VersaRoutes.MY_TRIPS) {
                                            popUpTo(VersaRoutes.HOME)
                                        }
                                    }
                                )
                            }
                        )
                    }

                    composable(
                        route = VersaRoutes.RIDE_DETAILS,
                        arguments = listOf(navArgument("rideId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val rideId = backStackEntry.arguments?.getString("rideId") ?: ""
                        val ride = allRides.firstOrNull { it.id == rideId }
                        val backingCommunity = driverRides.firstOrNull { it.id == rideId }
                            ?: if (ride != null && !ride.isSampleRide) {
                                RideListing(
                                    id = ride.id,
                                    driverId = ride.driverId,
                                    driverName = ride.driverName,
                                    driverPhotoUrl = ride.driverPhotoUrl,
                                    driverVerified = ride.driverVerified,
                                    vehicleType = ride.vehicleType.name,
                                    vehicleModel = ride.vehicleModel,
                                    vehiclePlate = ride.vehiclePlate,
                                    vehicleColor = ride.vehicleColor,
                                    pickupName = ride.pickupName,
                                    pickupAddress = ride.pickupAddress,
                                    destinationName = ride.destinationName,
                                    destinationAddress = ride.destinationAddress,
                                    departureTimeMillis = ride.departureTimeMillis,
                                    departureLabel = ride.departureLabel,
                                    totalSeats = ride.totalSeats.toLong(),
                                    availableSeats = ride.availableSeats.toLong(),
                                    estimatedFuelTotal = ride.estimatedFuelTotal,
                                    fuelContributionPerSeat = ride.fuelContributionPerSeat,
                                    status = ride.rideStatus.name
                                )
                            } else null

                        RideDetailsScreen(
                            ride = ride,
                            currentUserId = currentUserId,
                            busy = busy,
                            onBack = { navController.popBackStack() },
                            onRequestJoin = { seatsRequested, pickupNote ->
                                if (ride != null) {
                                    val activeProfile = profile ?: UserProfile(userId = currentUserId, displayName = "VERSA Rider")
                                    viewModel.requestJoinRide(
                                        ride = ride,
                                        profile = activeProfile,
                                        seatsRequested = seatsRequested,
                                        pickupNote = pickupNote,
                                        communityBackingRide = backingCommunity
                                    )
                                }
                            },
                            onReportDriver = { driverId, driverName, rId ->
                                pendingReportTarget = Triple(driverId, driverName, rId)
                                navController.navigate(VersaRoutes.SAFETY)
                            },
                            onOpenMyTrips = {
                                navController.navigate(VersaRoutes.MY_TRIPS)
                            }
                        )
                    }

                    composable(VersaRoutes.MY_TRIPS) {
                        MyTripsScreen(
                            allRides = allRides,
                            passengerRequests = passengerRequests,
                            driverRides = driverRides,
                            driverRequests = driverRequests,
                            sampleDriverRequests = sampleDriverRequests,
                            busy = busy,
                            onSimulateAcceptSampleRide = viewModel::simulateAcceptSampleRide,
                            onCancelSampleRide = viewModel::cancelSampleRide,
                            onCompleteSampleRide = viewModel::completeSampleRide,
                            onCancelCommunityRequest = viewModel::cancelCommunityRequest,
                            onAcceptCommunityRequest = viewModel::acceptCommunityRequest,
                            onRejectCommunityRequest = viewModel::rejectCommunityRequest,
                            onUpdateDriverRideStatus = viewModel::updateDriverRideStatus,
                            onSimulateIncomingRequest = viewModel::simulateIncomingRequestForRide,
                            onAcceptSimulatedRequest = viewModel::acceptSimulatedDriverRequest,
                            onRejectSimulatedRequest = viewModel::rejectSimulatedDriverRequest,
                            onShareTrip = { summary ->
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                    type = "text/plain"
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Trip Details"))
                                } catch (_: Exception) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("No sharing app available on this device.")
                                    }
                                }
                            },
                            onOpenFindRide = { navController.navigate(VersaRoutes.FIND_RIDE) },
                            onOpenOfferRide = { navController.navigate(VersaRoutes.OFFER_RIDE) }
                        )
                    }

                    composable(VersaRoutes.SAFETY) {
                        val shareableTrips = remember(allRides, currentUserId) {
                            allRides.filter {
                                it.userBookingStatus == BookingStatus.ACCEPTED ||
                                    it.userBookingStatus == BookingStatus.PENDING ||
                                    it.driverId == currentUserId ||
                                    it.isSampleRide
                            }.sortedByDescending {
                                it.userBookingStatus == BookingStatus.ACCEPTED ||
                                    it.userBookingStatus == BookingStatus.PENDING ||
                                    it.driverId == currentUserId
                            }
                        }
                        SafetyScreen(
                            profile = profile,
                            activeTrips = shareableTrips,
                            reports = safetyReports,
                            prefillReportTarget = pendingReportTarget,
                            busy = busy,
                            onUpdateVerification = viewModel::submitVerificationStep,
                            onSubmitReport = { targetId, targetName, reason, details, rId, actionType, alsoBlock ->
                                viewModel.submitSafetyReport(
                                    reportedUserId = targetId,
                                    reportedUserName = targetName,
                                    reason = reason,
                                    details = details,
                                    rideId = rId,
                                    actionType = actionType,
                                    alsoBlock = alsoBlock,
                                    currentBlockedIds = profile?.blockedUserIds.orEmpty()
                                )
                                pendingReportTarget = null
                            },
                            onUnblockUser = { targetId ->
                                viewModel.unblockUser(targetId, profile?.blockedUserIds.orEmpty())
                            },
                            onFeedback = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(VersaRoutes.PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            busy = busy,
                            onSaveProfile = viewModel::saveProfile,
                            onOpenSafety = { navController.navigate(VersaRoutes.SAFETY) },
                            onSignedOut = onSignedOut
                        )
                    }
                }
                    }
                }
            }
        }
    }
}
