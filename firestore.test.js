const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_001";
const CHEF_UID = "chef_partner_101";
const CUSTOMER_UID = "customer_pune_202";
const OTHER_CUSTOMER_UID = "customer_pune_203";
const RIDER_UID = "rider_pune_303";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "anil.bhat2000@gmail.com",
    email_verified: true,
  });
}

function chefCtx() {
  return testEnv.authenticatedContext(CHEF_UID, {
    email: "chef.sunita@pune.in",
    email_verified: true,
  });
}

function customerCtx() {
  return testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "riya.deshmukh@pune.in",
    email_verified: true,
  });
}

function otherCustomerCtx() {
  return testEnv.authenticatedContext(OTHER_CUSTOMER_UID, {
    email: "arjun.kulkarni@pune.in",
    email_verified: true,
  });
}

function riderCtx() {
  return testEnv.authenticatedContext(RIDER_UID, {
    email: "rohan.rider@pune.in",
    email_verified: true,
  });
}

function validUserProfile(uid, role, ts, partnerVerified = false) {
  return {
    uid,
    email: `${uid}@apnirasoi.in`,
    displayName: "Pune User",
    role,
    partnerVerified,
    bankAccountMask: "",
    ifscCode: "",
    upiId: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validKitchen(ownerUid, ts, status = "PENDING", firstParty = false, featured = false) {
  return {
    userId: ownerUid,
    name: "Aai's Koregaon Rasoi",
    chefName: "Chef Sunita Joshi",
    cuisine: "Maharashtrian & Homestyle Thalis",
    story: "Freshly cooked Pune ghar ka khaana in reusable steel tiffins.",
    firstParty,
    verificationStatus: status,
    fssaiLicense: "FSSAI-MH-2026-411001",
    hygieneScore: 98,
    commissionPercent: 5.0,
    prepTimeMinutes: 18,
    rating: 4.9,
    reviewCount: 0,
    onlineOpen: true,
    featured,
    autoAcceptEnabled: true,
    autoDispatchEnabled: true,
    city: "Pune",
    cityTier: "METRO",
    counterPriceParity: true,
    reusableTiffinSupported: true,
    instagramHandle: "@aaiskoregaonrasoi",
    preOrderCutoff: "Lunch 11:00 AM • Dinner 6:30 PM",
    pricingModel: "LOW_FLEX_5_PCT",
    kitchenCamCaption: "Morning tadka prep live",
    gstNumber: "27AABCA4110M1Z5",
    organisationName: "Aai Home Foods Pune",
    contactPhone: "+919822011223",
    contactEmail: "sunita@pune.in",
    address: "Lane 6, Koregaon Park, Pune 411001",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMenuItem(ownerUid, kitchenId, ts) {
  return {
    userId: ownerUid,
    kitchenId,
    kitchenName: "Aai's Koregaon Rasoi",
    name: "Puneri Puran Poli & Katachi Amti Thali",
    description: "Warm ghee puran poli with heirloom katachi amti and steamed rice.",
    category: "Homestyle Thali",
    dietaryTag: "PURE_VEG",
    spiceLevel: "MILD",
    mealSlot: "LUNCH",
    portionSize: "480g • Serves 1",
    allergens: "Dairy, Gluten",
    priceCents: 21900,
    counterPriceCents: 21900,
    cogsCents: 7200,
    verifiedWeightGrams: 480,
    discountPercent: 0,
    inStock: true,
    todaysSpecial: true,
    stockQty: 20,
    parLevel: 25,
    caloriesKcal: 490,
    proteinGrams: 16,
    oilLevel: "Low Oil",
    glycemicNote: "Balanced GI",
    regionalStyle: "GHAR_KA_KHAANA",
    allTimeFavorite: true,
    photoData: "",
    photoPreset: "THALI",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReview(authorUid, kitchenId, ts, rating = 5) {
  return {
    userId: authorUid,
    kitchenId,
    kitchenName: "Aai's Koregaon Rasoi",
    reviewerName: "Riya Deshmukh",
    rating,
    tasteRating: 5,
    hygieneRating: 5,
    packagingRating: 5,
    comment: "Piping hot steel dabba in Kothrud — tastes just like home!",
    highlightTags: "Ghar Ka Swaad, Clean Steel Tiffin",
    dishOrdered: "Puneri Puran Poli & Katachi Amti Thali",
    verifiedOrder: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validOrder(customerUid, partnerUid, kitchenId, ts, status = "CONFIRMED") {
  return {
    userId: customerUid,
    partnerUserId: partnerUid,
    riderUserId: "",
    orderNumber: "AR-8421",
    kitchenId,
    kitchenName: "Aai's Koregaon Rasoi",
    channel: "DIRECT_APP",
    customerName: "Riya Deshmukh",
    deliveryAddress: "Flat 304, Gulmohar Residency, Kothrud, Pune - 411038",
    landmark: "Near Karve Statue",
    pincode: "411038",
    station: "EXPO",
    status,
    priority: "STANDARD",
    deliverySlot: "Instant (25-30m)",
    paymentMethod: "UPI",
    promoCode: "",
    discountCents: 0,
    subtotalCents: 21900,
    totalCents: 21900,
    commissionCents: 1095,
    riderPayoutCents: 5500,
    itemsSummary: "1x Puneri Puran Poli & Katachi Amti Thali",
    itemCount: 1,
    cookingInstructions: "Less spicy please",
    targetPrepMinutes: 18,
    actualPrepMinutes: 0,
    riderName: "",
    riderDistanceKm: 2.1,
    deliveryOtp: "4821",
    foodRating: 0,
    riderRating: 0,
    reviewNote: "",
    disputeFlagged: false,
    packagingType: "REUSABLE_TIFFIN",
    packagingFeeCents: 0,
    platformFeeCents: 0,
    riderTipCents: 2000,
    weatherBonusCents: 0,
    cogsCents: 7200,
    cityTier: "METRO",
    fleetProvider: "APNIRASOI_OWN",
    groupedKitchenCount: 1,
    kitchenLat: 18.5362,
    kitchenLng: 73.8940,
    customerLat: 18.5074,
    customerLng: 73.8077,
    courierLat: 18.5362,
    courierLng: 73.8940,
    courierHeading: 240.0,
    routeProgress: 0.0,
    liveTrackingActive: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSettlement(partnerUid, kitchenId, ts, status = "PENDING_REVIEW", utrNumber = "") {
  return {
    partnerUserId: partnerUid,
    kitchenId,
    kitchenName: "Aai's Koregaon Rasoi",
    organisationName: "Aai Home Foods Pune",
    gstNumber: "27AABCA4110M1Z5",
    weekLabel: "Week 14 • Apr 2026",
    periodStartMillis: Date.now() - 7 * 86400000,
    periodEndMillis: Date.now() - 1000,
    orderCount: 14,
    grossSalesCents: 306600,
    platformFeeCents: 15330,
    gstOnFeeCents: 2759,
    tdsCents: 3066,
    netPayoutCents: 285445,
    payoutStatus: status,
    utrNumber,
    bankAccountMask: "XXXX 8821",
    ifscCode: "HDFC0000148",
    upiId: "aairasoi.pune@okhdfcbank",
    invoiceNumber: "AR-SET-2026-W14",
    createdAt: ts,
    updatedAt: ts,
  };
}

async function seedRoleProfiles(ts) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("user_profiles").doc(CHEF_UID).set(validUserProfile(CHEF_UID, "CHEF_KDS", ts, true));
    await db.collection("user_profiles").doc(CUSTOMER_UID).set(validUserProfile(CUSTOMER_UID, "CUSTOMER", ts, false));
    await db.collection("user_profiles").doc(OTHER_CUSTOMER_UID).set(validUserProfile(OTHER_CUSTOMER_UID, "CUSTOMER", ts, false));
    await db.collection("user_profiles").doc(RIDER_UID).set(validUserProfile(RIDER_UID, "DELIVERY", ts, false));
  });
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

test("Unauthenticated users are denied all reads and writes across marketplace & private collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("marketplace_kitchens").get());
  await assertFails(unauth.collection("marketplace_menu_items").get());
  await assertFails(unauth.collection("marketplace_reviews").get());
  await assertFails(unauth.collection("marketplace_orders").get());
  await assertFails(unauth.collection("payout_settlements").get());
  await assertFails(unauth.collection("user_profiles").doc(CUSTOMER_UID).set(validUserProfile(CUSTOMER_UID, "CUSTOMER", ts)));
  await assertFails(unauth.collection("users").doc(CUSTOMER_UID).collection("addresses").get());
});

test("RBAC user_profiles enforces anti-escalation: non-admins cannot self-assign ADMIN or partnerVerified=true", async () => {
  const ts = new Date(Date.now() - 4000);
  const t2 = new Date(Date.now() - 1000);
  const custDb = customerCtx().firestore();
  const adminDb = adminCtx().firestore();

  // Customer can create own CUSTOMER profile
  await assertSucceeds(
    custDb.collection("user_profiles").doc(CUSTOMER_UID).set(validUserProfile(CUSTOMER_UID, "CUSTOMER", ts, false))
  );

  // Customer can switch to CHEF_KDS or DELIVERY, update bank details
  await assertSucceeds(
    custDb.collection("user_profiles").doc(CUSTOMER_UID).update({
      role: "CHEF_KDS",
      bankAccountMask: "XXXX 4490",
      ifscCode: "HDFC0000148",
      updatedAt: t2,
    })
  );

  // Customer CANNOT self-escalate to ADMIN
  await assertFails(
    custDb.collection("user_profiles").doc(CUSTOMER_UID).update({
      role: "ADMIN",
      updatedAt: t2,
    })
  );

  // Customer CANNOT self-verify partnerVerified=true
  await assertFails(
    custDb.collection("user_profiles").doc(CUSTOMER_UID).update({
      partnerVerified: true,
      updatedAt: t2,
    })
  );

  // Customer CANNOT list all user profiles or read another user's profile
  await assertFails(custDb.collection("user_profiles").get());

  // Bootstrap Admin can create own ADMIN profile and verify partners
  await assertSucceeds(
    adminDb.collection("user_profiles").doc(ADMIN_UID).set(validUserProfile(ADMIN_UID, "ADMIN", ts, true))
  );
  await assertSucceeds(
    adminDb.collection("user_profiles").doc(CUSTOMER_UID).update({
      partnerVerified: true,
      updatedAt: t2,
    })
  );
});

test("Shared marketplace kitchens & dishes: partner submits PENDING, Admin approves, and every customer reads live catalog", async () => {
  const ts = new Date(Date.now() - 5000);
  const t2 = new Date(Date.now() - 1000);
  await seedRoleProfiles(ts);

  const chefDb = chefCtx().firestore();
  const custDb = customerCtx().firestore();
  const adminDb = adminCtx().firestore();

  // Partner cannot self-approve a kitchen on creation
  await assertFails(
    chefDb.collection("marketplace_kitchens").doc("k_cheat").set(validKitchen(CHEF_UID, ts, "APPROVED"))
  );

  // Partner submits kitchen with verificationStatus=PENDING
  const kRef = chefDb.collection("marketplace_kitchens").doc("k_pune_1");
  await assertSucceeds(kRef.set(validKitchen(CHEF_UID, ts, "PENDING")));

  // Customer cannot read PENDING kitchen belonging to another user
  await assertFails(custDb.collection("marketplace_kitchens").doc("k_pune_1").get());

  // Partner cannot self-approve via update
  await assertFails(
    kRef.update({ verificationStatus: "APPROVED", updatedAt: t2 })
  );

  // Admin approves kitchen
  await assertSucceeds(
    adminDb.collection("marketplace_kitchens").doc("k_pune_1").update({
      verificationStatus: "APPROVED",
      onlineOpen: true,
      updatedAt: t2,
    })
  );

  // Now any Customer sees the approved kitchen via marketplace query
  await assertSucceeds(
    custDb.collection("marketplace_kitchens").where("verificationStatus", "==", "APPROVED").get()
  );

  // Partner publishes dish photo + details, updates, and Customer reads it
  const mRef = chefDb.collection("marketplace_menu_items").doc("dish_1");
  await assertSucceeds(mRef.set(validMenuItem(CHEF_UID, "k_pune_1", ts)));
  await assertSucceeds(custDb.collection("marketplace_menu_items").get());

  // Customer cannot modify or delete partner's dish
  await assertFails(custDb.collection("marketplace_menu_items").doc("dish_1").delete());

  // Partner can update & delete own dish
  await assertSucceeds(mRef.update({ inStock: false, stockQty: 0, updatedAt: t2 }));
  await assertSucceeds(mRef.delete());
});

test("Shared marketplace reviews: customers submit reviews, live average rating syncs to kitchen, and only author or Admin can delete", async () => {
  const ts = new Date(Date.now() - 5000);
  const t2 = new Date(Date.now() - 1000);
  await seedRoleProfiles(ts);

  const adminDb = adminCtx().firestore();
  const custDb = customerCtx().firestore();
  const otherCustDb = otherCustomerCtx().firestore();

  // Admin seeds approved Pune kitchen
  await assertSucceeds(
    adminDb.collection("marketplace_kitchens").doc("k_rev").set(validKitchen(CHEF_UID, ts, "APPROVED", true, true))
  );

  // Customer posts review
  const rRef = custDb.collection("marketplace_reviews").doc("rev_pune_1");
  await assertSucceeds(rRef.set(validReview(CUSTOMER_UID, "k_rev", ts, 5)));

  // Customer syncs recalculated average rating & reviewCount onto approved kitchen
  await assertSucceeds(
    custDb.collection("marketplace_kitchens").doc("k_rev").update({
      rating: 5.0,
      reviewCount: 1,
      updatedAt: t2,
    })
  );

  // Customer CANNOT tamper with kitchen commission or verificationStatus while syncing rating
  await assertFails(
    custDb.collection("marketplace_kitchens").doc("k_rev").update({
      rating: 5.0,
      reviewCount: 1,
      commissionPercent: 0.0,
      updatedAt: t2,
    })
  );

  // Other customer can read reviews, CANNOT delete first customer's review
  await assertSucceeds(otherCustDb.collection("marketplace_reviews").get());
  await assertFails(otherCustDb.collection("marketplace_reviews").doc("rev_pune_1").delete());

  // Out-of-range rating (0 or 6) rejected
  await assertFails(
    otherCustDb.collection("marketplace_reviews").doc("rev_bad").set(validReview(OTHER_CUSTOMER_UID, "k_rev", ts, 6))
  );

  // Author can delete own review
  await assertSucceeds(rRef.delete());
});

test("Multi-user order lifecycle: Customer places order, Chef prepares, Rider delivers with GPS, Customer rates post-delivery", async () => {
  const ts = new Date(Date.now() - 6000);
  const t1 = new Date(Date.now() - 3000);
  const t2 = new Date(Date.now() - 1000);
  await seedRoleProfiles(ts);

  const custDb = customerCtx().firestore();
  const otherCustDb = otherCustomerCtx().firestore();
  const chefDb = chefCtx().firestore();
  const riderDb = riderCtx().firestore();

  // Customer creates order targeting Chef's partnerUserId
  const orderRef = custDb.collection("marketplace_orders").doc("ord_multi_1");
  await assertSucceeds(orderRef.set(validOrder(CUSTOMER_UID, CHEF_UID, "k_pune_1", ts, "CONFIRMED")));

  // Another unrelated customer CANNOT read this order
  await assertFails(otherCustDb.collection("marketplace_orders").doc("ord_multi_1").get());

  // Chef partner reads and advances CONFIRMED -> PREPARING -> READY
  await assertSucceeds(chefDb.collection("marketplace_orders").where("partnerUserId", "==", CHEF_UID).get());
  await assertSucceeds(chefDb.collection("marketplace_orders").doc("ord_multi_1").update({
    status: "PREPARING",
    updatedAt: t1,
  }));
  await assertSucceeds(chefDb.collection("marketplace_orders").doc("ord_multi_1").update({
    status: "READY",
    actualPrepMinutes: 15,
    updatedAt: t1,
  }));

  // Delivery rider reads, dispatches with live GPS, and delivers
  await assertSucceeds(riderDb.collection("marketplace_orders").get());
  await assertSucceeds(riderDb.collection("marketplace_orders").doc("ord_multi_1").update({
    status: "OUT_FOR_DELIVERY",
    riderName: "Rohan Verma",
    riderUserId: RIDER_UID,
    courierLat: 18.5220,
    courierLng: 73.8510,
    courierHeading: 245.0,
    routeProgress: 0.45,
    liveTrackingActive: true,
    updatedAt: t1,
  }));
  await assertSucceeds(riderDb.collection("marketplace_orders").doc("ord_multi_1").update({
    status: "DELIVERED",
    routeProgress: 1.0,
    liveTrackingActive: false,
    updatedAt: t2,
  }));

  // Terminal lock: Rider cannot revert DELIVERED order back to PREPARING
  await assertFails(riderDb.collection("marketplace_orders").doc("ord_multi_1").update({
    status: "PREPARING",
    updatedAt: t2,
  }));

  // Customer submits post-delivery food & rider rating
  await assertSucceeds(orderRef.update({
    foodRating: 5,
    riderRating: 5,
    reviewNote: "Fresh and on time in Kothrud!",
    updatedAt: t2,
  }));
});

test("Partner Payout Settlements & GST ledger: Partner creates PENDING_REVIEW, cannot self-settle, Admin marks SETTLED with UTR", async () => {
  const ts = new Date(Date.now() - 5000);
  const t2 = new Date(Date.now() - 1000);
  await seedRoleProfiles(ts);

  const chefDb = chefCtx().firestore();
  const custDb = customerCtx().firestore();
  const adminDb = adminCtx().firestore();

  // Partner cannot create a pre-settled payout
  await assertFails(
    chefDb.collection("payout_settlements").doc("set_cheat").set(validSettlement(CHEF_UID, "k_pune_1", ts, "SETTLED", "UTR999"))
  );

  // Partner creates weekly PENDING_REVIEW statement
  const sRef = chefDb.collection("payout_settlements").doc("set_w14");
  await assertSucceeds(sRef.set(validSettlement(CHEF_UID, "k_pune_1", ts, "PENDING_REVIEW", "")));

  // Customer cannot read partner payout ledger
  await assertFails(custDb.collection("payout_settlements").doc("set_w14").get());

  // Partner can update bank account mask while PENDING_REVIEW
  await assertSucceeds(sRef.update({
    bankAccountMask: "XXXX 9912",
    ifscCode: "ICIC0000005",
    updatedAt: t2,
  }));

  // Partner CANNOT self-mark payout as SETTLED or inject a UTR
  await assertFails(sRef.update({
    payoutStatus: "SETTLED",
    utrNumber: "FAKEUTR123",
    updatedAt: t2,
  }));

  // Admin marks PROCESSING then SETTLED with verified bank UTR
  await assertSucceeds(
    adminDb.collection("payout_settlements").doc("set_w14").update({
      payoutStatus: "PROCESSING",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    adminDb.collection("payout_settlements").doc("set_w14").update({
      payoutStatus: "SETTLED",
      utrNumber: "HDFCN26041288412",
      updatedAt: t2,
    })
  );

  // Once SETTLED, partner cannot mutate bank details
  await assertFails(sRef.update({
    bankAccountMask: "XXXX 0000",
    updatedAt: t2,
  }));
});

test("Private user subcollections (saved Pune addresses & pantry inventory) remain strictly owner-isolated", async () => {
  const ts = new Date(Date.now() - 4000);
  const custDb = customerCtx().firestore();
  const otherDb = otherCustomerCtx().firestore();

  const validAddress = {
    userId: CUSTOMER_UID,
    labelType: "HOME",
    customLabel: "",
    recipientName: "Riya Deshmukh",
    contactPhone: "+91 98220 11223",
    houseFlatFloor: "Flat 304, Gulmohar Residency",
    streetArea: "Paud Road, Kothrud",
    landmark: "Near Karve Statue",
    city: "Pune",
    state: "Maharashtra",
    pincode: "411038",
    deliveryInstructions: "Ring bell once",
    defaultSelected: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("addresses").doc("addr_pune_1").set(validAddress)
  );
  await assertFails(
    otherDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get()
  );
  await assertFails(
    custDb.collection("users").doc(CUSTOMER_UID).collection("addresses").doc("addr_bad_pin").set({
      ...validAddress,
      pincode: "4110",
    })
  );
});

test("Sponsored ad bidding & Chef's Table dining reservations enforce role ownership and lifecycle guards", async () => {
  const ts = new Date(Date.now() - 5000);
  const t2 = new Date(Date.now() - 1000);
  await seedRoleProfiles(ts);

  const adminDb = adminCtx().firestore();
  const chefDb = chefCtx().firestore();
  const custDb = customerCtx().firestore();
  const otherCustDb = otherCustomerCtx().firestore();

  // Admin seeds approved Pune kitchen owned by CHEF_UID
  await assertSucceeds(
    adminDb.collection("marketplace_kitchens").doc("k_promo").set(validKitchen(CHEF_UID, ts, "APPROVED", false, false))
  );

  // Kitchen partner updates own sponsored search bid
  await assertSucceeds(
    chefDb.collection("marketplace_kitchens").doc("k_promo").update({
      sponsoredActive: true,
      sponsoredBidCents: 10000,
      updatedAt: t2,
    })
  );

  // Unrelated customer cannot mutate kitchen's sponsored bid
  await assertFails(
    custDb.collection("marketplace_kitchens").doc("k_promo").update({
      sponsoredActive: false,
      sponsoredBidCents: 0,
      updatedAt: t2,
    })
  );

  const validRes = {
    userId: CUSTOMER_UID,
    partnerUserId: CHEF_UID,
    kitchenId: "k_promo",
    kitchenName: "Aai's Koregaon Rasoi",
    guestName: "Riya Deshmukh",
    guestCount: 4,
    reservationDate: "Sat, 14 Dec",
    timeSlot: "7:30 PM Dinner",
    specialRequest: "Pure Veg Jain thali setup",
    status: "REQUESTED",
    createdAt: ts,
    updatedAt: ts,
  };

  // Customer cannot self-create CONFIRMED reservation
  await assertFails(
    custDb.collection("marketplace_reservations").doc("res_cheat").set({
      ...validRes,
      status: "CONFIRMED",
    })
  );

  // Customer books Chef's Table reservation with status=REQUESTED
  const resRef = custDb.collection("marketplace_reservations").doc("res_pune_1");
  await assertSucceeds(resRef.set(validRes));

  // Another unrelated customer CANNOT read this reservation
  await assertFails(otherCustDb.collection("marketplace_reservations").doc("res_pune_1").get());

  // Customer CANNOT self-confirm own reservation
  await assertFails(resRef.update({ status: "CONFIRMED", updatedAt: t2 }));

  // Kitchen partner reads and confirms reservation
  await assertSucceeds(
    chefDb.collection("marketplace_reservations").where("partnerUserId", "==", CHEF_UID).get()
  );
  await assertSucceeds(
    chefDb.collection("marketplace_reservations").doc("res_pune_1").update({
      status: "CONFIRMED",
      updatedAt: t2,
    })
  );

  // Customer can cancel own reservation
  await assertSucceeds(resRef.update({ status: "CANCELLED", updatedAt: t2 }));
});

