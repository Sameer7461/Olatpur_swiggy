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
const MONTH_ID = "2026-12";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write OdiBite data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.doc(`users/${ALICE_UID}/months/${MONTH_ID}`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/months/${MONTH_ID}`).set({
      userId: ALICE_UID,
      monthlyBudgetInr: 2800,
      dietMode: "BALANCED",
      vegDayIndices: [1, 4, 6],
      customPrices: {},
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection(`users/${ALICE_UID}/months/${MONTH_ID}/expenses`).get());
});

test("Owner can create and update MonthlyPlan with valid schema; rejects invalid bounds and shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const planRef = aliceDb.doc(`users/${ALICE_UID}/months/${MONTH_ID}`);

  await assertSucceeds(
    planRef.set({
      userId: ALICE_UID,
      monthlyBudgetInr: 2800,
      dietMode: "BALANCED",
      vegDayIndices: [1, 4, 6],
      customPrices: { egg: 7.5 },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    planRef.update({
      monthlyBudgetInr: 3200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Out-of-bounds budget rejected
  await assertFails(
    planRef.update({
      monthlyBudgetInr: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    planRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    planRef.update({
      monthlyBudgetInr: 3000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Shadow/ghost field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/months/2027-01`).set({
      userId: ALICE_UID,
      monthlyBudgetInr: 2800,
      dietMode: "BALANCED",
      vegDayIndices: [],
      customPrices: {},
      isPremium: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user access is strictly denied across all subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const created = new Date(Date.now() - 5000);
    await adminDb.doc(`users/${BOB_UID}/months/${MONTH_ID}`).set({
      userId: BOB_UID,
      monthlyBudgetInr: 3000,
      dietMode: "BALANCED",
      vegDayIndices: [1, 4],
      customPrices: {},
      createdAt: created,
      updatedAt: created,
    });
    await adminDb.doc(`users/${BOB_UID}/months/${MONTH_ID}/expenses/exp_1`).set({
      userId: BOB_UID,
      title: "Mustard oil",
      category: "OIL_SPICES",
      amountInr: 145,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/months/${MONTH_ID}`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/months/${MONTH_ID}/expenses`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/months/${MONTH_ID}/expenses/exp_1`).delete()
  );
});

test("Owner can manage DayMealSelection, Expenses, and BazaarCheckItem matching Kotlin models", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const dayRef = aliceDb.doc(`users/${ALICE_UID}/months/${MONTH_ID}/days/day_1`);

  await assertSucceeds(
    dayRef.set({
      userId: ALICE_UID,
      dayNumber: 1,
      lunchType: "NON_VEG",
      dinnerType: "VEG",
      lunchDone: false,
      dinnerDone: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Add AI swap fields and mark done
  await assertSucceeds(
    dayRef.update({
      lunchDone: true,
      lunchSwapTitle: "Egg Bhurji & Rice",
      lunchSwapCost: 36,
      lunchSwapProtein: 18,
      lunchSwapCalories: 520,
      lunchSwapPrepMin: 18,
      lunchSwapIngredients: ["2 eggs", "1 cup rice", "1 onion"],
      lunchSwapSteps: ["Cook rice", "Scramble eggs with onion"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid enum rejected
  await assertFails(
    dayRef.update({
      lunchType: "PESCATARIAN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Expense create & list
  const expRef = aliceDb.doc(`users/${ALICE_UID}/months/${MONTH_ID}/expenses/exp_1`);
  await assertSucceeds(
    expRef.set({
      userId: ALICE_UID,
      title: "5kg Usuna Rice",
      category: "RICE_GRAINS",
      amountInr: 200,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/months/${MONTH_ID}/expenses`).get()
  );

  // Extra @DocumentId id key rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/months/${MONTH_ID}/expenses/exp_2`).set({
      id: "exp_2",
      userId: ALICE_UID,
      title: "Tea",
      category: "SNACKS_OTHER",
      amountInr: 15,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bazaar check create & toggle
  const bazRef = aliceDb.doc(`users/${ALICE_UID}/months/${MONTH_ID}/bazaar/rice_usuna`);
  await assertSucceeds(
    bazRef.set({
      userId: ALICE_UID,
      itemKey: "rice_usuna",
      purchased: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bazRef.update({
      purchased: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/months/${MONTH_ID}/bazaar`).get()
  );
});

test("Hotel owners manage their own profile; other users cannot modify or delete", async () => {
  const HOTEL_OWNER_UID = "hotel_owner_1";
  const created = new Date(Date.now() - 5000);
  const hotelOwnerDb = testEnv.authenticatedContext(HOTEL_OWNER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const hotelRef = hotelOwnerDb.doc("hotels/aryan_hotels");
  await assertSucceeds(
    hotelRef.set({
      ownerUid: HOTEL_OWNER_UID,
      name: "Aryan Hotels",
      phone: "7870141912",
      deliveryOpen: true,
      deliveryFeeInr: 10,
      minOrderInr: 50,
      prepTimeLabel: "25–35 min",
      vegAvailable: true,
      nonVegAvailable: true,
      specialty: "Student thali, Egg curry & Fried rice",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Signed-in students can read hotel directory
  await assertSucceeds(aliceDb.collection("hotels").get());

  // Other user cannot overwrite hotel profile
  await assertFails(
    aliceDb.doc("hotels/aryan_hotels").update({
      deliveryOpen: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can toggle open/closed
  await assertSucceeds(
    hotelRef.update({
      deliveryOpen: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete forbidden
  await assertFails(hotelRef.delete());
});

test("Order lifecycle enforces student creation, routing check, owner transitions, and terminal locks", async () => {
  const HOTEL_OWNER_UID = "hotel_owner_1";
  const created = new Date(Date.now() - 5000);
  const hotelOwnerDb = testEnv.authenticatedContext(HOTEL_OWNER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc("hotels/aryan_hotels").set({
      ownerUid: HOTEL_OWNER_UID,
      name: "Aryan Hotels",
      phone: "7870141912",
      deliveryOpen: true,
      deliveryFeeInr: 10,
      minOrderInr: 50,
      prepTimeLabel: "25–35 min",
      vegAvailable: true,
      nonVegAvailable: true,
      specialty: "Student thali",
      createdAt: created,
      updatedAt: created,
    });
  });

  // Spoofed hotelOwnerUid rejected
  await assertFails(
    aliceDb.doc("orders/ord_bad").set({
      studentUid: ALICE_UID,
      studentName: "Alice",
      studentPhone: "9876543210",
      hostelAddress: "SVNIRTAR Ladies Hostel, Room 12",
      hotelId: "aryan_hotels",
      hotelName: "Aryan Hotels",
      hotelPhone: "7870141912",
      hotelOwnerUid: BOB_UID,
      itemsSummary: "1x Veg Thali",
      dietType: "VEG",
      totalInr: 70,
      status: "PLACED",
      paymentMode: "CASH_ON_DELIVERY",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid order creation by student
  const orderRef = aliceDb.doc("orders/ord_1");
  await assertSucceeds(
    orderRef.set({
      studentUid: ALICE_UID,
      studentName: "Alice",
      studentPhone: "9876543210",
      hostelAddress: "SVNIRTAR Ladies Hostel, Room 12",
      hotelId: "aryan_hotels",
      hotelName: "Aryan Hotels",
      hotelPhone: "7870141912",
      hotelOwnerUid: HOTEL_OWNER_UID,
      itemsSummary: "1x Egg Curry Meal (₹75)",
      dietType: "NON_VEG",
      totalInr: 85,
      status: "PLACED",
      paymentMode: "CASH_ON_DELIVERY",
      notes: "Call near gate",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Third party cannot read order
  await assertFails(bobDb.doc("orders/ord_1").get());

  // Student cannot accept their own order
  await assertFails(
    orderRef.update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Hotel owner advances PLACED -> ACCEPTED -> OUT_FOR_DELIVERY -> DELIVERED
  const ownerOrderRef = hotelOwnerDb.doc("orders/ord_1");
  await assertSucceeds(
    ownerOrderRef.update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    ownerOrderRef.update({
      status: "OUT_FOR_DELIVERY",
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    ownerOrderRef.update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locked against further changes
  await assertFails(
    ownerOrderRef.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage StudentBodyProfile; invalid bounds and cross-user reads denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const profileRef = aliceDb.doc(`users/${ALICE_UID}/profile/body`);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      weightKg: 68.5,
      heightCm: 172,
      targetWeightKg: 62,
      ageYears: 21,
      gender: "MALE",
      activityLevel: "MODERATE",
      nutritionGoal: "FAT_LOSS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid update to FAT_GAIN
  await assertSucceeds(
    profileRef.update({
      nutritionGoal: "FAT_GAIN",
      targetWeightKg: 74,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid goal enum rejected
  await assertFails(
    profileRef.update({
      nutritionGoal: "SUPER_BULK",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.doc(`users/${ALICE_UID}/profile/body`).get());
});

test("Hotel upiId and order paymentStatus transitions enforce student vs owner roles", async () => {
  const HOTEL_OWNER_UID = "hotel_owner_1";
  const created = new Date(Date.now() - 5000);
  const hotelOwnerDb = testEnv.authenticatedContext(HOTEL_OWNER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const hotelRef = hotelOwnerDb.doc("hotels/aryan_hotels");
  await assertSucceeds(
    hotelRef.set({
      ownerUid: HOTEL_OWNER_UID,
      name: "Aryan Hotels",
      phone: "7870141912",
      upiId: "aryanhotels@okaxis",
      deliveryOpen: true,
      deliveryFeeInr: 10,
      minOrderInr: 50,
      prepTimeLabel: "25–35 min",
      vegAvailable: true,
      nonVegAvailable: true,
      specialty: "Student thali",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student creates UPI online order with UNPAID status
  const orderRef = aliceDb.doc("orders/ord_upi_1");
  await assertSucceeds(
    orderRef.set({
      studentUid: ALICE_UID,
      studentName: "Alice",
      studentPhone: "9876543210",
      hostelAddress: "SVNIRTAR Ladies Hostel, Room 12",
      hotelId: "aryan_hotels",
      hotelName: "Aryan Hotels",
      hotelPhone: "7870141912",
      hotelUpiId: "aryanhotels@okaxis",
      hotelOwnerUid: HOTEL_OWNER_UID,
      itemsSummary: "1x Egg Curry Meal (₹75)",
      dietType: "NON_VEG",
      totalInr: 85,
      status: "PLACED",
      paymentMode: "UPI_ONLINE",
      paymentStatus: "UNPAID",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student cannot directly mark payment as CONFIRMED
  await assertFails(
    orderRef.update({
      paymentStatus: "CONFIRMED",
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Student marks payment as PAID_CLAIMED
  await assertSucceeds(
    orderRef.update({
      paymentStatus: "PAID_CLAIMED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Hotel owner confirms payment receipt
  await assertSucceeds(
    hotelOwnerDb.doc("orders/ord_upi_1").update({
      paymentStatus: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

