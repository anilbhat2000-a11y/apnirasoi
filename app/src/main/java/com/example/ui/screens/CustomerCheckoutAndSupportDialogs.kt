package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MarkunreadMailbox
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.OutlinedButton
import com.example.data.CartEntry
import com.example.data.CustomerDeliveryAddress
import com.example.data.DeviceFingerprintRecord
import com.example.data.PuneServiceability
import com.example.data.GrievanceCategory
import com.example.data.KitchenOrder
import com.example.data.PackagingType
import com.example.data.PaymentMethod
import com.example.data.PromoCode
import com.example.data.RbiPaymentTokenizer
import com.example.data.SavedPaymentMethod
import com.example.data.SavedPaymentMethodType
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

@Composable
fun TransparentCheckoutDialog(
    cartEntries: List<CartEntry>,
    activePromos: List<PromoCode>,
    savedAddresses: List<CustomerDeliveryAddress>,
    goldMember: Boolean,
    pinnedAddress: String,
    pinnedLandmark: String,
    pinnedPincode: String,
    onOpenAddressBook: () -> Unit,
    onEnableGold: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmOrder: (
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
    currentUserId: String = "",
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
    onDeletePaymentMethod: (SavedPaymentMethod) -> Unit = {}
) {
    val defaultSaved = remember(savedAddresses) {
        savedAddresses.firstOrNull { it.defaultSelected } ?: savedAddresses.firstOrNull()
    }
    var selectedSavedId by remember(defaultSaved?.id) { mutableStateOf(defaultSaved?.id) }
    var customerName by remember(defaultSaved?.recipientName) {
        mutableStateOf(defaultSaved?.recipientName?.ifBlank { "Riya Deshmukh" } ?: "Riya Deshmukh")
    }
    var address by remember(pinnedAddress, defaultSaved?.id) {
        mutableStateOf(defaultSaved?.formattedFullAddress?.ifBlank { pinnedAddress } ?: pinnedAddress)
    }
    var landmark by remember(pinnedLandmark, defaultSaved?.id) {
        mutableStateOf(defaultSaved?.landmark?.ifBlank { pinnedLandmark } ?: pinnedLandmark)
    }
    var pincode by remember(pinnedPincode, defaultSaved?.id) {
        mutableStateOf(defaultSaved?.pincode?.ifBlank { pinnedPincode } ?: pinnedPincode)
    }
    var addressError by remember { mutableStateOf<String?>(null) }
    var slot by remember(goldMember) {
        mutableStateOf(if (goldMember) "VIP Gold Peak (15-18m)" else "Pre-Order 1:00 PM Lunch")
    }
    var payment by remember { mutableStateOf(PaymentMethod.UPI) }
    var instructions by remember(defaultSaved?.deliveryInstructions) {
        mutableStateOf(defaultSaved?.deliveryInstructions.orEmpty())
    }
    var whatsappUpdates by remember { mutableStateOf(true) }
    var selectedPromo by remember { mutableStateOf<PromoCode?>(null) }
    var selectedPackaging by remember { mutableStateOf(PackagingType.REUSABLE_TIFFIN) }
    var selectedRiderTip by remember { mutableIntStateOf(2000) } // ₹20 default 100% direct rider tip

    // Payment Method Linking (UPI / RBI-Tokenized Card / COD) state
    var selectedSavedPaymentId by remember(savedPaymentMethods) {
        mutableStateOf(savedPaymentMethods.firstOrNull { it.defaultMethod }?.id ?: savedPaymentMethods.firstOrNull()?.id)
    }
    var showLinkPaymentForm by remember(savedPaymentMethods.isEmpty()) { mutableStateOf(savedPaymentMethods.isEmpty()) }
    var linkUpiHandle by remember { mutableStateOf("") }
    var linkCardNumber by remember { mutableStateOf("") }
    var linkCardExpiry by remember { mutableStateOf("") }
    var linkCardCvv by remember { mutableStateOf("") }
    var linkCardHolder by remember { mutableStateOf(customerName) }
    var linkPaymentError by remember { mutableStateOf<String?>(null) }
    var linkPaymentSuccess by remember { mutableStateOf<String?>(null) }

    val devicePromoAbuseBlocked = deviceTrust != null && deviceTrust.promoClaimed && deviceTrust.linkedAccountCount > 1L

    val kitchenGroups = cartEntries.groupBy { it.menuItem.kitchenName }
    val isMultiKitchenGroup = kitchenGroups.size > 1
    val subtotal = cartEntries.sumOf { it.menuItem.effectivePriceCents * it.quantity }
    val validPromo = selectedPromo?.takeIf { subtotal >= it.minOrderCents && !devicePromoAbuseBlocked }
    val discount = if (validPromo != null) (subtotal * validPromo.discountPercent) / 100L else 0L
    val packagingFee = selectedPackaging.feePaise
    val finalTotal = (subtotal - discount + packagingFee + selectedRiderTip).coerceAtLeast(0L)

    // USP #1 & #5: Real transparent savings vs 38% menu markup + ₹17.58 platform fee + ₹25 packing + ₹35 delivery
    val estimatedAggregatorBill = ((subtotal * 138L) / 100L) + 1758L + 2500L + 3500L
    val savingsVsAggregator = (estimatedAggregatorBill - finalTotal).coerceAtLeast(0L)

    val tipOptions = listOf(0 to "₹0", 2000 to "₹20", 3000 to "₹30", 5000 to "₹50")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("100% Transparent Checkout", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "COUNTER PRICE = APP PRICE • ₹0 PLATFORM FEE",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // USP #1 Savings Banner
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HerbEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "You save ${formatCurrency(savingsVsAggregator)} vs aggregator apps",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerbEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "0% menu markup + ₹0 platform fee (vs ₹14.90–₹17.58 elsewhere)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Phase 2B: Group / Multi-Kitchen Single-Delivery Banner
                if (isMultiKitchenGroup) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrassAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Group Multi-Kitchen Cart (${kitchenGroups.size} Nearby Kitchens)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmberSaffron
                            )
                            Text(
                                text = "Single pooled rider pickup • ₹0 extra delivery fee for ordering everyone's favorite!",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Cart line items grouped by kitchen
                kitchenGroups.forEach { (kName, entries) ->
                    if (isMultiKitchenGroup) {
                        Text(
                            text = kName,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberSaffron,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    entries.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${entry.quantity}x ${entry.menuItem.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "${entry.menuItem.portionSize} • Counter rate ${formatCurrency(entry.menuItem.resolvedCounterPriceCents)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatCurrency(entry.menuItem.effectivePriceCents * entry.quantity),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = MonoFontFamily
                            )
                        }
                    }
                }

                HorizontalDivider()

                // USP #8: Sustainable Packaging Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Eco, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Packaging Choice (Zero-Waste Loop)", style = MaterialTheme.typography.labelLarge)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PackagingType.entries.forEach { pkg ->
                        val isSelected = selectedPackaging == pkg
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPackaging = pkg }
                                .testTag("pkg_option_${pkg.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) HerbEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) HerbEmerald else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pkg.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (pkg.plasticSavedGrams > 0) "Saves ${pkg.plasticSavedGrams}g single-use plastic" else "Recyclable food-grade seal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pkg.plasticSavedGrams > 0) HerbEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (pkg.feePaise == 0L) "FREE" else formatCurrency(pkg.feePaise),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = MonoFontFamily,
                                    color = if (pkg.feePaise == 0L) HerbEmerald else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // USP #10: 100% Direct Rider Tip
                Text("100% Direct Rider Tip (₹0 Platform Cut)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tipOptions.forEach { (paise, label) ->
                        FilterChip(
                            selected = selectedRiderTip == paise,
                            onClick = { selectedRiderTip = paise },
                            label = { Text(label) }
                        )
                    }
                }

                // Saved Delivery Address Switcher + Detailed Address, Landmark & 6-Digit PIN Code (Pune Only)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Delivery Address",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = PuneServiceability.PUNE_ONLY_BADGE,
                            accent = HerbEmerald
                        )
                    }
                    TextButton(
                        onClick = onOpenAddressBook,
                        modifier = Modifier.testTag("checkout_manage_addresses_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (savedAddresses.isEmpty()) "Save Detailed Address" else "Add / Manage")
                    }
                }

                if (savedAddresses.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedAddresses, key = { it.id }) { saved ->
                            FilterChip(
                                selected = selectedSavedId == saved.id,
                                onClick = {
                                    selectedSavedId = saved.id
                                    customerName = saved.recipientName
                                    address = saved.formattedFullAddress
                                    landmark = saved.landmark
                                    pincode = saved.pincode
                                    if (saved.deliveryInstructions.isNotBlank()) {
                                        instructions = saved.deliveryInstructions
                                    }
                                    addressError = PuneServiceability.validateDeliveryLocation(
                                        address = saved.formattedFullAddress,
                                        city = saved.city,
                                        pincode = saved.pincode
                                    )
                                },
                                label = { Text("${saved.displayTag} • ${saved.pincode}") },
                                modifier = Modifier.testTag("checkout_saved_addr_${saved.id}")
                            )
                        }
                    }
                }

                val cleanPinNow = pincode.filter { it.isDigit() }
                val outOfPuneLive = (address.isNotBlank() || cleanPinNow.length == 6) &&
                    !PuneServiceability.isServiceableInPune(
                        address = address,
                        pincode = cleanPinNow
                    )

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Recipient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        addressError = null
                    },
                    label = { Text("Detailed Delivery Address (House/Flat, Area, Pune)") },
                    placeholder = { Text("e.g., Flat 402, Baner Road, Balewadi, Pune") },
                    leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                    isError = outOfPuneLive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_address_input")
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = {
                        landmark = it
                        addressError = null
                    },
                    label = { Text("Nearby Landmark (Gate / Society / Temple) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_landmark_input")
                )
                OutlinedTextField(
                    value = pincode,
                    onValueChange = { raw ->
                        pincode = raw.filter { it.isDigit() }.take(6)
                        addressError = null
                    },
                    label = { Text("6-Digit Pune PIN Code *") },
                    placeholder = { Text("411045") },
                    leadingIcon = { Icon(Icons.Filled.MarkunreadMailbox, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = (pincode.isNotEmpty() && pincode.length != 6) ||
                        (cleanPinNow.length == 6 && !PuneServiceability.isValidPunePincode(cleanPinNow)),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_pincode_input")
                )

                if (outOfPuneLive) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ChiliCrimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, ChiliCrimson.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_out_of_pune_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Location unavailable",
                                tint = ChiliCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = PuneServiceability.OUT_OF_PUNE_MESSAGE,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ChiliCrimson
                                )
                                Text(
                                    text = PuneServiceability.PUNE_ZONE_HINT,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    addressError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChiliCrimson
                        )
                    }
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Cooking / Allergen / Jain Instructions") },
                    modifier = Modifier.fillMaxWidth()
                )
                FilterChip(
                    selected = whatsappUpdates,
                    onClick = { whatsappUpdates = !whatsappUpdates },
                    label = { Text(if (whatsappUpdates) "WhatsApp Live Order Updates: ON" else "Enable WhatsApp Order Updates") }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delivery Slot (Peak Hours Priority)", style = MaterialTheme.typography.labelLarge)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val vipSlotLabel = "VIP Gold Peak (15-18m)"
                    val isVipSelected = slot == vipSlotLabel
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (goldMember) {
                                    slot = vipSlotLabel
                                } else {
                                    onEnableGold()
                                    slot = vipSlotLabel
                                }
                            }
                            .testTag("checkout_slot_vip_gold"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isVipSelected) BrassAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(
                            1.dp,
                            if (isVipSelected) BrassAmber else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (goldMember) "VIP Gold Peak Priority (15–18m)" else "Unlock VIP Gold Priority (15–18m)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassAmber
                                )
                                Text(
                                    text = "Skips peak-hour kitchen queue (RUSH KDS) + Priority Rider Dispatch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (goldMember) "GOLD FREE" else "UNLOCK",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = BrassAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Pre-Order 1:00 PM Lunch", "Pre-Order 8:00 PM Dinner", "Instant (25m Parity)")) { s ->
                            FilterChip(
                                selected = slot == s,
                                onClick = { slot = s },
                                label = { Text(s) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Payment Method & RBI Vault", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = { showLinkPaymentForm = !showLinkPaymentForm },
                        modifier = Modifier.testTag("toggle_link_payment_button")
                    ) {
                        Text(if (showLinkPaymentForm) "Hide Form" else "+ Link UPI / Card")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { method ->
                        FilterChip(
                            selected = payment == method,
                            onClick = { payment = method },
                            label = { Text(method.label) },
                            modifier = Modifier.testTag("checkout_pay_${method.name.lowercase()}")
                        )
                    }
                }

                // Saved 1-Tap Linked UPI / RBI-Tokenized Cards
                if (savedPaymentMethods.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedPaymentMethods.forEach { saved ->
                            val isChosen = selectedSavedPaymentId == saved.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChosen) HerbEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) HerbEmerald else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedSavedPaymentId = saved.id
                                        payment = when (saved.typeEnum) {
                                            SavedPaymentMethodType.UPI -> PaymentMethod.UPI
                                            SavedPaymentMethodType.TOKENIZED_CARD -> PaymentMethod.CARD
                                            SavedPaymentMethodType.COD -> PaymentMethod.COD
                                        }
                                    }
                                    .testTag("saved_payment_${saved.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = when (saved.typeEnum) {
                                                SavedPaymentMethodType.UPI -> Icons.Filled.AccountBalanceWallet
                                                SavedPaymentMethodType.TOKENIZED_CARD -> Icons.Filled.CreditCard
                                                SavedPaymentMethodType.COD -> Icons.Filled.Verified
                                            },
                                            contentDescription = null,
                                            tint = if (isChosen) HerbEmerald else CobaltDispatch,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = saved.displayTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = saved.displaySubtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeletePaymentMethod(saved) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Remove saved payment method",
                                            tint = ChiliCrimson,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline Payment Method Linking (At First Checkout — UPI / RBI-Tokenized Card / COD)
                if (showLinkPaymentForm && (payment == PaymentMethod.UPI || payment == PaymentMethod.CARD)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CobaltDispatch.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (payment == PaymentMethod.UPI) {
                                        "Link UPI ID (GPay / PhonePe / Paytm)"
                                    } else {
                                        "Save RBI-Tokenized Credit / Debit Card"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaltDispatch
                                )
                            }

                            if (payment == PaymentMethod.UPI) {
                                OutlinedTextField(
                                    value = linkUpiHandle,
                                    onValueChange = { linkUpiHandle = it.trim(); linkPaymentError = null },
                                    label = { Text("UPI ID (e.g., priya@okicici)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_link_upi_input")
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("@okicici", "@okhdfcbank", "@ybl", "@paytm")) { suffix ->
                                        FilterChip(
                                            selected = linkUpiHandle.endsWith(suffix),
                                            onClick = {
                                                val base = linkUpiHandle.substringBefore("@").ifBlank { "priya.pune" }
                                                linkUpiHandle = "$base$suffix"
                                                linkPaymentError = null
                                            },
                                            label = { Text(suffix, fontFamily = MonoFontFamily) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!RbiPaymentTokenizer.isValidUpiHandle(linkUpiHandle)) {
                                            linkPaymentError = "Enter a valid UPI ID such as name@okicici or mobile@ybl."
                                            return@OutlinedButton
                                        }
                                        val token = RbiPaymentTokenizer.generateUpiToken(currentUserId.ifBlank { "user" }, linkUpiHandle)
                                        val providerTag = when {
                                            linkUpiHandle.endsWith("@ybl") -> "PhonePe UPI"
                                            linkUpiHandle.endsWith("@paytm") -> "Paytm UPI"
                                            else -> "Google Pay UPI"
                                        }
                                        onSavePaymentMethod(
                                            SavedPaymentMethodType.UPI,
                                            token,
                                            "UPI",
                                            "",
                                            linkUpiHandle,
                                            "",
                                            providerTag,
                                            true
                                        )
                                        linkPaymentSuccess = "Linked $linkUpiHandle for 1-tap checkout!"
                                        linkUpiHandle = ""
                                        showLinkPaymentForm = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_save_upi_button")
                                ) {
                                    Text("Verify & Link UPI ID")
                                }
                            } else {
                                Text(
                                    text = "RBI Tokenization Compliant: Card numbers & CVV are NEVER stored on ApniRasoi servers — only an encrypted network token + last 4 digits are saved for 1-tap checkout.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = linkCardNumber,
                                    onValueChange = { linkCardNumber = it.filter { ch -> ch.isDigit() }.take(16); linkPaymentError = null },
                                    label = { Text("16-Digit Card Number (Tokenized Client-Side)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_link_card_number_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = linkCardExpiry,
                                        onValueChange = { linkCardExpiry = it.take(5); linkPaymentError = null },
                                        label = { Text("MM/YY") },
                                        placeholder = { Text("08/29") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = linkCardCvv,
                                        onValueChange = { linkCardCvv = it.filter { ch -> ch.isDigit() }.take(4); linkPaymentError = null },
                                        label = { Text("CVV (Not Stored)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = linkCardHolder,
                                    onValueChange = { linkCardHolder = it.take(40) },
                                    label = { Text("Card Nickname / Holder") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = {
                                        if (!RbiPaymentTokenizer.isValidLuhn(linkCardNumber)) {
                                            linkPaymentError = "Card number failed Luhn check. Enter a valid 16-digit card."
                                            return@OutlinedButton
                                        }
                                        if (!linkCardExpiry.matches(Regex("^(0[1-9]|1[0-2])/[0-9]{2}$"))) {
                                            linkPaymentError = "Enter expiry in MM/YY format (e.g., 08/29)."
                                            return@OutlinedButton
                                        }
                                        if (linkCardCvv.length < 3) {
                                            linkPaymentError = "Enter 3 or 4 digit CVV for gateway token issuance."
                                            return@OutlinedButton
                                        }
                                        val network = RbiPaymentTokenizer.detectCardNetwork(linkCardNumber)
                                        val last4 = linkCardNumber.takeLast(4)
                                        val token = RbiPaymentTokenizer.generateCardNetworkToken(
                                            userId = currentUserId.ifBlank { "user" },
                                            rawCardDigits = linkCardNumber,
                                            expiryLabel = linkCardExpiry
                                        )
                                        // Immediately discard raw card digits & CVV from memory (RBI compliance)
                                        linkCardNumber = ""
                                        linkCardCvv = ""
                                        onSavePaymentMethod(
                                            SavedPaymentMethodType.TOKENIZED_CARD,
                                            token,
                                            network,
                                            last4,
                                            "",
                                            linkCardExpiry,
                                            linkCardHolder.ifBlank { "$network Card" },
                                            true
                                        )
                                        linkPaymentSuccess = "RBI Network Token issued for $network •••• $last4!"
                                        showLinkPaymentForm = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_save_tokenized_card_button")
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tokenize & Save Card (RBI Safe)")
                                }
                            }

                            linkPaymentError?.let { err ->
                                Text(err, style = MaterialTheme.typography.labelSmall, color = ChiliCrimson)
                            }
                        }
                    }
                }

                linkPaymentSuccess?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = HerbEmerald, fontWeight = FontWeight.SemiBold)
                }

                // Device Fingerprinting & Promo-Code Abuse Guard
                if (activePromos.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Apply Honest Promo", style = MaterialTheme.typography.labelLarge)
                        if (deviceTrust != null) {
                            StatusPill(
                                text = if (devicePromoAbuseBlocked) "Promo Guard Active" else "Device Verified",
                                accent = if (devicePromoAbuseBlocked) ChiliCrimson else HerbEmerald
                            )
                        }
                    }
                    if (devicePromoAbuseBlocked) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ChiliCrimson.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = ChiliCrimson, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "First-order welcome promo already claimed on this device (${deviceTrust?.deviceLabel}). Multiple-account promo claims are restricted.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChiliCrimson
                                )
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(activePromos) { promo ->
                                val eligible = subtotal >= promo.minOrderCents
                                FilterChip(
                                    selected = selectedPromo?.id == promo.id,
                                    onClick = { selectedPromo = if (selectedPromo?.id == promo.id) null else promo },
                                    enabled = eligible,
                                    label = { Text("${promo.code} (-${promo.discountPercent}%)") }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Transparent Bill Ledger (USP #1)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BillLineRow("Menu Counter Subtotal (0% Markup)", formatCurrency(subtotal))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Platform Fee", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "₹17.58",
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "₹0",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonoFontFamily,
                                color = HerbEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    BillLineRow(
                        "Packaging (${selectedPackaging.shortLabel})",
                        if (packagingFee == 0L) "₹0 (Free)" else formatCurrency(packagingFee)
                    )
                    BillLineRow(
                        "Delivery Fee (${if (isMultiKitchenGroup) "${kitchenGroups.size} Kitchens Pooled" else "Direct"})",
                        "₹0 (Included)",
                        HerbEmerald
                    )
                    BillLineRow("GST & Taxes", "Included in Counter MRP")
                    if (selectedRiderTip > 0) {
                        BillLineRow("Rider Tip (100% Direct)", formatCurrency(selectedRiderTip.toLong()))
                    }
                    if (discount > 0L) {
                        BillLineRow("Promo (${validPromo?.code})", "-${formatCurrency(discount)}", HerbEmerald)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Payable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatCurrency(finalTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = MonoFontFamily,
                            color = EmberSaffron,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanPin = pincode.filter { it.isDigit() }
                    val puneValidationError = PuneServiceability.validateDeliveryLocation(
                        address = address,
                        pincode = cleanPin
                    )
                    when {
                        address.isBlank() -> addressError = "Enter your full delivery address."
                        landmark.isBlank() -> addressError = "Enter a nearby landmark so our partner finds you easily."
                        cleanPin.length != 6 -> addressError = "Enter a valid 6-digit Pune PIN code."
                        puneValidationError != null -> addressError = puneValidationError
                        else -> {
                            val noteWithWa = if (whatsappUpdates) {
                                listOf(instructions.trim(), "WhatsApp Updates ON").filter { it.isNotBlank() }.joinToString(" • ")
                            } else instructions.trim()
                            onConfirmOrder(
                                customerName,
                                address,
                                landmark,
                                cleanPin,
                                slot,
                                payment,
                                noteWithWa,
                                validPromo,
                                selectedPackaging,
                                selectedRiderTip
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_checkout_button")
            ) {
                Text("Pay ${formatCurrency(finalTotal)}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BillLineRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = MonoFontFamily,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun HumanGrievanceDialog(
    order: KitchenOrder,
    onDismiss: () -> Unit,
    onSubmit: (category: GrievanceCategory, description: String, requestedRefundCents: Int) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(GrievanceCategory.MISSING_ITEM) }
    var description by remember { mutableStateOf("") }
    val suggestedRefund = when (selectedCategory) {
        GrievanceCategory.VEG_NONVEG_MIXUP, GrievanceCategory.DEFECTIVE_FOOD -> order.totalCents.toInt()
        GrievanceCategory.MISSING_ITEM, GrievanceCategory.PORTION_PRICE_MISMATCH -> (order.totalCents * 40L / 100L).toInt().coerceAtLeast(4000)
        else -> (order.totalCents * 25L / 100L).toInt().coerceAtLeast(3000)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = EmberSaffron)
                    Spacer(Modifier.width(8.dp))
                    Text("Direct Human Desk", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "ZERO AI CHATBOT LOOPS • 15-MIN NCH-COMPLIANT SLA",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CobaltDispatch.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Order ${order.orderNumber} (${order.kitchenName}) routes straight to a named Human Resolution Specialist — avg response 90 seconds.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text("Select Issue Category", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GrievanceCategory.entries.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        val accent = if (cat == GrievanceCategory.VEG_NONVEG_MIXUP) ChiliCrimson else EmberSaffron
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCategory = cat }
                                .testTag("grievance_cat_${cat.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) accent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                if (cat.priorityHuman) {
                                    Text(
                                        "INSTANT REFUND",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe what went wrong (optional)") },
                    placeholder = { Text("e.g., Missing curd cup / portion weighed 340g instead of 450g") },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HerbEmerald.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Eligible Instant Refund", style = MaterialTheme.typography.labelMedium)
                        Text(
                            formatCurrency(suggestedRefund.toLong()),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = MonoFontFamily,
                            color = HerbEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedCategory, description, suggestedRefund) },
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier.testTag("submit_human_grievance_button")
            ) {
                Text("Escalate to Human Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RateOrderDialog(
    order: KitchenOrder,
    onDismiss: () -> Unit,
    onSubmit: (foodStars: Int, riderStars: Int, note: String) -> Unit
) {
    var foodStars by remember { mutableIntStateOf(5) }
    var riderStars by remember { mutableIntStateOf(5) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate ${order.kitchenName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Food Quality & Portion Accuracy", style = MaterialTheme.typography.labelLarge)
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { foodStars = star }) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "$star stars food",
                                tint = if (star <= foodStars) BrassAmber else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                Text("Delivery Partner (Traffic delays never penalize riders)", style = MaterialTheme.typography.labelLarge)
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { riderStars = star }) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "$star stars rider",
                                tint = if (star <= riderStars) BrassAmber else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Review Note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(foodStars, riderStars, note) },
                modifier = Modifier.testTag("submit_review_button")
            ) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
