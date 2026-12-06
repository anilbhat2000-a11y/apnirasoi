package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiPersona
import com.example.ai.RasoiAiViewModel
import com.example.ai.configureAppCheck
import com.example.auth.ApniRasoiLogoMedallion
import com.example.auth.AuthScreen
import com.example.auth.DeviceTrustFingerprinter
import com.example.auth.signOut
import com.example.data.AddressLabelType
import com.example.data.DietaryTag
import com.example.data.KitchenPartnerSignupDraft
import com.example.data.KitchenRepository
import com.example.data.MealSlot
import com.example.data.OrderStatus
import com.example.data.PortalRole
import com.example.data.ReservationStatus
import com.example.data.RiderBgvStatus
import com.example.data.SpiceLevel
import com.example.data.UiState
import com.example.data.local.RasoiSqlDatabase
import com.example.data.local.RasoiSqlRepository
import com.example.delivery.HyperlocalMarketplaceEngine
import com.example.notifications.LowStockNotificationManager
import com.example.ui.components.ErrorBannerCard
import com.example.ui.screens.AdminControlScreen
import com.example.ui.screens.ChefPartnerScreen
import com.example.ui.screens.CustomerOnboardingFlowDialog
import com.example.ui.screens.CustomerStorefrontScreen
import com.example.ui.screens.DeliveryRiderScreen
import com.example.ui.screens.LowStockAlertCenterDialog
import com.example.ui.screens.OrderTrackingDashboardScreen
import com.example.ui.screens.RasoiAiBottomSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppearancePreferencesStore
import com.example.ui.theme.AppearanceSettings
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.FontColorOption
import com.example.ui.theme.KitchenOSTheme
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePalette
import com.example.viewmodel.KitchenPortalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        LowStockNotificationManager.ensureChannelCreated(this)
        val openAlertsOnLaunch = intent?.getBooleanExtra(
            LowStockNotificationManager.EXTRA_OPEN_STOCK_ALERTS,
            false
        ) == true
        enableEdgeToEdge()
        setContent {
            KitchenOSRoot(openStockAlertsOnLaunch = openAlertsOnLaunch)
        }
    }
}

