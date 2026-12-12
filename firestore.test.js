const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DRIVER_UID = "driver_alice_1";
const PASSENGER_UID = "passenger_bob_2";
const OTHER_UID = "intruder_charlie_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid) {
  const ts = nowPast(5000);
  return {
    userId: uid,
    displayName: "Alice Driver",
    email: "alice@example.com",
    activeRole: "DRIVER",
    vehicleType: "CAR",
    vehicleModel: "Honda Civic",
    vehiclePlate: "VRS-4821",
    vehicleSeats: 3,
    verificationStatus: "UNVERIFIED",
    blockedUserIds: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRidePayload(driverId, seats = 3) {
  const ts = nowPast(5000);
  return {
    driverId,
    driverName: "Alice Driver",
    driverVerified: true,
    vehicleType: "CAR",
    vehicleModel: "Honda Civic",
    vehiclePlate: "VRS-4821",
    vehicleColor: "Obsidian Black",
    pickupName: "Downtown Hub",
    pickupAddress: "100 Main Transit Plaza",
    pickupLat: 37.7749,
    pickupLng: -122.4194,
    destinationName: "North Tech Park",
    destinationAddress: "450 Innovation Way",
    destinationLat: 37.4220,
    destinationLng: -122.0841,
    routeCorridor: "Downtown -> Tech Park",
    departureTimeMillis: Date.now() + 3600000,
    departureLabel: "Today, 09:00 AM",
    distanceKm: 28.5,
    totalSeats: seats,
    availableSeats: seats,
    estimatedFuelTotal: 5.4,
    fuelContributionPerSeat: 1.8,
    notes: "Quiet morning commute",
    status: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rides").where("status", "in", ["OPEN", "FULL"]).get());
  await assertFails(unauthDb.collection("users").doc(DRIVER_UID).set(validUserPayload(DRIVER_UID)));
  await assertFails(unauthDb.collection("rides").doc("ride_1").set(validRidePayload(DRIVER_UID)));
});

test("User profile isolation and ghost field rejection", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(driverDb.collection("users").doc(DRIVER_UID).set(validUserPayload(DRIVER_UID)));

  // Cross-user PII read/write denied
  await assertFails(otherDb.collection("users").doc(DRIVER_UID).get());
  await assertFails(otherDb.collection("users").doc(DRIVER_UID).update({ displayName: "Hacked" }));

  // Partial update allowed
  await assertSucceeds(
    driverDb.collection("users").doc(DRIVER_UID).update({
      emergencyContactName: "Sam",
      emergencyContactPhone: "+15550199",
      verificationStatus: "VERIFIED",
      updatedAt: nowPast(500),
    })
  );

  // Ghost field rejected
  await assertFails(
    driverDb.collection("users").doc(DRIVER_UID).update({
      isAdmin: true,
      updatedAt: nowPast(300),
    })
  );
});

test("Ride creation enforces driver identity, bike 1-seat cap, and query alignment", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();

  // Valid Car ride
  await assertSucceeds(driverDb.collection("rides").doc("ride_car_1").set(validRidePayload(DRIVER_UID, 3)));

  // Bike ride with > 1 seat must fail
  const badBike = { ...validRidePayload(DRIVER_UID, 2), vehicleType: "BIKE" };
  await assertFails(driverDb.collection("rides").doc("ride_bike_bad").set(badBike));

  // Identity spoofing must fail
  await assertFails(passengerDb.collection("rides").doc("ride_spoof").set(validRidePayload(DRIVER_UID, 2)));

  // Aligned list queries succeed
  await assertSucceeds(passengerDb.collection("rides").where("status", "in", ["OPEN", "FULL"]).get());
  await assertSucceeds(driverDb.collection("rides").where("driverId", "==", DRIVER_UID).get());

  // Unfiltered top-level rides list fails
  await assertFails(passengerDb.collection("rides").get());
});

