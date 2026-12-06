package com.example.ui.screens

import com.google.android.gms.maps.model.LatLng
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.ApniRasoiLogoMedallion
import com.example.auth.IndianToranDivider
import com.example.data.AddressLabelType
import com.example.data.CartEntry
import com.example.data.CityTier
import com.example.data.CustomerDeliveryAddress
import com.example.data.DailyMenuItem
import com.example.data.DeviceFingerprintRecord
import com.example.data.DietaryTag
import com.example.data.DiningReservation
import com.example.data.GrievanceCategory
import com.example.data.GrievanceStatus
import com.example.data.GrievanceTicket
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.KitchenReview
import com.example.data.MealSubscriptionPlan
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.PackagingType
import com.example.data.PaymentMethod
import com.example.data.PromoCode
import com.example.data.RegionalStyle
import com.example.data.SavedPaymentMethod
import com.example.data.SavedPaymentMethodType
import com.example.data.UiState
import com.example.data.VerificationStatus
import com.example.delivery.HyperlocalMarketplaceEngine
import com.example.delivery.KitchenProximityInfo
import kotlinx.coroutines.flow.Flow
import com.example.ui.components.ApniRasoiUspCharterDialog
import com.example.ui.components.DietaryBadge
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.FramedDishPhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.orderStatusColor
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class VegFilterMode(val label: String) {
    ALL("All"),
    VEG("Pure Veg"),
    NON_VEG("Non-Veg")
}

private enum class MenuBrowseTab(val label: String) {
    ALL_DISHES("All Dishes"),
    TODAYS_SPECIAL("Today's Special"),
    DAILY_SUBSCRIPTIONS("Tiffin Plans"),
    RASOI_MART("RasoiMart 15m"),
    CHEFS_TABLE("Chef's Table")
}