@Composable
fun KitchenOSRoot(openStockAlertsOnLaunch: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { AppearancePreferencesStore(context.applicationContext) }
    val appearanceSettings by prefsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppearanceSettings()
    )
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingAuthRole by remember { mutableStateOf<PortalRole?>(null) }
    var pendingPartnerDraft by remember { mutableStateOf<KitchenPartnerSignupDraft?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    KitchenOSTheme(settings = appearanceSettings) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { chosenRole, partnerDraft ->
                    pendingAuthRole = chosenRole
                    pendingPartnerDraft = partnerDraft
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val viewModel: KitchenPortalViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            KitchenPortalViewModel(
                                repository = KitchenRepository(db),
                                currentUserId = uid
                            )
                        }
                    }
                )
                val deviceSnapshot = remember(context) { DeviceTrustFingerprinter.capture(context) }
                LaunchedEffect(uid, pendingAuthRole, pendingPartnerDraft) {
                    val requestedRole = pendingAuthRole
                    viewModel.syncUserProfileOnSignIn(
                        requestedRole = requestedRole,
                        deviceSnapshot = deviceSnapshot
                    )
                    if (requestedRole != null) {
                        pendingAuthRole = null
                    }
                    val draft = pendingPartnerDraft
                    if (draft != null) {
                        viewModel.completeKitchenPartnerOnboarding(draft)
                        pendingPartnerDraft = null
                    }
                }
                KitchenPortalShell(
                    viewModel = viewModel,
                    appearanceSettings = appearanceSettings,
                    openStockAlertsOnLaunch = openStockAlertsOnLaunch,
                    onSelectThemeMode = { mode -> scope.launch { prefsStore.updateThemeMode(mode) } },
                    onSelectPalette = { palette -> scope.launch { prefsStore.updatePalette(palette) } },
                    onSelectFontOption = { option -> scope.launch { prefsStore.updateFontOption(option) } },
                    onChangeFontScale = { scale -> scope.launch { prefsStore.updateFontScale(scale) } },
                    onSelectFontColor = { color -> scope.launch { prefsStore.updateFontColor(color) } },
                    onResetAppearance = { scope.launch { prefsStore.resetToDefaults() } }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KitchenPortalShell(
    viewModel: KitchenPortalViewModel,
    appearanceSettings: AppearanceSettings,
    openStockAlertsOnLaunch: Boolean = false,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ThemePalette) -> Unit,
    onSelectFontOption: (AppFontOption) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onSelectFontColor: (FontColorOption) -> Unit,
    onResetAppearance: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUserId = Firebase.auth.currentUser?.uid.orEmpty()
    val sqlRepository = remember(context) {
        RasoiSqlRepository(RasoiSqlDatabase.getInstance(context.applicationContext).rasoiSqlDao())
    }
    val aiViewModel: RasoiAiViewModel = viewModel(
        key = "rasoi_ai_$currentUserId",
        factory = RasoiAiViewModel.provideFactory(
            sqlRepository = sqlRepository,
            currentUserId = currentUserId
        )
    )
    var showRasoiAiSheet by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showTrackingDashboard by remember { mutableStateOf(false) }
    var showLowStockAlertCenter by remember(openStockAlertsOnLaunch) { mutableStateOf(openStockAlertsOnLaunch) }
    var chefRequestedTab by remember { mutableStateOf(0) }
    var hasOsNotificationPermission by remember {
        mutableStateOf(LowStockNotificationManager.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasOsNotificationPermission = granted || LowStockNotificationManager.hasNotificationPermission(context)
        viewModel.showBanner(
            if (hasOsNotificationPermission) {
                "Android low-stock push notifications enabled!"
            } else {
                "OS push notifications denied — in-app ingredient alerts remain active."
            }
        )
    }

    val requestOsNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasOsNotificationPermission = LowStockNotificationManager.hasNotificationPermission(context)
        }
    }

    val aiPersona by aiViewModel.selectedPersona.collectAsStateWithLifecycle()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiDishDraftState by aiViewModel.dishDraftState.collectAsStateWithLifecycle()
    val aiSmartMatchState by aiViewModel.smartMatchState.collectAsStateWithLifecycle()
    val aiDocumentState by aiViewModel.documentState.collectAsStateWithLifecycle()
    val aiSavedDocuments by aiViewModel.savedDocuments.collectAsStateWithLifecycle()
    val aiImageStudioState by aiViewModel.imageStudioState.collectAsStateWithLifecycle()
    val aiMapInsightState by aiViewModel.mapInsightState.collectAsStateWithLifecycle()
    val sqlCachedDishCount by aiViewModel.cachedDishCount.collectAsStateWithLifecycle()

    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val userProfileUi by viewModel.userProfileState.collectAsStateWithLifecycle()
    val accountRole by viewModel.accountRole.collectAsStateWithLifecycle()
    val isAdminAccount by viewModel.isAdminAccount.collectAsStateWithLifecycle()
    val payoutSettlementsUi by viewModel.payoutSettlementsState.collectAsStateWithLifecycle()
    val riderOnline by viewModel.riderOnline.collectAsStateWithLifecycle()
    val riderName by viewModel.riderName.collectAsStateWithLifecycle()
    val weatherSurgeActive by viewModel.weatherSurgeActive.collectAsStateWithLifecycle()
    val riderRestBreak by viewModel.riderRestBreak.collectAsStateWithLifecycle()
    val selectedFleetProvider by viewModel.selectedFleetProvider.collectAsStateWithLifecycle()
    val withdrawnRiderCents by viewModel.withdrawnRiderCents.collectAsStateWithLifecycle()
    val pinnedAddress by viewModel.pinnedAddress.collectAsStateWithLifecycle()
    val pinnedLandmark by viewModel.pinnedLandmark.collectAsStateWithLifecycle()
    val pinnedPincode by viewModel.pinnedPincode.collectAsStateWithLifecycle()
    val pinnedAddressLabel by viewModel.pinnedAddressLabel.collectAsStateWithLifecycle()
    val goldMember by viewModel.goldMember.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val dispatchFleetFilter by viewModel.dispatchFleetFilter.collectAsStateWithLifecycle()
    val pinnedCourierId by viewModel.pinnedCourierId.collectAsStateWithLifecycle()
    val activeDispatchSimulations by viewModel.activeDispatchSimulations.collectAsStateWithLifecycle()
    val lastDispatchAssignment by viewModel.lastDispatchAssignment.collectAsStateWithLifecycle()
    val streamingOrderIds by viewModel.streamingOrderIds.collectAsStateWithLifecycle()
    val lowStockAlerts by viewModel.lowStockAlerts.collectAsStateWithLifecycle()
    val autoStockAlertsEnabled by viewModel.autoStockAlertsEnabled.collectAsStateWithLifecycle()
    val alertActivityLog by viewModel.alertActivityLog.collectAsStateWithLifecycle()

    val kitchensUi by viewModel.kitchensState.collectAsStateWithLifecycle()
    val menuUi by viewModel.menuItemsState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.ordersState.collectAsStateWithLifecycle()
    val customerOrderHistoryUi by viewModel.customerOrderHistoryState.collectAsStateWithLifecycle()
    val isRefreshingOrderHistory by viewModel.isRefreshingOrderHistory.collectAsStateWithLifecycle()
    val lastOrderHistorySyncMillis by viewModel.lastOrderHistorySyncMillis.collectAsStateWithLifecycle()
    val inventoryUi by viewModel.inventoryState.collectAsStateWithLifecycle()
    val promosUi by viewModel.promosState.collectAsStateWithLifecycle()
    val grievancesUi by viewModel.grievancesState.collectAsStateWithLifecycle()
    val subscriptionsUi by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val addressesUi by viewModel.addressesState.collectAsStateWithLifecycle()
    val kitchenReviewsUi by viewModel.kitchenReviewsState.collectAsStateWithLifecycle()
    val reservationsUi by viewModel.reservationsState.collectAsStateWithLifecycle()
    val myDeliveryPartnerAppUi by viewModel.myDeliveryPartnerAppState.collectAsStateWithLifecycle()
    val allDeliveryPartnerAppsUi by viewModel.allDeliveryPartnerAppsState.collectAsStateWithLifecycle()
    val savedPaymentMethodsUi by viewModel.savedPaymentMethodsState.collectAsStateWithLifecycle()
    val deviceTrustRecord by viewModel.deviceTrustRecord.collectAsStateWithLifecycle()
    val showCustomerProfileSetup by viewModel.showCustomerProfileSetup.collectAsStateWithLifecycle()
    val selectedRiderZone by viewModel.selectedRiderZone.collectAsStateWithLifecycle()
    val adminSurgeMultiplier by viewModel.adminSurgeMultiplier.collectAsStateWithLifecycle()

    // Automatically monitor Firestore inventory and trigger OS + in-app low-stock alerts
    LaunchedEffect(lowStockAlerts, autoStockAlertsEnabled) {
        viewModel.processAutomatedStockAlerts(context.applicationContext, lowStockAlerts)
    }

    LaunchedEffect(openStockAlertsOnLaunch) {
        if (openStockAlertsOnLaunch) {
            viewModel.switchSelfServiceRole(PortalRole.CHEF_KDS)
            chefRequestedTab = 2
            showLowStockAlertCenter = true
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val userProfile = (userProfileUi as? UiState.Success)?.data
    val payoutSettlements = (payoutSettlementsUi as? UiState.Success)?.data.orEmpty()
    val kitchens = (kitchensUi as? UiState.Success)?.data.orEmpty()
    val menuItems = (menuUi as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(menuItems) {
        if (menuItems.isNotEmpty()) {
            aiViewModel.syncMenuToLocalSql(menuItems)
        }
    }
    val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryUi as? UiState.Success)?.data.orEmpty()
    val promos = (promosUi as? UiState.Success)?.data.orEmpty()
    val grievances = (grievancesUi as? UiState.Success)?.data.orEmpty()
    val subscriptions = (subscriptionsUi as? UiState.Success)?.data.orEmpty()
    val savedAddresses = (addressesUi as? UiState.Success)?.data.orEmpty()
    val kitchenReviews = (kitchenReviewsUi as? UiState.Success)?.data.orEmpty()
    val diningReservations = (reservationsUi as? UiState.Success)?.data.orEmpty()
    val myDeliveryPartnerApp = (myDeliveryPartnerAppUi as? UiState.Success)?.data
    val allDeliveryPartnerApps = (allDeliveryPartnerAppsUi as? UiState.Success)?.data.orEmpty()
    val savedPaymentMethods = (savedPaymentMethodsUi as? UiState.Success)?.data.orEmpty()
    val puneHeatmapMetrics = remember(orders, adminSurgeMultiplier) {
        HyperlocalMarketplaceEngine.computePuneHeatmapZones(
            orders = orders,
            baseSurgeMultiplier = adminSurgeMultiplier
        )
    }

    val isLoading = listOf(kitchensUi, menuUi, ordersUi, inventoryUi, promosUi, grievancesUi, subscriptionsUi)
        .any { it is UiState.Loading }
    val firstError = listOf(kitchensUi, menuUi, ordersUi, inventoryUi, promosUi, grievancesUi, subscriptionsUi)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()?.message

    // Role-based access control: Admin tab is strictly hidden from non-admin accounts.
    val roleItems = remember(isAdminAccount) {
        buildList {
            add(Triple(PortalRole.CUSTOMER, "Customer", Icons.Filled.Storefront))
            add(Triple(PortalRole.CHEF_KDS, "Chef KDS", Icons.Filled.Restaurant))
            add(Triple(PortalRole.DELIVERY, "Rider", Icons.Filled.DeliveryDining))
            if (isAdminAccount) {
                add(Triple(PortalRole.ADMIN, "Admin", Icons.Filled.AdminPanelSettings))
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ApniRasoiLogoMedallion(
                                size = 44.dp,
                                ringWidth = 2.dp,
                                shadowElevation = 4.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("ApniRasoi", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = when {
                                        showTrackingDashboard -> "GHAR SE, DIL SE • LIVE TRACKER"
                                        showSettingsScreen -> "GHAR SE, DIL SE • SETTINGS"
                                        isAdminAccount -> "VERIFIED ADMIN • ${activeRole.label.uppercase()}"
                                        else -> "PUNE MARKETPLACE • ${accountRole.label.uppercase()}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    actions = {
                        val unackedLowStockCount = lowStockAlerts.count { !it.acknowledged }
                        val activeTrackingCount = orders.count {
                            it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED
                        }
                        if (activeRole == PortalRole.CHEF_KDS || isAdminAccount) {
                            IconButton(
                                onClick = { showLowStockAlertCenter = true },
                                modifier = Modifier.testTag("open_low_stock_alerts_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unackedLowStockCount > 0) {
                                            Badge(containerColor = ChiliCrimson) {
                                                Text("$unackedLowStockCount")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Open Kitchen Ingredient Low-Stock Alerts",
                                        tint = if (unackedLowStockCount > 0) {
                                            ChiliCrimson
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                showSettingsScreen = false
                                showTrackingDashboard = !showTrackingDashboard
                            },
                            modifier = Modifier.testTag("open_live_tracking_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (activeTrackingCount > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                            Text("$activeTrackingCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalShipping,
                                    contentDescription = "Open Real-Time Order Tracking Dashboard",
                                    tint = if (showTrackingDashboard) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                        IconButton(
                            onClick = { showRasoiAiSheet = true },
                            modifier = Modifier.testTag("open_rasoi_ai_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Open Rasoi AI Assistant",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                showTrackingDashboard = false
                                showSettingsScreen = !showSettingsScreen
                            },
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Open Appearance and Settings",
                                tint = if (showSettingsScreen) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        IconButton(
                            onClick = { signOut(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        roleItems.forEach { (role, label, icon) ->
                            NavigationBarItem(
                                selected = !showSettingsScreen && !showTrackingDashboard && activeRole == role,
                                onClick = {
                                    showSettingsScreen = false
                                    showTrackingDashboard = false
                                    if (isAdminAccount) {
                                        viewModel.selectRole(role)
                                    } else {
                                        viewModel.switchSelfServiceRole(role)
                                    }
                                },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_role_${role.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        roleItems.forEach { (role, label, icon) ->
                            NavigationRailItem(
                                selected = !showSettingsScreen && !showTrackingDashboard && activeRole == role,
                                onClick = {
                                    showSettingsScreen = false
                                    showTrackingDashboard = false
                                    if (isAdminAccount) {
                                        viewModel.selectRole(role)
                                    } else {
                                        viewModel.switchSelfServiceRole(role)
                                    }
                                },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_role_${role.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        showTrackingDashboard -> {
                            OrderTrackingDashboardScreen(
                                orders = orders,
                                observeOrderById = viewModel::observeSingleOrder,
                                isBusy = isBusy,
                                streamingOrderIds = streamingOrderIds,
                                onAdvanceOrderStatus = { order, nextStatus ->
                                    viewModel.advanceOrderStatus(order, nextStatus)
                                },
                                onStepCourierLocation = viewModel::stepCourierLocationOnMap,
                                onToggleLiveGpsStream = viewModel::toggleLiveGpsStream,
                                onPushDeviceGps = viewModel::pushRealDeviceGpsToOrder,
                                onCreateLiveOrder = {
                                    viewModel.createQuickLiveOrder(kitchens)
                                },
                                onBack = { showTrackingDashboard = false }
                            )
                        }

                        showSettingsScreen -> {
                            SettingsScreen(
                                settings = appearanceSettings,
                                onSelectThemeMode = onSelectThemeMode,
                                onSelectPalette = onSelectPalette,
                                onSelectFontOption = onSelectFontOption,
                                onChangeFontScale = onChangeFontScale,
                                onSelectFontColor = onSelectFontColor,
                                onResetDefaults = {
                                    onResetAppearance()
                                    viewModel.showBanner("Appearance reset to default Warm Cream & Terracotta.")
                                },
                                onBack = { showSettingsScreen = false }
                            )
                        }

                        isLoading && kitchens.isEmpty() && orders.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.size(12.dp))
                                Text(
                                    text = "Syncing real-time cloud kitchen pass...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        firstError != null && kitchens.isEmpty() && orders.isEmpty() -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                ErrorBannerCard(message = firstError)
                            }
                        }

                        else -> {
                            when (activeRole) {
                                PortalRole.CUSTOMER -> CustomerStorefrontScreen(
                                    kitchens = kitchens,
                                    menuItems = menuItems,
                                    orders = orders,
                                    orderHistoryState = customerOrderHistoryUi,
                                    isRefreshingOrderHistory = isRefreshingOrderHistory,
                                    lastOrderHistorySyncMillis = lastOrderHistorySyncMillis,
                                    kitchenReviews = kitchenReviews,
                                    currentUserDisplayName = Firebase.auth.currentUser?.displayName.orEmpty(),
                                    currentUserId = currentUserId,
                                    isAdmin = isAdminAccount,
                                    promos = promos,
                                    grievances = grievances,
                                    subscriptions = subscriptions,
                                    savedAddresses = savedAddresses,
                                    cart = cart,
                                    goldMember = goldMember,
                                    pinnedAddressLabel = pinnedAddressLabel,
                                    pinnedAddress = pinnedAddress,
                                    pinnedLandmark = pinnedLandmark,
                                    pinnedPincode = pinnedPincode,
                                    isBusy = isBusy,
                                    streamingOrderIds = streamingOrderIds,
                                    observeOrderById = viewModel::observeSingleOrder,
                                    onRefreshOrderHistory = viewModel::refreshCustomerOrderHistory,
                                    onReorderPastOrder = { pastOrder ->
                                        viewModel.reorderFromPastOrder(pastOrder, menuItems)
                                    },
                                    onAdvanceOrderStatus = { order, nextStatus ->
                                        viewModel.advanceOrderStatus(order, nextStatus)
                                    },
                                    onStepCourierLocation = viewModel::stepCourierLocationOnMap,
                                    onToggleLiveGpsStream = viewModel::toggleLiveGpsStream,
                                    onPushDeviceGps = viewModel::pushRealDeviceGpsToOrder,
                                    onCreateLiveOrder = {
                                        viewModel.createQuickLiveOrder(kitchens)
                                    },
                                    onToggleGoldMember = viewModel::toggleGoldMember,
                                    onSaveDeliveryAddress = { existingId, labelType, customLabel, recipient, phone, house, street, lm, city, state, pin, instr, isDef ->
                                        viewModel.saveCustomerDeliveryAddress(
                                            existingAddressId = existingId,
                                            labelType = labelType,
                                            customLabel = customLabel,
                                            recipientName = recipient,
                                            contactPhone = phone,
                                            houseFlatFloor = house,
                                            streetArea = street,
                                            landmark = lm,
                                            city = city,
                                            state = state,
                                            pincode = pin,
                                            deliveryInstructions = instr,
                                            defaultSelected = isDef,
                                            existingAddresses = savedAddresses
                                        )
                                    },
                                    onSelectSavedAddress = { address ->
                                        viewModel.selectSavedDeliveryAddress(address, savedAddresses)
                                    },
                                    onDeleteSavedAddress = viewModel::deleteSavedDeliveryAddress,
                                    onToggleSubscription = viewModel::toggleSubscriptionPlan,
                                    onShareFeedback = viewModel::showBanner,
                                    onAddToCart = viewModel::addToCart,
                                    onDecrementCart = viewModel::decrementFromCart,
                                    onPlaceOrder = { name, addr, landmark, pincode, slot, pay, notes, promo, pkg, tip ->
                                        viewModel.placeCustomerOrder(
                                            customerName = name,
                                            deliveryAddress = addr,
                                            landmark = landmark,
                                            pincode = pincode,
                                            deliverySlot = slot,
                                            paymentMethod = pay,
                                            cookingInstructions = notes,
                                            appliedPromo = promo,
                                            packagingType = pkg,
                                            riderTipCents = tip,
                                            kitchens = kitchens
                                        )
                                    },
                                    onSubmitReview = viewModel::submitCustomerReview,
                                    onSubmitKitchenReview = { kitchen, reviewerName, rating, taste, hygiene, packaging, comment, tags, dishOrdered, verifiedOrder, onSuccess ->
                                        viewModel.submitKitchenPartnerReview(
                                            kitchen = kitchen,
                                            reviewerName = reviewerName,
                                            rating = rating,
                                            tasteRating = taste,
                                            hygieneRating = hygiene,
                                            packagingRating = packaging,
                                            comment = comment,
                                            highlightTags = tags,
                                            dishOrdered = dishOrdered,
                                            verifiedOrder = verifiedOrder,
                                            onSuccess = onSuccess
                                        )
                                    },
                                    onDeleteKitchenReview = viewModel::deleteKitchenPartnerReview,
                                    onFileGrievance = { order, cat, desc, refund ->
                                        viewModel.fileHumanGrievance(order, cat, desc, refund)
                                    },
                                    onBootstrapWorkspace = viewModel::initializeStarterWorkspace,
                                    onSwitchToChef = {
                                        if (isAdminAccount) viewModel.selectRole(PortalRole.CHEF_KDS)
                                        else viewModel.switchSelfServiceRole(PortalRole.CHEF_KDS)
                                    },
                                    reservations = diningReservations,
                                    onAddCustomizedToCart = { dish, summary, extraCents ->
                                        viewModel.addCustomizedToCart(dish, summary, extraCents)
                                    },
                                    onBookDiningReservation = { kitchen, guestName, guestCount, date, slot, req, onSuccess ->
                                        viewModel.bookDiningReservation(
                                            kitchen = kitchen,
                                            guestName = guestName,
                                            guestCount = guestCount,
                                            reservationDate = date,
                                            timeSlot = slot,
                                            specialRequest = req,
                                            onSuccess = onSuccess
                                        )
                                    },
                                    onCancelDiningReservation = { res ->
                                        viewModel.updateDiningReservationStatus(res, ReservationStatus.CANCELLED)
                                    },
                                    savedPaymentMethods = savedPaymentMethods,
                                    deviceTrust = deviceTrustRecord,
                                    onSavePaymentMethod = { type, token, network, last4, upi, exp, nick, def ->
                                        viewModel.saveTokenizedPaymentMethod(
                                            methodType = type,
                                            networkToken = token,
                                            cardNetwork = network,
                                            last4 = last4,
                                            upiHandle = upi,
                                            expiryLabel = exp,
                                            nickname = nick,
                                            defaultMethod = def
                                        )
                                    },
                                    onDeletePaymentMethod = viewModel::deleteSavedPaymentMethod,
                                    onOpenCustomerProfileSetup = viewModel::openCustomerProfileSetup
                                )

                                PortalRole.CHEF_KDS -> ChefPartnerScreen(
                                    kitchens = kitchens,
                                    menuItems = menuItems,
                                    orders = orders,
                                    inventory = inventory,
                                    subscriptions = subscriptions,
                                    settlements = payoutSettlements,
                                    userProfile = userProfile,
                                    lowStockAlerts = lowStockAlerts,
                                    autoStockAlertsEnabled = autoStockAlertsEnabled,
                                    hasOsNotificationPermission = hasOsNotificationPermission,
                                    initialTab = chefRequestedTab,
                                    isBusy = isBusy,
                                    onIngestPartnerOrder = { k, ch, cust, sum, qty, cents, st, pr, notes ->
                                        viewModel.ingestPartnerOrder(k, ch, cust, sum, qty, cents, st, pr, notes)
                                    },
                                    onAdvanceOrder = { order, next -> viewModel.advanceOrderStatus(order, next) },
                                    onPublishMenuItem = { p ->
                                        viewModel.publishMenuItem(
                                            kitchen = p.kitchen,
                                            name = p.name,
                                            description = p.description,
                                            category = p.category,
                                            dietaryTag = p.dietaryTag,
                                            spiceLevel = p.spiceLevel,
                                            mealSlot = p.mealSlot,
                                            portionSize = p.portionSize,
                                            allergens = p.allergens,
                                            priceCents = p.priceCents,
                                            discountPercent = p.discountPercent,
                                            todaysSpecial = p.todaysSpecial,
                                            stockQty = p.stockQty,
                                            caloriesKcal = p.caloriesKcal,
                                            proteinGrams = p.proteinGrams,
                                            oilLevel = p.oilLevel,
                                            glycemicNote = p.glycemicNote,
                                            cogsCents = p.cogsCents,
                                            verifiedWeightGrams = p.verifiedWeightGrams,
                                            regionalStyle = p.regionalStyle,
                                            photoData = p.photoData,
                                            photoPreset = p.photoPreset
                                        )
                                    },
                                    onUpdateMenuItem = { item, p ->
                                        viewModel.updateMenuItem(
                                            item = item,
                                            name = p.name,
                                            description = p.description,
                                            category = p.category,
                                            dietaryTag = p.dietaryTag,
                                            spiceLevel = p.spiceLevel,
                                            mealSlot = p.mealSlot,
                                            portionSize = p.portionSize,
                                            allergens = p.allergens,
                                            priceCents = p.priceCents,
                                            discountPercent = p.discountPercent,
                                            inStock = p.inStock,
                                            todaysSpecial = p.todaysSpecial,
                                            stockQty = p.stockQty,
                                            caloriesKcal = p.caloriesKcal,
                                            proteinGrams = p.proteinGrams,
                                            oilLevel = p.oilLevel,
                                            glycemicNote = p.glycemicNote,
                                            cogsCents = p.cogsCents,
                                            verifiedWeightGrams = p.verifiedWeightGrams,
                                            regionalStyle = p.regionalStyle,
                                            photoData = p.photoData,
                                            photoPreset = p.photoPreset
                                        )
                                    },
                                    onToggleDishStock = viewModel::toggleDishStock,
                                    onToggleDishSpecial = viewModel::toggleDishSpecial,
                                    onDeleteMenuItem = viewModel::deleteMenuItem,
                                    onSaveChefStoryAndPreOrder = { k, story, insta, cutoff, pricing, camCaption ->
                                        viewModel.saveChefStoryAndPreOrder(k, story, insta, cutoff, pricing, camCaption)
                                    },
                                    onCreateSubscriptionPlan = { k, title, cadence, mealType, price, window, diet ->
                                        viewModel.createMealSubscriptionPlan(k, title, cadence, mealType, price, window, diet)
                                    },
                                    onAddInventory = { sku, name, cat, unit, qty, par, reord, cost, sup, linked, alertsOn ->
                                        viewModel.addInventoryItem(sku, name, cat, unit, qty, par, reord, cost, sup, linked, alertsOn)
                                    },
                                    onUpdateInventoryAlertConfig = { item, newThreshold, linked, alertsOn ->
                                        viewModel.updateInventoryAlertConfig(item, newThreshold, linked, alertsOn)
                                    },
                                    onAdjustInventory = viewModel::adjustInventory,
                                    onRestockToPar = viewModel::restockToPar,
                                    onDeleteInventory = viewModel::deleteInventory,
                                    onOpenAlertCenter = { showLowStockAlertCenter = true },
                                    onToggleAutoStockAlerts = viewModel::toggleAutoStockAlerts,
                                    onRequestNotificationPermission = requestOsNotificationPermission,
                                    onSendTestAlert = { viewModel.sendTestLowStockNotification(context) },
                                    onSaveBankDetails = { rawAccount, ifsc, upi ->
                                        viewModel.savePartnerBankDetails(rawAccount, ifsc, upi)
                                    },
                                    onGenerateWeeklySettlement = { kitchen ->
                                        viewModel.generateWeeklyPayoutSettlement(
                                            kitchen = kitchen,
                                            kitchenOrders = orders.filter { it.kitchenId == kitchen.id }
                                        )
                                    },
                                    onFeedback = viewModel::showBanner,
                                    onBootstrapWorkspace = viewModel::initializeStarterWorkspace,
                                    kitchenReviews = kitchenReviews,
                                    reservations = diningReservations,
                                    onRejectOrder = { order, reason -> viewModel.rejectKdsOrder(order, reason) },
                                    onSaveSponsoredAd = { kitchen, active, bidCents ->
                                        viewModel.updateKitchenSponsoredAd(kitchen, active, bidCents)
                                    },
                                    onUpdateReservationStatus = { res, status ->
                                        viewModel.updateDiningReservationStatus(res, status)
                                    }
                                )

                                PortalRole.DELIVERY -> DeliveryRiderScreen(
                                    orders = orders,
                                    riderOnline = riderOnline,
                                    riderName = riderName,
                                    weatherSurgeActive = weatherSurgeActive,
                                    riderRestBreak = riderRestBreak,
                                    selectedFleetProvider = selectedFleetProvider,
                                    withdrawnRiderCents = withdrawnRiderCents,
                                    dispatchFleetFilter = dispatchFleetFilter,
                                    pinnedCourierId = pinnedCourierId,
                                    activeDispatchSimulations = activeDispatchSimulations,
                                    lastDispatchAssignment = lastDispatchAssignment,
                                    isBusy = isBusy,
                                    streamingOrderIds = streamingOrderIds,
                                    onToggleOnline = viewModel::toggleRiderOnline,
                                    onToggleWeatherSurge = viewModel::toggleWeatherSurge,
                                    onToggleRestBreak = viewModel::toggleRiderRestBreak,
                                    onSelectFleetProvider = viewModel::selectFleetProvider,
                                    onSelectDispatchFleetFilter = viewModel::selectDispatchFleetFilter,
                                    onSelectPinnedCourier = viewModel::selectPinnedCourier,
                                    onDispatchOrder = { order, courier ->
                                        viewModel.dispatchOrderWithCourierSimulation(
                                            order = order,
                                            preferredCourier = courier,
                                            allOrders = orders
                                        )
                                    },
                                    onStepCourierLocation = viewModel::stepCourierLocationOnMap,
                                    onToggleLiveGpsStream = viewModel::toggleLiveGpsStream,
                                    onPushDeviceGps = viewModel::pushRealDeviceGpsToOrder,
                                    onCreatePendingOrder = {
                                        viewModel.createQuickLiveOrder(kitchens)
                                    },
                                    onDismissLastAssignment = viewModel::dismissLastDispatchAssignment,
                                    onAcceptDispatch = { order ->
                                        viewModel.advanceOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY)
                                    },
                                    onAcceptPooledBatch = viewModel::acceptPooledOrders,
                                    onInstantWithdraw = viewModel::withdrawRiderEarningsInstantly,
                                    onCompleteDelivery = { order ->
                                        viewModel.advanceOrderStatus(order, OrderStatus.DELIVERED)
                                    },
                                    onSwitchToChef = {
                                        if (isAdminAccount) viewModel.selectRole(PortalRole.CHEF_KDS)
                                        else viewModel.switchSelfServiceRole(PortalRole.CHEF_KDS)
                                    },
                                    selectedZone = selectedRiderZone,
                                    onSelectZone = viewModel::selectRiderZone,
                                    zoneMetrics = puneHeatmapMetrics,
                                    deliveryPartnerApplication = myDeliveryPartnerApp,
                                    isAdmin = isAdminAccount,
                                    onSaveDeliveryPartnerApplication = { app, msg ->
                                        viewModel.saveDeliveryPartnerApplication(app, msg)
                                    },
                                    onAdminApproveRiderBgv = { app ->
                                        viewModel.reviewDeliveryPartnerBgv(
                                            application = app,
                                            status = RiderBgvStatus.APPROVED,
                                            reviewNote = "Approved via ApniRasoi Admin Control."
                                        )
                                    }
                                )

                                PortalRole.ADMIN -> if (isAdminAccount) {
                                    AdminControlScreen(
                                        kitchens = kitchens,
                                        orders = orders,
                                        inventory = inventory,
                                        promos = promos,
                                        grievances = grievances,
                                        settlements = payoutSettlements,
                                        selectedFleetProvider = selectedFleetProvider,
                                        isBusy = isBusy,
                                        onSelectFleetProvider = viewModel::selectFleetProvider,
                                        onRegisterKitchen = { n, ch, cu, st, fp, fssai, comm, prep, city, tier ->
                                            viewModel.registerKitchen(n, ch, cu, st, fp, fssai, comm, prep, city, tier)
                                        },
                                        onSetVerification = viewModel::setKitchenVerification,
                                        onUpdateCommission = viewModel::updateKitchenCommission,
                                        onToggleKitchenOnline = viewModel::toggleKitchenOnline,
                                        onToggleKitchenAutoDispatch = viewModel::toggleKitchenAutoDispatch,
                                        onToggleKitchenFeatured = viewModel::toggleKitchenFeatured,
                                        onAddPromo = { code, title, disc, min ->
                                            viewModel.addPromoCode(code, title, disc, min)
                                        },
                                        onTogglePromo = viewModel::togglePromo,
                                        onToggleDispute = viewModel::toggleDispute,
                                        onAssignHumanSpecialist = viewModel::assignHumanSpecialist,
                                        onResolveGrievance = { ticket ->
                                            viewModel.resolveGrievanceWithRefund(ticket, orders)
                                        },
                                        onUpdateSettlementStatus = { settlement, status, utr ->
                                            viewModel.updatePayoutSettlementStatus(settlement, status, utr)
                                        },
                                        onFeedback = viewModel::showBanner,
                                        onBootstrapWorkspace = viewModel::initializeStarterWorkspace,
                                        surgeMultiplier = adminSurgeMultiplier,
                                        onSelectSurgeMultiplier = viewModel::setAdminSurgeMultiplier,
                                        riderApplications = allDeliveryPartnerApps,
                                        onReviewRiderBgv = viewModel::reviewDeliveryPartnerBgv
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                        ErrorBannerCard(
                                            message = "Admin Command Center is restricted to verified platform administrators."
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomerProfileSetup) {
        CustomerOnboardingFlowDialog(
            userProfile = userProfile,
            deviceTrust = deviceTrustRecord,
            isBusy = isBusy,
            onDismiss = viewModel::dismissCustomerProfileSetup,
            onSaveProfile = { name, email, phone, onDone ->
                viewModel.completeCustomerProfileSetup(
                    fullName = name,
                    email = email,
                    phoneNumber = phone,
                    onSuccess = onDone
                )
            },
            onSaveInitialAddress = { labelType, customLabel, recipient, phone, house, street, lm, city, state, pin ->
                viewModel.saveCustomerDeliveryAddress(
                    existingAddressId = null,
                    labelType = labelType,
                    customLabel = customLabel,
                    recipientName = recipient,
                    contactPhone = phone,
                    houseFlatFloor = house,
                    streetArea = street,
                    landmark = lm,
                    city = city,
                    state = state,
                    pincode = pin,
                    deliveryInstructions = "",
                    defaultSelected = true,
                    existingAddresses = savedAddresses
                )
            }
        )
    }

    if (showRasoiAiSheet) {
        RasoiAiBottomSheet(
            kitchens = kitchens,
            menuItems = menuItems,
            selectedPersona = aiPersona,
            messages = aiMessages,
            chatState = aiChatState,
            dishDraftState = aiDishDraftState,
            smartMatchState = aiSmartMatchState,
            documentState = aiDocumentState,
            savedDocuments = aiSavedDocuments,
            imageStudioState = aiImageStudioState,
            mapInsightState = aiMapInsightState,
            cachedDishCount = sqlCachedDishCount,
            initialTab = when (activeRole) {
                PortalRole.CHEF_KDS -> 5
                PortalRole.DELIVERY -> 4
                else -> 0
            },
            onSelectPersona = aiViewModel::selectPersona,
            onSendPrompt = { prompt ->
                aiViewModel.sendConciergePrompt(prompt, kitchens, menuItems)
            },
            onClearChat = aiViewModel::clearChat,
            onRunSmartMatch = { query, photo ->
                aiViewModel.runSmartSearchAndMatch(query, photo, kitchens, menuItems)
            },
            onAddDishToCart = { dish ->
                viewModel.addToCart(dish)
                viewModel.showBanner("Added ${dish.name} to cart from AI Smart Match!")
            },
            queryLocalSqlDishes = aiViewModel::queryLocalSqlDishes,
            onAnalyzeDocumentUri = { uri ->
                aiViewModel.analyzeDocumentUri(context.applicationContext, uri)
            },
            onAskDocumentFollowUp = aiViewModel::askFollowUpOnDocument,
            onLoadSavedDocument = aiViewModel::loadSavedDocument,
            onDeleteSavedDocument = aiViewModel::deleteSavedDocument,
            onGenerateOrEditImage = aiViewModel::generateOrEditDishImage,
            onPublishGeneratedDishPhoto = { kitchen, promptTitle, bitmap ->
                val cleanTitle = promptTitle.trim().take(48).ifBlank { "Chef AI Visual Special" }
                val photoData = RasoiAiViewModel.encodeBitmapToDishPhotoBase64(bitmap)
                viewModel.publishMenuItem(
                    kitchen = kitchen,
                    name = cleanTitle,
                    description = "Fresh home-cooked Pune special crafted in ${kitchen.name} with AI-styled dish visual.",
                    category = "Thali",
                    dietaryTag = DietaryTag.PURE_VEG,
                    spiceLevel = SpiceLevel.MEDIUM,
                    mealSlot = MealSlot.ALL_DAY,
                    portionSize = "450g net • Verified",
                    allergens = "None",
                    priceCents = 22900,
                    discountPercent = 0,
                    todaysSpecial = true,
                    stockQty = 15,
                    caloriesKcal = 460,
                    proteinGrams = 19,
                    oilLevel = "Low Oil",
                    glycemicNote = "Balanced GI",
                    cogsCents = 8500,
                    verifiedWeightGrams = 450,
                    photoData = photoData,
                    onSuccess = {
                        aiViewModel.clearImageStudio()
                        viewModel.showBanner("Published \"$cleanTitle\" with AI dish photo to ${kitchen.name}!")
                        showRasoiAiSheet = false
                    }
                )
            },
            onAskMapsAdvisor = { query, zone ->
                aiViewModel.askPuneMapsAdvisor(query, zone, kitchens)
            },
            onGenerateDishDraft = aiViewModel::generateChefDishDraft,
            onPublishDraftToMenu = { kitchen, draft ->
                viewModel.publishMenuItem(
                    kitchen = kitchen,
                    name = draft.dishName,
                    description = draft.homeStyleStory,
                    category = draft.category,
                    dietaryTag = draft.dietaryTag,
                    spiceLevel = draft.spiceLevel,
                    mealSlot = MealSlot.ALL_DAY,
                    portionSize = "${draft.netWeightGrams}g net • Verified",
                    allergens = draft.allergens,
                    priceCents = draft.suggestedPriceRupees * 100,
                    discountPercent = 0,
                    todaysSpecial = true,
                    stockQty = 20,
                    caloriesKcal = draft.caloriesKcal,
                    proteinGrams = draft.proteinGrams,
                    oilLevel = draft.oilLevel,
                    glycemicNote = draft.glycemicNote,
                    cogsCents = draft.estimatedCogsRupees * 100,
                    verifiedWeightGrams = draft.netWeightGrams,
                    onSuccess = {
                        aiViewModel.clearDishDraft()
                        showRasoiAiSheet = false
                    }
                )
            },
            onDismiss = { showRasoiAiSheet = false }
        )
    }

    if (showLowStockAlertCenter) {
        LowStockAlertCenterDialog(
            alerts = lowStockAlerts,
            activityLog = alertActivityLog,
            autoAlertsEnabled = autoStockAlertsEnabled,
            hasOsNotificationPermission = hasOsNotificationPermission,
            isBusy = isBusy,
            onDismiss = { showLowStockAlertCenter = false },
            onToggleAutoAlerts = viewModel::toggleAutoStockAlerts,
            onRequestNotificationPermission = requestOsNotificationPermission,
            onSendTestAlert = { viewModel.sendTestLowStockNotification(context) },
            onRestockToPar = viewModel::restockToPar,
            onPauseAffectedDishes = viewModel::markAffectedDishesSoldOut,
            onAcknowledgeAlert = { alert -> viewModel.acknowledgeLowStockAlert(alert, context) },
            onAcknowledgeAll = { viewModel.acknowledgeAllLowStockAlerts(context) },
            onOpenInventoryTab = {
                showSettingsScreen = false
                showTrackingDashboard = false
                chefRequestedTab = 2
                viewModel.selectRole(PortalRole.CHEF_KDS)
            }
        )
    }
}
