const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("trips").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      travelStyle: "Solo",
      preferredCurrency: "USD",
      homeAirport: "JFK",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, partial update, and cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      travelStyle: "Adventure",
      preferredCurrency: "USD",
      homeAirport: "SFO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "EUR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Trip and subcollections CRUD, updates, and shadow field rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const tripRef = alice.collection("users").doc(ALICE_UID).collection("trips").doc("trip_1");

  await assertSucceeds(
    tripRef.set({
      userId: ALICE_UID,
      title: "Kyoto Autumn",
      destination: "Kyoto",
      country: "Japan",
      startDate: "2026-10-12",
      endDate: "2026-10-18",
      budgetLimit: 3800,
      currency: "USD",
      travelStyle: "Culture",
      visibility: "private",
      coverKey: "japan",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tripRef.update({
      budgetLimit: 4200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    tripRef.collection("itinerary").doc("stop_1").set({
      userId: ALICE_UID,
      tripId: "trip_1",
      dayNumber: 1,
      sortOrder: 0,
      timeSlot: "09:00",
      title: "Fushimi Inari Shrine",
      category: "attraction",
      location: "Kyoto, Japan",
      travelMinutes: 25,
      cost: 0,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tripRef.collection("itinerary").doc("stop_1").update({
      timeSlot: "08:30",
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    tripRef.collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      tripId: "trip_1",
      title: "Shinkansen Pass",
      category: "transport",
      amount: 210.5,
      currency: "USD",
      splitCount: 2,
      paidBy: "Alice",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tripRef.collection("packing").doc("pack_1").set({
      userId: ALICE_UID,
      tripId: "trip_1",
      name: "Universal Adapter",
      category: "electronics",
      quantity: 1,
      packed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tripRef.collection("reservations").doc("res_1").set({
      userId: ALICE_UID,
      tripId: "trip_1",
      type: "hotel",
      provider: "Ace Hotel Kyoto",
      title: "Deluxe King Room",
      confirmationCode: "ACE-8821",
      dateTimeLabel: "Oct 12, 15:00",
      status: "confirmed",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    tripRef.collection("reservations").doc("res_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    tripRef.collection("documents").doc("doc_1").set({
      userId: ALICE_UID,
      tripId: "trip_1",
      title: "JR Rail Voucher",
      docType: "ticket",
      referenceNumber: "JR-9910",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    tripRef.collection("packing").doc("pack_bad").set({
      id: "pack_bad",
      userId: ALICE_UID,
      tripId: "trip_1",
      name: "Passport",
      category: "documents",
      quantity: 1,
      packed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject cross-user list/read/write
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("trips").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("trips").doc("trip_1").collection("expenses").get()
  );
});