@Composable
fun CustomerStorefrontScreen(
    kitchens: List<KitchenPartner>,
    menuItems: List<DailyMenuItem>,
    orders: List<KitchenOrder>,
    orderHistoryState: UiState<List<KitchenOrder>>,
    isRefreshingOrderHistory: Boolean,
    lastOrderHistorySyncMillis: Long?,
    kitchenReviews: List<KitchenReview>,
    currentUserDisplayName: String,
    currentUserId: String = "",
    isAdmin: Boolean = false,
    promos: List<PromoCode>,
    grievances: List<GrievanceTicket>,
    subscriptions: List<MealSubscriptionPlan>,
    savedAddresses: List<CustomerDeliveryAddress>,
    cart: Map<String, CartEntry>,
    goldMember: Boolean,
    pinnedAddressLabel: String,
    pinnedAddress: String,
    pinnedLandmark: String,
    pinnedPincode: String,
    isBusy: Boolean,
    streamingOrderIds: Set<String> = emptySet(),
    observeOrderById: (String) -> Flow<UiState<KitchenOrder?>>,
    onRefreshOrderHistory: () -> Unit,
    onReorderPastOrder: (KitchenOrder) -> Boolean,
    onAdvanceOrderStatus: (KitchenOrder, OrderStatus) -> Unit,
    onStepCourierLocation: ((KitchenOrder) -> Unit)? = null,
    onToggleLiveGpsStream: ((KitchenOrder) -> Unit)? = null,
    onPushDeviceGps: ((KitchenOrder, LatLng) -> Unit)? = null,
    onCreateLiveOrder: () -> Unit,
    onToggleGoldMember: () -> Unit,
    onSaveDeliveryAddress: (
        existingId: String?,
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
        defaultSelected: Boolean
    ) -> Unit,
    onSelectSavedAddress: (CustomerDeliveryAddress) -> Unit,
    onDeleteSavedAddress: (CustomerDeliveryAddress) -> Unit,
    onToggleSubscription: (MealSubscriptionPlan) -> Unit,
    onShareFeedback: (String) -> Unit,
    onAddToCart: (DailyMenuItem) -> Unit,
    onDecrementCart: (String) -> Unit,
    onPlaceOrder: (
        customerName: String,
        address: String,
        landmark: String,
        pincode: String,
        slot: String,
        payment: PaymentMethod,
        instructions: String,
        promo: PromoCode?,
        packagingType: PackagingType,
        riderTipCents: Int
    ) -> Unit,
    onSubmitReview: (orderId: String, foodRating: Int, riderRating: Int, note: String) -> Unit,
    onSubmitKitchenReview: (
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
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteKitchenReview: (KitchenReview) -> Unit,
    onFileGrievance: (order: KitchenOrder, category: GrievanceCategory, description: String, refundCents: Int) -> Unit,
    onBootstrapWorkspace: () -> Unit,
    onSwitchToChef: () -> Unit,
    reservations: List<DiningReservation> = emptyList(),
    onAddCustomizedToCart: (DailyMenuItem, String, Int) -> Unit = { dish, _, _ -> onAddToCart(dish) },
    onBookDiningReservation: (
        kitchen: KitchenPartner,
        guestName: String,
        guestCount: Int,
        reservationDate: String,
        timeSlot: String,
        specialRequest: String,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCancelDiningReservation: (DiningReservation) -> Unit = {},
    savedPaymentMethods: List<SavedPaymentMethod> = emptyList(),
    deviceTrust: DeviceFingerprintRecord? = null,
    onSavePaymentMethod: (
        methodType: SavedPaymentMethodType,
        networkToken: String,
        cardNetwork: String,
        last4: String,
        upiHandle: String,
        expiryLabel: String,
        nickname: String,
        defaultMethod: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeletePaymentMethod: (SavedPaymentMethod) -> Unit = {},
    onOpenCustomerProfileSetup: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Home & Menu, 1 = My Orders, 2 = Live Track
    var searchQuery by remember { mutableStateOf("") }
    var selectedMenuTab by remember { mutableStateOf(MenuBrowseTab.ALL_DISHES) }
    var vegFilter by remember { mutableStateOf(VegFilterMode.ALL) }
    var selectedRegional by remember { mutableStateOf<RegionalStyle?>(null) }
    var selectedCollection by remember { mutableStateOf<CuratedCollection?>(null) }
    var selectedDietary by remember { mutableStateOf<DietaryTag?>(null) }
    var selectedCityTier by remember { mutableStateOf<CityTier?>(null) }
    var selectedRadiusKm by remember { mutableStateOf<Double?>(null) } // null = All Pune, or 3.0 / 5.0 / 7.0 km
    var selectedKitchenId by remember { mutableStateOf<String?>(null) }
    var discoveryFilterState by remember { mutableStateOf(CustomerDiscoveryFilterState()) }
    var showSortFilterModal by remember { mutableStateOf(false) }
    var detailKitchen by remember { mutableStateOf<KitchenPartner?>(null) }
    var reviewComposerKitchen by remember { mutableStateOf<KitchenPartner?>(null) }
    var customizeTargetDish by remember { mutableStateOf<DailyMenuItem?>(null) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showUspCharterDialog by remember { mutableStateOf(false) }
    var reviewTargetOrder by remember { mutableStateOf<KitchenOrder?>(null) }
    var invoiceTargetOrder by remember { mutableStateOf<KitchenOrder?>(null) }
    var grievanceTargetOrder by remember { mutableStateOf<KitchenOrder?>(null) }

    // Real-time 1s clock for Live Order ETA countdown
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(selectedTab) {
        while (selectedTab == 2) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val kitchensById = remember(kitchens) { kitchens.associateBy { it.id } }
    val reviewsByKitchenId = remember(kitchenReviews) { kitchenReviews.groupBy { it.kitchenId } }
    val dishesByKitchenId = remember(menuItems) { menuItems.groupBy { it.kitchenId } }
    val authProfilesByKitchenId = remember(kitchens, dishesByKitchenId) {
        kitchens.associate { k ->
            k.id to computeKitchenAuthProfile(k, dishesByKitchenId[k.id].orEmpty())
        }
    }
    val ratingByKitchenId = remember(kitchens, reviewsByKitchenId) {
        kitchens.associate { k ->
            k.id to computeKitchenRatingStats(k, reviewsByKitchenId[k.id].orEmpty()).averageRating
        }
    }
    val orderedKitchenIds = remember(orders) { orders.map { it.kitchenId }.toSet() }
    val activeSavedAddrForGeo = remember(savedAddresses) {
        savedAddresses.firstOrNull { it.defaultSelected } ?: savedAddresses.firstOrNull()
    }
    val effectiveGeoAddress = activeSavedAddrForGeo?.formattedCompactLine?.ifBlank { pinnedAddress } ?: pinnedAddress
    val effectiveGeoPincode = activeSavedAddrForGeo?.pincode?.ifBlank { pinnedPincode } ?: pinnedPincode

    val proximityByKitchenId = remember(kitchens, effectiveGeoAddress, effectiveGeoPincode, orders) {
        kitchens.associate { k ->
            k.id to HyperlocalMarketplaceEngine.computeKitchenProximity(
                kitchen = k,
                customerAddress = effectiveGeoAddress,
                customerPincode = effectiveGeoPincode,
                allOrders = orders
            )
        }
    }

    val baseApprovedKitchens = remember(kitchens, selectedCityTier, selectedRadiusKm, proximityByKitchenId) {
        kitchens.filter { k ->
            val prox = proximityByKitchenId[k.id]
            k.verificationEnum == VerificationStatus.APPROVED &&
                (selectedCityTier == null || k.cityTierEnum == selectedCityTier) &&
                (selectedRadiusKm == null || (prox?.distanceKm ?: 0.0) <= selectedRadiusKm!!)
        }
    }
    val approvedKitchens = remember(
        baseApprovedKitchens, dishesByKitchenId, authProfilesByKitchenId,
        proximityByKitchenId, ratingByKitchenId, discoveryFilterState
    ) {
        filterAndSortKitchens(
            kitchens = baseApprovedKitchens,
            dishesByKitchenId = dishesByKitchenId,
            authProfilesByKitchenId = authProfilesByKitchenId,
            proximityByKitchenId = proximityByKitchenId,
            ratingByKitchenId = ratingByKitchenId,
            filterState = discoveryFilterState
        )
    }
    val baseApprovedKitchenIds = remember(baseApprovedKitchens) { baseApprovedKitchens.map { it.id }.toSet() }
    val activePromos = remember(promos) { promos.filter { it.active } }
    val totalPlasticSavedGrams = remember(orders) { orders.sumOf { it.packagingEnum.plasticSavedGrams } }
    val totalCustomerSavings = remember(orders) { orders.sumOf { it.customerSavingsVsAggregatorCents } }

    val filteredDishes = remember(
        menuItems, kitchensById, authProfilesByKitchenId, proximityByKitchenId, ratingByKitchenId,
        orderedKitchenIds, searchQuery, selectedCollection, selectedDietary, selectedRegional,
        vegFilter, selectedMenuTab, selectedKitchenId, baseApprovedKitchenIds, discoveryFilterState
    ) {
        val base = menuItems.filter { item ->
            val kitchen = kitchensById[item.kitchenId]
            val matchesKitchen = if (selectedKitchenId != null) item.kitchenId == selectedKitchenId
            else (baseApprovedKitchenIds.isEmpty() || item.kitchenId in baseApprovedKitchenIds)
            val matchesQuery = dishMatchesCravingOrSearch(item, kitchen, searchQuery)
            val matchesCollection = selectedCollection == null ||
                selectedCollection!!.matchesDish(item, kitchen, orderedKitchenIds)
            val matchesVeg = when (vegFilter) {
                VegFilterMode.ALL -> true
                VegFilterMode.VEG -> item.dietaryEnum != DietaryTag.NON_VEG
                VegFilterMode.NON_VEG -> item.dietaryEnum == DietaryTag.NON_VEG
            }
            val matchesDiet = selectedDietary == null || item.dietaryEnum == selectedDietary
            val matchesRegional = selectedRegional == null || item.regionalStyleEnum == selectedRegional
            val matchesMenuTab = when (selectedMenuTab) {
                MenuBrowseTab.ALL_DISHES -> true
                MenuBrowseTab.TODAYS_SPECIAL -> item.todaysSpecial
                MenuBrowseTab.DAILY_SUBSCRIPTIONS -> true
                MenuBrowseTab.RASOI_MART -> true
                MenuBrowseTab.CHEFS_TABLE -> true
            }
            matchesKitchen && matchesQuery && matchesCollection && matchesVeg && matchesDiet && matchesRegional && matchesMenuTab
        }
        filterAndSortDishes(
            dishes = base,
            kitchensById = kitchensById,
            authProfilesByKitchenId = authProfilesByKitchenId,
            proximityByKitchenId = proximityByKitchenId,
            ratingByKitchenId = ratingByKitchenId,
            filterState = discoveryFilterState
        )
    }

    val extraFilterCount = remember(selectedRegional, selectedDietary, selectedCityTier, vegFilter) {
        listOfNotNull(
            selectedRegional,
            selectedDietary,
            selectedCityTier,
            vegFilter.takeIf { it == VegFilterMode.NON_VEG }
        ).size
    }
    val advancedFilterCount = discoveryFilterState.activeFilterCount + extraFilterCount

    val cartItemCount = cart.values.sumOf { it.quantity }
    val cartSubtotal = cart.values.sumOf { it.menuItem.effectivePriceCents * it.quantity }
    val cartKitchenCount = cart.values.map { it.menuItem.kitchenId }.distinct().size
    val openGrievancesCount = grievances.count { it.statusEnum != GrievanceStatus.REFUNDED_RESOLVED }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp Outlined Top Segmented Tab Bar
            val activeOrdersCount = orders.count {
                it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, EmberSaffron.copy(alpha = 0.35f)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    val tabColors = SegmentedButtonDefaults.colors(
                        activeContainerColor = EmberSaffron.copy(alpha = 0.16f),
                        activeContentColor = EmberSaffron,
                        activeBorderColor = EmberSaffron.copy(alpha = 0.65f),
                        inactiveContainerColor = Color.Transparent,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        colors = tabColors,
                        icon = {
                            Icon(Icons.Filled.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("customer_tab_discover")
                    ) {
                        Text("Menu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        colors = tabColors,
                        icon = {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("customer_tab_my_orders")
                    ) {
                        Text(
                            text = if (orders.isNotEmpty()) "Orders (${orders.size})" else "My Orders",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        colors = tabColors,
                        icon = {
                            Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("customer_tab_orders")
                    ) {
                        val suffix = when {
                            activeOrdersCount > 0 -> " ($activeOrdersCount)"
                            openGrievancesCount > 0 -> " • $openGrievancesCount"
                            else -> ""
                        }
                        Text("Track$suffix", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 2.dp,
                        bottom = if (cartItemCount > 0) 98.dp else 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Clean Location Pin + Rounded Search Bar + Expandable Filters Button
                    item {
                        val activeSavedAddress = savedAddresses.firstOrNull { it.defaultSelected } ?: savedAddresses.firstOrNull()
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LocationPinTopBar(
                                addressLabel = activeSavedAddress?.displayTag ?: pinnedAddressLabel,
                                pinnedAddress = activeSavedAddress?.formattedCompactLine?.ifBlank { pinnedAddress } ?: pinnedAddress,
                                pinnedLandmark = activeSavedAddress?.landmark?.ifBlank { pinnedLandmark } ?: pinnedLandmark,
                                pinnedPincode = activeSavedAddress?.pincode?.ifBlank { pinnedPincode } ?: pinnedPincode,
                                savedAddressCount = savedAddresses.size,
                                onClickPin = { showLocationDialog = true }
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CobaltDispatch.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenCustomerProfileSetup)
                                    .testTag("customer_profile_setup_strip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Hi, ${currentUserDisplayName.ifBlank { "ApniRasoi Diner" }} • ${savedPaymentMethods.size} Saved Pay",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = deviceTrust?.let {
                                                "RBI Token Vault • Device Shield (${it.deviceLabel})"
                                            } ?: "Tap to update Full Name, Invoice Email & GPS Map Pin",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Profile & GPS →",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = CobaltDispatch
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("customer_search_input"),
                                    placeholder = { Text("Search thali, biryani, Jain, chef...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = EmberSaffron) },
                                    trailingIcon = {
                                        if (searchQuery.isNotBlank()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (showSortFilterModal || advancedFilterCount > 0) {
                                        EmberSaffron.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (showSortFilterModal || advancedFilterCount > 0) {
                                            EmberSaffron
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .clickable { showSortFilterModal = true }
                                        .testTag("customer_toggle_filters")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = "Sort and filter",
                                            tint = if (showSortFilterModal || advancedFilterCount > 0) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (advancedFilterCount > 0) "Filters ($advancedFilterCount)" else "Filters",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (showSortFilterModal || advancedFilterCount > 0) EmberSaffron else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Simple Quick Mode Strip (Browse modes)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    val active = selectedMenuTab == MenuBrowseTab.ALL_DISHES &&
                                        vegFilter == VegFilterMode.ALL &&
                                        !discoveryFilterState.hasAnyActive
                                    QuickModePill(
                                        label = "All Dishes",
                                        selected = active,
                                        accent = EmberSaffron,
                                        onClick = {
                                            selectedMenuTab = MenuBrowseTab.ALL_DISHES
                                            vegFilter = VegFilterMode.ALL
                                            discoveryFilterState = CustomerDiscoveryFilterState()
                                        },
                                        tag = "quick_pill_all"
                                    )
                                }
                                item {
                                    val active = (vegFilter == VegFilterMode.VEG || AuthHighlighterFilter.PURE_VEG in discoveryFilterState.selectedHighlighters) &&
                                        selectedMenuTab != MenuBrowseTab.DAILY_SUBSCRIPTIONS
                                    QuickModePill(
                                        label = "Pure Veg",
                                        selected = active,
                                        accent = HerbEmerald,
                                        onClick = {
                                            selectedMenuTab = MenuBrowseTab.ALL_DISHES
                                            if (active) {
                                                vegFilter = VegFilterMode.ALL
                                                discoveryFilterState = discoveryFilterState.copy(
                                                    selectedHighlighters = discoveryFilterState.selectedHighlighters - AuthHighlighterFilter.PURE_VEG
                                                )
                                            } else {
                                                vegFilter = VegFilterMode.VEG
                                                discoveryFilterState = discoveryFilterState.copy(
                                                    selectedHighlighters = discoveryFilterState.selectedHighlighters + AuthHighlighterFilter.PURE_VEG
                                                )
                                            }
                                        },
                                        tag = "veg_toggle_veg"
                                    )
                                }
                                item {
                                    val active = selectedMenuTab == MenuBrowseTab.TODAYS_SPECIAL
                                    QuickModePill(
                                        label = "Today's Special",
                                        selected = active,
                                        accent = BrassAmber,
                                        onClick = {
                                            selectedMenuTab = if (active) MenuBrowseTab.ALL_DISHES else MenuBrowseTab.TODAYS_SPECIAL
                                        },
                                        tag = "menu_tab_todays_special"
                                    )
                                }
                                item {
                                    val active = selectedMenuTab == MenuBrowseTab.DAILY_SUBSCRIPTIONS
                                    QuickModePill(
                                        label = "Tiffin Plans (${subscriptions.size})",
                                        selected = active,
                                        accent = CobaltDispatch,
                                        onClick = {
                                            selectedMenuTab = if (active) MenuBrowseTab.ALL_DISHES else MenuBrowseTab.DAILY_SUBSCRIPTIONS
                                        },
                                        tag = "cat_subscribers_daily_meal"
                                    )
                                }
                                item {
                                    val active = selectedMenuTab == MenuBrowseTab.RASOI_MART
                                    QuickModePill(
                                        label = "⚡ RasoiMart 15m",
                                        selected = active,
                                        accent = CobaltDispatch,
                                        onClick = {
                                            selectedMenuTab = if (active) MenuBrowseTab.ALL_DISHES else MenuBrowseTab.RASOI_MART
                                        },
                                        tag = "cat_rasoimart_15m"
                                    )
                                }
                                item {
                                    val active = selectedMenuTab == MenuBrowseTab.CHEFS_TABLE
                                    QuickModePill(
                                        label = "Chef's Table (${reservations.size})",
                                        selected = active,
                                        accent = BrassAmber,
                                        onClick = {
                                            selectedMenuTab = if (active) MenuBrowseTab.ALL_DISHES else MenuBrowseTab.CHEFS_TABLE
                                        },
                                        tag = "cat_chefs_table"
                                    )
                                }
                            }

                            // Quick Sort, Offers, Price & Authentication Highlighters Strip
                            CustomerQuickSortAndFilterStrip(
                                filterState = discoveryFilterState,
                                extraFilterCount = extraFilterCount,
                                onSelectSort = { sortOption ->
                                    discoveryFilterState = discoveryFilterState.copy(sortOption = sortOption)
                                },
                                onToggleOffer = { offer ->
                                    selectedMenuTab = MenuBrowseTab.ALL_DISHES
                                    val next = if (offer in discoveryFilterState.selectedOffers) {
                                        discoveryFilterState.selectedOffers - offer
                                    } else {
                                        discoveryFilterState.selectedOffers + offer
                                    }
                                    discoveryFilterState = discoveryFilterState.copy(selectedOffers = next)
                                },
                                onTogglePriceBucket = { bucket ->
                                    selectedMenuTab = MenuBrowseTab.ALL_DISHES
                                    val next = if (bucket in discoveryFilterState.selectedPriceBuckets) {
                                        discoveryFilterState.selectedPriceBuckets - bucket
                                    } else {
                                        discoveryFilterState.selectedPriceBuckets + bucket
                                    }
                                    discoveryFilterState = discoveryFilterState.copy(selectedPriceBuckets = next)
                                },
                                onToggleHighlighter = { highlighter ->
                                    selectedMenuTab = MenuBrowseTab.ALL_DISHES
                                    val wasSelected = highlighter in discoveryFilterState.selectedHighlighters
                                    val next = if (wasSelected) {
                                        discoveryFilterState.selectedHighlighters - highlighter
                                    } else {
                                        discoveryFilterState.selectedHighlighters + highlighter
                                    }
                                    discoveryFilterState = discoveryFilterState.copy(selectedHighlighters = next)
                                    if (highlighter == AuthHighlighterFilter.PURE_VEG) {
                                        vegFilter = if (wasSelected) VegFilterMode.ALL else VegFilterMode.VEG
                                    }
                                },
                                onOpenFullFilterModal = { showSortFilterModal = true }
                            )

                            // Hyperlocal Geospatial Radius Strip (3 km / 5 km / 7 km / All Pune)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val radiusOptions: List<Pair<String, Double?>> = listOf(
                                    "All Pune" to null,
                                    "Within 3 km" to 3.0,
                                    "Within 5 km" to 5.0,
                                    "Within 7 km" to 7.0
                                )
                                items(radiusOptions) { (label, km) ->
                                    FilterChip(
                                        selected = selectedRadiusKm == km,
                                        onClick = { selectedRadiusKm = km },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("geo_radius_${km?.toInt() ?: "all"}")
                                    )
                                }
                            }
                        }
                    }

                // Authentic Indian Home Banner Carousel + Honest Charter & Steel Tiffin Callouts
                item {
                    FeaturedStorefrontHero(
                        activePromos = activePromos,
                        specialsCount = menuItems.count { it.todaysSpecial && it.inStock },
                        subscriptionsCount = subscriptions.size,
                        onOpenCharter = { showUspCharterDialog = true },
                        onOpenTiffinPlans = { selectedMenuTab = MenuBrowseTab.DAILY_SUBSCRIPTIONS }
                    )
                }

                // ApniRasoi Gold VIP Peak-Hour Priority Banner
                item {
                    GoldMembershipBanner(
                        goldMember = goldMember,
                        onToggleGold = onToggleGoldMember
                    )
                }

                if (menuItems.isEmpty()) {
                    item {
                        EmptyWorkspaceCard(
                            icon = Icons.Filled.Storefront,
                            title = "Welcome to ApniRasoi",
                            subtitle = "Load warm home-chef kitchens across Indore, Jaipur, Nashik & Bengaluru with ₹0 platform fees, steel tiffins, regional recipes, and daily meal subscriptions.",
                            primaryActionLabel = "Open Chef Kitchen",
                            onPrimaryAction = onSwitchToChef,
                            showBootstrapAction = true,
                            onBootstrapWorkspace = onBootstrapWorkspace,
                            isBusy = isBusy
                        )
                    }
                } else {
                    // Phase 1 Home Screen: Kitchen & Chef Profile Cards (Chef Portrait, Kitchen Name, Ratings, FSSAI, Pre-Order Cutoff & WhatsApp Share)
                    if (approvedKitchens.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Meet Your Neighborhood Chefs (${approvedKitchens.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap for Kitchen Cam",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmberSaffron
                                )
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(approvedKitchens, key = { it.id }) { kitchen ->
                                    val stats = computeKitchenRatingStats(
                                        kitchen = kitchen,
                                        reviews = reviewsByKitchenId[kitchen.id].orEmpty()
                                    )
                                    KitchenPhotoDiscoveryCard(
                                        kitchen = kitchen,
                                        ratingStats = stats,
                                        proximityInfo = proximityByKitchenId[kitchen.id],
                                        authProfile = authProfilesByKitchenId[kitchen.id],
                                        selected = selectedKitchenId == kitchen.id,
                                        onFilterClick = {
                                            selectedKitchenId = if (selectedKitchenId == kitchen.id) null else kitchen.id
                                        },
                                        onOpenDetails = { detailKitchen = kitchen },
                                        onWriteReview = { reviewComposerKitchen = kitchen },
                                        onShareClick = {
                                            shareKitchenToSociety(context, kitchen)
                                            onShareFeedback("Shared ${kitchen.name} to WhatsApp / Society — ₹50 referral unlocked!")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Curated Collections Carousel
                    item {
                        CuratedCollectionsCarousel(
                            selectedCollection = selectedCollection,
                            menuItems = menuItems,
                            kitchensById = kitchensById,
                            orderedKitchenIds = orderedKitchenIds,
                            onSelectCollection = {
                                selectedCollection = it
                                if (it != null) selectedMenuTab = MenuBrowseTab.ALL_DISHES
                            }
                        )
                    }

                    if (selectedMenuTab == MenuBrowseTab.RASOI_MART) {
                        item {
                            RasoiMartQuickCommerceSection(
                                fallbackKitchen = approvedKitchens.firstOrNull(),
                                cart = cart,
                                onAddMartItem = onAddToCart,
                                onDecrementCart = onDecrementCart
                            )
                        }
                    } else if (selectedMenuTab == MenuBrowseTab.CHEFS_TABLE) {
                        item {
                            ChefsTableReservationsSection(
                                kitchens = approvedKitchens,
                                reservations = reservations,
                                defaultGuestName = currentUserDisplayName,
                                isBusy = isBusy,
                                onBookReservation = onBookDiningReservation,
                                onCancelReservation = onCancelDiningReservation
                            )
                        }
                    } else if (selectedMenuTab == MenuBrowseTab.DAILY_SUBSCRIPTIONS) {
                        item {
                            Text(
                                text = "Weekly & Monthly Tiffin Subscriptions (${subscriptions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (subscriptions.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "No daily meal plans published yet. Chefs can publish Weekly or Monthly Steel Tiffin plans in the Chef KDS tab!",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(subscriptions, key = { it.id }) { plan ->
                                MealSubscriptionCard(
                                    plan = plan,
                                    onToggleSubscribe = { onToggleSubscription(plan) }
                                )
                            }
                        }
                    } else {
                        // Dish Catalog Header + Reset
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedRegional?.let { "${it.label} (${filteredDishes.size})" }
                                        ?: selectedCollection?.let { "${it.title} (${filteredDishes.size})" }
                                        ?: "${selectedMenuTab.label} (${filteredDishes.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (selectedKitchenId != null || selectedDietary != null || selectedCollection != null ||
                                    selectedRegional != null || vegFilter != VegFilterMode.ALL || selectedCityTier != null ||
                                    selectedRadiusKm != null || searchQuery.isNotBlank() || discoveryFilterState.hasAnyActive
                                ) {
                                    TextButton(onClick = {
                                        selectedKitchenId = null
                                        selectedDietary = null
                                        selectedCollection = null
                                        selectedRegional = null
                                        vegFilter = VegFilterMode.ALL
                                        selectedCityTier = null
                                        selectedRadiusKm = null
                                        searchQuery = ""
                                        discoveryFilterState = CustomerDiscoveryFilterState()
                                    }) {
                                        Text("Reset")
                                    }
                                }
                            }
                        }

                        if (filteredDishes.isEmpty()) {
                            item {
                                EmptyFilteredResultsCard(
                                    activeSummary = buildString {
                                        append("Sorted by ${discoveryFilterState.sortOption.label}")
                                        if (discoveryFilterState.selectedOffers.isNotEmpty()) {
                                            append(" • ${discoveryFilterState.selectedOffers.joinToString { it.label }}")
                                        }
                                        if (discoveryFilterState.selectedPriceBuckets.isNotEmpty()) {
                                            append(" • ${discoveryFilterState.selectedPriceBuckets.joinToString { it.label }}")
                                        }
                                        if (discoveryFilterState.selectedHighlighters.isNotEmpty()) {
                                            append(" • ${discoveryFilterState.selectedHighlighters.joinToString { it.label }}")
                                        }
                                    },
                                    onResetFilters = {
                                        selectedKitchenId = null
                                        selectedDietary = null
                                        selectedCollection = null
                                        selectedRegional = null
                                        vegFilter = VegFilterMode.ALL
                                        selectedCityTier = null
                                        selectedRadiusKm = null
                                        searchQuery = ""
                                        discoveryFilterState = CustomerDiscoveryFilterState()
                                    }
                                )
                            }
                        } else {
                            items(filteredDishes, key = { it.id }) { dish ->
                                CustomerDishCard(
                                    dish = dish,
                                    kitchenAuthProfile = authProfilesByKitchenId[dish.kitchenId],
                                    qtyInCart = cart[dish.id]?.quantity ?: 0,
                                    onAdd = { onAddToCart(dish) },
                                    onCustomize = { customizeTargetDish = dish },
                                    onDecrement = { onDecrementCart(dish.id) },
                                    onOpenKitchen = { kitchensById[dish.kitchenId]?.let { detailKitchen = it } }
                                )
                            }
                        }
                    }
                }
                }
            } else if (selectedTab == 1) {
                // MY ORDERS SECTION (Fetches past & active order history from Firestore)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    MyOrdersSection(
                        orderHistoryState = orderHistoryState,
                        isRefreshing = isRefreshingOrderHistory,
                        lastSyncMillis = lastOrderHistorySyncMillis,
                        onRefreshOrders = onRefreshOrderHistory,
                        onReorderOrder = { pastOrder ->
                            if (onReorderPastOrder(pastOrder)) {
                                selectedTab = 0
                                showCheckoutDialog = true
                            }
                        },
                        onTrackOrderLive = { selectedTab = 2 },
                        onRateOrder = { reviewTargetOrder = it },
                        onReportIssue = { grievanceTargetOrder = it },
                        onOpenGstInvoice = { invoiceTargetOrder = it },
                        onExploreMenu = { selectedTab = 0 },
                        onBootstrapWorkspace = onBootstrapWorkspace,
                        isBusy = isBusy
                    )
                }
            } else {
                // REAL-TIME ORDER TRACKING DASHBOARD (Firestore Collection + Document Snapshot Listeners)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    OrderTrackingDashboardScreen(
                        orders = orders,
                        observeOrderById = observeOrderById,
                        isBusy = isBusy,
                        streamingOrderIds = streamingOrderIds,
                        onAdvanceOrderStatus = onAdvanceOrderStatus,
                        onStepCourierLocation = onStepCourierLocation,
                        onToggleLiveGpsStream = onToggleLiveGpsStream,
                        onPushDeviceGps = onPushDeviceGps,
                        onCreateLiveOrder = onCreateLiveOrder,
                        onRateOrder = { reviewTargetOrder = it },
                        onReportIssue = { grievanceTargetOrder = it },
                        onBack = null
                    )
                }
            }
        }

        // Floating Cart Bar
        if (cartItemCount > 0 && selectedTab == 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("checkout_bar_button")
                    .clickable { showCheckoutDialog = true },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "$cartItemCount",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = MonoFontFamily,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = when {
                                    cartKitchenCount > 1 -> "Group Cart ($cartKitchenCount Kitchens) • ₹0 Extra Fee"
                                    goldMember -> "VIP Gold Checkout • ₹0 Fee"
                                    else -> "Transparent Checkout • ₹0 Fee"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = if (cartKitchenCount > 1) "Single delivery across $cartKitchenCount clustered kitchens"
                                else cart.values.firstOrNull()?.menuItem?.kitchenName ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = formatCurrency(cartSubtotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = MonoFontFamily,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showLocationDialog) {
        val activeAddr = savedAddresses.firstOrNull { it.defaultSelected } ?: savedAddresses.firstOrNull()
        SavedDeliveryAddressDialog(
            savedAddresses = savedAddresses,
            activeAddressId = activeAddr?.id,
            isBusy = isBusy,
            onDismiss = { showLocationDialog = false },
            onSelectAddress = { addr ->
                onSelectSavedAddress(addr)
                showLocationDialog = false
            },
            onDeleteAddress = onDeleteSavedAddress,
            onSaveAddress = { existingId, labelType, customLabel, recipient, phone, house, street, lm, city, state, pin, instr, isDef ->
                onSaveDeliveryAddress(
                    existingId,
                    labelType,
                    customLabel,
                    recipient,
                    phone,
                    house,
                    street,
                    lm,
                    city,
                    state,
                    pin,
                    instr,
                    isDef
                )
                showLocationDialog = false
            }
        )
    }

    if (showUspCharterDialog) {
        ApniRasoiUspCharterDialog(onDismiss = { showUspCharterDialog = false })
    }

    detailKitchen?.let { selectedKitchen ->
        val liveKitchen = kitchensById[selectedKitchen.id] ?: selectedKitchen
        KitchenDetailMenuAndReviewsDialog(
            kitchen = liveKitchen,
            kitchenDishes = menuItems.filter { it.kitchenId == liveKitchen.id },
            kitchenOrders = orders.filter { it.kitchenId == liveKitchen.id },
            kitchenReviews = reviewsByKitchenId[liveKitchen.id].orEmpty(),
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            cart = cart,
            onAddToCart = onAddToCart,
            onDecrementCart = onDecrementCart,
            onSharedKitchen = onShareFeedback,
            onOpenWriteReview = { reviewComposerKitchen = liveKitchen },
            onDeleteReview = onDeleteKitchenReview,
            onDismiss = { detailKitchen = null }
        )
    }

    reviewComposerKitchen?.let { targetKitchen ->
        val liveKitchen = kitchensById[targetKitchen.id] ?: targetKitchen
        val hasOrderedFromKitchen = orders.any { it.kitchenId == liveKitchen.id }
        WriteKitchenReviewDialog(
            kitchen = liveKitchen,
            kitchenDishes = menuItems.filter { it.kitchenId == liveKitchen.id },
            defaultReviewerName = currentUserDisplayName,
            isVerifiedDiner = hasOrderedFromKitchen,
            isBusy = isBusy,
            onDismiss = { reviewComposerKitchen = null },
            onSubmitReview = { reviewerName, rating, taste, hygiene, packaging, comment, tags, dishOrdered ->
                onSubmitKitchenReview(
                    liveKitchen,
                    reviewerName,
                    rating,
                    taste,
                    hygiene,
                    packaging,
                    comment,
                    tags,
                    dishOrdered,
                    hasOrderedFromKitchen
                ) {
                    reviewComposerKitchen = null
                }
            }
        )
    }

    if (showCheckoutDialog && cart.isNotEmpty()) {
        val activeSaved = savedAddresses.firstOrNull { it.defaultSelected } ?: savedAddresses.firstOrNull()
        TransparentCheckoutDialog(
            cartEntries = cart.values.toList(),
            activePromos = activePromos,
            savedAddresses = savedAddresses,
            goldMember = goldMember,
            pinnedAddress = activeSaved?.formattedFullAddress?.ifBlank { pinnedAddress } ?: pinnedAddress,
            pinnedLandmark = activeSaved?.landmark?.ifBlank { pinnedLandmark } ?: pinnedLandmark,
            pinnedPincode = activeSaved?.pincode?.ifBlank { pinnedPincode } ?: pinnedPincode,
            onOpenAddressBook = { showLocationDialog = true },
            onEnableGold = { if (!goldMember) onToggleGoldMember() },
            onDismiss = { showCheckoutDialog = false },
            onConfirmOrder = { name, address, landmark, pincode, slot, payment, instructions, promo, packaging, tip ->
                onPlaceOrder(name, address, landmark, pincode, slot, payment, instructions, promo, packaging, tip)
                showCheckoutDialog = false
                selectedTab = 2
            },
            currentUserId = currentUserId,
            savedPaymentMethods = savedPaymentMethods,
            deviceTrust = deviceTrust,
            onSavePaymentMethod = onSavePaymentMethod,
            onDeletePaymentMethod = onDeletePaymentMethod
        )
    }

    reviewTargetOrder?.let { target ->
        RateOrderDialog(
            order = target,
            onDismiss = { reviewTargetOrder = null },
            onSubmit = { foodStars, riderStars, note ->
                onSubmitReview(target.id, foodStars, riderStars, note)
                reviewTargetOrder = null
            }
        )
    }

    grievanceTargetOrder?.let { target ->
        HumanGrievanceDialog(
            order = target,
            onDismiss = { grievanceTargetOrder = null },
            onSubmit = { category, desc, refund ->
                onFileGrievance(target, category, desc, refund)
                grievanceTargetOrder = null
            }
        )
    }

    customizeTargetDish?.let { targetDish ->
        DishCustomizationDialog(
            dish = targetDish,
            onDismiss = { customizeTargetDish = null },
            onConfirmAdd = { summary, extraCents ->
                onAddCustomizedToCart(targetDish, summary, extraCents)
                customizeTargetDish = null
            }
        )
    }

    invoiceTargetOrder?.let { order ->
        CustomerGstInvoiceDialog(
            order = order,
            kitchen = kitchensById[order.kitchenId],
            onDismiss = { invoiceTargetOrder = null },
            onFeedback = onShareFeedback
        )
    }

    if (showSortFilterModal) {
        CustomerSortAndFilterDialog(
            initialState = discoveryFilterState,
            selectedRegional = selectedRegional,
            selectedDietary = selectedDietary,
            onApply = { newState, newRegional, newDietary ->
                discoveryFilterState = newState
                selectedRegional = newRegional
                selectedDietary = newDietary
                vegFilter = if (AuthHighlighterFilter.PURE_VEG in newState.selectedHighlighters) {
                    VegFilterMode.VEG
                } else if (vegFilter == VegFilterMode.VEG) {
                    VegFilterMode.ALL
                } else {
                    vegFilter
                }
                if (newState.hasAnyActive || newRegional != null || newDietary != null) {
                    selectedMenuTab = MenuBrowseTab.ALL_DISHES
                }
            },
            onResetAll = {
                discoveryFilterState = CustomerDiscoveryFilterState()
                selectedRegional = null
                selectedDietary = null
                selectedCityTier = null
                selectedCollection = null
                selectedKitchenId = null
                selectedRadiusKm = null
                vegFilter = VegFilterMode.ALL
            },
            onDismiss = { showSortFilterModal = false }
        )
    }
}

@Composable
private fun TrustPillCard(
    title: String,
    subtitle: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickModePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun FeaturedStorefrontHero(
    activePromos: List<PromoCode>,
    specialsCount: Int,
    subscriptionsCount: Int,
    onOpenCharter: () -> Unit,
    onOpenTiffinPlans: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, BrassAmber.copy(alpha = 0.78f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(322.dp)
                        .height(190.dp)
                        .clickable(onClick = onOpenCharter)
                        .testTag("why_apnirasoi_hero")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_indian_feast_banner_1796530929661),
                            contentDescription = "ApniRasoi authentic Indian home-cooked brass thali",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xEE1F1008), Color(0xB3241309), Color(0x28241309))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xCC2A160B),
                                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.75f))
                                ) {
                                    Text(
                                        text = "₹0 PLATFORM FEE • $specialsCount SPECIALS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassAmber,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                ApniRasoiLogoMedallion(
                                    size = 54.dp,
                                    ringWidth = 2.dp,
                                    shadowElevation = 6.dp
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Namaste! Ghar Se, Dil Se",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                val promoText = activePromos.firstOrNull()?.let {
                                    "Exact counter prices + code ${it.code} (${it.discountPercent}% off)"
                                } ?: "Warm homestyle meals at exact counter prices, zero markup"
                                Text(
                                    text = promoText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF6E7D8),
                                    maxLines = 2
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Info, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tap for 10-Point Honest Bharat Charter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassAmber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, HerbEmerald.copy(alpha = 0.78f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(322.dp)
                        .height(190.dp)
                        .clickable(onClick = onOpenTiffinPlans)
                        .testTag("home_indian_tiffin_banner")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_indian_tiffin_banner_1796530932373),
                            contentDescription = "Traditional stainless steel Indian dabba tiffin meal",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xEB102218), Color(0xB0142B1E), Color(0x28142B1E))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xCC0D2418),
                                border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.8f))
                            ) {
                                Text(
                                    text = "STEEL DABBA • $subscriptionsCount PLANS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9DF0BE),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Maa Ke Haath Ka Tiffin",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Weekly & monthly homestyle meals in reusable stainless steel tiffins.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE3F4EA),
                                    maxLines = 2
                                )
                                Text(
                                    text = "Tap to explore Tiffin Plans →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, EmberSaffron.copy(alpha = 0.78f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(322.dp)
                        .height(190.dp)
                        .clickable(onClick = onOpenCharter)
                        .testTag("home_indian_millet_banner")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_indian_millet_bowl_1796566390552),
                            contentDescription = "Pure veg sprouted Indian millet and roasted paneer bowl",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xEE1F1008), Color(0xB0241309), Color(0x28241309))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xCC2A160B),
                                border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.8f))
                            ) {
                                Text(
                                    text = "PURE VEG • ₹0 PACKAGING",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD8B0),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Satvik & Millet Bowls",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "High-protein sprouted millet, Jain bowls & zero-plastic Pune deliveries.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF6E7D8),
                                    maxLines = 2
                                )
                                Text(
                                    text = "Verified Pune Home Kitchens →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        IndianToranDivider()
    }
}