test("Atomic ride request accept/cancel prevents seat overbooking", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const ts = nowPast(3000);

  await assertSucceeds(driverDb.collection("rides").doc("ride_1").set(validRidePayload(DRIVER_UID, 1)));

  const reqId = `ride_1_${PASSENGER_UID}`;
  const reqPayload = {
    rideId: "ride_1",
    driverId: DRIVER_UID,
    passengerId: PASSENGER_UID,
    passengerName: "Bob Rider",
    passengerVerified: true,
    driverName: "Alice Driver",
    vehicleType: "CAR",
    vehicleModel: "Honda Civic",
    pickupName: "Downtown Hub",
    destinationName: "North Tech Park",
    departureLabel: "Today, 09:00 AM",
    departureTimeMillis: Date.now() + 3600000,
    seatsRequested: 1,
    fuelContribution: 1.8,
    pickupNote: "Near Gate B",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };

  // Passenger creates PENDING request
  await assertSucceeds(passengerDb.collection("ride_requests").doc(reqId).set(reqPayload));

  // Non-atomic accept without decrementing ride seats MUST fail
  await assertFails(
    driverDb.collection("ride_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: nowPast(500),
    })
  );

  // Atomic batch accept decrementing availableSeats from 1 -> 0 and status OPEN -> FULL succeeds
  const acceptBatch = driverDb.batch();
  acceptBatch.update(driverDb.collection("ride_requests").doc(reqId), {
    status: "ACCEPTED",
    updatedAt: nowPast(400),
  });
  acceptBatch.update(driverDb.collection("rides").doc("ride_1"), {
    availableSeats: 0,
    status: "FULL",
    updatedAt: nowPast(400),
  });
  await assertSucceeds(acceptBatch.commit());

  // Passenger cannot request another ride on FULL ride_1
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    otherDb.collection("ride_requests").doc(`ride_1_${OTHER_UID}`).set({
      ...reqPayload,
      passengerId: OTHER_UID,
      passengerName: "Charlie",
    })
  );

  // Passenger cancels ACCEPTED booking atomically restoring seat 0 -> 1 and status FULL -> OPEN
  const cancelBatch = passengerDb.batch();
  cancelBatch.update(passengerDb.collection("ride_requests").doc(reqId), {
    status: "CANCELLED",
    updatedAt: nowPast(200),
  });
  cancelBatch.update(passengerDb.collection("rides").doc("ride_1"), {
    availableSeats: 1,
    status: "OPEN",
    updatedAt: nowPast(200),
  });
  await assertSucceeds(cancelBatch.commit());

  // Terminal state locking: driver cannot update CANCELLED request back to ACCEPTED
  await assertFails(
    driverDb.collection("ride_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: nowPast(100),
    })
  );

  // Passenger CAN re-request a previously CANCELLED booking on an OPEN ride
  await assertSucceeds(
    passengerDb.collection("ride_requests").doc(reqId).update({
      seatsRequested: 1,
      fuelContribution: 1.8,
      pickupNote: "Back on board",
      status: "PENDING",
      updatedAt: nowPast(50),
    })
  );
});

test("Driver cancelling ride atomically rejects/cancels passenger requests", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const ts = nowPast(3000);

  await assertSucceeds(driverDb.collection("rides").doc("ride_2").set(validRidePayload(DRIVER_UID, 2)));
  const reqId = `ride_2_${PASSENGER_UID}`;
  await assertSucceeds(
    passengerDb.collection("ride_requests").doc(reqId).set({
      rideId: "ride_2",
      driverId: DRIVER_UID,
      passengerId: PASSENGER_UID,
      passengerName: "Bob Rider",
      passengerVerified: true,
      driverName: "Alice Driver",
      vehicleType: "CAR",
      vehicleModel: "Honda Civic",
      pickupName: "Downtown Hub",
      destinationName: "North Tech Park",
      departureLabel: "Today, 09:00 AM",
      departureTimeMillis: Date.now() + 3600000,
      seatsRequested: 1,
      fuelContribution: 1.8,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Accept first
  const acceptBatch = driverDb.batch();
  acceptBatch.update(driverDb.collection("ride_requests").doc(reqId), { status: "ACCEPTED", updatedAt: nowPast(400) });
  acceptBatch.update(driverDb.collection("rides").doc("ride_2"), { availableSeats: 1, status: "OPEN", updatedAt: nowPast(400) });
  await assertSucceeds(acceptBatch.commit());

  // Driver cancels ride + accepted request in atomic batch
  const cancelRideBatch = driverDb.batch();
  cancelRideBatch.update(driverDb.collection("rides").doc("ride_2"), { status: "CANCELLED", updatedAt: nowPast(100) });
  cancelRideBatch.update(driverDb.collection("ride_requests").doc(reqId), { status: "CANCELLED", updatedAt: nowPast(100) });
  await assertSucceeds(cancelRideBatch.commit());
});

test("Safety reports are owner-scoped and immutable", async () => {
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    passengerDb.collection("safety_reports").doc("rep_1").set({
      reporterId: PASSENGER_UID,
      reportedUserId: DRIVER_UID,
      reportedUserName: "Alice Driver",
      reason: "Safety Check",
      details: "Test report",
      actionType: "REPORT",
      createdAt: nowPast(1000),
    })
  );

  await assertSucceeds(passengerDb.collection("safety_reports").where("reporterId", "==", PASSENGER_UID).get());
  await assertFails(otherDb.collection("safety_reports").doc("rep_1").get());
  await assertFails(passengerDb.collection("safety_reports").doc("rep_1").update({ reason: "Tampered" }));
  await assertFails(passengerDb.collection("safety_reports").doc("rep_1").delete());
});
