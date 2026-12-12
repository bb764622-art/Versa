package com.example

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.ui.components.InteractiveSimulatedMap
import com.example.model.BookingStatus
import com.example.model.RideListing
import com.example.model.RideRequest
import com.example.model.RideStatus
import com.example.model.SafetyReport
import com.example.model.SampleDataCatalog
import com.example.model.TimeSlotFilter
import com.example.model.UnifiedRide
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VehicleType
import com.example.model.VerificationStatus
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.FindRideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyTripsScreen
import com.example.ui.screens.OfferRideScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RideDetailsScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.theme.VersaTheme
import com.example.viewmodel.RideSearchFilters
import com.example.viewmodel.VersaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class VersaUiEndToEndTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun scrollLazyTo(matcher: SemanticsMatcher, scrollerIndex: Int = 0) {
        composeRule.onAllNodes(hasScrollAction())[scrollerIndex].performScrollToNode(matcher)
        composeRule.waitForIdle()
    }

    private fun testProfile(
        role: UserRole = UserRole.PASSENGER,
        verification: VerificationStatus = VerificationStatus.UNVERIFIED,
        blocked: List<String> = emptyList()
    ) = UserProfile(
        id = "uid_test_1",
        userId = "uid_test_1",
        displayName = "Alex Mercer",
        email = "alex@versa.app",
        phone = "+15550101",
        activeRole = role.name,
        vehicleType = VehicleType.CAR.name,
        vehicleModel = "Honda Civic",
        vehiclePlate = "VRS-101",
        vehicleColor = "Obsidian",
        vehicleSeats = 3L,
        emergencyContactName = "Jordan Mercer",
        emergencyContactPhone = "+15550199",
        emergencyContactRelation = "Sibling",
        verificationStatus = verification.name,
        blockedUserIds = blocked
    )

    private fun sampleUnifiedRides(): List<UnifiedRide> {
        val seeds = SampleDataCatalog.buildSeedSampleRides("uid_test_1", 1_700_000_000_000L)
        return seeds.map { (id, map) ->
            UnifiedRide(
                id = id,
                isSampleRide = true,
                driverId = map["driverId"] as String,
                driverName = map["driverName"] as String,
                driverPhotoUrl = "",
                driverVerified = map["driverVerified"] as Boolean,
                driverRating = map["driverRating"] as Double,
                vehicleType = VehicleType.fromRaw(map["vehicleType"] as String),
                vehicleModel = map["vehicleModel"] as String,
                vehiclePlate = map["vehiclePlate"] as String,
                vehicleColor = map["vehicleColor"] as String,
                pickupName = map["pickupName"] as String,
                pickupAddress = map["pickupAddress"] as String,
                pickupLat = map["pickupLat"] as Double,
                pickupLng = map["pickupLng"] as Double,
                destinationName = map["destinationName"] as String,
                destinationAddress = map["destinationAddress"] as String,
                destinationLat = map["destinationLat"] as Double,
                destinationLng = map["destinationLng"] as Double,
                routeCorridor = map["routeCorridor"] as String,
                departureTimeMillis = map["departureTimeMillis"] as Long,
                departureLabel = map["departureLabel"] as String,
                distanceKm = map["distanceKm"] as Double,
                totalSeats = (map["totalSeats"] as Long).toInt(),
                availableSeats = (map["availableSeats"] as Long).toInt(),
                estimatedFuelTotal = map["estimatedFuelTotal"] as Double,
                fuelContributionPerSeat = map["fuelContributionPerSeat"] as Double,
                notes = map["notes"] as String,
                rideStatus = RideStatus.fromRaw(map["rideStatus"] as String),
                userBookingStatus = BookingStatus.NONE,
                userSeatsBooked = 0
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp")
    fun authWelcomeScreen_narrowMobile_togglesLoginSignupAndRoles() {
        var roleState by mutableStateOf(UserRole.PASSENGER)
        composeRule.setContent {
            VersaTheme {
                AuthWelcomeScreen(
                    selectedRole = roleState,
                    onRoleChanged = { roleState = it },
                    onAuthSuccess = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("VERSA").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("Continue with Google as Passenger").assertIsDisplayed()

        composeRule.onNodeWithTag("auth_tab_login").performScrollTo().performClick()
        composeRule.onNodeWithTag("welcome_role_driver").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(UserRole.DRIVER, roleState)
        composeRule.onNodeWithText("Sign in with Google (Driver)").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp")
    fun homeScreen_narrowMobile_headerControlsDropdownsAndSearchWork() {
        var switchedRole: UserRole? = null
        var searchedPickup = ""
        var searchedDest = ""
        var searchedDay = ""
        var searchedSlot = TimeSlotFilter.ANY
        var offerClicked = false
        var safetyClicked = false

        composeRule.setContent {
            VersaTheme {
                HomeScreen(
                    profile = testProfile(),
                    rides = sampleUnifiedRides(),
                    onSwitchRole = { switchedRole = it },
                    onFindRide = { p, d, day, slot ->
                        searchedPickup = p
                        searchedDest = d
                        searchedDay = day
                        searchedSlot = slot
                    },
                    onOfferRide = { offerClicked = true },
                    onOpenSafety = { safetyClicked = true },
                    onOpenRideDetails = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Verify top header buttons are never clipped off-screen even on 320dp width
        composeRule.onNodeWithTag("role_toggle_passenger").assertIsDisplayed()
        composeRule.onNodeWithTag("role_toggle_driver").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("home_safety_button").assertIsDisplayed().performClick()

        assertEquals(UserRole.DRIVER, switchedRole)
        assertTrue(safetyClicked)

        // Hero Offer Card
        composeRule.onNodeWithTag("home_offer_ride_card").performClick()
        assertTrue(offerClicked)

        // Quick Planner: scroll LazyColumn to search button (brings planner card into viewport)
        scrollLazyTo(hasTestTag("home_search_matching_button"))

        // Change pickup via DropdownMenu
        composeRule.onNodeWithTag("home_pickup_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Harbor District").performClick()
        composeRule.waitForIdle()

        // Scroll date LazyRow (scrollerIndex = 1) to Tomorrow & select it
        scrollLazyTo(hasTestTag("home_day_tomorrow"), scrollerIndex = 1)
        composeRule.onNodeWithTag("home_day_tomorrow").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_search_matching_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Harbor District", searchedPickup)
        assertEquals("North Tech Park", searchedDest)
        assertEquals("Tomorrow", searchedDay)
        assertEquals(TimeSlotFilter.ANY, searchedSlot)
    }

    @Test
    fun findRideScreen_filtersVehicleDateQueryAndShowsEmptyState() {
        val rides = sampleUnifiedRides()
        var filters by mutableStateOf(RideSearchFilters())
        var selectedRideId = ""
        var offerClicked = false

        composeRule.setContent {
            VersaTheme {
                FindRideScreen(
                    allRides = rides,
                    filteredRides = rides.filter { VersaViewModel.matchesRideFilters(it, filters) },
                    filters = filters,
                    onUpdateFilters = { transform -> filters = transform(filters) },
                    onClearFilters = { filters = RideSearchFilters() },
                    onRideSelected = { selectedRideId = it },
                    onOfferRide = { offerClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Initially 5 rides
        composeRule.onNodeWithText("5 of 5 corridor matches").assertIsDisplayed()

        // Filter Bike -> 2 rides
        composeRule.onNodeWithTag("filter_vehicle_bike").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 of 5 corridor matches").assertIsDisplayed()

        // Scroll filter LazyRow to Tomorrow -> 0 bike rides tomorrow -> Empty state visible
        scrollLazyTo(hasTestTag("filter_day_tomorrow"), scrollerIndex = 0)
        composeRule.onNodeWithTag("filter_day_tomorrow").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No rides match those filters").assertIsDisplayed()

        // Offer button inside empty state works
        composeRule.onNodeWithText("Offer a Ride").performClick()
        assertTrue(offerClicked)

        // Reset Filters -> back to 5
        composeRule.onNodeWithTag("find_clear_filters_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("5 of 5 corridor matches").assertIsDisplayed()

        // Search pickup query + tap card
        composeRule.onNodeWithTag("find_pickup_input").performTextInput("Downtown")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ride_card_sample_car_1").performClick()
        assertEquals("sample_car_1", selectedRideId)
    }

    @Test
    fun offerRideScreen_enforcesBikeOneSeatCapValidationAndPublishes() {
        var publishedVehicle: VehicleType? = null
        var publishedSeats = 0
        var publishedColor = ""
        var publishedNotes = ""

        composeRule.setContent {
            VersaTheme {
                OfferRideScreen(
                    profile = testProfile(),
                    busy = false,
                    onBack = {},
                    onPublishRide = { vType, _, _, vColor, _, _, _, _, seats, _, notes ->
                        publishedVehicle = vType
                        publishedSeats = seats
                        publishedColor = vColor
                        publishedNotes = notes
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Bike caps seats to 1 and disables + button
        composeRule.onNodeWithTag("offer_vehicle_bike").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offer_seats_plus").assertIsNotEnabled()
        composeRule.onNodeWithTag("offer_seats_minus").assertIsNotEnabled()

        // Car allows incrementing seats up to 4 (1 -> 2 -> 3 -> 4)
        composeRule.onNodeWithTag("offer_vehicle_car").performClick()
        composeRule.waitForIdle()
        repeat(3) {
            composeRule.onNodeWithTag("offer_seats_plus").assertIsEnabled().performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("offer_seats_plus").assertIsNotEnabled()

        // Customize color, notes and publish
        scrollLazyTo(hasTestTag("offer_vehicle_color"))
        composeRule.onNodeWithTag("offer_vehicle_color").performTextClearance()
        composeRule.onNodeWithTag("offer_vehicle_color").performTextInput("Yellow")

        scrollLazyTo(hasTestTag("offer_publish_button"))
        composeRule.onNodeWithTag("offer_notes_input").performTextInput("Luggage space ok")
        composeRule.onNodeWithTag("offer_publish_button").performClick()
        composeRule.waitForIdle()

        assertEquals(VehicleType.CAR, publishedVehicle)
        assertEquals(4, publishedSeats)
        assertEquals("Yellow", publishedColor)
        assertEquals("Luggage space ok", publishedNotes)
    }

    @Test
    fun offerRideScreen_samePickupAndDestinationBlocksPublish() {
        var publishedCount = 0
        composeRule.setContent {
            VersaTheme {
                OfferRideScreen(
                    profile = testProfile(),
                    busy = false,
                    onBack = {},
                    onPublishRide = { _, _, _, _, _, _, _, _, _, _, _ -> publishedCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        // Change destination to match Downtown Hub (locations[0])
        scrollLazyTo(hasTestTag("offer_destination_selector"))
        composeRule.onNodeWithTag("offer_destination_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offer_destination_selector_option_downtown_hub").performClick()
        composeRule.waitForIdle()

        scrollLazyTo(hasTestTag("offer_publish_button"))
        composeRule.onNodeWithTag("offer_publish_button").performClick()
        composeRule.waitForIdle()

        assertEquals(0, publishedCount)
        composeRule.onNodeWithText("Choose different pickup and destination points.").assertIsDisplayed()
    }

    @Test
    fun rideDetailsScreen_handlesSeatStepperRequestAndOverbookingGuards() {
        val openRide = sampleUnifiedRides().first { it.id == "sample_car_1" }
        var requestedSeats = 0
        var requestedNote = ""
        var reportedDriverId = ""

        composeRule.setContent {
            VersaTheme {
                RideDetailsScreen(
                    ride = openRide,
                    currentUserId = "uid_test_1",
                    busy = false,
                    onBack = {},
                    onRequestJoin = { s, n ->
                        requestedSeats = s
                        requestedNote = n
                    },
                    onReportDriver = { dId, _, _ -> reportedDriverId = dId },
                    onOpenMyTrips = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Scroll to Report button & tap
        scrollLazyTo(hasTestTag("details_report_button"))
        composeRule.onNodeWithTag("details_report_button").performClick()
        assertEquals(openRide.driverId, reportedDriverId)

        // Scroll to Request button, increment seat stepper 1 -> 2, add pickup note & request
        scrollLazyTo(hasTestTag("details_request_ride_button"))
        composeRule.onNodeWithTag("details_seats_plus").performClick()
        composeRule.onNodeWithTag("details_pickup_note").performTextInput("Near North Gate")
        composeRule.onNodeWithTag("details_request_ride_button").performClick()
        composeRule.waitForIdle()

        assertEquals(2, requestedSeats)
        assertEquals("Near North Gate", requestedNote)
    }

    @Test
    fun rideDetailsScreen_blocksBookingWhenFullCancelledOrOwnRide() {
        val fullRide = sampleUnifiedRides().first().copy(availableSeats = 0, rideStatus = RideStatus.FULL)
        var currentRide by mutableStateOf(fullRide)

        composeRule.setContent {
            VersaTheme {
                RideDetailsScreen(
                    ride = currentRide,
                    currentUserId = "uid_test_1",
                    busy = false,
                    onBack = {},
                    onRequestJoin = { _, _ -> },
                    onReportDriver = { _, _, _ -> },
                    onOpenMyTrips = {}
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo(hasText("This ride is FULL (0 seats left). Overbooking is blocked to keep every rider safe."))
        composeRule.onNodeWithText("This ride is FULL (0 seats left). Overbooking is blocked to keep every rider safe.")
            .assertIsDisplayed()

        // Cancelled ride guard
        currentRide = fullRide.copy(availableSeats = 2, rideStatus = RideStatus.CANCELLED)
        composeRule.waitForIdle()
        scrollLazyTo(hasText("This ride is cancelled and no longer accepting bookings."))
        composeRule.onNodeWithText("This ride is cancelled and no longer accepting bookings.")
            .assertIsDisplayed()

        // Own ride view
        currentRide = fullRide.copy(driverId = "uid_test_1", availableSeats = 2, rideStatus = RideStatus.OPEN)
        composeRule.waitForIdle()
        scrollLazyTo(hasText("This is your offered ride"))
        composeRule.onNodeWithText("This is your offered ride").assertIsDisplayed()
    }

    @Test
    fun myTripsScreen_joinedAndOfferedTripActionsTriggerCallbacks() {
        val samplePending = sampleUnifiedRides().first().copy(
            userBookingStatus = BookingStatus.PENDING,
            userSeatsBooked = 1
        )
        val sampleCompleted = sampleUnifiedRides()[1].copy(
            userBookingStatus = BookingStatus.COMPLETED,
            userSeatsBooked = 1
        )
        val driverRide = RideListing(
            id = "drv_ride_1",
            driverId = "uid_test_1",
            driverName = "Alex Mercer",
            vehicleType = VehicleType.CAR.name,
            vehicleModel = "Honda Civic",
            vehiclePlate = "VRS-101",
            pickupName = "Downtown Hub",
            destinationName = "North Tech Park",
            departureLabel = "Today, 05:30 PM",
            totalSeats = 3L,
            availableSeats = 2L,
            fuelContributionPerSeat = 1.50,
            status = RideStatus.OPEN.name
        )
        val incomingReq = RideRequest(
            id = "drv_ride_1_pax_2",
            rideId = "drv_ride_1",
            driverId = "uid_test_1",
            passengerId = "pax_2",
            passengerName = "Maya Lin",
            passengerVerified = true,
            seatsRequested = 1L,
            fuelContribution = 1.50,
            pickupNote = "By Gate 1",
            status = BookingStatus.PENDING.name
        )

        var simAcceptId = ""
        var simIncomingTriggered = false
        var acceptedReqId = ""
        var completedRideStatus: RideStatus? = null

        composeRule.setContent {
            VersaTheme {
                MyTripsScreen(
                    allRides = listOf(samplePending, sampleCompleted),
                    passengerRequests = emptyList(),
                    driverRides = listOf(driverRide),
                    driverRequests = listOf(incomingReq),
                    sampleDriverRequests = emptyList(),
                    busy = false,
                    onSimulateAcceptSampleRide = { simAcceptId = it },
                    onCancelSampleRide = {},
                    onCompleteSampleRide = {},
                    onCancelCommunityRequest = {},
                    onAcceptCommunityRequest = { acceptedReqId = it.id },
                    onRejectCommunityRequest = {},
                    onUpdateDriverRideStatus = { _, st -> completedRideStatus = st },
                    onSimulateIncomingRequest = { _, _ -> simIncomingTriggered = true },
                    onAcceptSimulatedRequest = {},
                    onRejectSimulatedRequest = {},
                    onShareTrip = {},
                    onOpenFindRide = {},
                    onOpenOfferRide = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Joined Rides -> Simulate Driver Accept
        composeRule.onNodeWithTag("sample_accept_${samplePending.id}").performClick()
        assertEquals(samplePending.id, simAcceptId)

        // Joined Rides -> Completed Tab shows completed ride
        scrollLazyTo(hasTestTag("trips_tab_completed"), scrollerIndex = 0)
        composeRule.onNodeWithTag("trips_tab_completed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("${sampleCompleted.pickupName} → ${sampleCompleted.destinationName}").assertIsDisplayed()

        // Switch back to Upcoming & Offered Rides -> Accept incoming request & trigger Test Request & Complete Ride
        composeRule.onNodeWithTag("trips_tab_upcoming").performClick()
        composeRule.onNodeWithTag("trips_mode_offered").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Accept").performClick()
        assertEquals(incomingReq.id, acceptedReqId)

        composeRule.onNodeWithTag("simulate_request_${driverRide.id}").performClick()
        assertTrue(simIncomingTriggered)

        composeRule.onNodeWithText("Complete").performClick()
        assertEquals(RideStatus.COMPLETED, completedRideStatus)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp")
    fun safetyScreen_narrowMobile_sosVerificationShareReportAndBlockWorkSafely() {
        var verStatus by mutableStateOf(VerificationStatus.UNVERIFIED)
        var lastActionType = ""
        var alsoBlockedSent = false
        var unblockedId = ""
        val feedbackMsgs = mutableListOf<String>()

        composeRule.setContent {
            VersaTheme {
                SafetyScreen(
                    profile = testProfile(verification = verStatus, blocked = listOf("bad_user_9")),
                    activeTrips = sampleUnifiedRides(),
                    reports = listOf(SafetyReport(id = "rep_1")),
                    prefillReportTarget = Triple("drv_99", "Sam Driver", "ride_99"),
                    busy = false,
                    onUpdateVerification = { s, _, _, _ -> verStatus = s },
                    onSubmitReport = { _, _, _, _, _, action, block ->
                        lastActionType = action
                        alsoBlockedSent = block
                    },
                    onUnblockUser = { unblockedId = it },
                    onFeedback = { feedbackMsgs.add(it) }
                )
            }
        }
        composeRule.waitForIdle()

        // SOS Dialog & Call Now (catches missing dialer gracefully without crash)
        scrollLazyTo(hasTestTag("safety_sos_button"))
        composeRule.onNodeWithTag("safety_sos_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("safety_sos_confirm_button").performClick()
        composeRule.waitForIdle()
        assertEquals("SOS_LOG", lastActionType)

        // Identity Verification UNVERIFIED -> PENDING -> VERIFIED
        scrollLazyTo(hasTestTag("safety_submit_id_button"))
        composeRule.onNodeWithTag("safety_id_last4").performTextInput("4821")
        composeRule.onNodeWithTag("safety_submit_id_button").performClick()
        composeRule.waitForIdle()
        assertEquals(VerificationStatus.PENDING, verStatus)

        scrollLazyTo(hasTestTag("safety_complete_verification_button"))
        composeRule.onNodeWithTag("safety_complete_verification_button").performClick()
        composeRule.waitForIdle()
        assertEquals(VerificationStatus.VERIFIED, verStatus)

        // Trip Share (safe without crash)
        scrollLazyTo(hasTestTag("safety_share_trip_button"))
        composeRule.onNodeWithTag("safety_share_trip_button").performClick()
        composeRule.waitForIdle()

        // Submit Report + Unblock
        scrollLazyTo(hasTestTag("safety_submit_report_button"))
        composeRule.onNodeWithTag("safety_submit_report_button").performClick()
        composeRule.waitForIdle()
        assertEquals("REPORT", lastActionType)
        assertEquals(false, alsoBlockedSent)

        scrollLazyTo(hasText("Unblock"))
        composeRule.onNodeWithText("Unblock").performClick()
        assertEquals("bad_user_9", unblockedId)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1200dp")
    fun profileScreen_tabletWidth_editsAndSavesAllFields() {
        var savedName = ""
        var savedVehicle: VehicleType? = null
        var savedEmergency = ""
        var safetyOpened = false

        composeRule.setContent {
            VersaTheme {
                ProfileScreen(
                    profile = testProfile(),
                    busy = false,
                    onSaveProfile = { name, _, _, vType, _, _, _, _, emName, _, _ ->
                        savedName = name
                        savedVehicle = vType
                        savedEmergency = emName
                    },
                    onOpenSafety = { safetyOpened = true },
                    onSignedOut = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_safety_shortcut").performClick()
        assertTrue(safetyOpened)

        scrollLazyTo(hasTestTag("profile_name_input"))
        composeRule.onNodeWithTag("profile_name_input").performTextClearance()
        composeRule.onNodeWithTag("profile_name_input").performTextInput("Alex Rider")

        scrollLazyTo(hasTestTag("profile_vehicle_bike"))
        composeRule.onNodeWithTag("profile_vehicle_bike").performClick()

        scrollLazyTo(hasTestTag("profile_emergency_name"))
        composeRule.onNodeWithTag("profile_emergency_name").performTextClearance()
        composeRule.onNodeWithTag("profile_emergency_name").performTextInput("Taylor")

        scrollLazyTo(hasTestTag("profile_save_button"))
        composeRule.onNodeWithTag("profile_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Alex Rider", savedName)
        assertEquals(VehicleType.BIKE, savedVehicle)
        assertEquals("Taylor", savedEmergency)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp")
    fun interactiveSimulatedMap_displaysRouteEtaDistanceAndInteractiveControls() {
        var activeVehicle by mutableStateOf(VehicleType.CAR)
        composeRule.setContent {
            VersaTheme {
                InteractiveSimulatedMap(
                    pickupName = "Downtown Hub",
                    destinationName = "North Tech Park",
                    distanceKm = 14.8,
                    pickupLat = 37.7749,
                    pickupLng = -122.4194,
                    destinationLat = 37.8520,
                    destinationLng = -122.4820,
                    pickupAddress = "100 Central Transit Plaza",
                    destinationAddress = "450 Innovation Parkway",
                    vehicleType = activeVehicle
                )
            }
        }
        composeRule.waitForIdle()

        // Core HUD, distance, Car ETA, and animated marker
        composeRule.onNodeWithTag("interactive_simulated_map").assertIsDisplayed()
        composeRule.onNodeWithTag("map_animated_vehicle_marker").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Animated car marker").assertIsDisplayed()
        composeRule.onNodeWithText("LIVE SIM • CAR").assertIsDisplayed()
        composeRule.onNodeWithTag("map_eta_badge").assertIsDisplayed()
        composeRule.onNodeWithText("34 min").assertIsDisplayed()
        composeRule.onNodeWithTag("map_distance_badge").assertIsDisplayed()
        composeRule.onNodeWithText("14.8 km").assertIsDisplayed()

        // Switch to Bike -> marker & ETA update dynamically
        activeVehicle = VehicleType.BIKE
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Animated bike marker").assertIsDisplayed()
        composeRule.onNodeWithText("LIVE SIM • BIKE").assertIsDisplayed()
        composeRule.onNodeWithText("28 min").assertIsDisplayed()

        // Play/Pause toggle
        composeRule.onNodeWithTag("map_play_pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
        composeRule.onNodeWithTag("map_play_pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("LIVE SIM • BIKE").assertIsDisplayed()

        // Zoom in reveals Recenter; Recenter resets and hides itself
        composeRule.onNodeWithTag("map_recenter_button").assertDoesNotExist()
        composeRule.onNodeWithTag("map_zoom_in_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_recenter_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_recenter_button").assertDoesNotExist()

        // Waypoint chip callouts
        composeRule.onNodeWithTag("map_pickup_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_waypoint_callout").assertIsDisplayed()
        composeRule.onNodeWithText("Pickup • Downtown Hub").assertIsDisplayed()
        composeRule.onNodeWithText("100 Central Transit Plaza").assertIsDisplayed()

        composeRule.onNodeWithTag("map_destination_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Dropoff • North Tech Park").assertIsDisplayed()
        composeRule.onNodeWithText("450 Innovation Parkway").assertIsDisplayed()

        composeRule.onNodeWithTag("map_waypoint_callout").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_waypoint_callout").assertDoesNotExist()

        // Expand/collapse toggle
        composeRule.onNodeWithTag("map_expand_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Collapse map view").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp")
    fun homeScreen_corridorPreviewToggleUpdatesInteractiveMapVehicleAndEta() {
        val pickup = SampleDataCatalog.locations[0]
        val dest = SampleDataCatalog.locations[1]
        val dist = SampleDataCatalog.estimateDistanceKm(pickup, dest)
        val carEta = SampleDataCatalog.formatDuration(SampleDataCatalog.estimateTravelMinutes(dist, VehicleType.CAR))
        val bikeEta = SampleDataCatalog.formatDuration(SampleDataCatalog.estimateTravelMinutes(dist, VehicleType.BIKE))

        composeRule.setContent {
            VersaTheme {
                HomeScreen(
                    profile = testProfile(),
                    rides = sampleUnifiedRides(),
                    onSwitchRole = {},
                    onFindRide = { _, _, _, _ -> },
                    onOfferRide = {},
                    onOpenSafety = {},
                    onOpenRideDetails = {}
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo(hasTestTag("interactive_simulated_map"))
        composeRule.onNodeWithTag("interactive_simulated_map").assertIsDisplayed()
        composeRule.onNodeWithText("LIVE SIM • CAR").assertIsDisplayed()
        composeRule.onNodeWithText(carEta).assertIsDisplayed()

        composeRule.onNodeWithTag("home_preview_vehicle_bike").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("LIVE SIM • BIKE").assertIsDisplayed()
        composeRule.onNodeWithText(bikeEta).assertIsDisplayed()
    }
}