@Composable
private fun KitchenPhotoDiscoveryCard(
    kitchen: KitchenPartner,
    ratingStats: KitchenRatingStats,
    proximityInfo: KitchenProximityInfo?,
    authProfile: KitchenAuthProfile?,
    selected: Boolean,
    onFilterClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onWriteReview: () -> Unit,
    onShareClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(284.dp)
            .clickable(onClick = onOpenDetails)
            .testTag("kitchen_card_${kitchen.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.2.dp,
            color = if (selected) EmberSaffron else BrassAmber.copy(alpha = 0.45f)
        ),
        shadowElevation = if (selected) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Human-First Chef Portrait (Outlined Medallion) + Kitchen Name + Live Average Rating
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(2.dp, BrassAmber.copy(alpha = 0.8f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(62.dp)
                ) {
                    Image(
                        painter = painterResource(id = chefPortraitRes(kitchen)),
                        contentDescription = kitchen.chefName,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = kitchen.chefName,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberSaffron,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = BrassAmber.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clickable(onClick = onWriteReview)
                                .testTag("kitchen_card_rating_${kitchen.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = "Average kitchen rating", tint = BrassAmber, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = if (ratingStats.reviewCount > 0) {
                                        "${String.format("%.1f", ratingStats.averageRating)} (${ratingStats.reviewCount})"
                                    } else {
                                        String.format("%.1f", ratingStats.averageRating)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = kitchen.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${kitchen.fssaiLicense} • Hygiene ${kitchen.hygieneScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = HerbEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Pre-order cutoff, Promoted tag, & Geospatial Distance + ML-Predicted ETA
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (proximityInfo != null) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", proximityInfo.distanceKm)} km • ${proximityInfo.predictedDeliveryEtaMinutes}m ETA",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = CobaltDispatch
                            )
                        } else {
                            Text(
                                text = kitchen.preOrderCutoff,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (kitchen.sponsoredActive) {
                            StatusPill(text = "PROMOTED", accent = BrassAmber)
                        }
                    }
                    Text(
                        text = buildString {
                            append(proximityInfo?.zone?.shortLabel ?: kitchen.city)
                            authProfile?.let {
                                append(" • ~${formatCurrency(it.avgCostForOneCents)} for one")
                            }
                            append(" • ${kitchen.preOrderCutoff}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Authentication Highlighters (Pure Veg • ₹0 Packaging • Low Plastic)
            if (authProfile != null) {
                AuthenticationHighlightersRow(
                    isPureVeg = authProfile.isPureVeg,
                    noPackagingCharges = authProfile.noPackagingCharges,
                    lowPlasticCharges = authProfile.lowPlasticCharges
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenDetails,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RestaurantMenu, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Profile & Reviews", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(
                    onClick = onWriteReview,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("rate_card_${kitchen.id}")
                ) {
                    Icon(Icons.Filled.Star, contentDescription = "Write Review", tint = BrassAmber, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("share_card_${kitchen.id}")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share with Society", tint = HerbEmerald, modifier = Modifier.size(18.dp))
                }
                FilterChip(
                    selected = selected,
                    onClick = onFilterClick,
                    label = { Text(if (selected) "On" else "Filter", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun CustomerDishCard(
    dish: DailyMenuItem,
    kitchenAuthProfile: KitchenAuthProfile?,
    qtyInCart: Int,
    onAdd: () -> Unit,
    onCustomize: () -> Unit,
    onDecrement: () -> Unit,
    onOpenKitchen: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dish_card_${dish.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (qtyInCart > 0) 1.5.dp else 1.2.dp,
            color = if (qtyInCart > 0) EmberSaffron.copy(alpha = 0.72f) else BrassAmber.copy(alpha = 0.38f)
        ),
        shadowElevation = if (qtyInCart > 0) 3.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Framed Dish Photo with crisp brass/terracotta outline & overlaid badge
                Box(modifier = Modifier.size(110.dp)) {
                    FramedDishPhoto(
                        dish = dish,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(16.dp),
                        borderColor = if (dish.todaysSpecial) EmberSaffron.copy(alpha = 0.75f) else BrassAmber.copy(alpha = 0.65f),
                        borderWidth = 1.5.dp,
                        shadowElevation = 2.dp
                    )
                    if (dish.discountPercent > 0) {
                        Surface(
                            color = ChiliCrimson,
                            shape = RoundedCornerShape(topStart = 14.dp, bottomEnd = 10.dp),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = "${dish.discountPercent}% OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (dish.todaysSpecial) {
                        Surface(
                            color = Color(0xDD2B180B),
                            shape = RoundedCornerShape(topStart = 14.dp, bottomEnd = 10.dp),
                            border = BorderStroke(0.8.dp, BrassAmber.copy(alpha = 0.8f)),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = "SPECIAL",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = BrassAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DietaryBadge(dish.dietaryEnum)
                        if (dish.isPriceParityVerified) {
                            Surface(
                                color = HerbEmerald.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, HerbEmerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "0% MARKUP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HerbEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${dish.kitchenName} • View Kitchen →",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberSaffron,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onOpenKitchen)
                    )
                    if (dish.description.isNotBlank()) {
                        Text(
                            text = dish.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dishIsDealOfTheDay(dish)) {
                            OfferDealPill(label = "DEAL OF THE DAY", accent = ChiliCrimson)
                        } else if (dishIsWeekendDeal(dish)) {
                            OfferDealPill(label = "WEEKEND DEAL", accent = BrassAmber)
                        }
                    }
                }
            }

            // Authentication Highlighters Strip (Pure Veg • ₹0 Packaging • Low Plastic)
            AuthenticationHighlightersRow(
                isPureVeg = dish.dietaryEnum != DietaryTag.NON_VEG,
                noPackagingCharges = kitchenAuthProfile?.noPackagingCharges == true,
                lowPlasticCharges = kitchenAuthProfile?.lowPlasticCharges == true
            )

            // Clean Outlined Nutrition + Portion Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Whatshot, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${dish.caloriesKcal} kcal • ${dish.proteinGrams}g protein • ${dish.oilLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Scale, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = dish.portionSize,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = HerbEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Price & Cart Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = formatCurrency(dish.effectivePriceCents),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (dish.discountPercent > 0) {
                            Text(
                                text = formatCurrency(dish.priceCents),
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "${dish.glycemicNote} • Counter Price",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!dish.inStock) {
                    StatusPill(text = "SOLD OUT", accent = ChiliCrimson)
                } else if (qtyInCart == 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onCustomize,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("customize_dish_${dish.id}")
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = "Customize dish", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Customize", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = onAdd,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_cart_${dish.id}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmberSaffron.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, EmberSaffron)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecrement,
                                modifier = Modifier.testTag("dec_cart_${dish.id}")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = EmberSaffron)
                            }
                            Text(
                                text = "$qtyInCart",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = EmberSaffron,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = onAdd,
                                modifier = Modifier.testTag("inc_cart_${dish.id}")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase quantity", tint = EmberSaffron)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveOrderTrackerCard(
    order: KitchenOrder,
    nowMillis: Long,
    onRateOrder: () -> Unit,
    onReportIssue: () -> Unit
) {
    val steps = listOf("Confirmed", "Preparing", "Ready", "Out", "Delivered")
    val activeStep = order.statusEnum.stepIndex
    val accent = orderStatusColor(order.statusEnum)
    val isVipGold = order.deliverySlot.startsWith("VIP Gold") || order.priorityEnum == OrderPriority.RUSH

    // Live ETA calculation based on order status, prep time, and distance
    val travelMins = (order.riderDistanceKm * 3.5).toInt().coerceIn(5, 22)
    val totalEstMins = order.targetPrepMinutes.toInt() + travelMins
    val elapsedMins = order.createdAt?.let { ts ->
        ((nowMillis - ts.toDate().time) / 60_000L).toInt().coerceAtLeast(0)
    } ?: 0
    val remainingMins = when (order.statusEnum) {
        OrderStatus.CONFIRMED -> (totalEstMins - elapsedMins).coerceIn(8, totalEstMins)
        OrderStatus.PREPARING -> (totalEstMins - elapsedMins - 2).coerceIn(6, totalEstMins)
        OrderStatus.READY -> (travelMins + 2).coerceIn(4, 18)
        OrderStatus.OUT_FOR_DELIVERY -> (travelMins / 2 + 2).coerceIn(2, 12)
        OrderStatus.DELIVERED, OrderStatus.CANCELLED -> 0
    }
    val arrivalTimeText = remember(remainingMins, nowMillis / 60_000L) {
        val formatter = SimpleDateFormat("h:mm a", Locale.US)
        formatter.format(Date(nowMillis + remainingMins * 60_000L))
    }
    val progressFraction = when (order.statusEnum) {
        OrderStatus.CONFIRMED -> 0.18f
        OrderStatus.PREPARING -> 0.42f
        OrderStatus.READY -> 0.65f
        OrderStatus.OUT_FOR_DELIVERY -> 0.86f
        OrderStatus.DELIVERED -> 1.0f
        OrderStatus.CANCELLED -> 0f
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isVipGold) BrassAmber.copy(alpha = 0.75f) else accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live ETA & Gold VIP Priority Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${order.orderNumber} • ${order.kitchenName}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${order.itemsSummary} • ${order.cityTierEnum.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = order.statusEnum.label, accent = accent)
            }

            // Live ETA Countdown Banner for Active Orders
            if (order.statusEnum != OrderStatus.DELIVERED && order.statusEnum != OrderStatus.CANCELLED) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isVipGold) BrassAmber.copy(alpha = 0.15f) else accent.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, (if (isVipGold) BrassAmber else accent).copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isVipGold) Icons.Filled.WorkspacePremium else Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = if (isVipGold) BrassAmber else accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Arriving in ~$remainingMins mins • Est. $arrivalTimeText",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVipGold) BrassAmber else accent
                                )
                            }
                            if (isVipGold) {
                                Text(
                                    text = "VIP GOLD",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassAmber
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (isVipGold) BrassAmber else accent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        Text(
                            text = "${order.deliverySlot} • ${String.format("%.1f", order.riderDistanceKm)} km from kitchen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 5-Step Live Status Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEachIndexed { idx, label ->
                    val reached = activeStep >= idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = label,
                            tint = if (reached) accent else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Eco & Savings Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = HerbEmerald.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Eco, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = order.packagingEnum.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = HerbEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (order.customerSavingsVsAggregatorCents > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = EmberSaffron.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Saved ${formatCurrency(order.customerSavingsVsAggregatorCents)} vs aggregators",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmberSaffron,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (order.riderName.isNotBlank()) "Rider: ${order.riderName}" else "Assigning verified rider nearby",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Handoff OTP: ${order.deliveryOtp} • ₹0 Platform Fee",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = EmberSaffron
                    )
                }
                Text(
                    text = formatCurrency(order.totalCents),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReportIssue,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("report_issue_${order.id}")
                ) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Human Help (<15m)", maxLines = 1)
                }

                if (order.statusEnum == OrderStatus.DELIVERED && order.foodRating == 0L) {
                    Button(
                        onClick = onRateOrder,
                        colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_order_${order.id}")
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rate Order", maxLines = 1)
                    }
                }
            }

            if (order.foodRating > 0L) {
                Text(
                    text = "Rated Food ${order.foodRating}★ • Rider ${order.riderRating}★ ${if (order.reviewNote.isNotBlank()) "• \"${order.reviewNote}\"" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HerbEmerald
                )
            }
        }
    }
}
