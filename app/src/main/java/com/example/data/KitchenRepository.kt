package com.example.data

import android.content.Context
import com.example.R
import com.example.maps.OrderGeoTracker
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max
import kotlin.random.Random

class KitchenRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "anil.bhat2000@gmail.com"
        const val COL_USER_PROFILES = "user_profiles"
        const val COL_KITCHENS = "marketplace_kitchens"
        const val COL_MENU_ITEMS = "marketplace_menu_items"
        const val COL_REVIEWS = "marketplace_reviews"
        const val COL_ORDERS = "marketplace_orders"
        const val COL_SUBSCRIPTIONS = "marketplace_subscriptions"
        const val COL_PROMOS = "marketplace_promos"
        const val COL_GRIEVANCES = "marketplace_grievances"
        const val COL_PAYOUT_SETTLEMENTS = "payout_settlements"
        const val COL_RESERVATIONS = "marketplace_reservations"
        const val COL_RIDER_APPLICATIONS = "delivery_partner_applications"
        const val COL_DEVICE_FINGERPRINTS = "device_fingerprints"
        const val SUBCOL_PAYMENT_METHODS = "payment_methods"
    }

    fun isCurrentUserBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email?.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) == true && user.isEmailVerified
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun userCollection(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private inline fun <reified T> observeQuery(
        query: Query,
        path: String,
        uid: String
    ): Flow<List<T>> = query
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(
                T::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    private inline fun <reified T> observeUserCollection(collectionName: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(observeQuery(userCollection(uid, collectionName), path, uid))
    }

    // --- RBAC USER ACCOUNT PROFILE ---
    fun observeUserProfile(): Flow<UserAccountProfile?> = flow {
        val uid = requireUserId()
        val path = "$COL_USER_PROFILES/$uid"
        emitAll(
            db.collection(COL_USER_PROFILES)
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserAccountProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        requestedRole: PortalRole? = null,
        deviceFingerprintHash: String = "",
        deviceTrustLabel: String = ""
    ): Result<UserAccountProfile> {
        val user = auth.currentUser
        val uid = user?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val docPath = "$COL_USER_PROFILES/$uid"
        return try {
            val isBootstrap = isCurrentUserBootstrapAdmin()
            val docRef = db.collection(COL_USER_PROFILES).document(uid)
            val snap = docRef.get().await()
            val email = user.email.orEmpty().trim().take(120)
            val phone = user.phoneNumber.orEmpty().trim().take(24)
            val rawName = user.displayName.orEmpty().trim().take(80)
            val displayName = rawName.ifEmpty {
                email.substringBefore("@").ifBlank { "ApniRasoi User" }
            }
            val cleanFp = deviceFingerprintHash.trim().take(64)
            val cleanTrustLabel = deviceTrustLabel.trim().take(80)

            if (!snap.exists()) {
                val safeRole = if (isBootstrap) {
                    PortalRole.ADMIN
                } else {
                    when (requestedRole) {
                        PortalRole.CHEF_KDS -> PortalRole.CHEF_KDS
                        PortalRole.DELIVERY -> PortalRole.DELIVERY
                        else -> PortalRole.CUSTOMER
                    }
                }
                // Brand-new Customer accounts (especially Phone OTP without full name yet) are prompted for Basic Profile Setup
                val needsSetup = safeRole == PortalRole.CUSTOMER && !isBootstrap && rawName.isBlank()
                val payload = mapOf(
                    "uid" to uid,
                    "email" to email,
                    "phoneNumber" to phone,
                    "displayName" to displayName,
                    "role" to safeRole.name,
                    "partnerVerified" to isBootstrap,
                    "profileCompleted" to !needsSetup,
                    "firstOrderPromoUsed" to false,
                    "deviceFingerprintHash" to cleanFp,
                    "deviceTrustLabel" to cleanTrustLabel,
                    "bankAccountMask" to "",
                    "ifscCode" to "",
                    "upiId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserAccountProfile(
                        id = uid,
                        uid = uid,
                        email = email,
                        phoneNumber = phone,
                        displayName = displayName,
                        role = safeRole.name,
                        partnerVerified = isBootstrap,
                        profileCompleted = !needsSetup,
                        firstOrderPromoUsed = false,
                        deviceFingerprintHash = cleanFp,
                        deviceTrustLabel = cleanTrustLabel
                    )
                )
            } else {
                val existing = snap.toObject(
                    UserAccountProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserAccountProfile(id = uid, uid = uid, email = email, phoneNumber = phone, displayName = displayName)

                val updates = mutableMapOf<String, Any>()
                if (cleanFp.isNotEmpty() && existing.deviceFingerprintHash != cleanFp) {
                    updates["deviceFingerprintHash"] = cleanFp
                }
                if (cleanTrustLabel.isNotEmpty() && existing.deviceTrustLabel != cleanTrustLabel) {
                    updates["deviceTrustLabel"] = cleanTrustLabel
                }
                if (phone.isNotEmpty() && existing.phoneNumber.isBlank()) {
                    updates["phoneNumber"] = phone
                }

                if (isBootstrap && existing.roleEnum != PortalRole.ADMIN) {
                    updates["role"] = PortalRole.ADMIN.name
                    updates["partnerVerified"] = true
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates).await()
                    Result.success(
                        existing.copy(
                            role = PortalRole.ADMIN.name,
                            partnerVerified = true,
                            deviceFingerprintHash = cleanFp.ifEmpty { existing.deviceFingerprintHash },
                            deviceTrustLabel = cleanTrustLabel.ifEmpty { existing.deviceTrustLabel }
                        )
                    )
                } else if (
                    !isBootstrap &&
                    existing.roleEnum != PortalRole.ADMIN &&
                    requestedRole != null &&
                    requestedRole != PortalRole.ADMIN &&
                    requestedRole != existing.roleEnum
                ) {
                    updates["role"] = requestedRole.name
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates).await()
                    Result.success(
                        existing.copy(
                            role = requestedRole.name,
                            deviceFingerprintHash = cleanFp.ifEmpty { existing.deviceFingerprintHash },
                            deviceTrustLabel = cleanTrustLabel.ifEmpty { existing.deviceTrustLabel }
                        )
                    )
                } else if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates).await()
                    Result.success(
                        existing.copy(
                            phoneNumber = phone.ifEmpty { existing.phoneNumber },
                            deviceFingerprintHash = cleanFp.ifEmpty { existing.deviceFingerprintHash },
                            deviceTrustLabel = cleanTrustLabel.ifEmpty { existing.deviceTrustLabel }
                        )
                    )
                } else {
                    Result.success(existing)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeCustomerProfileSetup(
        fullName: String,
        email: String,
        phoneNumber: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val docPath = "$COL_USER_PROFILES/$uid"
        return try {
            val cleanName = fullName.trim().take(80)
            if (cleanName.length < 2) {
                return Result.failure(IllegalArgumentException("Please enter your full name."))
            }
            val cleanEmail = email.trim().take(120)
            val cleanPhone = phoneNumber.trim().take(24)
            val docRef = db.collection(COL_USER_PROFILES).document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserProfile(PortalRole.CUSTOMER).getOrThrow()
            }
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "phoneNumber" to cleanPhone,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- RBI-COMPLIANT TOKENIZED CUSTOMER PAYMENT METHODS ---
    fun observeSavedPaymentMethods(): Flow<List<SavedPaymentMethod>> =
        observeUserCollection(SUBCOL_PAYMENT_METHODS)

    suspend fun saveTokenizedPaymentMethod(
        methodType: SavedPaymentMethodType,
        networkToken: String,
        cardNetwork: String,
        last4: String,
        upiHandle: String,
        expiryLabel: String,
        nickname: String,
        defaultMethod: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val col = userCollection(uid, SUBCOL_PAYMENT_METHODS)
        val docRef = col.document()
        val path = "users/$uid/$SUBCOL_PAYMENT_METHODS/${docRef.id}"
        return try {
            if (defaultMethod) {
                val existingDefaults = col.whereEqualTo("defaultMethod", true).get().await()
                existingDefaults.documents.forEach { d ->
                    d.reference.update(
                        mapOf(
                            "defaultMethod" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            val payload = mapOf(
                "userId" to uid,
                "methodType" to methodType.name,
                "networkToken" to networkToken.trim().take(96),
                "cardNetwork" to cardNetwork.trim().take(24),
                "last4" to last4.filter { it.isDigit() }.take(4),
                "upiHandle" to upiHandle.trim().take(64),
                "expiryLabel" to expiryLabel.trim().take(10),
                "nickname" to nickname.trim().take(48),
                "defaultMethod" to defaultMethod,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedPaymentMethod(methodId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val path = "users/$uid/$SUBCOL_PAYMENT_METHODS/$methodId"
        return try {
            userCollection(uid, SUBCOL_PAYMENT_METHODS).document(methodId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DEVICE FINGERPRINTING & PROMO-CODE ABUSE PREVENTION ---
    suspend fun registerDeviceFingerprint(
        fingerprintHash: String,
        deviceLabel: String,
        networkTag: String
    ): Result<DeviceFingerprintRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanHash = fingerprintHash.trim().take(64)
        if (cleanHash.isEmpty()) return Result.failure(IllegalArgumentException("Invalid device fingerprint."))
        val path = "$COL_DEVICE_FINGERPRINTS/$cleanHash"
        return try {
            val docRef = db.collection(COL_DEVICE_FINGERPRINTS).document(cleanHash)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "fingerprintHash" to cleanHash,
                    "firstOwnerUid" to uid,
                    "lastOwnerUid" to uid,
                    "promoClaimed" to false,
                    "linkedAccountCount" to 1L,
                    "deviceLabel" to deviceLabel.trim().take(64),
                    "networkTag" to networkTag.trim().take(64),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    DeviceFingerprintRecord(
                        id = cleanHash,
                        fingerprintHash = cleanHash,
                        firstOwnerUid = uid,
                        lastOwnerUid = uid,
                        promoClaimed = false,
                        linkedAccountCount = 1L,
                        deviceLabel = deviceLabel.trim().take(64),
                        networkTag = networkTag.trim().take(64)
                    )
                )
            } else {
                val existing = snap.toObject(
                    DeviceFingerprintRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: DeviceFingerprintRecord(id = cleanHash, fingerprintHash = cleanHash, firstOwnerUid = uid, lastOwnerUid = uid)
                val newAccountCount = if (existing.lastOwnerUid != uid && existing.firstOwnerUid != uid) {
                    (existing.linkedAccountCount + 1L).coerceAtMost(100L)
                } else {
                    existing.linkedAccountCount.coerceAtLeast(1L)
                }
                docRef.update(
                    mapOf(
                        "lastOwnerUid" to uid,
                        "linkedAccountCount" to newAccountCount,
                        "deviceLabel" to deviceLabel.trim().take(64),
                        "networkTag" to networkTag.trim().take(64),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    existing.copy(
                        lastOwnerUid = uid,
                        linkedAccountCount = newAccountCount,
                        deviceLabel = deviceLabel.trim().take(64),
                        networkTag = networkTag.trim().take(64)
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markDevicePromoClaimed(fingerprintHash: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanHash = fingerprintHash.trim().take(64)
        if (cleanHash.isEmpty()) return Result.success(Unit)
        val path = "$COL_DEVICE_FINGERPRINTS/$cleanHash"
        return try {
            val docRef = db.collection(COL_DEVICE_FINGERPRINTS).document(cleanHash)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "lastOwnerUid" to uid,
                        "promoClaimed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val userRef = db.collection(COL_USER_PROFILES).document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                userRef.update(
                    mapOf(
                        "firstOrderPromoUsed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleSelfService(targetRole: PortalRole): Result<PortalRole> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val docPath = "$COL_USER_PROFILES/$uid"
        return try {
            val isBootstrap = isCurrentUserBootstrapAdmin()
            val resolvedRole = if (targetRole == PortalRole.ADMIN && !isBootstrap) {
                return Result.failure(IllegalArgumentException("Admin access is restricted to verified platform administrators."))
            } else {
                targetRole
            }
            val docRef = db.collection(COL_USER_PROFILES).document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserProfile(resolvedRole).getOrThrow()
            } else {
                docRef.update(
                    mapOf(
                        "role" to resolvedRole.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(resolvedRole)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePartnerBankDetails(
        bankAccountMask: String,
        ifscCode: String,
        upiId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val docPath = "$COL_USER_PROFILES/$uid"
        return try {
            val cleanMask = bankAccountMask.trim().take(32)
            val cleanIfsc = ifscCode.trim().uppercase().take(16)
            val cleanUpi = upiId.trim().take(64)
            require(cleanMask.isNotEmpty() || cleanUpi.isNotEmpty()) {
                "Enter a bank account number or UPI ID for payouts."
            }
            val docRef = db.collection(COL_USER_PROFILES).document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserProfile(PortalRole.CHEF_KDS).getOrThrow()
            }
            docRef.update(
                mapOf(
                    "bankAccountMask" to cleanMask,
                    "ifscCode" to cleanIfsc,
                    "upiId" to cleanUpi,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- SHARED MARKETPLACE ROLE-ALIGNED OBSERVERS ---
    fun observeKitchens(role: PortalRole, isAdmin: Boolean): Flow<List<KitchenPartner>> = flow {
        val uid = requireUserId()
        val col = db.collection(COL_KITCHENS)
        when {
            isAdmin -> emitAll(observeQuery(col, COL_KITCHENS, uid))
            role == PortalRole.CHEF_KDS -> {
                val approvedFlow = observeQuery<KitchenPartner>(
                    col.whereEqualTo("verificationStatus", VerificationStatus.APPROVED.name),
                    "$COL_KITCHENS[approved]",
                    uid
                )
                val ownFlow = observeQuery<KitchenPartner>(
                    col.whereEqualTo("userId", uid),
                    "$COL_KITCHENS[own]",
                    uid
                )
                emitAll(
                    combine(approvedFlow, ownFlow) { approved, own ->
                        (own + approved).distinctBy { it.id }
                    }
                )
            }
            else -> emitAll(
                observeQuery(
                    col.whereEqualTo("verificationStatus", VerificationStatus.APPROVED.name),
                    "$COL_KITCHENS[approved]",
                    uid
                )
            )
        }
    }

    fun observeMenuItems(): Flow<List<DailyMenuItem>> = flow {
        val uid = requireUserId()
        emitAll(observeQuery(db.collection(COL_MENU_ITEMS), COL_MENU_ITEMS, uid))
    }

    fun observeOrders(role: PortalRole, isAdmin: Boolean): Flow<List<KitchenOrder>> = flow {
        val uid = requireUserId()
        val col = db.collection(COL_ORDERS)
        when {
            isAdmin || role == PortalRole.DELIVERY -> emitAll(observeQuery(col, COL_ORDERS, uid))
            role == PortalRole.CHEF_KDS -> {
                val partnerOrders = observeQuery<KitchenOrder>(
                    col.whereEqualTo("partnerUserId", uid),
                    "$COL_ORDERS[partner]",
                    uid
                )
                val customerOrders = observeQuery<KitchenOrder>(
                    col.whereEqualTo("userId", uid),
                    "$COL_ORDERS[customer]",
                    uid
                )
                emitAll(
                    combine(partnerOrders, customerOrders) { partner, own ->
                        (partner + own).distinctBy { it.id }
                    }
                )
            }
            else -> emitAll(
                observeQuery(
                    col.whereEqualTo("userId", uid),
                    "$COL_ORDERS[customer]",
                    uid
                )
            )
        }
    }

    fun observeInventory(): Flow<List<InventoryItem>> = observeUserCollection("inventory")

    fun observePromos(): Flow<List<PromoCode>> = flow {
        val uid = requireUserId()
        emitAll(observeQuery(db.collection(COL_PROMOS), COL_PROMOS, uid))
    }

    fun observeGrievances(isAdmin: Boolean): Flow<List<GrievanceTicket>> = flow {
        val uid = requireUserId()
        val col = db.collection(COL_GRIEVANCES)
        val query: Query = if (isAdmin) col else col.whereEqualTo("userId", uid)
        emitAll(observeQuery(query, COL_GRIEVANCES, uid))
    }

    fun observeSubscriptions(): Flow<List<MealSubscriptionPlan>> = flow {
        val uid = requireUserId()
        emitAll(observeQuery(db.collection(COL_SUBSCRIPTIONS), COL_SUBSCRIPTIONS, uid))
    }

    fun observePayoutSettlements(isAdmin: Boolean): Flow<List<PayoutSettlement>> = flow {
        val uid = requireUserId()
        val col = db.collection(COL_PAYOUT_SETTLEMENTS)
        val query: Query = if (isAdmin) col else col.whereEqualTo("partnerUserId", uid)
        emitAll(observeQuery(query, COL_PAYOUT_SETTLEMENTS, uid))
    }

    fun observeDiningReservations(role: PortalRole, isAdmin: Boolean): Flow<List<DiningReservation>> = flow {
        val uid = requireUserId()
        val col = db.collection(COL_RESERVATIONS)
        when {
            isAdmin -> emitAll(observeQuery(col, COL_RESERVATIONS, uid))
            role == PortalRole.CHEF_KDS -> {
                val partnerFlow = observeQuery<DiningReservation>(
                    col.whereEqualTo("partnerUserId", uid),
                    "$COL_RESERVATIONS[partner]",
                    uid
                )
                val customerFlow = observeQuery<DiningReservation>(
                    col.whereEqualTo("userId", uid),
                    "$COL_RESERVATIONS[customer]",
                    uid
                )
                emitAll(
                    combine(partnerFlow, customerFlow) { partner, own ->
                        (partner + own).distinctBy { it.id }
                    }
                )
            }
            else -> emitAll(
                observeQuery(
                    col.whereEqualTo("userId", uid),
                    "$COL_RESERVATIONS[customer]",
                    uid
                )
            )
        }
    }

    fun observeDeliveryAddresses(): Flow<List<CustomerDeliveryAddress>> = observeUserCollection("addresses")

    // --- DELIVERY PARTNER 6-STEP REGISTRATION & BGV ---
    fun observeMyDeliveryPartnerApplication(): Flow<DeliveryPartnerApplication?> = flow {
        val uid = requireUserId()
        val path = "$COL_RIDER_APPLICATIONS/$uid"
        emitAll(
            db.collection(COL_RIDER_APPLICATIONS)
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            DeliveryPartnerApplication::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllDeliveryPartnerApplications(isAdmin: Boolean): Flow<List<DeliveryPartnerApplication>> = flow {
        val uid = requireUserId()
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeQuery<DeliveryPartnerApplication>(
                db.collection(COL_RIDER_APPLICATIONS),
                COL_RIDER_APPLICATIONS,
                uid
            ).map { list ->
                list.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
        )
    }

    suspend fun saveDeliveryPartnerApplication(app: DeliveryPartnerApplication): Result<Unit> {
        var docPath = COL_RIDER_APPLICATIONS
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COL_RIDER_APPLICATIONS).document(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            val isAdmin = isCurrentUserBootstrapAdmin()
            val existingBgv = existingSnap.getString("bgvStatus")
            val safeBgv = when {
                isAdmin -> app.bgvEnum.name
                app.bgvEnum == RiderBgvStatus.APPROVED && existingBgv != RiderBgvStatus.APPROVED.name -> RiderBgvStatus.BGV_IN_PROGRESS.name
                else -> app.bgvEnum.name
            }

            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "preferredLanguage" to app.preferredLanguage.trim().ifBlank { "English" }.take(32),
                "fullName" to app.fullName.trim().take(80),
                "ageYears" to app.ageYears.coerceIn(18L, 80L),
                "mobileNumber" to app.mobileNumber.trim().take(24),
                "mobileOtpVerified" to app.mobileOtpVerified,
                "deviceEligible" to app.deviceEligible,
                "city" to app.city.trim().ifBlank { "Pune" }.take(40),
                "deliveryZone" to app.deliveryZone.trim().ifBlank { "Hadapsar" }.take(60),
                "vehicleType" to app.vehicleEnum.name,
                "aadhaarMasked" to app.aadhaarMasked.trim().take(24),
                "aadhaarStatus" to app.aadhaarStatusEnum.name,
                "panNumber" to app.panNumber.trim().uppercase().take(16),
                "panStatus" to app.panStatusEnum.name,
                "bankAccountMask" to app.bankAccountMask.trim().take(32),
                "ifscCode" to app.ifscCode.trim().uppercase().take(16),
                "bankProofStatus" to app.bankStatusEnum.name,
                "drivingLicenseNumber" to app.drivingLicenseNumber.trim().uppercase().take(32),
                "dlStatus" to app.dlStatusEnum.name,
                "vehicleRcNumber" to app.vehicleRcNumber.trim().uppercase().take(24),
                "rcStatus" to app.rcStatusEnum.name,
                "vehicleInsuranceNumber" to app.vehicleInsuranceNumber.trim().uppercase().take(32),
                "insuranceStatus" to app.insuranceStatusEnum.name,
                "selfieStatus" to app.selfieStatusEnum.name,
                "onboardingFeeRupees" to app.onboardingFeeRupees.coerceIn(0L, 25000L),
                "feePaymentMode" to app.paymentModeEnum.name,
                "feePaid" to app.feePaid,
                "feeReceiptId" to app.feeReceiptId.trim().take(40),
                "kitFulfillmentMode" to app.kitFulfillmentEnum.name,
                "kitShippingAddress" to app.kitShippingAddress.trim().take(200),
                "kitPickupHub" to app.kitPickupHub.trim().take(100),
                "tshirtSize" to app.tshirtSize.trim().ifBlank { "L" }.take(8),
                "kitOrdered" to app.kitOrdered,
                "trainingPickupDone" to app.trainingPickupDone,
                "trainingHandoffDone" to app.trainingHandoffDone,
                "trainingSafetyDone" to app.trainingSafetyDone,
                "currentStep" to app.currentStep.coerceIn(1L, 6L),
                "bgvStatus" to safeBgv,
                "reviewNote" to app.reviewNote.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap.exists()) {
                val createdAtVal = existingSnap.getTimestamp("createdAt")
                if (createdAtVal != null) {
                    payload["createdAt"] = createdAtVal
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewDeliveryPartnerBgv(
        applicantUserId: String,
        status: RiderBgvStatus,
        reviewNote: String
    ): Result<Unit> {
        val docPath = "$COL_RIDER_APPLICATIONS/$applicantUserId"
        return try {
            requireUserId()
            db.collection(COL_RIDER_APPLICATIONS)
                .document(applicantUserId)
                .update(
                    mapOf(
                        "bgvStatus" to status.name,
                        "currentStep" to 6L,
                        "reviewNote" to reviewNote.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Real-time Firestore listener for the signed-in customer's own order history.
     * Sorted descending by createdAt in Kotlin (avoids composite index requirement).
     */
    fun observeCustomerOrderHistory(): Flow<List<KitchenOrder>> = flow {
        val uid = requireUserId()
        val path = "$COL_ORDERS[userId=$uid]"
        emitAll(
            observeQuery<KitchenOrder>(
                db.collection(COL_ORDERS).whereEqualTo("userId", uid),
                path,
                uid
            ).map { list ->
                list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    /**
     * One-shot Firestore fetch of the customer's orders ordered newest-first in Kotlin.
     */
    suspend fun fetchPastOrders(): Result<List<KitchenOrder>> {
        val uid = auth.currentUser?.uid
        val path = "$COL_ORDERS[userId=${uid ?: "unauth"}]"
        return try {
            val activeUid = requireUserId()
            val snapshot = db.collection(COL_ORDERS)
                .whereEqualTo("userId", activeUid)
                .get()
                .await()
            val orders = snapshot.toObjects(
                KitchenOrder::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(orders)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Real-time Firestore listener for customer reviews across all shared marketplace kitchens.
     */
    fun observeKitchenReviews(): Flow<List<KitchenReview>> = flow {
        val uid = requireUserId()
        emitAll(
            observeQuery<KitchenReview>(
                db.collection(COL_REVIEWS),
                COL_REVIEWS,
                uid
            ).map { list ->
                list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    /**
     * Persists a customer review for a specific kitchen partner into shared marketplace_reviews
     * and automatically recalculates & syncs the kitchen's live average rating and review count.
     */
    suspend fun submitKitchenReview(
        kitchenId: String,
        kitchenName: String,
        reviewerName: String,
        rating: Int,
        tasteRating: Int = rating,
        hygieneRating: Int = rating,
        packagingRating: Int = rating,
        comment: String,
        highlightTags: List<String> = emptyList(),
        dishOrdered: String = "",
        verifiedOrder: Boolean = false
    ): Result<Pair<String, Double>> {
        var docPath = COL_REVIEWS
        return try {
            val uid = requireUserId()
            val cleanKitchenId = kitchenId.trim().take(80)
            val cleanKitchenName = kitchenName.trim().take(80)
            val cleanReviewer = reviewerName.trim().take(60).ifEmpty { "ApniRasoi Diner" }
            val cleanRating = rating.coerceIn(1, 5)
            val cleanTaste = tasteRating.coerceIn(1, 5)
            val cleanHygiene = hygieneRating.coerceIn(1, 5)
            val cleanPackaging = packagingRating.coerceIn(1, 5)
            val cleanComment = comment.trim().take(400)
            val cleanTags = highlightTags
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
                .take(160)
            val cleanDish = dishOrdered.trim().take(100)

            require(cleanKitchenId.isNotEmpty()) { "Kitchen partner ID is required." }
            require(cleanKitchenName.isNotEmpty()) { "Kitchen name is required." }

            val docRef = db.collection(COL_REVIEWS).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "kitchenId" to cleanKitchenId,
                "kitchenName" to cleanKitchenName,
                "reviewerName" to cleanReviewer,
                "rating" to cleanRating,
                "tasteRating" to cleanTaste,
                "hygieneRating" to cleanHygiene,
                "packagingRating" to cleanPackaging,
                "comment" to cleanComment,
                "highlightTags" to cleanTags,
                "dishOrdered" to cleanDish,
                "verifiedOrder" to verifiedOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val updatedAverage = recalculateAndSyncKitchenRating(cleanKitchenId)
            Result.success(docRef.id to updatedAverage)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteKitchenReview(reviewId: String, kitchenId: String): Result<Unit> {
        var docPath = "$COL_REVIEWS/$reviewId"
        return try {
            requireUserId()
            require(reviewId.isNotBlank()) { "Review ID is required." }
            val docRef = db.collection(COL_REVIEWS).document(reviewId)
            docPath = docRef.path
            docRef.delete().await()
            if (kitchenId.isNotBlank()) {
                recalculateAndSyncKitchenRating(kitchenId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun recalculateAndSyncKitchenRating(kitchenId: String): Double {
        val snapshot = db.collection(COL_REVIEWS)
            .whereEqualTo("kitchenId", kitchenId)
            .get()
            .await()
        val reviews = snapshot.toObjects(
            KitchenReview::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        val count = reviews.size
        val average = if (count > 0) {
            val raw = reviews.map { it.rating.toDouble() }.average()
            kotlin.math.round(raw * 10.0) / 10.0
        } else {
            4.8
        }
        val kitchenRef = db.collection(COL_KITCHENS).document(kitchenId)
        val kitchenSnap = kitchenRef.get().await()
        if (kitchenSnap.exists() && kitchenSnap.getString("verificationStatus") == VerificationStatus.APPROVED.name) {
            kitchenRef.update(
                mapOf(
                    "rating" to average.coerceIn(0.0, 5.0),
                    "reviewCount" to count,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        return average
    }

    /**
     * Real-time document-level Firestore snapshot listener for a single tracked order.
     */
    fun observeOrder(orderId: String): Flow<KitchenOrder?> = flow {
        val uid = requireUserId()
        require(orderId.isNotBlank()) { "Order ID is required for live tracking." }
        val path = "$COL_ORDERS/$orderId"
        emitAll(
            db.collection(COL_ORDERS)
                .document(orderId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        KitchenOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // --- KITCHENS ---
    suspend fun createKitchen(
        name: String,
        chefName: String,
        cuisine: String,
        story: String,
        firstParty: Boolean,
        fssaiLicense: String,
        commissionPercent: Double,
        prepTimeMinutes: Int,
        city: String = "Pune",
        cityTier: CityTier = CityTier.TIER_2,
        counterPriceParity: Boolean = true,
        reusableTiffinSupported: Boolean = true,
        verificationStatus: VerificationStatus = if (firstParty) VerificationStatus.APPROVED else VerificationStatus.PENDING,
        hygieneScore: Int = 96,
        featured: Boolean = firstParty,
        instagramHandle: String = "",
        preOrderCutoff: String = "Order by 9 AM for 1 PM Lunch",
        pricingModel: PartnerPricingModel = PartnerPricingModel.LOW_FLEX_5_PCT,
        kitchenCamCaption: String = "7:30 AM Live Prep • Sanitized steel tiffins & brass spice pass",
        gstNumber: String = "",
        organisationName: String = "",
        contactPhone: String = "",
        contactEmail: String = "",
        address: String = ""
    ): Result<String> {
        var docPath = COL_KITCHENS
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanChef = chefName.trim().take(60)
            val cleanCuisine = cuisine.trim().take(60)
            val cleanFssai = fssaiLicense.trim().take(40).ifEmpty { "FSSAI-PENDING" }
            val cleanCity = city.trim().take(40).ifEmpty { "Pune" }
            require(cleanName.isNotEmpty()) { "Kitchen name is required." }
            require(cleanChef.isNotEmpty()) { "Contact person / chef name is required." }
            require(cleanCuisine.isNotEmpty()) { "Cuisine specialty is required." }
            require(cleanFssai.isNotEmpty()) { "FSSAI / food safety license is required." }

            val docRef = db.collection(COL_KITCHENS).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "chefName" to cleanChef,
                "cuisine" to cleanCuisine,
                "story" to story.trim().take(400),
                "firstParty" to firstParty,
                "verificationStatus" to verificationStatus.name,
                "fssaiLicense" to cleanFssai,
                "hygieneScore" to hygieneScore.coerceIn(0, 100),
                "commissionPercent" to commissionPercent.coerceIn(0.0, 50.0),
                "prepTimeMinutes" to prepTimeMinutes.coerceIn(5, 120),
                "rating" to 4.8,
                "reviewCount" to 0,
                "onlineOpen" to (verificationStatus == VerificationStatus.APPROVED),
                "featured" to featured,
                "autoAcceptEnabled" to true,
                "autoDispatchEnabled" to true,
                "city" to cleanCity,
                "cityTier" to cityTier.name,
                "counterPriceParity" to counterPriceParity,
                "reusableTiffinSupported" to reusableTiffinSupported,
                "instagramHandle" to instagramHandle.trim().take(48),
                "preOrderCutoff" to preOrderCutoff.trim().take(80),
                "pricingModel" to pricingModel.name,
                "kitchenCamCaption" to kitchenCamCaption.trim().take(140),
                "gstNumber" to gstNumber.trim().uppercase().take(24),
                "organisationName" to organisationName.trim().take(100),
                "contactPhone" to contactPhone.trim().take(24),
                "contactEmail" to contactEmail.trim().take(100),
                "address" to address.trim().take(240),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateKitchenAdminControls(
        kitchenId: String,
        verificationStatus: VerificationStatus? = null,
        commissionPercent: Double? = null,
        hygieneScore: Int? = null,
        featured: Boolean? = null,
        onlineOpen: Boolean? = null,
        autoAcceptEnabled: Boolean? = null,
        autoDispatchEnabled: Boolean? = null,
        pricingModel: PartnerPricingModel? = null
    ): Result<Unit> {
        var docPath = "$COL_KITCHENS/$kitchenId"
        return try {
            requireUserId()
            require(kitchenId.isNotBlank()) { "Kitchen ID is required." }
            val docRef = db.collection(COL_KITCHENS).document(kitchenId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            verificationStatus?.let { updates["verificationStatus"] = it.name }
            commissionPercent?.let { updates["commissionPercent"] = it.coerceIn(0.0, 50.0) }
            hygieneScore?.let { updates["hygieneScore"] = it.coerceIn(0, 100) }
            featured?.let { updates["featured"] = it }
            onlineOpen?.let { updates["onlineOpen"] = it }
            autoAcceptEnabled?.let { updates["autoAcceptEnabled"] = it }
            autoDispatchEnabled?.let { updates["autoDispatchEnabled"] = it }
            pricingModel?.let { updates["pricingModel"] = it.name }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateKitchenStoryAndPreOrder(
        kitchenId: String,
        story: String,
        instagramHandle: String,
        preOrderCutoff: String,
        pricingModel: PartnerPricingModel,
        kitchenCamCaption: String
    ): Result<Unit> {
        var docPath = "$COL_KITCHENS/$kitchenId"
        return try {
            requireUserId()
            require(kitchenId.isNotBlank())
            val docRef = db.collection(COL_KITCHENS).document(kitchenId)
            docPath = docRef.path
            val effectiveComm = if (pricingModel == PartnerPricingModel.FLAT_SUBSCRIPTION_999) 0.0 else 5.0
            val updates = mapOf(
                "story" to story.trim().take(240),
                "instagramHandle" to instagramHandle.trim().take(48),
                "preOrderCutoff" to preOrderCutoff.trim().take(80),
                "pricingModel" to pricingModel.name,
                "commissionPercent" to effectiveComm,
                "kitchenCamCaption" to kitchenCamCaption.trim().take(140),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateKitchenSponsoredAd(
        kitchenId: String,
        sponsoredActive: Boolean,
        sponsoredBidCents: Long
    ): Result<Unit> {
        var docPath = "$COL_KITCHENS/$kitchenId"
        return try {
            requireUserId()
            require(kitchenId.isNotBlank()) { "Kitchen ID is required." }
            val docRef = db.collection(COL_KITCHENS).document(kitchenId)
            docPath = docRef.path
            val safeBid = sponsoredBidCents.coerceIn(0L, 500_000L)
            val updates = mapOf(
                "sponsoredActive" to sponsoredActive,
                "sponsoredBidCents" to safeBid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- CHEF'S TABLE / HOME DINING RESERVATIONS ---
    suspend fun createDiningReservation(
        kitchenId: String,
        kitchenName: String,
        partnerUserId: String,
        guestName: String,
        guestCount: Int,
        reservationDate: String,
        timeSlot: String,
        specialRequest: String
    ): Result<String> {
        var docPath = COL_RESERVATIONS
        return try {
            val uid = requireUserId()
            val cleanKitchenId = kitchenId.trim().take(128)
            val cleanKitchenName = kitchenName.trim().take(80)
            val cleanGuest = guestName.trim().take(60).ifEmpty { "Pune Guest" }
            val cleanDate = reservationDate.trim().take(32).ifEmpty { "Today" }
            val cleanSlot = timeSlot.trim().take(48).ifEmpty { "7:30 PM Dinner" }
            require(cleanKitchenId.isNotEmpty()) { "Select a kitchen for dining reservation." }
            require(cleanKitchenName.isNotEmpty()) { "Kitchen name is required." }

            val docRef = db.collection(COL_RESERVATIONS).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "partnerUserId" to partnerUserId.trim().take(128),
                "kitchenId" to cleanKitchenId,
                "kitchenName" to cleanKitchenName,
                "guestName" to cleanGuest,
                "guestCount" to guestCount.coerceIn(1, 12),
                "reservationDate" to cleanDate,
                "timeSlot" to cleanSlot,
                "specialRequest" to specialRequest.trim().take(160),
                "status" to ReservationStatus.REQUESTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDiningReservationStatus(
        reservationId: String,
        status: ReservationStatus
    ): Result<Unit> {
        var docPath = "$COL_RESERVATIONS/$reservationId"
        return try {
            requireUserId()
            require(reservationId.isNotBlank()) { "Reservation ID is required." }
            val docRef = db.collection(COL_RESERVATIONS).document(reservationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- DAILY MENU ITEMS ---
    suspend fun createMenuItem(
        kitchenId: String,
        kitchenName: String,
        name: String,
        description: String,
        category: String,
        dietaryTag: DietaryTag,
        spiceLevel: SpiceLevel,
        mealSlot: MealSlot,
        portionSize: String,
        allergens: String,
        priceCents: Int,
        discountPercent: Int,
        todaysSpecial: Boolean,
        stockQty: Int,
        caloriesKcal: Int = 430,
        proteinGrams: Int = 22,
        oilLevel: String = "Low Oil",
        glycemicNote: String = "Balanced GI",
        cogsCents: Int = (priceCents * 34) / 100,
        verifiedWeightGrams: Int = 450,
        regionalStyle: RegionalStyle = RegionalStyle.GHAR_KA_KHAANA,
        allTimeFavorite: Boolean = false,
        photoData: String = "",
        photoPreset: String = ""
    ): Result<String> {
        var docPath = COL_MENU_ITEMS
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(kitchenId.isNotBlank()) { "Select a kitchen first." }
            require(cleanName.isNotEmpty()) { "Dish name is required." }
            require(priceCents in 100..1_000_000) { "Price must be between ₹1 and ₹10,000." }

            val docRef = db.collection(COL_MENU_ITEMS).document()
            docPath = docRef.path
            val safeStock = stockQty.coerceIn(0, 10_000)
            val payload = mapOf(
                "userId" to uid,
                "kitchenId" to kitchenId.take(128),
                "kitchenName" to kitchenName.trim().take(80).ifEmpty { "ApniRasoi Pass" },
                "name" to cleanName,
                "description" to description.trim().take(240),
                "category" to category.trim().take(40).ifEmpty { "Specials" },
                "dietaryTag" to dietaryTag.name,
                "spiceLevel" to spiceLevel.name,
                "mealSlot" to mealSlot.name,
                "portionSize" to portionSize.trim().take(40).ifEmpty { "Serves 1-2 • ${verifiedWeightGrams}g" },
                "allergens" to allergens.trim().take(120).ifEmpty { "None" },
                "priceCents" to priceCents,
                "counterPriceCents" to priceCents,
                "discountPercent" to discountPercent.coerceIn(0, 80),
                "inStock" to (safeStock > 0),
                "todaysSpecial" to todaysSpecial,
                "stockQty" to safeStock,
                "parLevel" to maxOf(safeStock, 20).coerceIn(1, 10_000),
                "caloriesKcal" to caloriesKcal.coerceIn(0, 5000),
                "proteinGrams" to proteinGrams.coerceIn(0, 300),
                "oilLevel" to oilLevel.trim().take(32).ifEmpty { "Low Oil" },
                "glycemicNote" to glycemicNote.trim().take(40).ifEmpty { "Balanced GI" },
                "cogsCents" to cogsCents.coerceIn(0, priceCents),
                "verifiedWeightGrams" to verifiedWeightGrams.coerceIn(50, 5000),
                "regionalStyle" to regionalStyle.name,
                "allTimeFavorite" to allTimeFavorite,
                "photoData" to photoData.take(260_000),
                "photoPreset" to photoPreset.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMenuItem(
        itemId: String,
        name: String,
        description: String,
        category: String,
        dietaryTag: DietaryTag,
        spiceLevel: SpiceLevel,
        mealSlot: MealSlot,
        portionSize: String,
        allergens: String,
        priceCents: Int,
        discountPercent: Int,
        inStock: Boolean,
        todaysSpecial: Boolean,
        stockQty: Int,
        caloriesKcal: Int = 430,
        proteinGrams: Int = 22,
        oilLevel: String = "Low Oil",
        glycemicNote: String = "Balanced GI",
        cogsCents: Int = (priceCents * 34) / 100,
        verifiedWeightGrams: Int = 450,
        regionalStyle: RegionalStyle = RegionalStyle.GHAR_KA_KHAANA,
        photoData: String = "",
        photoPreset: String = ""
    ): Result<Unit> {
        var docPath = "$COL_MENU_ITEMS/$itemId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(80)
            require(itemId.isNotBlank()) { "Dish ID is required." }
            require(cleanName.isNotEmpty()) { "Dish name is required." }
            require(priceCents in 100..1_000_000) { "Price must be between ₹1 and ₹10,000." }

            val docRef = db.collection(COL_MENU_ITEMS).document(itemId)
            docPath = docRef.path
            val safeStock = stockQty.coerceIn(0, 10_000)
            val updates = mapOf(
                "name" to cleanName,
                "description" to description.trim().take(240),
                "category" to category.trim().take(40).ifEmpty { "Specials" },
                "dietaryTag" to dietaryTag.name,
                "spiceLevel" to spiceLevel.name,
                "mealSlot" to mealSlot.name,
                "portionSize" to portionSize.trim().take(40).ifEmpty { "Serves 1-2 • ${verifiedWeightGrams}g" },
                "allergens" to allergens.trim().take(120).ifEmpty { "None" },
                "priceCents" to priceCents,
                "counterPriceCents" to priceCents,
                "discountPercent" to discountPercent.coerceIn(0, 80),
                "inStock" to inStock,
                "todaysSpecial" to todaysSpecial,
                "stockQty" to safeStock,
                "parLevel" to maxOf(safeStock, 20).coerceIn(1, 10_000),
                "caloriesKcal" to caloriesKcal.coerceIn(0, 5000),
                "proteinGrams" to proteinGrams.coerceIn(0, 300),
                "oilLevel" to oilLevel.trim().take(32).ifEmpty { "Low Oil" },
                "glycemicNote" to glycemicNote.trim().take(40).ifEmpty { "Balanced GI" },
                "cogsCents" to cogsCents.coerceIn(0, priceCents),
                "verifiedWeightGrams" to verifiedWeightGrams.coerceIn(50, 5000),
                "regionalStyle" to regionalStyle.name,
                "photoData" to photoData.take(260_000),
                "photoPreset" to photoPreset.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMenuItemStock(
        menuItemId: String,
        inStock: Boolean,
        stockQty: Int? = null,
        todaysSpecial: Boolean? = null
    ): Result<Unit> {
        var docPath = "$COL_MENU_ITEMS/$menuItemId"
        return try {
            requireUserId()
            require(menuItemId.isNotBlank()) { "Menu item ID is required." }
            val docRef = db.collection(COL_MENU_ITEMS).document(menuItemId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "inStock" to inStock,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            stockQty?.let { updates["stockQty"] = it.coerceIn(0, 10_000) }
            todaysSpecial?.let { updates["todaysSpecial"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(menuItemId: String): Result<Unit> {
        var docPath = "$COL_MENU_ITEMS/$menuItemId"
        return try {
            requireUserId()
            require(menuItemId.isNotBlank())
            val docRef = db.collection(COL_MENU_ITEMS).document(menuItemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ORDERS (CUSTOMER CHECKOUT, KDS INTAKE, RIDER DISPATCH, REVIEWS) ---
    suspend fun createOrder(
        orderNumber: String,
        kitchenId: String,
        kitchenName: String,
        channel: OrderChannel,
        customerName: String,
        deliveryAddress: String,
        station: KitchenStation,
        priority: OrderPriority,
        deliverySlot: String,
        paymentMethod: PaymentMethod,
        promoCode: String,
        discountCents: Int,
        subtotalCents: Int,
        totalCents: Int,
        commissionCents: Int,
        riderPayoutCents: Int,
        itemsSummary: String,
        itemCount: Int,
        cookingInstructions: String,
        targetPrepMinutes: Int,
        riderDistanceKm: Double,
        deliveryOtp: String,
        packagingType: PackagingType = PackagingType.REUSABLE_TIFFIN,
        packagingFeeCents: Int = packagingType.feePaise.toInt(),
        riderTipCents: Int = 0,
        weatherBonusCents: Int = 0,
        cogsCents: Int = (subtotalCents * 34) / 100,
        cityTier: CityTier = CityTier.TIER_2,
        fleetProvider: FleetProvider = FleetProvider.APNIRASOI_OWN,
        groupedKitchenCount: Int = 1,
        landmark: String = "",
        pincode: String = "",
        partnerUserId: String = "",
        riderUserId: String = "",
        initialStatus: OrderStatus = OrderStatus.CONFIRMED
    ): Result<String> {
        var docPath = COL_ORDERS
        return try {
            val uid = requireUserId()
            require(itemsSummary.isNotBlank()) { "Order items summary is required." }
            val cleanDeliveryAddress = deliveryAddress.trim().take(160).ifEmpty {
                "Flat 402, Baner Road, Balewadi, Pune - 411045"
            }
            val cleanPincode = pincode.filter { it.isDigit() }.take(10)
            require(
                PuneServiceability.isServiceableInPune(
                    address = cleanDeliveryAddress,
                    pincode = cleanPincode
                )
            ) { PuneServiceability.OUT_OF_PUNE_MESSAGE }
            val docRef = db.collection(COL_ORDERS).document()
            docPath = docRef.path
            val endpoints = OrderGeoTracker.computeInitialEndpoints(
                kitchenName = kitchenName,
                deliveryAddress = cleanDeliveryAddress,
                pincode = cleanPincode,
                seedKey = "$orderNumber|$kitchenName|$cleanDeliveryAddress"
            )
            val initialProgress = when (initialStatus) {
                OrderStatus.DELIVERED -> 1.0
                OrderStatus.OUT_FOR_DELIVERY -> 0.25
                OrderStatus.READY -> 0.10
                OrderStatus.PREPARING -> 0.04
                else -> 0.0
            }
            val initialHeading = OrderGeoTracker.computeBearingDegrees(
                endpoints.kitchenLatLng,
                endpoints.customerLatLng
            )
            val payload = mapOf(
                "userId" to uid,
                "partnerUserId" to partnerUserId.trim().take(128).ifEmpty { uid },
                "riderUserId" to riderUserId.trim().take(128),
                "orderNumber" to orderNumber.trim().take(24).ifEmpty { "AR-1001" },
                "kitchenId" to kitchenId.trim().take(128).ifEmpty { "flagship" },
                "kitchenName" to kitchenName.trim().take(80).ifEmpty { "ApniRasoi Pass" },
                "channel" to channel.name,
                "customerName" to customerName.trim().take(60).ifEmpty { "Guest Diner" },
                "deliveryAddress" to cleanDeliveryAddress,
                "station" to station.name,
                "status" to initialStatus.name,
                "priority" to priority.name,
                "deliverySlot" to deliverySlot.trim().take(40).ifEmpty { "Instant (25-30m)" },
                "paymentMethod" to paymentMethod.name,
                "promoCode" to promoCode.trim().take(32),
                "discountCents" to discountCents.coerceIn(0, 10_000_000),
                "subtotalCents" to subtotalCents.coerceIn(0, 10_000_000),
                "totalCents" to totalCents.coerceIn(0, 10_000_000),
                "commissionCents" to commissionCents.coerceIn(0, 10_000_000),
                "riderPayoutCents" to riderPayoutCents.coerceIn(0, 1_000_000),
                "itemsSummary" to itemsSummary.trim().take(300),
                "itemCount" to itemCount.coerceIn(1, 100),
                "cookingInstructions" to cookingInstructions.trim().take(240),
                "targetPrepMinutes" to targetPrepMinutes.coerceIn(1, 180),
                "actualPrepMinutes" to 0,
                "riderName" to "",
                "riderDistanceKm" to riderDistanceKm.coerceIn(0.2, 100.0),
                "deliveryOtp" to deliveryOtp.trim().take(8).padStart(4, '0'),
                "foodRating" to 0,
                "riderRating" to 0,
                "reviewNote" to "",
                "disputeFlagged" to false,
                "packagingType" to packagingType.name,
                "packagingFeeCents" to packagingFeeCents.coerceIn(0, 100_000),
                "platformFeeCents" to 0,
                "riderTipCents" to riderTipCents.coerceIn(0, 1_000_000),
                "weatherBonusCents" to weatherBonusCents.coerceIn(0, 100_000),
                "cogsCents" to cogsCents.coerceIn(0, 10_000_000),
                "cityTier" to cityTier.name,
                "fleetProvider" to fleetProvider.name,
                "groupedKitchenCount" to groupedKitchenCount.coerceIn(1, 10),
                "landmark" to landmark.trim().take(80),
                "pincode" to cleanPincode,
                "kitchenLat" to endpoints.kitchenLatLng.latitude,
                "kitchenLng" to endpoints.kitchenLatLng.longitude,
                "customerLat" to endpoints.customerLatLng.latitude,
                "customerLng" to endpoints.customerLatLng.longitude,
                "courierLat" to endpoints.kitchenLatLng.latitude,
                "courierLng" to endpoints.kitchenLatLng.longitude,
                "courierHeading" to initialHeading,
                "routeProgress" to initialProgress,
                "liveTrackingActive" to (initialStatus == OrderStatus.OUT_FOR_DELIVERY),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        actualPrepMinutes: Int? = null,
        riderName: String? = null,
        riderUserId: String? = null,
        courierVehicle: String? = null,
        courierPhone: String? = null,
        riderDistanceKm: Double? = null,
        station: KitchenStation? = null,
        priority: OrderPriority? = null,
        disputeFlagged: Boolean? = null,
        weatherBonusCents: Int? = null,
        fleetProvider: FleetProvider? = null,
        kitchenLat: Double? = null,
        kitchenLng: Double? = null,
        customerLat: Double? = null,
        customerLng: Double? = null,
        courierLat: Double? = null,
        courierLng: Double? = null,
        courierHeading: Double? = null,
        routeProgress: Double? = null,
        liveTrackingActive: Boolean? = null
    ): Result<Unit> {
        var docPath = "$COL_ORDERS/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required." }
            val docRef = db.collection(COL_ORDERS).document(orderId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            actualPrepMinutes?.let { updates["actualPrepMinutes"] = it.coerceIn(0, 360) }
            riderName?.let { updates["riderName"] = it.trim().take(60) }
            riderUserId?.let { updates["riderUserId"] = it.trim().take(128) }
            courierVehicle?.let { updates["courierVehicle"] = it.trim().take(48) }
            courierPhone?.let { updates["courierPhone"] = it.trim().take(24) }
            riderDistanceKm?.let { updates["riderDistanceKm"] = it.coerceIn(0.2, 100.0) }
            station?.let { updates["station"] = it.name }
            priority?.let { updates["priority"] = it.name }
            disputeFlagged?.let { updates["disputeFlagged"] = it }
            weatherBonusCents?.let { updates["weatherBonusCents"] = it.coerceIn(0, 100_000) }
            fleetProvider?.let { updates["fleetProvider"] = it.name }
            kitchenLat?.let { updates["kitchenLat"] = it.coerceIn(-90.0, 90.0) }
            kitchenLng?.let { updates["kitchenLng"] = it.coerceIn(-180.0, 180.0) }
            customerLat?.let { updates["customerLat"] = it.coerceIn(-90.0, 90.0) }
            customerLng?.let { updates["customerLng"] = it.coerceIn(-180.0, 180.0) }
            courierLat?.let { updates["courierLat"] = it.coerceIn(-90.0, 90.0) }
            courierLng?.let { updates["courierLng"] = it.coerceIn(-180.0, 180.0) }
            courierHeading?.let { updates["courierHeading"] = it.coerceIn(0.0, 360.0) }
            routeProgress?.let { updates["routeProgress"] = it.coerceIn(0.0, 1.0) }
            liveTrackingActive?.let { updates["liveTrackingActive"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderLiveLocation(
        orderId: String,
        kitchenLat: Double,
        kitchenLng: Double,
        customerLat: Double,
        customerLng: Double,
        courierLat: Double,
        courierLng: Double,
        courierHeading: Double,
        routeProgress: Double,
        riderDistanceKm: Double,
        liveTrackingActive: Boolean
    ): Result<Unit> {
        var docPath = "$COL_ORDERS/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required." }
            val docRef = db.collection(COL_ORDERS).document(orderId)
            docPath = docRef.path
            val updates = mapOf(
                "kitchenLat" to kitchenLat.coerceIn(-90.0, 90.0),
                "kitchenLng" to kitchenLng.coerceIn(-180.0, 180.0),
                "customerLat" to customerLat.coerceIn(-90.0, 90.0),
                "customerLng" to customerLng.coerceIn(-180.0, 180.0),
                "courierLat" to courierLat.coerceIn(-90.0, 90.0),
                "courierLng" to courierLng.coerceIn(-180.0, 180.0),
                "courierHeading" to courierHeading.coerceIn(0.0, 360.0),
                "routeProgress" to routeProgress.coerceIn(0.0, 1.0),
                "riderDistanceKm" to riderDistanceKm.coerceIn(0.2, 100.0),
                "liveTrackingActive" to liveTrackingActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitOrderReview(
        orderId: String,
        foodRating: Int,
        riderRating: Int,
        reviewNote: String
    ): Result<Unit> {
        var docPath = "$COL_ORDERS/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            val docRef = db.collection(COL_ORDERS).document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "foodRating" to foodRating.coerceIn(1, 5),
                    "riderRating" to riderRating.coerceIn(1, 5),
                    "reviewNote" to reviewNote.trim().take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleOrderDispute(orderId: String, flagged: Boolean): Result<Unit> {
        var docPath = "$COL_ORDERS/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            val docRef = db.collection(COL_ORDERS).document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "disputeFlagged" to flagged,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- GRIEVANCE REDRESSAL & DIRECT HUMAN DESK (USP #2 & #3) ---
    suspend fun createGrievance(
        orderId: String,
        orderNumber: String,
        kitchenName: String,
        category: GrievanceCategory,
        description: String,
        refundCents: Int,
        assignedSpecialist: String = "Priya Nair • Human Desk",
        status: GrievanceStatus = GrievanceStatus.OPEN_HUMAN_DESK
    ): Result<String> {
        var docPath = COL_GRIEVANCES
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank()) { "Order reference is required." }
            val cleanDesc = description.trim().take(300).ifEmpty { "${category.label} reported for immediate human review." }
            val docRef = db.collection(COL_GRIEVANCES).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "orderId" to orderId.take(128),
                "orderNumber" to orderNumber.trim().take(24).ifEmpty { "AR-ORDER" },
                "kitchenName" to kitchenName.trim().take(80).ifEmpty { "ApniRasoi Kitchen" },
                "category" to category.name,
                "description" to cleanDesc,
                "status" to status.name,
                "assignedSpecialist" to assignedSpecialist.trim().take(80),
                "refundCents" to refundCents.coerceIn(0, 10_000_000),
                "instantRefundEligible" to category.priorityHuman,
                "slaMinutes" to 15,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGrievanceStatus(
        ticketId: String,
        status: GrievanceStatus,
        assignedSpecialist: String? = null,
        refundCents: Int? = null
    ): Result<Unit> {
        var docPath = "$COL_GRIEVANCES/$ticketId"
        return try {
            requireUserId()
            require(ticketId.isNotBlank())
            val docRef = db.collection(COL_GRIEVANCES).document(ticketId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            assignedSpecialist?.let { updates["assignedSpecialist"] = it.trim().take(80) }
            refundCents?.let { updates["refundCents"] = it.coerceIn(0, 10_000_000) }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- INVENTORY SKUs ---
    suspend fun createInventoryItem(
        sku: String,
        name: String,
        category: InventoryCategory,
        unit: String,
        quantity: Double,
        parLevel: Double,
        reorderThreshold: Double,
        unitCostCents: Int,
        supplierName: String,
        linkedDishNames: String = "",
        alertsEnabled: Boolean = true
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory"
        return try {
            val uid = requireUserId()
            val cleanSku = sku.trim().uppercase().take(32)
            val cleanName = name.trim().take(80)
            require(cleanSku.isNotEmpty()) { "SKU code is required." }
            require(cleanName.isNotEmpty()) { "Ingredient name is required." }
            val safePar = parLevel.coerceIn(0.5, 100_000.0)
            val docRef = userCollection(uid, "inventory").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "sku" to cleanSku,
                "name" to cleanName,
                "category" to category.name,
                "unit" to unit.trim().take(16).ifEmpty { "kg" },
                "quantity" to quantity.coerceIn(0.0, 100_000.0),
                "parLevel" to safePar,
                "reorderThreshold" to reorderThreshold.coerceIn(0.0, safePar),
                "unitCostCents" to unitCostCents.coerceIn(0, 10_000_000),
                "supplierName" to supplierName.trim().take(80).ifEmpty { "Direct Vendor" },
                "linkedDishNames" to linkedDishNames.trim().take(240),
                "alertsEnabled" to alertsEnabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryQuantity(itemId: String, newQuantity: Double): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userCollection(uid, "inventory").document(itemId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "quantity" to newQuantity.coerceIn(0.0, 100_000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryAlertConfig(
        itemId: String,
        reorderThreshold: Double,
        parLevel: Double,
        linkedDishNames: String,
        alertsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userCollection(uid, "inventory").document(itemId)
            docPath = docRef.path
            val safeThreshold = reorderThreshold.coerceIn(0.0, parLevel.coerceAtLeast(1.0))
            docRef.update(
                mapOf(
                    "reorderThreshold" to safeThreshold,
                    "linkedDishNames" to linkedDishNames.trim().take(240),
                    "alertsEnabled" to alertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userCollection(uid, "inventory").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PROMO CODES (SHARED MARKETPLACE) ---
    suspend fun createPromoCode(
        code: String,
        title: String,
        discountPercent: Int,
        minOrderCents: Int
    ): Result<String> {
        var docPath = COL_PROMOS
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().uppercase().take(24)
            require(cleanCode.length >= 2) { "Promo code must be at least 2 characters." }
            val docRef = db.collection(COL_PROMOS).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "code" to cleanCode,
                "title" to title.trim().take(80).ifEmpty { "$discountPercent% Off Order" },
                "discountPercent" to discountPercent.coerceIn(1, 80),
                "minOrderCents" to minOrderCents.coerceIn(0, 1_000_000),
                "active" to true,
                "usageCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePromoActive(promoId: String, active: Boolean): Result<Unit> {
        var docPath = "$COL_PROMOS/$promoId"
        return try {
            requireUserId()
            require(promoId.isNotBlank())
            val docRef = db.collection(COL_PROMOS).document(promoId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementPromoUsage(promoId: String): Result<Unit> {
        var docPath = "$COL_PROMOS/$promoId"
        return try {
            requireUserId()
            require(promoId.isNotBlank())
            val docRef = db.collection(COL_PROMOS).document(promoId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "usageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- WEEKLY / MONTHLY MEAL SUBSCRIPTIONS (SHARED MARKETPLACE) ---
    suspend fun createSubscriptionPlan(
        kitchenId: String,
        kitchenName: String,
        title: String,
        cadence: SubscriptionCadence,
        mealType: String,
        priceCents: Int,
        deliveryWindow: String,
        dietaryTag: DietaryTag,
        activeSubscribers: Int = 14,
        subscribedByMe: Boolean = false
    ): Result<String> {
        var docPath = COL_SUBSCRIPTIONS
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Plan title is required." }
            val docRef = db.collection(COL_SUBSCRIPTIONS).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "kitchenId" to kitchenId.take(128).ifEmpty { "flagship" },
                "kitchenName" to kitchenName.trim().take(80).ifEmpty { "ApniRasoi Kitchen" },
                "title" to cleanTitle,
                "cadence" to cadence.name,
                "mealType" to mealType.trim().take(60).ifEmpty { "Daily Lunch Tiffin" },
                "priceCents" to priceCents.coerceIn(1000, 5_000_000),
                "activeSubscribers" to activeSubscribers.coerceIn(0, 100_000),
                "subscribedByMe" to subscribedByMe,
                "deliveryWindow" to deliveryWindow.trim().take(60).ifEmpty { "12:45 PM – 1:15 PM (Mon-Sat)" },
                "dietaryTag" to dietaryTag.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscriptionEnrollment(
        planId: String,
        subscribe: Boolean,
        nextSubscriberCount: Long,
        deliveryWindow: String? = null
    ): Result<Unit> {
        var docPath = "$COL_SUBSCRIPTIONS/$planId"
        return try {
            requireUserId()
            require(planId.isNotBlank())
            val docRef = db.collection(COL_SUBSCRIPTIONS).document(planId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "subscribedByMe" to subscribe,
                "activeSubscribers" to nextSubscriberCount.coerceIn(0L, 100_000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            deliveryWindow?.let { updates["deliveryWindow"] = it.trim().take(60) }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- PARTNER WEEKLY PAYOUTS & GST SETTLEMENT LEDGER ---
    suspend fun createPayoutSettlement(
        partnerUserId: String,
        kitchenId: String,
        kitchenName: String,
        organisationName: String,
        gstNumber: String,
        weekLabel: String,
        periodStartMillis: Long,
        periodEndMillis: Long,
        orderCount: Int,
        grossSalesCents: Long,
        platformFeeCents: Long,
        bankAccountMask: String,
        ifscCode: String,
        upiId: String,
        payoutStatus: PayoutStatus = PayoutStatus.PENDING_REVIEW,
        utrNumber: String = ""
    ): Result<String> {
        var docPath = COL_PAYOUT_SETTLEMENTS
        return try {
            val uid = requireUserId()
            val cleanPartnerUid = partnerUserId.trim().ifEmpty { uid }.take(128)
            val cleanKitchenId = kitchenId.trim().take(128)
            val cleanKitchenName = kitchenName.trim().take(80)
            require(cleanKitchenId.isNotEmpty()) { "Kitchen ID is required for settlement." }
            require(cleanKitchenName.isNotEmpty()) { "Kitchen name is required for settlement." }

            val safeGross = grossSalesCents.coerceIn(0L, 1_000_000_000L)
            val safeFee = platformFeeCents.coerceIn(0L, safeGross.coerceAtLeast(500_000_000L))
            // 18% GST on platform service fee (CGST 9% + SGST 9%, SAC 998599)
            val gstOnFee = ((safeFee * 18L) / 100L).coerceIn(0L, 100_000_000L)
            // 1% e-commerce operator TDS u/s 194-O of Income Tax Act
            val tds = ((safeGross * 1L) / 100L).coerceIn(0L, 100_000_000L)
            val netPayout = max(safeGross - safeFee - gstOnFee - tds, 0L)

            val invoiceNum = "AR-SET-${Random.nextInt(100000, 999999)}"
            val docRef = db.collection(COL_PAYOUT_SETTLEMENTS).document()
            docPath = docRef.path
            val payload = mapOf(
                "partnerUserId" to cleanPartnerUid,
                "kitchenId" to cleanKitchenId,
                "kitchenName" to cleanKitchenName,
                "organisationName" to organisationName.trim().take(100),
                "gstNumber" to gstNumber.trim().uppercase().take(24),
                "weekLabel" to weekLabel.trim().take(60).ifEmpty { "Current Weekly Cycle" },
                "periodStartMillis" to periodStartMillis.coerceAtLeast(0L),
                "periodEndMillis" to periodEndMillis.coerceAtLeast(periodStartMillis.coerceAtLeast(0L)),
                "orderCount" to orderCount.coerceIn(0, 100_000),
                "grossSalesCents" to safeGross,
                "platformFeeCents" to safeFee,
                "gstOnFeeCents" to gstOnFee,
                "tdsCents" to tds,
                "netPayoutCents" to netPayout,
                "payoutStatus" to payoutStatus.name,
                "utrNumber" to utrNumber.trim().uppercase().take(48),
                "bankAccountMask" to bankAccountMask.trim().take(32),
                "ifscCode" to ifscCode.trim().uppercase().take(16),
                "upiId" to upiId.trim().take(64),
                "invoiceNumber" to invoiceNum,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePayoutSettlementStatus(
        settlementId: String,
        status: PayoutStatus,
        utrNumber: String = ""
    ): Result<Unit> {
        var docPath = "$COL_PAYOUT_SETTLEMENTS/$settlementId"
        return try {
            requireUserId()
            require(settlementId.isNotBlank()) { "Settlement ID is required." }
            val docRef = db.collection(COL_PAYOUT_SETTLEMENTS).document(settlementId)
            docPath = docRef.path
            val updates = mapOf(
                "payoutStatus" to status.name,
                "utrNumber" to utrNumber.trim().uppercase().take(48),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePayoutSettlementBankDetails(
        settlementId: String,
        bankAccountMask: String,
        ifscCode: String,
        upiId: String
    ): Result<Unit> {
        var docPath = "$COL_PAYOUT_SETTLEMENTS/$settlementId"
        return try {
            requireUserId()
            require(settlementId.isNotBlank())
            val docRef = db.collection(COL_PAYOUT_SETTLEMENTS).document(settlementId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "bankAccountMask" to bankAccountMask.trim().take(32),
                    "ifscCode" to ifscCode.trim().uppercase().take(16),
                    "upiId" to upiId.trim().take(64),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- CUSTOMER SAVED DELIVERY ADDRESSES (DETAILED ADDRESS + LANDMARK + 6-DIGIT PINCODE) ---
    suspend fun saveDeliveryAddress(
        existingAddressId: String? = null,
        labelType: AddressLabelType,
        customLabel: String,
        recipientName: String,
        contactPhone: String,
        houseFlatFloor: String,
        streetArea: String,
        landmark: String,
        city: String,
        state: String,
        pincode: String,
        deliveryInstructions: String,
        defaultSelected: Boolean,
        existingAddresses: List<CustomerDeliveryAddress> = emptyList()
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/addresses"
        return try {
            val uid = requireUserId()
            val cleanRecipient = recipientName.trim().take(80)
            val cleanHouse = houseFlatFloor.trim().take(120)
            val cleanStreet = streetArea.trim().take(140)
            val cleanLandmark = landmark.trim().take(100)
            val cleanCity = city.trim().take(60)
            val cleanPincode = pincode.filter { it.isDigit() }.take(6)

            require(cleanRecipient.isNotEmpty()) { "Recipient name is required." }
            require(cleanHouse.isNotEmpty()) { "House / Flat / Floor details are required." }
            require(cleanStreet.isNotEmpty()) { "Street / Colony / Area is required." }
            require(cleanLandmark.isNotEmpty()) { "Nearby landmark is required for doorstep delivery." }
            require(cleanCity.isNotEmpty()) { "City name is required." }
            require(cleanPincode.length == 6) { "Enter a valid 6-digit Indian PIN code." }
            require(
                PuneServiceability.isServiceableInPune(
                    address = "$cleanHouse, $cleanStreet",
                    city = cleanCity,
                    pincode = cleanPincode
                )
            ) { PuneServiceability.OUT_OF_PUNE_MESSAGE }

            val col = userCollection(uid, "addresses")
            val targetRef = if (!existingAddressId.isNullOrBlank()) {
                col.document(existingAddressId)
            } else {
                col.document()
            }
            docPath = targetRef.path

            val shouldBeDefault = defaultSelected || existingAddresses.isEmpty()

            if (shouldBeDefault) {
                existingAddresses
                    .filter { it.id != targetRef.id && it.defaultSelected }
                    .forEach { prev ->
                        col.document(prev.id).update(
                            mapOf(
                                "defaultSelected" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
            }

            if (!existingAddressId.isNullOrBlank()) {
                val updates = mapOf(
                    "labelType" to labelType.name,
                    "customLabel" to customLabel.trim().take(40),
                    "recipientName" to cleanRecipient,
                    "contactPhone" to contactPhone.trim().take(24),
                    "houseFlatFloor" to cleanHouse,
                    "streetArea" to cleanStreet,
                    "landmark" to cleanLandmark,
                    "city" to cleanCity,
                    "state" to state.trim().take(60),
                    "pincode" to cleanPincode,
                    "deliveryInstructions" to deliveryInstructions.trim().take(160),
                    "defaultSelected" to shouldBeDefault,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                targetRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "labelType" to labelType.name,
                    "customLabel" to customLabel.trim().take(40),
                    "recipientName" to cleanRecipient,
                    "contactPhone" to contactPhone.trim().take(24),
                    "houseFlatFloor" to cleanHouse,
                    "streetArea" to cleanStreet,
                    "landmark" to cleanLandmark,
                    "city" to cleanCity,
                    "state" to state.trim().take(60),
                    "pincode" to cleanPincode,
                    "deliveryInstructions" to deliveryInstructions.trim().take(160),
                    "defaultSelected" to shouldBeDefault,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                targetRef.set(payload).await()
            }
            Result.success(targetRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingAddressId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun setDefaultDeliveryAddress(
        addressId: String,
        existingAddresses: List<CustomerDeliveryAddress>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/addresses/$addressId"
        return try {
            val uid = requireUserId()
            require(addressId.isNotBlank()) { "Address ID is required." }
            val col = userCollection(uid, "addresses")
            existingAddresses
                .filter { it.id != addressId && it.defaultSelected }
                .forEach { prev ->
                    col.document(prev.id).update(
                        mapOf(
                            "defaultSelected" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            val targetRef = col.document(addressId)
            docPath = targetRef.path
            targetRef.update(
                mapOf(
                    "defaultSelected" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDeliveryAddress(addressId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/addresses/$addressId"
        return try {
            val uid = requireUserId()
            require(addressId.isNotBlank())
            val docRef = userCollection(uid, "addresses").document(addressId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // Explicit Admin-triggered Pune shared marketplace starter workspace
    suspend fun bootstrapStarterWorkspace(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val isAdmin = isCurrentUserBootstrapAdmin() || run {
                val profile = db.collection(COL_USER_PROFILES).document(uid).get().await()
                profile.getString("role") == PortalRole.ADMIN.name
            }
            if (!isAdmin) {
                return Result.failure(
                    IllegalStateException("Only the verified Platform Admin can initialize the shared Pune marketplace catalog.")
                )
            }

            val k1 = createKitchen(
                name = "ApniRasoi Flagship — Koregaon Park",
                chefName = "Chef Aarav Sharma",
                cuisine = "Ghar Ka Khaana, Festive Specials & Dum Biryani",
                story = "Cooked in small brass batches from family heirloom recipes in Koregaon Park, Pune with 0% counter-price markup and sanitized returnable steel tiffins.",
                firstParty = true,
                fssaiLicense = "FSSAI-MH-904210",
                commissionPercent = 0.0,
                prepTimeMinutes = 16,
                city = "Pune",
                cityTier = CityTier.METRO,
                counterPriceParity = true,
                reusableTiffinSupported = true,
                verificationStatus = VerificationStatus.APPROVED,
                hygieneScore = 99,
                featured = true,
                instagramHandle = "@apnirasoipune",
                preOrderCutoff = "Order by 9:30 AM for 1 PM Lunch • 5 PM for Dinner",
                pricingModel = PartnerPricingModel.FLAT_SUBSCRIPTION_999,
                kitchenCamCaption = "7:45 AM Live Kitchen Cam • Brass spice box & steam-sanitized steel tiffins",
                gstNumber = "27AABCA9042K1Z5",
                organisationName = "ApniRasoi Cloud Kitchens LLP",
                contactPhone = "+91 98220 44110",
                contactEmail = "kp.flagship@apnirasoi.in",
                address = "Lane 7, Koregaon Park, Pune - 411001"
            ).getOrThrow()

            val k2 = createKitchen(
                name = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                chefName = "Chef Sunita Rathore",
                cuisine = "Strictly Jain, Post-Pregnancy & No-Oil Home Meals",
                story = "Sunita Maa cooks cold-pressed low-oil & no-onion-garlic meals in a sunlit Kothrud home kitchen with zero-waste pre-orders.",
                firstParty = false,
                fssaiLicense = "FSSAI-MH-441082",
                commissionPercent = 0.0,
                prepTimeMinutes = 15,
                city = "Pune",
                cityTier = CityTier.METRO,
                counterPriceParity = true,
                reusableTiffinSupported = true,
                verificationStatus = VerificationStatus.APPROVED,
                hygieneScore = 98,
                featured = true,
                instagramHandle = "@dadikisattvikpune",
                preOrderCutoff = "Order by 9:00 AM for 12:45 PM Lunch Tiffin",
                pricingModel = PartnerPricingModel.FLAT_SUBSCRIPTION_999,
                kitchenCamCaption = "8:10 AM Prep Snap • Dedicated Jain stove & fresh sprouted moong",
                gstNumber = "27ACWPR4410H1Z2",
                organisationName = "Dadi Ki Sattvik Home Foods",
                contactPhone = "+91 98221 78102",
                contactEmail = "sunita@dadikisattvik.in",
                address = "18 Paud Road, Near Karve Statue, Kothrud, Pune - 411038"
            ).getOrThrow()

            val k3 = createKitchen(
                name = "Coastal & Regional Home Table — Viman Nagar",
                chefName = "Chef Karthik Nair",
                cuisine = "Pondicherry Style, Maach Bhaat & Millet Bowls",
                story = "Authentic regional home recipes from Pondicherry & Kolkata cooked fresh in Viman Nagar — hand-pounded masalas and flat 5% partner fee.",
                firstParty = false,
                fssaiLicense = "FSSAI-MH-772190",
                commissionPercent = 5.0,
                prepTimeMinutes = 14,
                city = "Pune",
                cityTier = CityTier.METRO,
                counterPriceParity = true,
                reusableTiffinSupported = true,
                verificationStatus = VerificationStatus.APPROVED,
                hygieneScore = 97,
                featured = true,
                instagramHandle = "@coastalhometablepune",
                preOrderCutoff = "Pre-order by 10 AM for fresh coastal catch",
                pricingModel = PartnerPricingModel.LOW_FLEX_5_PCT,
                kitchenCamCaption = "8:40 AM Kitchen Cam • Fresh curry leaves, coconut press & labeled tins",
                gstNumber = "27ADFPN7721E1Z9",
                organisationName = "Coastal Home Table Enterprises",
                contactPhone = "+91 98225 33910",
                contactEmail = "karthik@coastalhometable.in",
                address = "104 Datta Mandir Chowk, Viman Nagar, Pune - 411014"
            ).getOrThrow()

            createKitchen(
                name = "Green Millet Tiffins — Baner, Pune",
                chefName = "Chef Meera Kulkarni",
                cuisine = "Vegan, Gluten-Free & Millet Express",
                story = "Zero-plastic steel tiffin partner serving Baner & Balewadi with 25-min parity SLA — awaiting final FSSAI inspection.",
                firstParty = false,
                fssaiLicense = "FSSAI-MH-559124",
                commissionPercent = 5.0,
                prepTimeMinutes = 16,
                city = "Pune",
                cityTier = CityTier.METRO,
                counterPriceParity = true,
                reusableTiffinSupported = true,
                verificationStatus = VerificationStatus.PENDING,
                hygieneScore = 95,
                featured = false,
                instagramHandle = "@greenmilletpune",
                preOrderCutoff = "Order by 9:00 AM for 1 PM Lunch",
                pricingModel = PartnerPricingModel.LOW_FLEX_5_PCT,
                kitchenCamCaption = "Morning millet roasting & copper water filtration",
                gstNumber = "27AGHPK5591M1Z4",
                organisationName = "Green Millet Tiffins Pune",
                contactPhone = "+91 98230 11842",
                contactEmail = "meera@greenmillet.in",
                address = "Balewadi High Street Lane, Baner, Pune - 411045"
            ).getOrThrow()

            createMenuItem(
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                name = "Ghar-Style Dal Tadka & Millet Phulka Thali",
                description = "Yellow moong-toor dal, seasonal sabzi, 4 jowar-wheat phulkas, curd & salad in sanitized steel tiffin.",
                category = "Thali",
                dietaryTag = DietaryTag.LOW_OIL,
                spiceLevel = SpiceLevel.MILD,
                mealSlot = MealSlot.ALL_DAY,
                portionSize = "Serves 1-2 • 520g Steel Tiffin",
                allergens = "Dairy, Gluten",
                priceCents = 15900,
                discountPercent = 0,
                todaysSpecial = true,
                stockQty = 35,
                caloriesKcal = 460,
                proteinGrams = 21,
                oilLevel = "1 tsp Ghee",
                glycemicNote = "Low GI",
                cogsCents = 5200,
                verifiedWeightGrams = 520,
                regionalStyle = RegionalStyle.GHAR_KA_KHAANA,
                allTimeFavorite = true
            ).getOrThrow()

            createMenuItem(
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                name = "Royal Festive Saffron Dum Biryani",
                description = "Aged basmati, saffron steam-cooked dum spices, raita & salan — counter price parity guaranteed.",
                category = "Biryani",
                dietaryTag = DietaryTag.NON_VEG,
                spiceLevel = SpiceLevel.MEDIUM,
                mealSlot = MealSlot.ALL_DAY,
                portionSize = "Serves 1-2 • 600ml Handi",
                allergens = "Dairy, Cashews",
                priceCents = 22900,
                discountPercent = 10,
                todaysSpecial = true,
                stockQty = 28,
                caloriesKcal = 580,
                proteinGrams = 31,
                oilLevel = "Moderate",
                glycemicNote = "Balanced GI",
                cogsCents = 7800,
                verifiedWeightGrams = 540,
                regionalStyle = RegionalStyle.FESTIVE,
                allTimeFavorite = true
            ).getOrThrow()

            createMenuItem(
                kitchenId = k2,
                kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                name = "Pure Jain Paneer & Moong Khichdi Bowl",
                description = "100% no onion, no garlic, prepared on dedicated Jain counter with rock salt & cold-pressed oil.",
                category = "Bowls",
                dietaryTag = DietaryTag.JAIN,
                spiceLevel = SpiceLevel.MILD,
                mealSlot = MealSlot.LUNCH,
                portionSize = "Serves 1-2 • 500ml Container",
                allergens = "Dairy",
                priceCents = 16900,
                discountPercent = 0,
                todaysSpecial = true,
                stockQty = 24,
                caloriesKcal = 395,
                proteinGrams = 24,
                oilLevel = "Low Oil",
                glycemicNote = "Low GI",
                cogsCents = 5600,
                verifiedWeightGrams = 460,
                regionalStyle = RegionalStyle.STRICTLY_JAIN,
                allTimeFavorite = true
            ).getOrThrow()

            createMenuItem(
                kitchenId = k2,
                kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                name = "Post-Pregnancy Ajwain Gond & Moong Meal",
                description = "Warming desi-ghee ajwain paratha, light moong soup & dry-fruit gond laddoo crafted for new mothers.",
                category = "Health Meals",
                dietaryTag = DietaryTag.PURE_VEG,
                spiceLevel = SpiceLevel.MILD,
                mealSlot = MealSlot.LUNCH,
                portionSize = "Serves 1 • 480ml Tiffin",
                allergens = "Dairy, Almonds",
                priceCents = 17900,
                discountPercent = 0,
                todaysSpecial = true,
                stockQty = 18,
                caloriesKcal = 420,
                proteinGrams = 18,
                oilLevel = "A2 Cow Ghee",
                glycemicNote = "Easy Digest",
                cogsCents = 6000,
                verifiedWeightGrams = 480,
                regionalStyle = RegionalStyle.POST_PREGNANCY,
                allTimeFavorite = false
            ).getOrThrow()

            createMenuItem(
                kitchenId = k2,
                kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                name = "Zero-Oil Bajra Roti & Sprouted Methi Dal",
                description = "Zero oil, zero refined sugar, high-fiber pearl millet rotis, sprouted methi dal & koshimbir.",
                category = "Health Meals",
                dietaryTag = DietaryTag.DIABETIC_FRIENDLY,
                spiceLevel = SpiceLevel.MILD,
                mealSlot = MealSlot.DINNER,
                portionSize = "Serves 1 • 450ml Container",
                allergens = "None",
                priceCents = 14900,
                discountPercent = 0,
                todaysSpecial = false,
                stockQty = 22,
                caloriesKcal = 340,
                proteinGrams = 19,
                oilLevel = "Zero Oil",
                glycemicNote = "Very Low GI (38)",
                cogsCents = 4800,
                verifiedWeightGrams = 440,
                regionalStyle = RegionalStyle.NO_OIL,
                allTimeFavorite = true
            ).getOrThrow()

            createMenuItem(
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                name = "Pondicherry Coconut Fish Curry & Appam",
                description = "Tangy tamarind-coconut Pondicherry style home curry paired with 3 lacy fermented rice appams.",
                category = "Regional",
                dietaryTag = DietaryTag.NON_VEG,
                spiceLevel = SpiceLevel.MEDIUM,
                mealSlot = MealSlot.ALL_DAY,
                portionSize = "Serves 1-2 • 500ml + 3 Appams",
                allergens = "Fish",
                priceCents = 21900,
                discountPercent = 5,
                todaysSpecial = true,
                stockQty = 18,
                caloriesKcal = 490,
                proteinGrams = 32,
                oilLevel = "Cold-Pressed Coconut",
                glycemicNote = "Balanced GI",
                cogsCents = 7600,
                verifiedWeightGrams = 510,
                regionalStyle = RegionalStyle.PONDICHERRY,
                allTimeFavorite = true
            ).getOrThrow()

            createMenuItem(
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                name = "Home-Style Bengali Maach Bhaat Thali",
                description = "Slow-simmered Rohu mustard jhol, Gobindobhog steamed rice, aloo posto & lime wedge.",
                category = "Regional",
                dietaryTag = DietaryTag.NON_VEG,
                spiceLevel = SpiceLevel.MEDIUM,
                mealSlot = MealSlot.LUNCH,
                portionSize = "Serves 1-2 • 550ml Box",
                allergens = "Fish, Mustard",
                priceCents = 20900,
                discountPercent = 0,
                todaysSpecial = true,
                stockQty = 16,
                caloriesKcal = 520,
                proteinGrams = 30,
                oilLevel = "Pure Mustard Oil",
                glycemicNote = "Home Comfort",
                cogsCents = 7200,
                verifiedWeightGrams = 550,
                regionalStyle = RegionalStyle.MAACH_BHAAT,
                allTimeFavorite = false
            ).getOrThrow()

            createMenuItem(
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                name = "Smoked Tofu & Foxtail Millet Bowl",
                description = "100% plant-based, gluten-free foxtail millet, charred tofu, roasted peanuts & curry-leaf dressing.",
                category = "Bowls",
                dietaryTag = DietaryTag.VEGAN,
                spiceLevel = SpiceLevel.MEDIUM,
                mealSlot = MealSlot.ALL_DAY,
                portionSize = "Serves 1 • 500ml Bowl",
                allergens = "Soy, Peanuts",
                priceCents = 18900,
                discountPercent = 5,
                todaysSpecial = false,
                stockQty = 20,
                caloriesKcal = 415,
                proteinGrams = 29,
                oilLevel = "Low Oil",
                glycemicNote = "Low GI",
                cogsCents = 6400,
                verifiedWeightGrams = 470,
                regionalStyle = RegionalStyle.NO_OIL,
                allTimeFavorite = true
            ).getOrThrow()

            createSubscriptionPlan(
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                title = "Monthly Ghar Ka Khaana Steel Tiffin",
                cadence = SubscriptionCadence.MONTHLY,
                mealType = "26 Lunches • Rotating Dal, 2 Sabzis, 4 Phulkas, Rice & Curd",
                priceCents = 349900,
                deliveryWindow = "12:45 PM – 1:15 PM (Mon-Sat)",
                dietaryTag = DietaryTag.PURE_VEG,
                activeSubscribers = 64,
                subscribedByMe = true
            ).getOrThrow()

            createSubscriptionPlan(
                kitchenId = k2,
                kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                title = "Weekly Strictly Jain & Diabetic Lunch Plan",
                cadence = SubscriptionCadence.WEEKLY,
                mealType = "6 Lunches • No Onion/Garlic, Millet Rotis & Sprouted Dal",
                priceCents = 89900,
                deliveryWindow = "12:30 PM – 1:00 PM (Mon-Sat)",
                dietaryTag = DietaryTag.JAIN,
                activeSubscribers = 38,
                subscribedByMe = false
            ).getOrThrow()

            createSubscriptionPlan(
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                title = "Weekly High-Protein Millet & Keto Diet Box",
                cadence = SubscriptionCadence.WEEKLY,
                mealType = "6 Macro-Tracked Meals • 30g+ Protein, Zero Refined Carbs",
                priceCents = 119900,
                deliveryWindow = "1:00 PM – 1:30 PM (Mon-Sat)",
                dietaryTag = DietaryTag.LOW_OIL,
                activeSubscribers = 29,
                subscribedByMe = false
            ).getOrThrow()

            createInventoryItem(
                sku = "TIF-STL-01",
                name = "Sanitized 3-Tier Steel Tiffins",
                category = InventoryCategory.PACKAGING,
                unit = "sets",
                quantity = 68.0,
                parLevel = 120.0,
                reorderThreshold = 35.0,
                unitCostCents = 0,
                supplierName = "ApniRasoi Zero-Plastic Loop",
                linkedDishNames = "Ghar-Style Dal Tadka & Millet Phulka Thali, Pure Jain Paneer Khichdi",
                alertsEnabled = true
            ).getOrThrow()

            createInventoryItem(
                sku = "PKG-BAG-09",
                name = "Compostable Bagasse Meal Boxes",
                category = InventoryCategory.PACKAGING,
                unit = "pcs",
                quantity = 42.0,
                parLevel = 200.0,
                reorderThreshold = 60.0,
                unitCostCents = 800,
                supplierName = "EcoPack Bharat",
                linkedDishNames = "Pondicherry Fish Curry & Appam, Bengali Maach Bhaat",
                alertsEnabled = true
            ).getOrThrow()

            createInventoryItem(
                sku = "ING-MIL-03",
                name = "Organic Jowar & Foxtail Millet",
                category = InventoryCategory.DRY_GOODS,
                unit = "kg",
                quantity = 24.0,
                parLevel = 30.0,
                reorderThreshold = 10.0,
                unitCostCents = 9500,
                supplierName = "Sahyadri Farmers Collective, Pune",
                linkedDishNames = "Ghar-Style Dal Tadka & Millet Phulka Thali, Zero-Oil Bajra Roti Meal",
                alertsEnabled = true
            ).getOrThrow()

            createInventoryItem(
                sku = "ING-SAF-04",
                name = "Kashmiri Saffron & Whole Spices",
                category = InventoryCategory.SAUCES,
                unit = "packs",
                quantity = 3.0,
                parLevel = 12.0,
                reorderThreshold = 5.0,
                unitCostCents = 45000,
                supplierName = "SpiceRoute Direct",
                linkedDishNames = "Royal Festive Saffron Dum Biryani, Ghar-Style Dal Tadka & Millet Phulka Thali",
                alertsEnabled = true
            ).getOrThrow()

            createInventoryItem(
                sku = "ING-PAN-05",
                name = "Fresh Malai Paneer (Farm Dairy)",
                category = InventoryCategory.PROTEIN,
                unit = "kg",
                quantity = 2.0,
                parLevel = 15.0,
                reorderThreshold = 4.0,
                unitCostCents = 38000,
                supplierName = "Katraj Dairy Pune",
                linkedDishNames = "Pure Jain Paneer & Moong Khichdi Bowl",
                alertsEnabled = true
            ).getOrThrow()

            createPromoCode(
                code = "ZEROFEES",
                title = "10% Off + ₹0 Platform Fee Forever",
                discountPercent = 10,
                minOrderCents = 14900
            ).getOrThrow()

            createPromoCode(
                code = "TIFFIN15",
                title = "15% Eco-Bonus for Steel Tiffin Users",
                discountPercent = 15,
                minOrderCents = 19900
            ).getOrThrow()

            val o1 = createOrder(
                orderNumber = "AR-4821",
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                channel = OrderChannel.DIRECT_APP,
                customerName = "Riya Deshmukh",
                deliveryAddress = "Flat 402, Baner Road, Balewadi, Pune - 411045",
                station = KitchenStation.EXPO,
                priority = OrderPriority.RUSH,
                deliverySlot = "Pre-Order 1:00 PM Lunch",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "ZEROFEES",
                discountCents = 3180,
                subtotalCents = 31800,
                totalCents = 28620,
                commissionCents = 0,
                riderPayoutCents = 5500,
                itemsSummary = "2x Ghar-Style Dal Tadka & Millet Phulka Thali",
                itemCount = 2,
                cookingInstructions = "Pack in returnable steel tiffin, extra curd",
                targetPrepMinutes = 16,
                riderDistanceKm = 1.9,
                deliveryOtp = "4821",
                packagingType = PackagingType.REUSABLE_TIFFIN,
                packagingFeeCents = 0,
                riderTipCents = 2000,
                weatherBonusCents = 2500,
                cogsCents = 10400,
                cityTier = CityTier.METRO,
                fleetProvider = FleetProvider.APNIRASOI_OWN,
                groupedKitchenCount = 1,
                landmark = "Opposite Balewadi High Street Gate 2",
                pincode = "411045",
                partnerUserId = uid,
                initialStatus = OrderStatus.PREPARING
            ).getOrThrow()

            createOrder(
                orderNumber = "AR-4822",
                kitchenId = k2,
                kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                channel = OrderChannel.DIRECT_APP,
                customerName = "Vikram Joshi",
                deliveryAddress = "18 Paud Road, Kothrud, Pune - 411038",
                station = KitchenStation.WOK,
                priority = OrderPriority.STANDARD,
                deliverySlot = "Instant (20-25m)",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "",
                discountCents = 0,
                subtotalCents = 31800,
                totalCents = 32600,
                commissionCents = 0,
                riderPayoutCents = 5800,
                itemsSummary = "1x Pure Jain Paneer Khichdi, 1x Zero-Oil Bajra Roti Meal",
                itemCount = 2,
                cookingInstructions = "Strict Jain counter, zero onion/garlic",
                targetPrepMinutes = 15,
                riderDistanceKm = 1.6,
                deliveryOtp = "7394",
                packagingType = PackagingType.COMPOSTABLE_BAGASSE,
                packagingFeeCents = 800,
                riderTipCents = 3000,
                weatherBonusCents = 2500,
                cogsCents = 10400,
                cityTier = CityTier.METRO,
                fleetProvider = FleetProvider.APNIRASOI_OWN,
                groupedKitchenCount = 1,
                landmark = "Near Karve Statue Chowk",
                pincode = "411038",
                partnerUserId = uid,
                initialStatus = OrderStatus.READY
            ).getOrThrow()

            createOrder(
                orderNumber = "AR-4823",
                kitchenId = k1,
                kitchenName = "Group (2 Kitchens): ApniRasoi + Dadi Ki Rasoi",
                channel = OrderChannel.DIRECT_APP,
                customerName = "Sneha Kulkarni",
                deliveryAddress = "24 Lane 7, Koregaon Park, Pune - 411001",
                station = KitchenStation.EXPO,
                priority = OrderPriority.STANDARD,
                deliverySlot = "Group Single-Delivery (25m)",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "",
                discountCents = 0,
                subtotalCents = 32800,
                totalCents = 32800,
                commissionCents = 800,
                riderPayoutCents = 6500,
                itemsSummary = "1x Dal Tadka Thali, 1x Pure Jain Paneer Khichdi",
                itemCount = 2,
                cookingInstructions = "Combined multi-kitchen family lunch",
                targetPrepMinutes = 16,
                riderDistanceKm = 1.2,
                deliveryOtp = "5519",
                packagingType = PackagingType.REUSABLE_TIFFIN,
                packagingFeeCents = 0,
                riderTipCents = 2500,
                weatherBonusCents = 2500,
                cogsCents = 10800,
                cityTier = CityTier.METRO,
                fleetProvider = FleetProvider.APNIRASOI_OWN,
                groupedKitchenCount = 2,
                landmark = "Next to Osho Teerth Park Gate",
                pincode = "411001",
                partnerUserId = uid,
                initialStatus = OrderStatus.READY
            ).getOrThrow()

            createOrder(
                orderNumber = "AR-4819",
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                channel = OrderChannel.DIRECT_APP,
                customerName = "Ananya Iyer",
                deliveryAddress = "104 Datta Mandir Chowk, Viman Nagar, Pune - 411014",
                station = KitchenStation.COLD,
                priority = OrderPriority.STANDARD,
                deliverySlot = "Instant (20-25m)",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "",
                discountCents = 0,
                subtotalCents = 42800,
                totalCents = 42800,
                commissionCents = 2140,
                riderPayoutCents = 6000,
                itemsSummary = "1x Pondicherry Fish Curry & Appam, 1x Bengali Maach Bhaat",
                itemCount = 2,
                cookingInstructions = "Steel tiffin pickup ready at reception",
                targetPrepMinutes = 14,
                riderDistanceKm = 1.6,
                deliveryOtp = "6120",
                packagingType = PackagingType.REUSABLE_TIFFIN,
                packagingFeeCents = 0,
                riderTipCents = 2500,
                weatherBonusCents = 0,
                cogsCents = 14800,
                cityTier = CityTier.METRO,
                fleetProvider = FleetProvider.DUNZO,
                groupedKitchenCount = 1,
                landmark = "Opposite Phoenix Marketcity West Gate",
                pincode = "411014",
                partnerUserId = uid,
                initialStatus = OrderStatus.DELIVERED
            ).getOrThrow()

            val pastRatedOrderId = createOrder(
                orderNumber = "AR-4812",
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                channel = OrderChannel.DIRECT_APP,
                customerName = "Riya Deshmukh",
                deliveryAddress = "Flat 402, Baner Road, Balewadi, Pune - 411045",
                station = KitchenStation.EXPO,
                priority = OrderPriority.STANDARD,
                deliverySlot = "Pre-Order 1:00 PM Lunch",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "TIFFIN15",
                discountCents = 4770,
                subtotalCents = 31800,
                totalCents = 27030,
                commissionCents = 0,
                riderPayoutCents = 5500,
                itemsSummary = "2x Ghar-Style Dal Tadka & Millet Phulka Thali",
                itemCount = 2,
                cookingInstructions = "Less spicy dal, hot phulkas in steel dabba",
                targetPrepMinutes = 16,
                riderDistanceKm = 1.8,
                deliveryOtp = "3049",
                packagingType = PackagingType.REUSABLE_TIFFIN,
                packagingFeeCents = 0,
                riderTipCents = 2500,
                weatherBonusCents = 0,
                cogsCents = 10400,
                cityTier = CityTier.METRO,
                fleetProvider = FleetProvider.APNIRASOI_OWN,
                groupedKitchenCount = 1,
                landmark = "Opposite Balewadi High Street Gate 2",
                pincode = "411045",
                partnerUserId = uid,
                initialStatus = OrderStatus.DELIVERED
            ).getOrThrow()
            submitOrderReview(
                orderId = pastRatedOrderId,
                foodRating = 5,
                riderRating = 5,
                reviewNote = "Piping hot phulkas and homemade dal tadka — arrived right on time in a clean steel tiffin!"
            )

            createGrievance(
                orderId = o1,
                orderNumber = "AR-4821",
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                category = GrievanceCategory.MISSING_ITEM,
                description = "Extra curd cup requested in notes was missing from tiffin tier #3 — instant ₹40 auto-credit requested.",
                refundCents = 4000,
                assignedSpecialist = "Priya Nair • Senior Human Specialist",
                status = GrievanceStatus.OPEN_HUMAN_DESK
            ).getOrThrow()

            submitKitchenReview(
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                reviewerName = "Riya Deshmukh",
                rating = 5,
                tasteRating = 5,
                hygieneRating = 5,
                packagingRating = 5,
                comment = "Phulkas arrived soft and piping hot in the steel tiffin! Exactly like home dal tadka with zero excess oil.",
                highlightTags = listOf("Ghar Ka Swaad", "Clean Steel Tiffin", "On-Time Prep"),
                dishOrdered = "Ghar-Style Dal Tadka & Millet Phulka Thali",
                verifiedOrder = true
            ).getOrThrow()

            submitKitchenReview(
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                reviewerName = "Siddharth Kulkarni",
                rating = 5,
                tasteRating = 5,
                hygieneRating = 5,
                packagingRating = 4,
                comment = "Generous portion size and honest counter pricing — easily beats any aggregator lunch box.",
                highlightTags = listOf("Generous Portion", "Honest Price"),
                dishOrdered = "Royal Festive Saffron Dum Biryani",
                verifiedOrder = true
            ).getOrThrow()

            submitKitchenReview(
                kitchenId = k2,
                kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud, Pune",
                reviewerName = "Meenal Oswal",
                rating = 5,
                tasteRating = 5,
                hygieneRating = 5,
                packagingRating = 5,
                comment = "Truly strict Jain kitchen with zero onion/garlic and comforting sattvik flavor. My parents loved the paneer khichdi.",
                highlightTags = listOf("Strictly Jain", "Low Oil & Healthy", "Fresh Spices"),
                dishOrdered = "Pure Jain Paneer & Moong Khichdi Bowl",
                verifiedOrder = true
            ).getOrThrow()

            submitKitchenReview(
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                reviewerName = "Ananya Iyer",
                rating = 4,
                tasteRating = 5,
                hygieneRating = 4,
                packagingRating = 4,
                comment = "Authentic Pondicherry coconut gravy and lacy appams. Loved the hand-ground spice aroma!",
                highlightTags = listOf("Authentic Regional", "Fresh Spices"),
                dishOrdered = "Pondicherry Coconut Fish Curry & Appam",
                verifiedOrder = true
            ).getOrThrow()

            val nowMs = System.currentTimeMillis()
            val weekMs = 7L * 24L * 60L * 60L * 1000L
            createPayoutSettlement(
                partnerUserId = uid,
                kitchenId = k1,
                kitchenName = "ApniRasoi Flagship — Koregaon Park",
                organisationName = "ApniRasoi Cloud Kitchens LLP",
                gstNumber = "27AABCA9042K1Z5",
                weekLabel = "Last Week • Settled Cycle",
                periodStartMillis = nowMs - (2L * weekMs),
                periodEndMillis = nowMs - weekMs,
                orderCount = 34,
                grossSalesCents = 894000L,
                platformFeeCents = 25000L,
                bankAccountMask = "XXXX-XXXX-4821",
                ifscCode = "HDFC0000148",
                upiId = "apnirasoi.kp@okhdfcbank",
                payoutStatus = PayoutStatus.SETTLED,
                utrNumber = "HDFCR52026120188421"
            ).getOrThrow()

            createPayoutSettlement(
                partnerUserId = uid,
                kitchenId = k3,
                kitchenName = "Coastal & Regional Home Table — Viman Nagar",
                organisationName = "Coastal Home Table Enterprises",
                gstNumber = "27ADFPN7721E1Z9",
                weekLabel = "Current Week • Open Settlement",
                periodStartMillis = nowMs - weekMs,
                periodEndMillis = nowMs,
                orderCount = 19,
                grossSalesCents = 428000L,
                platformFeeCents = 21400L,
                bankAccountMask = "XXXX-XXXX-7719",
                ifscCode = "ICIC0000039",
                upiId = "coastal.pune@okicici",
                payoutStatus = PayoutStatus.PENDING_REVIEW,
                utrNumber = ""
            ).getOrThrow()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
