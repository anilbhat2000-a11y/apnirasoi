package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.DeviceTrustSnapshot
import com.example.data.AddressLabelType
import com.example.data.CartEntry
import com.example.data.CityTier
import com.example.data.CustomerDeliveryAddress
import com.example.data.DailyMenuItem
import com.example.data.DeliveryPartnerApplication
import com.example.data.DeviceFingerprintRecord
import com.example.data.DietaryTag
import com.example.data.DiningReservation
import com.example.data.FleetProvider
import com.example.data.RiderBgvStatus
import com.example.data.GrievanceCategory
import com.example.data.GrievanceStatus
import com.example.data.GrievanceTicket
import com.example.data.InventoryCategory
import com.example.data.InventoryItem
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.KitchenPartnerSignupDraft
import com.example.data.SavedPaymentMethod
import com.example.data.SavedPaymentMethodType
import com.example.data.KitchenRepository
import com.example.data.KitchenReview
import com.example.data.KitchenStation
import com.example.data.MealSlot
import com.example.data.MealSubscriptionPlan
import com.example.data.OrderChannel
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.PackagingType
import com.example.data.PartnerPricingModel
import com.example.data.PaymentMethod
import com.example.data.PayoutSettlement
import com.example.data.PayoutStatus
import com.example.data.PortalRole
import com.example.data.PromoCode
import com.example.data.PuneServiceability
import com.example.data.RegionalStyle
import com.example.data.ReservationStatus
import com.example.data.SpiceLevel
import com.example.data.SubscriptionCadence
import com.example.data.UiState
import com.example.data.UserAccountProfile
import com.example.data.VerificationStatus
import com.example.delivery.ActiveDispatchSimulation
import com.example.delivery.CourierPartner
import com.example.delivery.DeliveryPartnerDispatcher
import com.example.delivery.DispatchAssignmentEvent
import com.example.delivery.PuneHyperlocalZone
import com.example.maps.OrderGeoTracker
import com.example.notifications.AlertActivityEntry
import com.example.notifications.IngredientStockAlertEngine
import com.example.notifications.LowStockIngredientAlert
import com.example.notifications.LowStockNotificationManager
import com.example.notifications.StockAlertSeverity
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class KitchenPortalViewModel(
    private val repository: KitchenRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserAccountProfile?>> =
        repository.observeUserProfile()
            .toSafeUiState("user_profile")

    val isAdminAccount: StateFlow<Boolean> = userProfileState
        .map { ui ->
            val profile = (ui as? UiState.Success)?.data
            repository.isCurrentUserBootstrapAdmin() || profile?.roleEnum == PortalRole.ADMIN
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = repository.isCurrentUserBootstrapAdmin()
        )

    val accountRole: StateFlow<PortalRole> = userProfileState
        .map { ui ->
            val profile = (ui as? UiState.Success)?.data
            when {
                repository.isCurrentUserBootstrapAdmin() -> PortalRole.ADMIN
                profile != null -> profile.roleEnum
                else -> PortalRole.CUSTOMER
            }
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = if (repository.isCurrentUserBootstrapAdmin()) PortalRole.ADMIN else PortalRole.CUSTOMER
        )

    private val roleAccessKey: Flow<Pair<PortalRole, Boolean>> = combine(
        accountRole,
        isAdminAccount
    ) { role, admin -> role to admin }.distinctUntilChanged()

    val kitchensState: StateFlow<UiState<List<KitchenPartner>>> =
        roleAccessKey
            .flatMapLatest { (role, isAdmin) ->
                repository.observeKitchens(role, isAdmin)
            }
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("kitchens")

    val menuItemsState: StateFlow<UiState<List<DailyMenuItem>>> =
        repository.observeMenuItems()
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("menu_items")

    val ordersState: StateFlow<UiState<List<KitchenOrder>>> =
        roleAccessKey
            .flatMapLatest { (role, isAdmin) ->
                repository.observeOrders(role, isAdmin)
            }
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("orders")

    private val _isRefreshingOrderHistory = MutableStateFlow(false)
    val isRefreshingOrderHistory: StateFlow<Boolean> = _isRefreshingOrderHistory.asStateFlow()

    private val _lastOrderHistorySyncMillis = MutableStateFlow<Long?>(null)
    val lastOrderHistorySyncMillis: StateFlow<Long?> = _lastOrderHistorySyncMillis.asStateFlow()

    val customerOrderHistoryState: StateFlow<UiState<List<KitchenOrder>>> =
        repository.observeCustomerOrderHistory()
            .map { list ->
                _lastOrderHistorySyncMillis.value = System.currentTimeMillis()
                list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .toSafeUiState("customer_order_history")

    val inventoryState: StateFlow<UiState<List<InventoryItem>>> =
        repository.observeInventory()
            .map { list -> list.sortedBy { it.quantity / max(it.parLevel, 1.0) } }
            .toSafeUiState("inventory")

    val promosState: StateFlow<UiState<List<PromoCode>>> =
        repository.observePromos()
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("promos")

    val grievancesState: StateFlow<UiState<List<GrievanceTicket>>> =
        isAdminAccount
            .flatMapLatest { isAdmin ->
                repository.observeGrievances(isAdmin)
            }
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("grievances")

    val subscriptionsState: StateFlow<UiState<List<MealSubscriptionPlan>>> =
        repository.observeSubscriptions()
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("subscriptions")

    val payoutSettlementsState: StateFlow<UiState<List<PayoutSettlement>>> =
        isAdminAccount
            .flatMapLatest { isAdmin ->
                repository.observePayoutSettlements(isAdmin)
            }
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("payout_settlements")

    val addressesState: StateFlow<UiState<List<CustomerDeliveryAddress>>> =
        repository.observeDeliveryAddresses()
            .map { list ->
                list.sortedWith(
                    compareByDescending<CustomerDeliveryAddress> { it.defaultSelected }
                        .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                )
            }
            .toSafeUiState("addresses")

    val kitchenReviewsState: StateFlow<UiState<List<KitchenReview>>> =
        repository.observeKitchenReviews()
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("kitchen_reviews")

    val reservationsState: StateFlow<UiState<List<DiningReservation>>> =
        roleAccessKey
            .flatMapLatest { (role, isAdmin) ->
                repository.observeDiningReservations(role, isAdmin)
            }
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("dining_reservations")

    val myDeliveryPartnerAppState: StateFlow<UiState<DeliveryPartnerApplication?>> =
        repository.observeMyDeliveryPartnerApplication()
            .toSafeUiState("my_delivery_partner_application")

    val allDeliveryPartnerAppsState: StateFlow<UiState<List<DeliveryPartnerApplication>>> =
        isAdminAccount
            .flatMapLatest { isAdmin ->
                repository.observeAllDeliveryPartnerApplications(isAdmin)
            }
            .toSafeUiState("all_delivery_partner_applications")

    val savedPaymentMethodsState: StateFlow<UiState<List<SavedPaymentMethod>>> =
        repository.observeSavedPaymentMethods()
            .map { list ->
                list.sortedWith(
                    compareByDescending<SavedPaymentMethod> { it.defaultMethod }
                        .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                )
            }
            .toSafeUiState("saved_payment_methods")

    private val _deviceTrustRecord = MutableStateFlow<DeviceFingerprintRecord?>(null)
    val deviceTrustRecord: StateFlow<DeviceFingerprintRecord?> = _deviceTrustRecord.asStateFlow()

    private val _showCustomerProfileSetup = MutableStateFlow(false)
    val showCustomerProfileSetup: StateFlow<Boolean> = _showCustomerProfileSetup.asStateFlow()

    private val _activeRole = MutableStateFlow(PortalRole.CUSTOMER)
    val activeRole: StateFlow<PortalRole> = _activeRole.asStateFlow()

    // Phase 1: Default to Warm Cream Indian Home-Kitchen aesthetic (toggleable anytime)
    private val _darkTheme = MutableStateFlow(false)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _riderOnline = MutableStateFlow(true)
    val riderOnline: StateFlow<Boolean> = _riderOnline.asStateFlow()

    private val _riderName = MutableStateFlow("Rohan Verma (EV Scooter #14)")
    val riderName: StateFlow<String> = _riderName.asStateFlow()

    // Phase 2C: Independent Fleet Dispatch Mode (Own Fleet / Dunzo / Porter / Shadowfax) & Instant UPI Withdraw
    private val _selectedFleetProvider = MutableStateFlow(FleetProvider.APNIRASOI_OWN)
    val selectedFleetProvider: StateFlow<FleetProvider> = _selectedFleetProvider.asStateFlow()

    private val _selectedRiderZone = MutableStateFlow(PuneHyperlocalZone.BANER_BALEWADI)
    val selectedRiderZone: StateFlow<PuneHyperlocalZone> = _selectedRiderZone.asStateFlow()

    private val _adminSurgeMultiplier = MutableStateFlow(1.0)
    val adminSurgeMultiplier: StateFlow<Double> = _adminSurgeMultiplier.asStateFlow()

    private val _cartCustomizationNotes = MutableStateFlow<Map<String, String>>(emptyMap())
    val cartCustomizationNotes: StateFlow<Map<String, String>> = _cartCustomizationNotes.asStateFlow()

    private val _withdrawnRiderCents = MutableStateFlow(0L)
    val withdrawnRiderCents: StateFlow<Long> = _withdrawnRiderCents.asStateFlow()

    // Phase 1: One-tap pinned home address, landmark & 6-digit Indian PIN code (Pune-only service zone)
    private val _pinnedAddress = MutableStateFlow("Flat 402, Baner Road, Balewadi, Pune")
    val pinnedAddress: StateFlow<String> = _pinnedAddress.asStateFlow()

    private val _pinnedLandmark = MutableStateFlow("Opposite Balewadi High Street Gate 2")
    val pinnedLandmark: StateFlow<String> = _pinnedLandmark.asStateFlow()

    private val _pinnedPincode = MutableStateFlow("411045")
    val pinnedPincode: StateFlow<String> = _pinnedPincode.asStateFlow()

    private val _pinnedAddressLabel = MutableStateFlow("Home")
    val pinnedAddressLabel: StateFlow<String> = _pinnedAddressLabel.asStateFlow()

    // USP #10: Delivery Partner Welfare — live rain/heatwave protection & guilt-free rest break
    private val _weatherSurgeActive = MutableStateFlow(true)
    val weatherSurgeActive: StateFlow<Boolean> = _weatherSurgeActive.asStateFlow()

    private val _riderRestBreak = MutableStateFlow(false)
    val riderRestBreak: StateFlow<Boolean> = _riderRestBreak.asStateFlow()

    // ApniRasoi Gold Membership (VIP / Priority Peak-Hour Slots)
    private val _goldMember = MutableStateFlow(true)
    val goldMember: StateFlow<Boolean> = _goldMember.asStateFlow()

    private val _cart = MutableStateFlow<Map<String, CartEntry>>(emptyMap())
    val cart: StateFlow<Map<String, CartEntry>> = _cart.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Delivery Partner Dispatch Module State
    private val _dispatchFleetFilter = MutableStateFlow<FleetProvider?>(null)
    val dispatchFleetFilter: StateFlow<FleetProvider?> = _dispatchFleetFilter.asStateFlow()

    private val _pinnedCourierId = MutableStateFlow<String?>(null)
    val pinnedCourierId: StateFlow<String?> = _pinnedCourierId.asStateFlow()

    private val _activeDispatchSimulations = MutableStateFlow<Map<String, ActiveDispatchSimulation>>(emptyMap())
    val activeDispatchSimulations: StateFlow<Map<String, ActiveDispatchSimulation>> = _activeDispatchSimulations.asStateFlow()

    private val _lastDispatchAssignment = MutableStateFlow<DispatchAssignmentEvent?>(null)
    val lastDispatchAssignment: StateFlow<DispatchAssignmentEvent?> = _lastDispatchAssignment.asStateFlow()

    // Live Google Maps GPS Streaming State (per-order Firestore location broadcasters)
    private val _streamingOrderIds = MutableStateFlow<Set<String>>(emptySet())
    val streamingOrderIds: StateFlow<Set<String>> = _streamingOrderIds.asStateFlow()
    private val liveGpsStreamJobs = mutableMapOf<String, Job>()

    // Automated Kitchen Low-Stock Ingredient Notification System State
    private val _autoStockAlertsEnabled = MutableStateFlow(true)
    val autoStockAlertsEnabled: StateFlow<Boolean> = _autoStockAlertsEnabled.asStateFlow()

    private val _acknowledgedAlertKeys = MutableStateFlow<Set<String>>(emptySet())

    private val _alertActivityLog = MutableStateFlow<List<AlertActivityEntry>>(emptyList())
    val alertActivityLog: StateFlow<List<AlertActivityEntry>> = _alertActivityLog.asStateFlow()

    private val dispatchedAlertLevels = mutableMapOf<String, StockAlertSeverity>()
    private var hasEvaluatedInitialInventory = false

    val lowStockAlerts: StateFlow<List<LowStockIngredientAlert>> = combine(
        inventoryState,
        menuItemsState,
        _acknowledgedAlertKeys
    ) { invUi, menuUi, ackKeys ->
        val items = (invUi as? UiState.Success)?.data.orEmpty()
        val dishes = (menuUi as? UiState.Success)?.data.orEmpty()
        IngredientStockAlertEngine.evaluateAlerts(
            inventory = items,
            menuItems = dishes,
            acknowledgedSignatures = ackKeys
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    fun syncUserProfileOnSignIn(
        requestedRole: PortalRole? = null,
        deviceSnapshot: DeviceTrustSnapshot? = null
    ) {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(
                requestedRole = requestedRole,
                deviceFingerprintHash = deviceSnapshot?.fingerprintHash.orEmpty(),
                deviceTrustLabel = deviceSnapshot?.let { "${it.deviceLabel} • ${it.networkSignature}" }.orEmpty()
            )
            if (res.isSuccess) {
                val profile = res.getOrNull()
                if (profile != null) {
                    val target = if (profile.roleEnum == PortalRole.ADMIN) {
                        requestedRole ?: PortalRole.ADMIN
                    } else {
                        profile.roleEnum
                    }
                    _activeRole.value = target
                    if (!profile.profileCompleted && target == PortalRole.CUSTOMER) {
                        _showCustomerProfileSetup.value = true
                    }
                }
            }
            if (deviceSnapshot != null) {
                val fpRes = repository.registerDeviceFingerprint(
                    fingerprintHash = deviceSnapshot.fingerprintHash,
                    deviceLabel = deviceSnapshot.deviceLabel,
                    networkTag = deviceSnapshot.networkSignature
                )
                if (fpRes.isSuccess) {
                    _deviceTrustRecord.value = fpRes.getOrNull()
                }
            }
        }
    }

    fun openCustomerProfileSetup() {
        _showCustomerProfileSetup.value = true
    }

    fun dismissCustomerProfileSetup() {
        _showCustomerProfileSetup.value = false
    }

    fun completeCustomerProfileSetup(
        fullName: String,
        email: String,
        phoneNumber: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.completeCustomerProfileSetup(
                fullName = fullName,
                email = email,
                phoneNumber = phoneNumber
            )
            if (res.isSuccess) {
                _showCustomerProfileSetup.value = false
                _statusBanner.value = "Welcome to ApniRasoi, ${fullName.trim()}! Profile & invoice email saved."
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Failed to save customer profile."
            }
            _isBusy.value = false
        }
    }

    fun saveTokenizedPaymentMethod(
        methodType: SavedPaymentMethodType,
        networkToken: String,
        cardNetwork: String,
        last4: String,
        upiHandle: String,
        expiryLabel: String,
        nickname: String,
        defaultMethod: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveTokenizedPaymentMethod(
                methodType = methodType,
                networkToken = networkToken,
                cardNetwork = cardNetwork,
                last4 = last4,
                upiHandle = upiHandle,
                expiryLabel = expiryLabel,
                nickname = nickname,
                defaultMethod = defaultMethod
            )
            if (res.isSuccess) {
                val label = when (methodType) {
                    SavedPaymentMethodType.UPI -> "UPI ID $upiHandle linked for 1-tap checkout!"
                    SavedPaymentMethodType.TOKENIZED_CARD -> "$cardNetwork •••• $last4 saved via RBI Network Token!"
                    SavedPaymentMethodType.COD -> "Cash on Delivery preference saved."
                }
                _statusBanner.value = label
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Failed to link payment method."
            }
            _isBusy.value = false
        }
    }

    fun deleteSavedPaymentMethod(method: SavedPaymentMethod) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteSavedPaymentMethod(method.id)
            _statusBanner.value = if (res.isSuccess) {
                "Removed ${method.displayTitle} from saved payment methods."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not remove payment method."
            }
            _isBusy.value = false
        }
    }

    fun switchSelfServiceRole(targetRole: PortalRole) {
        if (targetRole == PortalRole.ADMIN && !isAdminAccount.value) {
            _statusBanner.value = "Admin Command Center is restricted to verified platform administrators."
            return
        }
        if (isAdminAccount.value) {
            _activeRole.value = targetRole
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserRoleSelfService(targetRole)
            if (res.isSuccess) {
                _activeRole.value = targetRole
                _statusBanner.value = "Switched account portal to ${targetRole.label}."
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Role switch failed."
            }
            _isBusy.value = false
        }
    }

    fun selectRole(role: PortalRole) {
        if (isAdminAccount.value) {
            _activeRole.value = role
        } else if (role == accountRole.value) {
            _activeRole.value = role
        } else if (role == PortalRole.ADMIN) {
            _statusBanner.value = "Admin Command Center requires verified administrator credentials."
        } else {
            switchSelfServiceRole(role)
        }
    }

    fun toggleTheme() {
        _darkTheme.value = !_darkTheme.value
    }

    fun toggleRiderOnline(online: Boolean) {
        _riderOnline.value = online
        if (!online) _riderRestBreak.value = false
    }

    fun selectFleetProvider(provider: FleetProvider) {
        _selectedFleetProvider.value = provider
        _statusBanner.value = "Dispatch network set to ${provider.label} (${provider.feeNote})."
    }

    fun selectRiderZone(zone: PuneHyperlocalZone) {
        _selectedRiderZone.value = zone
        _statusBanner.value = "Geofenced rider zone locked: ${zone.label} (PIN ${zone.pincodePrefix})."
    }

    fun setAdminSurgeMultiplier(multiplier: Double) {
        val clamped = multiplier.coerceIn(1.0, 1.5)
        _adminSurgeMultiplier.value = clamped
        _statusBanner.value = if (clamped > 1.0) {
            "Pune dynamic surge set to ${String.format(Locale.US, "%.1fx", clamped)} for high-demand micro-zones."
        } else {
            "Pune surge reset to standard 1.0x fair pricing."
        }
    }

    fun selectDispatchFleetFilter(provider: FleetProvider?) {
        _dispatchFleetFilter.value = provider
        if (provider != null) {
            _selectedFleetProvider.value = provider
        }
    }

    fun selectPinnedCourier(courierId: String?) {
        _pinnedCourierId.value = courierId
        val chosen = courierId?.let { id -> DeliveryPartnerDispatcher.fleetRoster.firstOrNull { it.id == id } }
        _statusBanner.value = if (chosen != null) {
            "Pinned ${chosen.name} (${chosen.fleetProvider.shortLabel}) for next dispatch."
        } else {
            "Switched back to Smart Auto-Match courier assignment."
        }
    }

    fun dismissLastDispatchAssignment() {
        _lastDispatchAssignment.value = null
    }

    fun updatePinnedLocation(address: String, landmark: String, pincode: String = _pinnedPincode.value, label: String = _pinnedAddressLabel.value) {
        val candidateAddress = address.trim().ifBlank { _pinnedAddress.value }
        val cleanPin = pincode.filter { it.isDigit() }.take(6)
        val locationError = PuneServiceability.validateDeliveryLocation(
            address = candidateAddress,
            pincode = cleanPin
        )
        if (locationError != null) {
            _statusBanner.value = locationError
            return
        }
        _pinnedAddress.value = candidateAddress
        _pinnedLandmark.value = landmark.trim()
        if (cleanPin.length == 6) _pinnedPincode.value = cleanPin
        if (label.isNotBlank()) _pinnedAddressLabel.value = label.trim()
        _statusBanner.value = "Delivery pin locked: ${_pinnedAddress.value} (PIN ${_pinnedPincode.value})"
    }

    fun saveCustomerDeliveryAddress(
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
        existingAddresses: List<CustomerDeliveryAddress>,
        onSuccess: () -> Unit = {}
    ) {
        val locationError = PuneServiceability.validateDeliveryLocation(
            address = "$houseFlatFloor, $streetArea",
            city = city,
            pincode = pincode
        )
        if (locationError != null) {
            _statusBanner.value = locationError
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveDeliveryAddress(
                existingAddressId = existingAddressId,
                labelType = labelType,
                customLabel = customLabel,
                recipientName = recipientName,
                contactPhone = contactPhone,
                houseFlatFloor = houseFlatFloor,
                streetArea = streetArea,
                landmark = landmark,
                city = city,
                state = state,
                pincode = pincode,
                deliveryInstructions = deliveryInstructions,
                defaultSelected = defaultSelected,
                existingAddresses = existingAddresses
            )
            if (res.isSuccess) {
                val formatted = listOf(houseFlatFloor, streetArea, city)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(", ")
                val tag = customLabel.trim().ifEmpty { labelType.label }
                val cleanPin = pincode.filter { it.isDigit() }.take(6)
                _pinnedAddress.value = formatted
                _pinnedLandmark.value = landmark.trim()
                if (cleanPin.length == 6) _pinnedPincode.value = cleanPin
                _pinnedAddressLabel.value = tag
                _statusBanner.value = "Saved $tag delivery address (PIN $cleanPin) to Firestore!"
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save delivery address."
            }
            _isBusy.value = false
        }
    }

    fun selectSavedDeliveryAddress(
        address: CustomerDeliveryAddress,
        existingAddresses: List<CustomerDeliveryAddress>
    ) {
        if (!PuneServiceability.isSavedAddressServiceable(address)) {
            _statusBanner.value = PuneServiceability.OUT_OF_PUNE_MESSAGE
            return
        }
        _pinnedAddress.value = address.formattedCompactLine.ifBlank { address.formattedFullAddress }
        _pinnedLandmark.value = address.landmark
        if (address.pincode.length == 6) _pinnedPincode.value = address.pincode
        _pinnedAddressLabel.value = address.displayTag
        viewModelScope.launch {
            val res = repository.setDefaultDeliveryAddress(address.id, existingAddresses)
            _statusBanner.value = if (res.isSuccess) {
                "Delivering to ${address.displayTag} • ${address.landmark} (PIN ${address.pincode})"
            } else {
                "Selected ${address.displayTag} (PIN ${address.pincode})"
            }
        }
    }

    fun deleteSavedDeliveryAddress(address: CustomerDeliveryAddress) {
        viewModelScope.launch {
            val res = repository.deleteDeliveryAddress(address.id)
            _statusBanner.value = if (res.isSuccess) {
                "Removed ${address.displayTag} address."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to delete address."
            }
        }
    }

    fun withdrawRiderEarningsInstantly(availablePaise: Long) {
        if (availablePaise <= 0L) {
            _statusBanner.value = "Complete a delivery to unlock instant UPI cashout."
            return
        }
        _withdrawnRiderCents.update { it + availablePaise }
        val rupees = availablePaise / 100L
        _statusBanner.value = "Instant ₹$rupees credited to UPI (rohan.ev@okicici) • Zero wait!"
    }

    fun toggleWeatherSurge(active: Boolean) {
        _weatherSurgeActive.value = active
        _statusBanner.value = if (active) {
            "Rain / Heatwave Protection ON (+₹25 auto-bonus per trip, zero delay penalty)."
        } else {
            "Standard weather fair-pay mode active (₹55 guaranteed base)."
        }
    }

    fun toggleRiderRestBreak() {
        val next = !_riderRestBreak.value
        _riderRestBreak.value = next
        _statusBanner.value = if (next) {
            "15-min Paid Hydration & Rest Break started — zero acceptance or rating penalty."
        } else {
            "Welcome back! Auto-dispatch resumed."
        }
    }

    fun toggleGoldMember() {
        val next = !_goldMember.value
        _goldMember.value = next
        _statusBanner.value = if (next) {
            "ApniRasoi Gold Active — VIP peak-hour priority slots & express KDS bypass unlocked!"
        } else {
            "Switched to Standard Member view (₹0 platform fee still applies)."
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    // --- PHASE 2B: MULTI-KITCHEN GROUP CART (SINGLE DELIVERY FEE ACROSS CLUSTERED KITCHENS) ---
    fun addToCart(item: DailyMenuItem) {
        if (!item.inStock) {
            _statusBanner.value = "${item.name} is currently Sold Out."
            return
        }
        _cart.update { current ->
            val prevKitchens = current.values.map { it.menuItem.kitchenId }.toSet()
            val prevQty = current[item.id]?.quantity ?: 0
            val updated = current + (item.id to CartEntry(item, prevQty + 1))
            val newKitchens = updated.values.map { it.menuItem.kitchenId }.toSet()
            if (prevKitchens.isNotEmpty() && newKitchens.size > prevKitchens.size) {
                _statusBanner.value = "Group Cart: Combined ${newKitchens.size} nearby kitchens into 1 delivery (₹0 extra fee)!"
            }
            updated
        }
    }

    fun addCustomizedToCart(
        item: DailyMenuItem,
        customizationSummary: String,
        extraCents: Int = 0
    ) {
        if (!item.inStock) {
            _statusBanner.value = "${item.name} is currently Sold Out."
            return
        }
        val cleanSummary = customizationSummary.trim().take(120)
        val adjustedItem = if (extraCents > 0) {
            item.copy(
                priceCents = item.priceCents + extraCents.toLong(),
                discountPercent = 0L
            )
        } else {
            item
        }
        addToCart(adjustedItem)
        if (cleanSummary.isNotEmpty()) {
            _cartCustomizationNotes.update { it + (item.id to "${item.name}: $cleanSummary") }
            _statusBanner.value = "Added customized ${item.name} ($cleanSummary) to cart."
        }
    }

    fun refreshCustomerOrderHistory() {
        viewModelScope.launch {
            _isRefreshingOrderHistory.value = true
            val res = repository.fetchPastOrders()
            if (res.isSuccess) {
                val count = res.getOrNull()?.size ?: 0
                _lastOrderHistorySyncMillis.value = System.currentTimeMillis()
                _statusBanner.value = "Synced $count order${if (count == 1) "" else "s"} from Firestore."
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Could not refresh orders from Firestore."
            }
            _isRefreshingOrderHistory.value = false
        }
    }

    fun reorderFromPastOrder(order: KitchenOrder, menuItems: List<DailyMenuItem>): Boolean {
        val inStockMenu = menuItems.filter { it.inStock }
        if (inStockMenu.isEmpty()) {
            _statusBanner.value = "No dishes are currently available in stock to reorder."
            return false
        }
        val tokens = order.itemsSummary
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val qtyRegex = Regex("^(\\d+)\\s*x\\s*(.+)$", RegexOption.IGNORE_CASE)
        val matchedEntries = mutableListOf<Pair<DailyMenuItem, Int>>()

        for (token in tokens) {
            val match = qtyRegex.find(token)
            val qty = match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 10) ?: 1
            val rawName = (match?.groupValues?.getOrNull(2) ?: token).trim().lowercase()

            val dish = inStockMenu.firstOrNull {
                it.kitchenId == order.kitchenId &&
                    (it.name.lowercase() == rawName || it.name.lowercase().contains(rawName) || rawName.contains(it.name.lowercase()))
            } ?: inStockMenu.firstOrNull {
                it.name.lowercase() == rawName || it.name.lowercase().contains(rawName) || rawName.contains(it.name.lowercase())
            } ?: inStockMenu.firstOrNull { item ->
                val itemWords = item.name.lowercase().split(" ", "-", "&").filter { it.length >= 4 }
                itemWords.count { w -> rawName.contains(w) } >= 2
            }

            if (dish != null) {
                matchedEntries += dish to qty
            }
        }

        if (matchedEntries.isEmpty()) {
            val kitchenFallback = inStockMenu.firstOrNull { it.kitchenId == order.kitchenId }
            if (kitchenFallback != null) {
                matchedEntries += kitchenFallback to 1
            } else {
                _statusBanner.value = "Items from #${order.orderNumber} are currently sold out. Explore today's fresh menu!"
                return false
            }
        }

        var addedCount = 0
        _cart.update { current ->
            val mutable = current.toMutableMap()
            matchedEntries.forEach { (dish, qty) ->
                val prev = mutable[dish.id]?.quantity ?: 0
                mutable[dish.id] = CartEntry(dish, prev + qty)
                addedCount += qty
            }
            mutable
        }
        _statusBanner.value = "Added $addedCount item${if (addedCount == 1) "" else "s"} from #${order.orderNumber} to your cart!"
        return true
    }

    fun decrementFromCart(itemId: String) {
        _cart.update { current ->
            val entry = current[itemId] ?: return@update current
            if (entry.quantity <= 1) {
                _cartCustomizationNotes.update { it - itemId }
                current - itemId
            } else {
                current + (itemId to entry.copy(quantity = entry.quantity - 1))
            }
        }
    }

    fun clearCart() {
        _cart.value = emptyMap()
        _cartCustomizationNotes.value = emptyMap()
    }

    // --- CUSTOMER CHECKOUT (Group Multi-Kitchen Cart, Detailed Address + Landmark + Pincode, ₹0 Platform Fee, Reusable Tiffin) ---
    fun placeCustomerOrder(
        customerName: String,
        deliveryAddress: String,
        landmark: String = "",
        pincode: String = "",
        deliverySlot: String,
        paymentMethod: PaymentMethod,
        cookingInstructions: String,
        appliedPromo: PromoCode?,
        packagingType: PackagingType,
        riderTipCents: Int,
        kitchens: List<KitchenPartner>,
        onSuccess: () -> Unit = {}
    ) {
        val entries = _cart.value.values.toList()
        if (entries.isEmpty()) {
            _statusBanner.value = "Add at least one dish to your cart first."
            return
        }
        val firstItem = entries.first().menuItem
        val distinctKitchenNames = entries.map { it.menuItem.kitchenName }.distinct()
        val isGroupOrder = distinctKitchenNames.size > 1
        val resolvedKitchenName = if (isGroupOrder) {
            "Group (${distinctKitchenNames.size} Kitchens): ${distinctKitchenNames.joinToString(" + ").take(52)}"
        } else {
            firstItem.kitchenName
        }
        val kitchen = kitchens.firstOrNull { it.id == firstItem.kitchenId }
        val subtotalCents = entries.sumOf { it.menuItem.effectivePriceCents * it.quantity }.toInt()
        val cogsCents = entries.sumOf { it.menuItem.resolvedCogsCents * it.quantity }.toInt()
        val validPromo = appliedPromo?.takeIf { it.active && subtotalCents >= it.minOrderCents }
        val discountCents = if (validPromo != null) {
            ((subtotalCents * validPromo.discountPercent) / 100L).toInt()
        } else 0
        val packagingFeeCents = packagingType.feePaise.toInt()
        val safeTip = riderTipCents.coerceAtLeast(0)
        // USP #1: Platform Fee is ALWAYS ₹0 on ApniRasoi
        val totalCents = max(subtotalCents - discountCents + packagingFeeCents + safeTip, 0)
        val commissionRate = if (kitchen?.pricingModelEnum == PartnerPricingModel.FLAT_SUBSCRIPTION_999) {
            0.0
        } else {
            kitchen?.commissionPercent ?: 5.0
        }
        val commissionCents = ((max(subtotalCents - discountCents, 0) * commissionRate) / 100.0).toInt()
        val riderPayoutCents = 5500 + (entries.sumOf { it.quantity } * 300) + if (isGroupOrder) 1200 else 0
        val weatherBonusCents = if (_weatherSurgeActive.value) 2500 else 0
        val itemsSummary = entries.joinToString(", ") { "${it.quantity}x ${it.menuItem.name}" }
        val itemCount = entries.sumOf { it.quantity }
        val ticketNum = "AR-${Random.nextInt(5000, 9999)}"
        val otp = Random.nextInt(1000, 9999).toString()
        val station = when {
            firstItem.category.contains("Grill", ignoreCase = true) -> KitchenStation.GRILL
            firstItem.category.contains("Bowl", ignoreCase = true) -> KitchenStation.WOK
            firstItem.category.contains("Fry", ignoreCase = true) -> KitchenStation.FRY
            else -> KitchenStation.EXPO
        }

        val isVipSlot = deliverySlot.startsWith("VIP Gold")
        val targetPrep = if (isVipSlot) {
            ((kitchen?.prepTimeMinutes ?: 16L) - 4L).coerceAtLeast(10L).toInt()
        } else {
            (kitchen?.prepTimeMinutes ?: 18L).toInt()
        }
        val resolvedPincode = pincode.filter { it.isDigit() }.take(6).ifBlank { _pinnedPincode.value }
        val fullAddr = deliveryAddress.ifBlank { _pinnedAddress.value }.let { base ->
            if (resolvedPincode.isNotBlank() && !base.contains(resolvedPincode)) {
                "$base - $resolvedPincode".take(160)
            } else base.take(160)
        }
        val locationError = PuneServiceability.validateDeliveryLocation(
            address = fullAddr,
            pincode = resolvedPincode
        )
        if (locationError != null) {
            _statusBanner.value = locationError
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val mergedNotes = buildString {
                val customNotes = _cartCustomizationNotes.value.values.joinToString(" | ")
                if (customNotes.isNotBlank()) append(customNotes)
                if (cookingInstructions.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(cookingInstructions.trim())
                }
            }.take(240)
            val result = repository.createOrder(
                orderNumber = ticketNum,
                kitchenId = firstItem.kitchenId,
                kitchenName = resolvedKitchenName,
                channel = OrderChannel.DIRECT_APP,
                customerName = customerName.ifBlank { "Customer Diner" },
                deliveryAddress = fullAddr,
                station = station,
                priority = if (isVipSlot) OrderPriority.RUSH else OrderPriority.STANDARD,
                deliverySlot = deliverySlot.take(40),
                paymentMethod = paymentMethod,
                promoCode = validPromo?.code ?: "",
                discountCents = discountCents,
                subtotalCents = subtotalCents,
                totalCents = totalCents,
                commissionCents = commissionCents,
                riderPayoutCents = riderPayoutCents,
                itemsSummary = itemsSummary,
                itemCount = itemCount,
                cookingInstructions = mergedNotes,
                targetPrepMinutes = targetPrep,
                riderDistanceKm = 1.4 + Random.nextInt(1, 25) / 10.0,
                deliveryOtp = otp,
                packagingType = packagingType,
                packagingFeeCents = packagingFeeCents,
                riderTipCents = safeTip,
                weatherBonusCents = weatherBonusCents,
                cogsCents = cogsCents,
                cityTier = kitchen?.cityTierEnum ?: CityTier.TIER_2,
                fleetProvider = _selectedFleetProvider.value,
                groupedKitchenCount = distinctKitchenNames.size,
                landmark = landmark.ifBlank { _pinnedLandmark.value },
                pincode = resolvedPincode,
                partnerUserId = kitchen?.userId.orEmpty(),
                initialStatus = OrderStatus.CONFIRMED
            )
            if (result.isSuccess) {
                if (validPromo != null) {
                    repository.incrementPromoUsage(validPromo.id)
                    val fpHash = _deviceTrustRecord.value?.fingerprintHash.orEmpty()
                    if (fpHash.isNotEmpty()) {
                        repository.markDevicePromoClaimed(fpHash)
                        _deviceTrustRecord.value = _deviceTrustRecord.value?.copy(promoClaimed = true)
                    }
                }
                deductLinkedIngredientsForOrder(itemsSummary, itemCount)
                _cart.value = emptyMap()
                _cartCustomizationNotes.value = emptyMap()
                val note = when {
                    isGroupOrder -> " • GROUP ${distinctKitchenNames.size}-KITCHEN SINGLE DELIVERY"
                    isVipSlot -> " • VIP GOLD PEAK PRIORITY"
                    else -> ""
                }
                _statusBanner.value = "Order $ticketNum confirmed$note! OTP: $otp"
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to place order."
            }
            _isBusy.value = false
        }
    }

    // --- KDS DIRECT PARTNER INTAKE ---
    fun ingestPartnerOrder(
        kitchen: KitchenPartner?,
        channel: OrderChannel,
        customerName: String,
        itemsSummary: String,
        itemCount: Int,
        totalCents: Int,
        station: KitchenStation,
        priority: OrderPriority,
        cookingInstructions: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val ticketNum = "AR-${Random.nextInt(5000, 9999)}"
            val otp = Random.nextInt(1000, 9999).toString()
            val commRate = kitchen?.commissionPercent ?: 6.0
            val commissionCents = ((totalCents * commRate) / 100.0).toInt()
            val result = repository.createOrder(
                orderNumber = ticketNum,
                kitchenId = kitchen?.id ?: "flagship_default",
                kitchenName = kitchen?.name ?: "ApniRasoi Flagship — Pune",
                channel = channel,
                customerName = customerName.ifBlank { "Delivery Guest" },
                deliveryAddress = "Partner GPS Drop • Pune - 411001",
                station = station,
                priority = priority,
                deliverySlot = "Instant (25m Parity)",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "",
                discountCents = 0,
                subtotalCents = totalCents,
                totalCents = totalCents,
                commissionCents = commissionCents,
                riderPayoutCents = 5500,
                itemsSummary = itemsSummary,
                itemCount = itemCount.coerceIn(1, 50),
                cookingInstructions = cookingInstructions,
                targetPrepMinutes = (kitchen?.prepTimeMinutes ?: 18L).toInt(),
                riderDistanceKm = 2.1,
                deliveryOtp = otp,
                packagingType = PackagingType.REUSABLE_TIFFIN,
                packagingFeeCents = 0,
                weatherBonusCents = if (_weatherSurgeActive.value) 2500 else 0,
                cogsCents = (totalCents * 34) / 100,
                cityTier = kitchen?.cityTierEnum ?: CityTier.METRO,
                pincode = "411001",
                partnerUserId = kitchen?.userId.orEmpty(),
                initialStatus = OrderStatus.CONFIRMED
            )
            if (result.isSuccess) {
                _statusBanner.value = "Ingested ${channel.label} ticket $ticketNum into ${station.label} KDS."
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to ingest order."
            }
            _isBusy.value = false
        }
    }

    fun observeSingleOrder(orderId: String): Flow<UiState<KitchenOrder?>> =
        repository.observeOrder(orderId)
            .map<KitchenOrder?, UiState<KitchenOrder?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing live order $orderId", rootError)
                emit(UiState.Error(rootError.message ?: "Live order listener disconnected."))
            }

    fun createQuickLiveOrder(
        kitchens: List<KitchenPartner>,
        onCreated: (String) -> Unit = {}
    ) {
        val locationError = PuneServiceability.validateDeliveryLocation(
            address = _pinnedAddress.value,
            pincode = _pinnedPincode.value
        )
        if (locationError != null) {
            _statusBanner.value = locationError
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val kitchen = kitchens.firstOrNull { it.verificationEnum == VerificationStatus.APPROVED }
                ?: kitchens.firstOrNull()
            val ticketNum = "AR-${Random.nextInt(6000, 9999)}"
            val otp = Random.nextInt(1000, 9999).toString()
            val result = repository.createOrder(
                orderNumber = ticketNum,
                kitchenId = kitchen?.id ?: "flagship_pune",
                kitchenName = kitchen?.name ?: "ApniRasoi Flagship — Pune",
                channel = OrderChannel.DIRECT_APP,
                customerName = "Aarav Mehta",
                deliveryAddress = _pinnedAddress.value,
                station = KitchenStation.EXPO,
                priority = if (_goldMember.value) OrderPriority.RUSH else OrderPriority.STANDARD,
                deliverySlot = if (_goldMember.value) "VIP Gold (20m Express)" else "Instant (25-30m)",
                paymentMethod = PaymentMethod.UPI,
                promoCode = "",
                discountCents = 0,
                subtotalCents = 24900,
                totalCents = 24900,
                commissionCents = 1245,
                riderPayoutCents = 5800,
                itemsSummary = "1x Ghar-Style Dal Tadka & Millet Phulka Thali, 1x Masala Chaas",
                itemCount = 2,
                cookingInstructions = "Less oil, hot steel dabba",
                targetPrepMinutes = (kitchen?.prepTimeMinutes ?: 16L).toInt(),
                riderDistanceKm = 2.4,
                deliveryOtp = otp,
                packagingType = PackagingType.REUSABLE_TIFFIN,
                packagingFeeCents = 0,
                riderTipCents = 0,
                weatherBonusCents = if (_weatherSurgeActive.value) 2500 else 0,
                cogsCents = 8400,
                cityTier = kitchen?.cityTierEnum ?: CityTier.METRO,
                fleetProvider = _selectedFleetProvider.value,
                groupedKitchenCount = 1,
                landmark = _pinnedLandmark.value,
                pincode = _pinnedPincode.value,
                partnerUserId = kitchen?.userId.orEmpty(),
                initialStatus = OrderStatus.CONFIRMED
            )
            if (result.isSuccess) {
                val createdId = result.getOrNull().orEmpty()
                _statusBanner.value = "Live order $ticketNum received! Firestore listener active."
                if (createdId.isNotBlank()) onCreated(createdId)
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to create live order."
            }
            _isBusy.value = false
        }
    }

    // --- KDS & DELIVERY LIFECYCLE BUMPS ---
    fun advanceOrderStatus(
        order: KitchenOrder,
        nextStatus: OrderStatus,
        riderNameOverride: String? = null
    ) {
        viewModelScope.launch {
            val elapsedMins = order.createdAt?.let { ts ->
                ((System.currentTimeMillis() - ts.toDate().time) / 60_000L).toInt().coerceIn(1, 300)
            } ?: order.targetPrepMinutes.toInt()
            val actualPrep = if (nextStatus == OrderStatus.READY || nextStatus == OrderStatus.OUT_FOR_DELIVERY) elapsedMins else null
            val assignedRider = when {
                riderNameOverride != null -> riderNameOverride
                nextStatus == OrderStatus.OUT_FOR_DELIVERY && order.riderName.isBlank() -> _riderName.value
                else -> null
            }
            val bonusOverride = if (nextStatus == OrderStatus.OUT_FOR_DELIVERY && _weatherSurgeActive.value && order.weatherBonusCents == 0L) {
                2500
            } else null

            val snapshot = OrderGeoTracker.resolveOrderMapSnapshot(order)
            val targetProgress = when (nextStatus) {
                OrderStatus.CONFIRMED -> 0.0
                OrderStatus.PREPARING -> 0.04
                OrderStatus.READY -> 0.10
                OrderStatus.OUT_FOR_DELIVERY -> max(order.routeProgress, 0.24)
                OrderStatus.DELIVERED -> 1.0
                OrderStatus.CANCELLED -> order.routeProgress
            }
            val nextLatLng = when (nextStatus) {
                OrderStatus.DELIVERED -> snapshot.customerLatLng
                OrderStatus.OUT_FOR_DELIVERY -> OrderGeoTracker.computeNextRouteStep(order, stepIncrement = 0.20).let {
                    LatLng(it.courierLat, it.courierLng)
                }
                else -> snapshot.kitchenLatLng
            }
            if (nextStatus == OrderStatus.DELIVERED || nextStatus == OrderStatus.CANCELLED) {
                stopLiveGpsStream(order.id)
            }

            val result = repository.updateOrderStatus(
                orderId = order.id,
                newStatus = nextStatus,
                actualPrepMinutes = actualPrep,
                riderName = assignedRider,
                riderUserId = if (nextStatus == OrderStatus.OUT_FOR_DELIVERY) currentUserId else null,
                weatherBonusCents = bonusOverride,
                fleetProvider = if (nextStatus == OrderStatus.OUT_FOR_DELIVERY) _selectedFleetProvider.value else null,
                kitchenLat = snapshot.kitchenLatLng.latitude,
                kitchenLng = snapshot.kitchenLatLng.longitude,
                customerLat = snapshot.customerLatLng.latitude,
                customerLng = snapshot.customerLatLng.longitude,
                courierLat = nextLatLng.latitude,
                courierLng = nextLatLng.longitude,
                courierHeading = OrderGeoTracker.computeBearingDegrees(nextLatLng, snapshot.customerLatLng),
                routeProgress = targetProgress,
                liveTrackingActive = (nextStatus == OrderStatus.OUT_FOR_DELIVERY)
            )
            if (result.isSuccess) {
                if (nextStatus == OrderStatus.PREPARING) {
                    deductLinkedIngredientsForOrder(order.itemsSummary, order.itemCount.toInt())
                }
                _statusBanner.value = "${order.orderNumber} updated to ${nextStatus.label} (Live Sync)"
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update ticket."
            }
        }
    }

    // --- GOOGLE MAPS LIVE GPS STREAMING & LOCATION PINGS ---
    fun pushRealDeviceGpsToOrder(order: KitchenOrder, deviceLatLng: LatLng) {
        if (order.statusEnum == OrderStatus.DELIVERED || order.statusEnum == OrderStatus.CANCELLED) return
        viewModelScope.launch {
            val payload = OrderGeoTracker.computeFromRealDeviceLocation(order, deviceLatLng)
            val res = repository.updateOrderLiveLocation(
                orderId = order.id,
                kitchenLat = payload.kitchenLat,
                kitchenLng = payload.kitchenLng,
                customerLat = payload.customerLat,
                customerLng = payload.customerLng,
                courierLat = payload.courierLat,
                courierLng = payload.courierLng,
                courierHeading = payload.courierHeading,
                routeProgress = payload.routeProgress,
                riderDistanceKm = payload.remainingDistanceKm,
                liveTrackingActive = true
            )
            _statusBanner.value = if (res.isSuccess) {
                "Live GPS synced for ${order.orderNumber} (${String.format("%.1f", payload.remainingDistanceKm)} km left)"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to sync live GPS."
            }
        }
    }

    fun stepCourierLocationOnMap(order: KitchenOrder) {
        if (order.statusEnum == OrderStatus.DELIVERED || order.statusEnum == OrderStatus.CANCELLED) return
        viewModelScope.launch {
            val payload = OrderGeoTracker.computeNextRouteStep(order, stepIncrement = 0.16)
            val res = repository.updateOrderLiveLocation(
                orderId = order.id,
                kitchenLat = payload.kitchenLat,
                kitchenLng = payload.kitchenLng,
                customerLat = payload.customerLat,
                customerLng = payload.customerLng,
                courierLat = payload.courierLat,
                courierLng = payload.courierLng,
                courierHeading = payload.courierHeading,
                routeProgress = payload.routeProgress,
                riderDistanceKm = payload.remainingDistanceKm,
                liveTrackingActive = true
            )
            if (res.isSuccess) {
                _statusBanner.value =
                    "Courier GPS updated on map • ${String.format("%.1f", payload.remainingDistanceKm)} km to doorstep"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "GPS ping failed."
            }
        }
    }

    fun toggleLiveGpsStream(order: KitchenOrder) {
        if (liveGpsStreamJobs.containsKey(order.id)) {
            stopLiveGpsStream(order.id)
            _statusBanner.value = "Paused live GPS broadcast for ${order.orderNumber}."
            return
        }
        if (order.statusEnum == OrderStatus.DELIVERED || order.statusEnum == OrderStatus.CANCELLED) {
            _statusBanner.value = "${order.orderNumber} is already completed."
            return
        }
        _streamingOrderIds.update { it + order.id }
        _statusBanner.value = "Live Google Maps GPS stream started for ${order.orderNumber}."
        val job = viewModelScope.launch {
            var workingOrder = order
            try {
                while (workingOrder.statusEnum != OrderStatus.DELIVERED &&
                    workingOrder.statusEnum != OrderStatus.CANCELLED &&
                    workingOrder.routeProgress < 0.95
                ) {
                    val payload = OrderGeoTracker.computeNextRouteStep(workingOrder, stepIncrement = 0.10)
                    val res = repository.updateOrderLiveLocation(
                        orderId = workingOrder.id,
                        kitchenLat = payload.kitchenLat,
                        kitchenLng = payload.kitchenLng,
                        customerLat = payload.customerLat,
                        customerLng = payload.customerLng,
                        courierLat = payload.courierLat,
                        courierLng = payload.courierLng,
                        courierHeading = payload.courierHeading,
                        routeProgress = payload.routeProgress,
                        riderDistanceKm = payload.remainingDistanceKm,
                        liveTrackingActive = true
                    )
                    if (res.isFailure) break
                    workingOrder = workingOrder.copy(
                        kitchenLat = payload.kitchenLat,
                        kitchenLng = payload.kitchenLng,
                        customerLat = payload.customerLat,
                        customerLng = payload.customerLng,
                        courierLat = payload.courierLat,
                        courierLng = payload.courierLng,
                        courierHeading = payload.courierHeading,
                        routeProgress = payload.routeProgress,
                        riderDistanceKm = payload.remainingDistanceKm,
                        liveTrackingActive = true
                    )
                    if (payload.routeProgress >= 0.95) break
                    delay(2600L)
                }
            } finally {
                liveGpsStreamJobs.remove(order.id)
                _streamingOrderIds.update { it - order.id }
            }
        }
        liveGpsStreamJobs[order.id] = job
    }

    private fun stopLiveGpsStream(orderId: String) {
        liveGpsStreamJobs.remove(orderId)?.cancel()
        _streamingOrderIds.update { it - orderId }
    }

    // --- DELIVERY PARTNER DISPATCH MODULE (SIMULATED COURIER ASSIGNMENT + FIRESTORE SYNC) ---
    fun dispatchOrderWithCourierSimulation(
        order: KitchenOrder,
        preferredCourier: CourierPartner? = null,
        allOrders: List<KitchenOrder> = emptyList()
    ) {
        if (_activeDispatchSimulations.value.containsKey(order.id)) return
        viewModelScope.launch {
            try {
                _activeDispatchSimulations.update { current ->
                    current + (
                        order.id to ActiveDispatchSimulation(
                            orderId = order.id,
                            stepLabel = "Broadcasting ${order.orderNumber} to delivery partners...",
                            progress = 0.28f
                        )
                    )
                }
                delay(380L)

                val busyRiders = allOrders
                    .filter { it.statusEnum == OrderStatus.OUT_FOR_DELIVERY && it.riderName.isNotBlank() }
                    .map { it.riderName }
                    .toSet()

                val assignedCourier = preferredCourier?.let {
                    DeliveryPartnerDispatcher.matchBestCourier(
                        order = order,
                        preferredFleet = it.fleetProvider,
                        pinnedCourierId = it.id,
                        activeRiderNames = busyRiders
                    )
                } ?: DeliveryPartnerDispatcher.matchBestCourier(
                    order = order,
                    preferredFleet = _dispatchFleetFilter.value,
                    pinnedCourierId = _pinnedCourierId.value,
                    activeRiderNames = busyRiders
                )

                _activeDispatchSimulations.update { current ->
                    current + (
                        order.id to ActiveDispatchSimulation(
                            orderId = order.id,
                            stepLabel = "Matched ${assignedCourier.name} (${assignedCourier.distanceKm} km away)...",
                            progress = 0.68f,
                            matchedCourier = assignedCourier
                        )
                    )
                }
                delay(460L)

                _activeDispatchSimulations.update { current ->
                    current + (
                        order.id to ActiveDispatchSimulation(
                            orderId = order.id,
                            stepLabel = "Updating Firestore to Out for Delivery...",
                            progress = 0.92f,
                            matchedCourier = assignedCourier
                        )
                    )
                }
                delay(320L)

                val elapsedMins = order.createdAt?.let { ts ->
                    ((System.currentTimeMillis() - ts.toDate().time) / 60_000L).toInt().coerceIn(1, 300)
                } ?: order.targetPrepMinutes.toInt()
                val bonusOverride = if (_weatherSurgeActive.value && order.weatherBonusCents == 0L) 2500 else null

                val initialStep = OrderGeoTracker.computeNextRouteStep(order, stepIncrement = 0.22)
                val result = repository.updateOrderStatus(
                    orderId = order.id,
                    newStatus = OrderStatus.OUT_FOR_DELIVERY,
                    actualPrepMinutes = elapsedMins,
                    riderName = assignedCourier.firestoreRiderName,
                    riderUserId = currentUserId,
                    courierVehicle = assignedCourier.firestoreVehicle,
                    courierPhone = assignedCourier.firestorePhone,
                    riderDistanceKm = initialStep.remainingDistanceKm,
                    weatherBonusCents = bonusOverride,
                    fleetProvider = assignedCourier.fleetProvider,
                    kitchenLat = initialStep.kitchenLat,
                    kitchenLng = initialStep.kitchenLng,
                    customerLat = initialStep.customerLat,
                    customerLng = initialStep.customerLng,
                    courierLat = initialStep.courierLat,
                    courierLng = initialStep.courierLng,
                    courierHeading = initialStep.courierHeading,
                    routeProgress = initialStep.routeProgress,
                    liveTrackingActive = true
                )

                if (result.isSuccess) {
                    val etaMins = DeliveryPartnerDispatcher.estimateDeliveryMinutes(assignedCourier.distanceKm, order)
                    _lastDispatchAssignment.value = DispatchAssignmentEvent(
                        orderId = order.id,
                        orderNumber = order.orderNumber,
                        kitchenName = order.kitchenName,
                        customerName = order.customerName,
                        courier = assignedCourier,
                        estimatedDeliveryMinutes = etaMins
                    )
                    _statusBanner.value =
                        "Dispatched ${order.orderNumber}! Assigned ${assignedCourier.name} (${assignedCourier.fleetProvider.shortLabel}) • ETA ${etaMins}m"
                } else {
                    _statusBanner.value =
                        result.exceptionOrNull()?.localizedMessage ?: "Failed to update order status in Firestore."
                }
            } finally {
                _activeDispatchSimulations.update { it - order.id }
            }
        }
    }

    // --- PHASE 2C: OPTIMIZED POOLED MULTI-ORDER ROUTE ACCEPTANCE ---
    fun acceptPooledOrders(orders: List<KitchenOrder>) {
        if (orders.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            var accepted = 0
            orders.forEach { order ->
                val bonusOverride = if (_weatherSurgeActive.value && order.weatherBonusCents == 0L) 2500 else null
                val res = repository.updateOrderStatus(
                    orderId = order.id,
                    newStatus = OrderStatus.OUT_FOR_DELIVERY,
                    riderName = _riderName.value,
                    weatherBonusCents = bonusOverride,
                    fleetProvider = _selectedFleetProvider.value
                )
                if (res.isSuccess) accepted++
            }
            _statusBanner.value = "Pooled Route Active: Accepted $accepted clustered orders via ${_selectedFleetProvider.value.shortLabel}!"
            _isBusy.value = false
        }
    }

    // --- PHASE 2A: CHEF STORY, PRE-ORDER CUTOFF & FLEXIBLE PRICING MODEL ---
    fun saveChefStoryAndPreOrder(
        kitchen: KitchenPartner,
        story: String,
        instagramHandle: String,
        preOrderCutoff: String,
        pricingModel: PartnerPricingModel,
        kitchenCamCaption: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateKitchenStoryAndPreOrder(
                kitchenId = kitchen.id,
                story = story,
                instagramHandle = instagramHandle,
                preOrderCutoff = preOrderCutoff,
                pricingModel = pricingModel,
                kitchenCamCaption = kitchenCamCaption
            )
            if (res.isSuccess) {
                _statusBanner.value = "Saved ${kitchen.name}: ${pricingModel.badge} & Pre-Order schedule updated!"
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save kitchen profile."
            }
            _isBusy.value = false
        }
    }

    // --- PHASE 2A & 2B: WEEKLY / MONTHLY MEAL SUBSCRIPTIONS ---
    fun createMealSubscriptionPlan(
        kitchen: KitchenPartner,
        title: String,
        cadence: SubscriptionCadence,
        mealType: String,
        priceCents: Int,
        deliveryWindow: String,
        dietaryTag: DietaryTag,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createSubscriptionPlan(
                kitchenId = kitchen.id,
                kitchenName = kitchen.name,
                title = title,
                cadence = cadence,
                mealType = mealType,
                priceCents = priceCents,
                deliveryWindow = deliveryWindow,
                dietaryTag = dietaryTag
            )
            if (res.isSuccess) {
                _statusBanner.value = "Published ${cadence.shortLabel} Plan: \"$title\""
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to publish plan."
            }
            _isBusy.value = false
        }
    }

    fun toggleSubscriptionPlan(plan: MealSubscriptionPlan) {
        viewModelScope.launch {
            val nextSubscribed = !plan.subscribedByMe
            val nextCount = if (nextSubscribed) plan.activeSubscribers + 1L else (plan.activeSubscribers - 1L).coerceAtLeast(0L)
            val res = repository.toggleSubscriptionEnrollment(
                planId = plan.id,
                subscribe = nextSubscribed,
                nextSubscriberCount = nextCount
            )
            if (res.isSuccess) {
                _statusBanner.value = if (nextSubscribed) {
                    "Subscribed to ${plan.title} (${plan.deliveryWindow})! Steel tiffin slot reserved."
                } else {
                    "Paused ${plan.title} subscription."
                }
            }
        }
    }

    fun submitCustomerReview(orderId: String, foodRating: Int, riderRating: Int, note: String) {
        viewModelScope.launch {
            val result = repository.submitOrderReview(orderId, foodRating, riderRating, note)
            if (result.isSuccess) {
                val matchingOrder = (ordersState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.id == orderId }
                if (matchingOrder != null && matchingOrder.kitchenId.isNotBlank()) {
                    repository.submitKitchenReview(
                        kitchenId = matchingOrder.kitchenId,
                        kitchenName = matchingOrder.kitchenName.ifBlank { "ApniRasoi Kitchen" },
                        reviewerName = matchingOrder.customerName.ifBlank { "Verified Diner" },
                        rating = foodRating,
                        tasteRating = foodRating,
                        hygieneRating = foodRating,
                        packagingRating = riderRating,
                        comment = note.trim().ifBlank { "Verified order: ${matchingOrder.itemsSummary}" },
                        highlightTags = listOf("Verified Order"),
                        dishOrdered = matchingOrder.itemsSummary.take(100),
                        verifiedOrder = true
                    )
                }
                _statusBanner.value = "Thanks! Food ($foodRating★) & Rider ($riderRating★) rating saved to kitchen profile."
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Could not save review."
            }
        }
    }

    fun submitKitchenPartnerReview(
        kitchen: KitchenPartner,
        reviewerName: String,
        rating: Int,
        tasteRating: Int,
        hygieneRating: Int,
        packagingRating: Int,
        comment: String,
        highlightTags: List<String>,
        dishOrdered: String,
        verifiedOrder: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitKitchenReview(
                kitchenId = kitchen.id,
                kitchenName = kitchen.name,
                reviewerName = reviewerName,
                rating = rating,
                tasteRating = tasteRating,
                hygieneRating = hygieneRating,
                packagingRating = packagingRating,
                comment = comment,
                highlightTags = highlightTags,
                dishOrdered = dishOrdered,
                verifiedOrder = verifiedOrder
            )
            if (res.isSuccess) {
                val newAvg = res.getOrNull()?.second ?: kitchen.rating
                _statusBanner.value = "Thanks! Your ${rating}★ review for ${kitchen.name} is live (Avg: ${String.format("%.1f", newAvg)}★)."
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save kitchen review."
            }
            _isBusy.value = false
        }
    }

    fun deleteKitchenPartnerReview(review: KitchenReview) {
        viewModelScope.launch {
            val res = repository.deleteKitchenReview(review.id, review.kitchenId)
            _statusBanner.value = if (res.isSuccess) {
                "Removed your review for ${review.kitchenName} and refreshed its average rating."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not remove review."
            }
        }
    }

    // --- USP #2 & #3: DIRECT HUMAN GRIEVANCE REDRESSAL (ZERO AI BOT LOOP) ---
    fun fileHumanGrievance(
        order: KitchenOrder,
        category: GrievanceCategory,
        description: String,
        requestedRefundCents: Int,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val specialist = when (category) {
                GrievanceCategory.VEG_NONVEG_MIXUP -> "Priya Nair • Priority Food Safety Lead"
                GrievanceCategory.MISSING_ITEM, GrievanceCategory.PORTION_PRICE_MISMATCH -> "Arjun Mehta • Instant Refund Specialist"
                else -> "Neha Kapoor • Human Resolution Desk"
            }
            val res = repository.createGrievance(
                orderId = order.id,
                orderNumber = order.orderNumber,
                kitchenName = order.kitchenName,
                category = category,
                description = description,
                refundCents = requestedRefundCents.coerceAtLeast(0),
                assignedSpecialist = specialist,
                status = GrievanceStatus.OPEN_HUMAN_DESK
            )
            if (res.isSuccess) {
                if (!order.disputeFlagged) {
                    repository.toggleOrderDispute(order.id, true)
                }
                _statusBanner.value = "Assigned directly to $specialist (<15m SLA, zero bot loop)."
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not file grievance."
            }
            _isBusy.value = false
        }
    }

    fun assignHumanSpecialist(ticket: GrievanceTicket) {
        viewModelScope.launch {
            val res = repository.updateGrievanceStatus(
                ticketId = ticket.id,
                status = GrievanceStatus.HUMAN_ASSIGNED,
                assignedSpecialist = "Priya Nair • Live Call Connected"
            )
            if (res.isSuccess) {
                _statusBanner.value = "Human specialist connected on ${ticket.orderNumber} (NCH-compliant SLA)."
            }
        }
    }

    fun resolveGrievanceWithRefund(ticket: GrievanceTicket, orders: List<KitchenOrder>) {
        viewModelScope.launch {
            val res = repository.updateGrievanceStatus(
                ticketId = ticket.id,
                status = GrievanceStatus.REFUNDED_RESOLVED
            )
            if (res.isSuccess) {
                val matchedOrder = orders.firstOrNull { it.id == ticket.orderId }
                if (matchedOrder != null && matchedOrder.disputeFlagged) {
                    repository.toggleOrderDispute(matchedOrder.id, false)
                }
                _statusBanner.value = "Instant refund issued & ${ticket.orderNumber} grievance resolved within SLA."
            }
        }
    }

    fun toggleDispute(order: KitchenOrder) {
        viewModelScope.launch {
            val next = !order.disputeFlagged
            val result = repository.toggleOrderDispute(order.id, next)
            _statusBanner.value = if (result.isSuccess) {
                if (next) "Flagged ${order.orderNumber} for Human Redressal Desk."
                else "Resolved dispute on ${order.orderNumber}."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Dispute update failed."
            }
        }
    }

    // --- CHEF DAILY MENU PUBLISHER (USP #4 Portion/Price Parity + USP #9 Nutrition) ---
    fun publishMenuItem(
        kitchen: KitchenPartner,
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
        glycemicNote: String = "Low GI",
        cogsCents: Int = (priceCents * 34) / 100,
        verifiedWeightGrams: Int = 450,
        regionalStyle: RegionalStyle = RegionalStyle.GHAR_KA_KHAANA,
        allTimeFavorite: Boolean = false,
        photoData: String = "",
        photoPreset: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createMenuItem(
                kitchenId = kitchen.id,
                kitchenName = kitchen.name,
                name = name,
                description = description,
                category = category,
                dietaryTag = dietaryTag,
                spiceLevel = spiceLevel,
                mealSlot = mealSlot,
                portionSize = portionSize,
                allergens = allergens,
                priceCents = priceCents,
                discountPercent = discountPercent,
                todaysSpecial = todaysSpecial,
                stockQty = stockQty,
                caloriesKcal = caloriesKcal,
                proteinGrams = proteinGrams,
                oilLevel = oilLevel,
                glycemicNote = glycemicNote,
                cogsCents = cogsCents,
                verifiedWeightGrams = verifiedWeightGrams,
                regionalStyle = regionalStyle,
                allTimeFavorite = allTimeFavorite,
                photoData = photoData,
                photoPreset = photoPreset
            )
            if (result.isSuccess) {
                _statusBanner.value = "Published \"$name\" with dish photo & details."
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to publish dish."
            }
            _isBusy.value = false
        }
    }

    fun updateMenuItem(
        item: DailyMenuItem,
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
        caloriesKcal: Int,
        proteinGrams: Int,
        oilLevel: String,
        glycemicNote: String,
        cogsCents: Int,
        verifiedWeightGrams: Int,
        regionalStyle: RegionalStyle,
        photoData: String,
        photoPreset: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateMenuItem(
                itemId = item.id,
                name = name,
                description = description,
                category = category,
                dietaryTag = dietaryTag,
                spiceLevel = spiceLevel,
                mealSlot = mealSlot,
                portionSize = portionSize,
                allergens = allergens,
                priceCents = priceCents,
                discountPercent = discountPercent,
                inStock = inStock,
                todaysSpecial = todaysSpecial,
                stockQty = stockQty,
                caloriesKcal = caloriesKcal,
                proteinGrams = proteinGrams,
                oilLevel = oilLevel,
                glycemicNote = glycemicNote,
                cogsCents = cogsCents,
                verifiedWeightGrams = verifiedWeightGrams,
                regionalStyle = regionalStyle,
                photoData = photoData,
                photoPreset = photoPreset
            )
            if (result.isSuccess) {
                _statusBanner.value = "Updated \"$name\" on live menu."
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update dish."
            }
            _isBusy.value = false
        }
    }

    fun toggleDishStock(item: DailyMenuItem) {
        viewModelScope.launch {
            val nextInStock = !item.inStock
            val nextQty = if (nextInStock && item.stockQty == 0L) item.parLevel.toInt() else item.stockQty.toInt()
            val result = repository.toggleMenuItemStock(item.id, nextInStock, nextQty)
            _statusBanner.value = if (result.isSuccess) {
                "${item.name}: ${if (nextInStock) "In Stock" else "Sold Out"}"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update dish stock."
            }
        }
    }

    fun toggleDishSpecial(item: DailyMenuItem) {
        viewModelScope.launch {
            val result = repository.toggleMenuItemStock(
                menuItemId = item.id,
                inStock = item.inStock,
                todaysSpecial = !item.todaysSpecial
            )
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Update failed."
            }
        }
    }

    fun deleteMenuItem(item: DailyMenuItem) {
        viewModelScope.launch {
            val result = repository.deleteMenuItem(item.id)
            if (result.isSuccess) _statusBanner.value = "Removed ${item.name} from menu."
        }
    }

    // --- INVENTORY SKUs & AUTOMATED DISH-INGREDIENT LOW-STOCK ALERTS ---
    fun toggleAutoStockAlerts(enabled: Boolean) {
        _autoStockAlertsEnabled.value = enabled
        _statusBanner.value = if (enabled) {
            "Automated ingredient low-stock alerts enabled."
        } else {
            "Automated ingredient alerts paused."
        }
    }

    fun processAutomatedStockAlerts(
        context: Context,
        alerts: List<LowStockIngredientAlert>
    ) {
        val activeIds = alerts.map { it.id }.toSet()
        // Clear tracking & OS notifications for ingredients restocked above threshold
        val recoveredIds = dispatchedAlertLevels.keys.filter { it !in activeIds }
        recoveredIds.forEach { id ->
            dispatchedAlertLevels.remove(id)
            LowStockNotificationManager.cancelAlertForItem(context, id)
        }
        if (recoveredIds.isNotEmpty()) {
            _acknowledgedAlertKeys.update { keys ->
                keys.filterNot { sig -> recoveredIds.any { id -> sig.startsWith("$id:") } }.toSet()
            }
        }

        if (!_autoStockAlertsEnabled.value) {
            hasEvaluatedInitialInventory = true
            return
        }

        val newlyTriggered = mutableListOf<LowStockIngredientAlert>()
        alerts.forEach { alert ->
            val previousSeverity = dispatchedAlertLevels[alert.id]
            val shouldNotify = previousSeverity == null ||
                alert.severity.priorityRank > previousSeverity.priorityRank
            if (shouldNotify) {
                dispatchedAlertLevels[alert.id] = alert.severity
                newlyTriggered.add(alert)
            }
        }

        if (newlyTriggered.isNotEmpty()) {
            val timestamp = IngredientStockAlertEngine.currentTimeLabel()
            val newEntries = newlyTriggered.map { alert ->
                val posted = LowStockNotificationManager.postLowStockAlert(context, alert)
                AlertActivityEntry(
                    id = "${alert.id}_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}",
                    timestampLabel = timestamp,
                    title = alert.headline,
                    detail = alert.summaryBody,
                    severity = alert.severity,
                    systemNotificationSent = posted
                )
            }
            if (newlyTriggered.size >= 2) {
                LowStockNotificationManager.postBatchSummary(context, newlyTriggered)
            }
            _alertActivityLog.update { existing -> (newEntries + existing).take(30) }

            // Show immediate in-app banner whenever stock actively crosses a threshold after initial sync
            if (hasEvaluatedInitialInventory) {
                val top = newlyTriggered.first()
                _statusBanner.value = "Alert: ${top.headline} — ${top.summaryBody}"
            }
        }
        hasEvaluatedInitialInventory = true
    }

    fun sendTestLowStockNotification(context: Context) {
        val currentAlerts = lowStockAlerts.value
        val targetAlert = currentAlerts.firstOrNull() ?: run {
            val inventory = (inventoryState.value as? UiState.Success)?.data.orEmpty()
            val menu = (menuItemsState.value as? UiState.Success)?.data.orEmpty()
            val sampleItem = inventory.firstOrNull() ?: InventoryItem(
                id = "test_saffron_sku",
                sku = "ING-SAF-04",
                name = "Kashmiri Saffron & Whole Spices",
                category = InventoryCategory.SAUCES.name,
                unit = "packs",
                quantity = 2.0,
                parLevel = 12.0,
                reorderThreshold = 5.0,
                supplierName = "SpiceRoute Direct",
                linkedDishNames = "Royal Awadhi Subz Dum Biryani"
            )
            val (dishNames, matchedDishes) = IngredientStockAlertEngine.resolveAffectedDishes(sampleItem, menu)
            LowStockIngredientAlert(
                id = sampleItem.id,
                inventoryItem = sampleItem,
                severity = StockAlertSeverity.LOW_WARNING,
                affectedDishNames = dishNames.ifEmpty { listOf("Royal Awadhi Subz Dum Biryani") },
                affectedMenuItems = matchedDishes,
                recommendedRestockQty = (sampleItem.parLevel - sampleItem.quantity).coerceAtLeast(1.0),
                acknowledged = false,
                signatureKey = "${sampleItem.id}:TEST"
            )
        }

        val posted = LowStockNotificationManager.postLowStockAlert(context, targetAlert)
        val entry = AlertActivityEntry(
            id = "test_${System.currentTimeMillis()}",
            timestampLabel = IngredientStockAlertEngine.currentTimeLabel(),
            title = "[Test] ${targetAlert.headline}",
            detail = targetAlert.summaryBody,
            severity = targetAlert.severity,
            systemNotificationSent = posted
        )
        _alertActivityLog.update { (listOf(entry) + it).take(30) }
        _statusBanner.value = if (posted) {
            "Low-stock notification sent for ${targetAlert.inventoryItem.name}!"
        } else {
            "In-app alert logged for ${targetAlert.inventoryItem.name} (grant OS notification permission for push banners)."
        }
    }

    fun acknowledgeLowStockAlert(alert: LowStockIngredientAlert, context: Context) {
        _acknowledgedAlertKeys.update { it + alert.signatureKey }
        LowStockNotificationManager.cancelAlertForItem(context, alert.id)
    }

    fun acknowledgeAllLowStockAlerts(context: Context) {
        val current = lowStockAlerts.value
        _acknowledgedAlertKeys.update { it + current.map { a -> a.signatureKey } }
        current.forEach { LowStockNotificationManager.cancelAlertForItem(context, it.id) }
        _statusBanner.value = "Acknowledged ${current.size} low-stock alerts."
    }

    fun markAffectedDishesSoldOut(alert: LowStockIngredientAlert) {
        val targets = alert.affectedMenuItems.filter { it.inStock }
        if (targets.isEmpty()) {
            _statusBanner.value = "All linked dishes for ${alert.inventoryItem.name} are already paused."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            var pausedCount = 0
            targets.forEach { dish ->
                val res = repository.toggleMenuItemStock(dish.id, inStock = false, stockQty = 0)
                if (res.isSuccess) pausedCount++
            }
            _statusBanner.value = "Paused $pausedCount dish(es) affected by low ${alert.inventoryItem.name}."
            _isBusy.value = false
        }
    }

    private fun deductLinkedIngredientsForOrder(itemsSummary: String, itemCount: Int) {
        val currentInventory = (inventoryState.value as? UiState.Success)?.data.orEmpty()
        val currentMenu = (menuItemsState.value as? UiState.Success)?.data.orEmpty()
        if (currentInventory.isEmpty()) return
        val deductions = IngredientStockAlertEngine.computeOrderIngredientDeductions(
            orderItemsSummary = itemsSummary,
            itemCount = itemCount,
            inventory = currentInventory,
            menuItems = currentMenu
        )
        if (deductions.isEmpty()) return
        viewModelScope.launch {
            deductions.forEach { (sku, amount) ->
                val nextQty = (sku.quantity - amount).coerceAtLeast(0.0)
                repository.updateInventoryQuantity(sku.id, nextQty)
            }
        }
    }

    fun addInventoryItem(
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
        alertsEnabled: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInventoryItem(
                sku = sku,
                name = name,
                category = category,
                unit = unit,
                quantity = quantity,
                parLevel = parLevel,
                reorderThreshold = reorderThreshold,
                unitCostCents = unitCostCents,
                supplierName = supplierName,
                linkedDishNames = linkedDishNames,
                alertsEnabled = alertsEnabled
            )
            if (result.isSuccess) {
                _statusBanner.value = "Added $name ($sku) with low-stock threshold $reorderThreshold $unit."
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to add SKU."
            }
            _isBusy.value = false
        }
    }

    fun updateInventoryAlertConfig(
        item: InventoryItem,
        reorderThreshold: Double,
        linkedDishNames: String,
        alertsEnabled: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateInventoryAlertConfig(
                itemId = item.id,
                reorderThreshold = reorderThreshold,
                parLevel = item.parLevel,
                linkedDishNames = linkedDishNames,
                alertsEnabled = alertsEnabled
            )
            if (res.isSuccess) {
                // Re-arm alert evaluation for this SKU so threshold updates trigger immediately if needed
                dispatchedAlertLevels.remove(item.id)
                _statusBanner.value = "Updated alert threshold for ${item.name} (<= $reorderThreshold ${item.unit})."
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update alert rule."
            }
            _isBusy.value = false
        }
    }

    fun adjustInventory(item: InventoryItem, delta: Double) {
        viewModelScope.launch {
            val next = (item.quantity + delta).coerceIn(0.0, 100_000.0)
            repository.updateInventoryQuantity(item.id, next)
        }
    }

    fun restockToPar(item: InventoryItem) {
        viewModelScope.launch {
            val res = repository.updateInventoryQuantity(item.id, item.parLevel)
            if (res.isSuccess) {
                dispatchedAlertLevels.remove(item.id)
                _statusBanner.value = "Restocked ${item.name} to par (${item.parLevel} ${item.unit})."
            }
        }
    }

    fun deleteInventory(item: InventoryItem) {
        viewModelScope.launch {
            dispatchedAlertLevels.remove(item.id)
            repository.deleteInventoryItem(item.id)
        }
    }

    // --- PARTNER BANK DETAILS & WEEKLY PAYOUT SETTLEMENTS ---
    fun savePartnerBankDetails(
        rawAccountNumber: String,
        ifscCode: String,
        upiId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val digits = rawAccountNumber.filter { it.isDigit() }
            val maskedAccount = when {
                digits.length >= 4 -> "XXXX-XXXX-${digits.takeLast(4)}"
                rawAccountNumber.trim().startsWith("XXXX") -> rawAccountNumber.trim().take(32)
                else -> rawAccountNumber.trim().take(32)
            }
            val res = repository.updatePartnerBankDetails(
                bankAccountMask = maskedAccount,
                ifscCode = ifscCode.trim().uppercase(),
                upiId = upiId.trim()
            )
            if (res.isSuccess) {
                _statusBanner.value = "Saved payout bank / UPI details ($maskedAccount)."
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save bank details."
            }
            _isBusy.value = false
        }
    }

    fun generateWeeklyPayoutSettlement(
        kitchen: KitchenPartner,
        kitchenOrders: List<KitchenOrder>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val nowMs = System.currentTimeMillis()
            val weekStartMs = nowMs - (7L * 24L * 60L * 60L * 1000L)
            val dateFmt = SimpleDateFormat("dd MMM", Locale.US)
            val weekLabel = "${dateFmt.format(Date(weekStartMs))} – ${dateFmt.format(Date(nowMs))} Payout"

            val billableOrders = kitchenOrders.filter {
                it.kitchenId == kitchen.id && it.statusEnum != OrderStatus.CANCELLED
            }
            val grossSales = billableOrders.sumOf { it.subtotalCents }
            val commissionFee = if (kitchen.pricingModelEnum == PartnerPricingModel.FLAT_SUBSCRIPTION_999) {
                if (billableOrders.isEmpty()) 0L else 25000L // Weekly pro-rata of ₹999/mo flat plan
            } else {
                billableOrders.sumOf { it.commissionCents }
            }

            if (grossSales <= 0L) {
                _statusBanner.value = "No billable orders found yet for ${kitchen.name} to generate a weekly settlement."
                _isBusy.value = false
                return@launch
            }

            val res = repository.createPayoutSettlement(
                partnerUserId = kitchen.userId.ifBlank { currentUserId },
                kitchenId = kitchen.id,
                kitchenName = kitchen.name,
                organisationName = kitchen.organisationName.ifBlank { kitchen.name },
                gstNumber = kitchen.gstNumber,
                weekLabel = weekLabel,
                periodStartMillis = weekStartMs,
                periodEndMillis = nowMs,
                orderCount = billableOrders.size,
                grossSalesCents = grossSales,
                platformFeeCents = commissionFee,
                bankAccountMask = profile?.bankAccountMask.orEmpty().ifBlank { "Pending Bank Setup" },
                ifscCode = profile?.ifscCode.orEmpty(),
                upiId = profile?.upiId.orEmpty(),
                payoutStatus = PayoutStatus.PENDING_REVIEW,
                utrNumber = ""
            )
            if (res.isSuccess) {
                _statusBanner.value = "Generated weekly GST payout statement for ${kitchen.name} ($weekLabel)."
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to generate weekly settlement."
            }
            _isBusy.value = false
        }
    }

    fun updatePayoutSettlementStatus(
        settlement: PayoutSettlement,
        newStatus: PayoutStatus,
        utrNumber: String = settlement.utrNumber
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updatePayoutSettlementStatus(
                settlementId = settlement.id,
                status = newStatus,
                utrNumber = utrNumber
            )
            if (res.isSuccess) {
                val utrNote = if (utrNumber.isNotBlank()) " • UTR $utrNumber" else ""
                _statusBanner.value = "${settlement.kitchenName} payout marked ${newStatus.label}$utrNote."
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update settlement status."
            }
            _isBusy.value = false
        }
    }

    // --- KITCHEN PARTNER SIGN-UP ONBOARDING (SAVES GST, ORG, CONTACT, ADDRESS, 40-WORD BIO & INITIAL DISHES) ---
    fun completeKitchenPartnerOnboarding(draft: KitchenPartnerSignupDraft) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.ensureUserProfile(PortalRole.CHEF_KDS)
            val isAdmin = isAdminAccount.value
            val inferredCity = draft.address
                .split(",")
                .map { it.trim() }
                .lastOrNull { it.length in 3..32 && it.any { c -> c.isLetter() } }
                ?: "Pune"
            val initialVerification = if (isAdmin) VerificationStatus.APPROVED else VerificationStatus.PENDING
            val createKitchenRes = repository.createKitchen(
                name = draft.kitchenName,
                chefName = draft.contactPersonName,
                cuisine = draft.cuisine,
                story = draft.profileBio40Words,
                firstParty = false,
                fssaiLicense = draft.fssaiLicense.ifBlank { "FSSAI-PENDING" },
                commissionPercent = 5.0,
                prepTimeMinutes = 18,
                city = inferredCity,
                cityTier = CityTier.METRO,
                verificationStatus = initialVerification,
                featured = false,
                gstNumber = draft.gstNumber,
                organisationName = draft.organisationName,
                contactPhone = draft.contactNumber,
                contactEmail = draft.emailId,
                address = draft.address
            )

            if (createKitchenRes.isSuccess) {
                val kitchenId = createKitchenRes.getOrNull().orEmpty()
                var publishedDishes = 0
                draft.dishes.forEach { dish ->
                    val dishRes = repository.createMenuItem(
                        kitchenId = kitchenId,
                        kitchenName = draft.kitchenName,
                        name = dish.name,
                        description = "Freshly prepared by ${draft.kitchenName} (${draft.organisationName}).",
                        category = dish.category,
                        dietaryTag = dish.dietaryTag,
                        spiceLevel = SpiceLevel.MEDIUM,
                        mealSlot = MealSlot.ALL_DAY,
                        portionSize = dish.portionSize,
                        allergens = "Fresh home-kitchen ingredients",
                        priceCents = (dish.priceRupees * 100).coerceIn(100, 1_000_000),
                        discountPercent = 0,
                        todaysSpecial = true,
                        stockQty = 25
                    )
                    if (dishRes.isSuccess) publishedDishes++
                }
                _statusBanner.value = if (initialVerification == VerificationStatus.APPROVED) {
                    "Welcome ${draft.kitchenName}! Registered with $publishedDishes live dish(es) on ApniRasoi."
                } else {
                    "Welcome ${draft.kitchenName}! Submitted with $publishedDishes dish(es) — pending Admin FSSAI verification."
                }
            } else {
                _statusBanner.value = createKitchenRes.exceptionOrNull()?.localizedMessage
                    ?: "Signed in, but could not save kitchen partner profile."
            }
            _isBusy.value = false
        }
    }

    // --- ADMIN & PARTNER ONBOARDING (USP #7 City Tier Support) ---
    fun registerKitchen(
        name: String,
        chefName: String,
        cuisine: String,
        story: String,
        firstParty: Boolean,
        fssaiLicense: String,
        commissionPercent: Double,
        prepTimeMinutes: Int,
        city: String = "Pune",
        cityTier: CityTier = CityTier.METRO,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createKitchen(
                name = name,
                chefName = chefName,
                cuisine = cuisine,
                story = story,
                firstParty = firstParty,
                fssaiLicense = fssaiLicense,
                commissionPercent = commissionPercent,
                prepTimeMinutes = prepTimeMinutes,
                city = city,
                cityTier = cityTier
            )
            if (result.isSuccess) {
                _statusBanner.value = if (firstParty) "Launched 1P Flagship Kitchen in $city (${cityTier.label})"
                else "Submitted $name ($city • ${cityTier.label}) for FSSAI verification."
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save kitchen."
            }
            _isBusy.value = false
        }
    }

    fun setKitchenVerification(kitchen: KitchenPartner, status: VerificationStatus) {
        viewModelScope.launch {
            val result = repository.updateKitchenAdminControls(
                kitchenId = kitchen.id,
                verificationStatus = status,
                onlineOpen = status == VerificationStatus.APPROVED
            )
            if (result.isSuccess) {
                _statusBanner.value = "${kitchen.name} marked ${status.label}."
            }
        }
    }

    fun updateKitchenCommission(kitchen: KitchenPartner, commissionPercent: Double) {
        viewModelScope.launch {
            val result = repository.updateKitchenAdminControls(
                kitchenId = kitchen.id,
                commissionPercent = commissionPercent
            )
            if (result.isSuccess) {
                _statusBanner.value = "Updated ${kitchen.name} fair commission to ${commissionPercent.toInt()}%."
            }
        }
    }

    fun toggleKitchenOnline(kitchen: KitchenPartner) {
        viewModelScope.launch {
            repository.updateKitchenAdminControls(
                kitchenId = kitchen.id,
                onlineOpen = !kitchen.onlineOpen
            )
        }
    }

    fun toggleKitchenAutoDispatch(kitchen: KitchenPartner) {
        viewModelScope.launch {
            repository.updateKitchenAdminControls(
                kitchenId = kitchen.id,
                autoDispatchEnabled = !kitchen.autoDispatchEnabled
            )
        }
    }

    fun toggleKitchenFeatured(kitchen: KitchenPartner) {
        viewModelScope.launch {
            repository.updateKitchenAdminControls(
                kitchenId = kitchen.id,
                featured = !kitchen.featured
            )
        }
    }

    // --- SPONSORED AD BIDDING (MERCHANT TOP-SEARCH PLACEMENT) ---
    fun updateKitchenSponsoredAd(
        kitchen: KitchenPartner,
        sponsoredActive: Boolean,
        sponsoredBidCents: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateKitchenSponsoredAd(
                kitchenId = kitchen.id,
                sponsoredActive = sponsoredActive,
                sponsoredBidCents = sponsoredBidCents
            )
            _statusBanner.value = if (res.isSuccess) {
                if (sponsoredActive) {
                    "Sponsored Boost LIVE for ${kitchen.name} (₹${sponsoredBidCents / 100L}/day top Pune search placement)."
                } else {
                    "Paused Sponsored Search Boost for ${kitchen.name}."
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update sponsored ad bid."
            }
            _isBusy.value = false
        }
    }

    // --- KDS ORDER REJECTION ---
    fun rejectKdsOrder(order: KitchenOrder, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            stopLiveGpsStream(order.id)
            val res = repository.updateOrderStatus(
                orderId = order.id,
                newStatus = OrderStatus.CANCELLED,
                liveTrackingActive = false
            )
            _statusBanner.value = if (res.isSuccess) {
                "Order #${order.orderNumber} rejected ($reason) & auto-refund triggered."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to reject order."
            }
            _isBusy.value = false
        }
    }

    // --- CHEF'S TABLE / HOME DINING RESERVATIONS ---
    fun bookDiningReservation(
        kitchen: KitchenPartner,
        guestName: String,
        guestCount: Int,
        reservationDate: String,
        timeSlot: String,
        specialRequest: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createDiningReservation(
                kitchenId = kitchen.id,
                kitchenName = kitchen.name,
                partnerUserId = kitchen.userId,
                guestName = guestName,
                guestCount = guestCount,
                reservationDate = reservationDate,
                timeSlot = timeSlot,
                specialRequest = specialRequest
            )
            if (res.isSuccess) {
                _statusBanner.value = "Table for $guestCount requested at ${kitchen.name} ($reservationDate, $timeSlot)!"
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to create reservation."
            }
            _isBusy.value = false
        }
    }

    fun updateDiningReservationStatus(
        reservation: DiningReservation,
        status: ReservationStatus
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateDiningReservationStatus(reservation.id, status)
            _statusBanner.value = if (res.isSuccess) {
                "Reservation for ${reservation.guestName} marked ${status.label}."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update reservation."
            }
            _isBusy.value = false
        }
    }

    // --- DELIVERY PARTNER 6-STEP REGISTRATION & BGV ---
    fun saveDeliveryPartnerApplication(
        app: DeliveryPartnerApplication,
        bannerMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveDeliveryPartnerApplication(app)
            if (res.isSuccess) {
                if (app.fullName.isNotBlank()) {
                    _riderName.value = "${app.fullName.trim()} (${app.vehicleEnum.shortLabel})"
                }
                _statusBanner.value = bannerMessage
                onSuccess()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Failed to save delivery partner registration."
            }
            _isBusy.value = false
        }
    }

    fun reviewDeliveryPartnerBgv(
        application: DeliveryPartnerApplication,
        status: RiderBgvStatus,
        reviewNote: String = ""
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.reviewDeliveryPartnerBgv(
                applicantUserId = application.userId.ifBlank { application.id },
                status = status,
                reviewNote = reviewNote
            )
            _statusBanner.value = if (res.isSuccess) {
                "Rider ${application.fullName.ifBlank { "Partner" }} updated to ${status.label}."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update rider BGV status."
            }
            _isBusy.value = false
        }
    }

    // --- PROMO CODES ---
    fun addPromoCode(code: String, title: String, discountPercent: Int, minOrderCents: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPromoCode(code, title, discountPercent, minOrderCents)
            if (result.isSuccess) {
                _statusBanner.value = "Published promo ${code.uppercase()} ($discountPercent% off)."
                onSuccess()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to create promo."
            }
            _isBusy.value = false
        }
    }

    fun togglePromo(promo: PromoCode) {
        viewModelScope.launch {
            repository.togglePromoActive(promo.id, !promo.active)
        }
    }

    // --- EXPLICIT STARTER WORKSPACE INITIALIZATION ---
    fun initializeStarterWorkspace() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.bootstrapStarterWorkspace()
            _statusBanner.value = if (result.isSuccess) {
                "ApniRasoi initialized across Metro, Tier-2 & Tier-3 kitchens with ₹0 fees, nutrition menus, steel tiffins & live human desk!"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to initialize workspace."
            }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "KitchenPortalVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
