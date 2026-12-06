package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CartEntry
import com.example.data.DailyMenuItem
import com.example.data.DiningReservation
import com.example.data.KitchenPartner
import com.example.data.ReservationStatus
import com.example.data.SpiceLevel
import com.example.delivery.HyperlocalMarketplaceEngine
import com.example.delivery.QuickCommerceItem
import com.example.ui.components.DietaryBadge
import com.example.ui.components.FramedDishPhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

private data class DishAddonOption(
    val id: String,
    val label: String,
    val extraCents: Int
)

private val defaultDishAddons = listOf(
    DishAddonOption("ghee_phulka", "2x Desi Ghee Phulka", 2500),
    DishAddonOption("masala_chaas", "Chilled Masala Chaas", 3500),
    DishAddonOption("boondi_raita", "Fresh Boondi Raita", 3000),
    DishAddonOption("dal_cup", "Extra Dal Tadka Bowl", 4000)
)

@Composable
fun DishCustomizationDialog(
    dish: DailyMenuItem,
    onDismiss: () -> Unit,
    onConfirmAdd: (customizationSummary: String, extraCents: Int) -> Unit
) {
    var selectedSpice by remember(dish.id) { mutableStateOf(dish.spiceEnum) }
    var jainNoOnionGarlic by remember(dish.id) { mutableStateOf(false) }
    var lowOilRequested by remember(dish.id) { mutableStateOf(true) }
    val selectedAddonIds = remember(dish.id) { mutableStateListOf<String>() }
    var chefNote by remember(dish.id) { mutableStateOf("") }

    val extraCents = defaultDishAddons
        .filter { it.id in selectedAddonIds }
        .sumOf { it.extraCents }
    val finalPrice = dish.effectivePriceCents + extraCents

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, BrassAmber.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dish_customization_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = EmberSaffron)
                        Column {
                            Text(
                                text = "Customize Dish",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = dish.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close customization")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Spice Level",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SpiceLevel.entries) { level ->
                        FilterChip(
                            selected = selectedSpice == level,
                            onClick = { selectedSpice = level },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("custom_spice_${level.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "Homestyle Add-ons",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    defaultDishAddons.forEach { addon ->
                        val checked = addon.id in selectedAddonIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) EmberSaffron.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (checked) EmberSaffron else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedAddonIds.remove(addon.id)
                                    else selectedAddonIds.add(addon.id)
                                }
                                .testTag("custom_addon_${addon.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked && !checked) selectedAddonIds.add(addon.id)
                                            else if (!isChecked) selectedAddonIds.remove(addon.id)
                                        }
                                    )
                                    Text(addon.label, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = "+${formatCurrency(addon.extraCents.toLong())}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EmberSaffron
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HerbEmerald.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("No Onion / No Garlic (Jain Prep)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Switch(checked = jainNoOnionGarlic, onCheckedChange = { jainNoOnionGarlic = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Less Oil / Heart-Friendly Tadka", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Switch(checked = lowOilRequested, onCheckedChange = { lowOilRequested = it })
                        }
                    }
                }

                OutlinedTextField(
                    value = chefNote,
                    onValueChange = { chefNote = it.take(80) },
                    label = { Text("Note for Home Chef (optional)") },
                    placeholder = { Text("e.g., Pack dal separately, extra lemon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val parts = buildList {
                            add("Spice: ${selectedSpice.label}")
                            if (jainNoOnionGarlic) add("No Onion/Garlic")
                            if (lowOilRequested) add("Low Oil")
                            val addonNames = defaultDishAddons.filter { it.id in selectedAddonIds }.map { it.label }
                            if (addonNames.isNotEmpty()) add("Add-ons: ${addonNames.joinToString(", ")}")
                            if (chefNote.isNotBlank()) add(chefNote.trim())
                        }
                        onConfirmAdd(parts.joinToString(" • "), extraCents)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_customized_dish_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Add to Cart • ${formatCurrency(finalPrice)}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun RasoiMartQuickCommerceSection(
    fallbackKitchen: KitchenPartner?,
    cart: Map<String, CartEntry>,
    onAddMartItem: (DailyMenuItem) -> Unit,
    onDecrementCart: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rasoimart_quick_commerce_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CobaltDispatch.copy(alpha = 0.12f),
            border = BorderStroke(1.2.dp, CobaltDispatch.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltDispatch,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "RasoiMart 15-Minute Delivery",
                        tint = Color.White,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RasoiMart Pune • 15-Min Dark Store",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CobaltDispatch
                    )
                    Text(
                        text = "Add A2 Gir Ghee, fresh malai paneer & heirloom masalas right into your meal cart — ₹0 extra delivery fee!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        HyperlocalMarketplaceEngine.rasoiMartEssentials.forEach { martItem ->
            val menuItem = remember(martItem.id, fallbackKitchen?.id) {
                HyperlocalMarketplaceEngine.toCartMenuItem(martItem, fallbackKitchen)
            }
            val qty = cart[menuItem.id]?.quantity ?: 0
            RasoiMartItemCard(
                item = martItem,
                menuItem = menuItem,
                qtyInCart = qty,
                onAdd = { onAddMartItem(menuItem) },
                onDecrement = { onDecrementCart(menuItem.id) }
            )
        }
    }
}

@Composable
private fun RasoiMartItemCard(
    item: QuickCommerceItem,
    menuItem: DailyMenuItem,
    qtyInCart: Int,
    onAdd: () -> Unit,
    onDecrement: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (qtyInCart > 0) 1.5.dp else 1.dp,
            color = if (qtyInCart > 0) CobaltDispatch else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rasoimart_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FramedDishPhoto(
                dish = menuItem,
                modifier = Modifier.size(76.dp),
                shape = RoundedCornerShape(12.dp),
                borderColor = CobaltDispatch.copy(alpha = 0.55f),
                borderWidth = 1.2.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DietaryBadge(item.dietaryTag)
                    StatusPill(text = "⚡ ${item.deliveryMinutes} MIN", accent = CobaltDispatch)
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.weightLabel} • ${item.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatCurrency(item.priceCents.toLong()),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    if (qtyInCart == 0) {
                        Button(
                            onClick = onAdd,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_mart_${item.id}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CobaltDispatch.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CobaltDispatch)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onDecrement) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = CobaltDispatch)
                                }
                                Text(
                                    text = "$qtyInCart",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaltDispatch
                                )
                                IconButton(onClick = onAdd) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity", tint = CobaltDispatch)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChefsTableReservationsSection(
    kitchens: List<KitchenPartner>,
    reservations: List<DiningReservation>,
    defaultGuestName: String,
    isBusy: Boolean,
    onBookReservation: (
        kitchen: KitchenPartner,
        guestName: String,
        guestCount: Int,
        reservationDate: String,
        timeSlot: String,
        specialRequest: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onCancelReservation: (DiningReservation) -> Unit
) {
    var selectedKitchenId by remember(kitchens) { mutableStateOf(kitchens.firstOrNull()?.id.orEmpty()) }
    var guestName by remember(defaultGuestName) { mutableStateOf(defaultGuestName.ifBlank { "Pune Guest" }) }
    var guestCount by remember { mutableIntStateOf(2) }
    val dateOptions = listOf("Today", "Tomorrow", "This Saturday", "This Sunday")
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    val slotOptions = listOf("1:00 PM Lunch", "7:30 PM Dinner", "8:30 PM Chef's Table")
    var selectedSlot by remember { mutableStateOf(slotOptions[1]) }
    var specialRequest by remember { mutableStateOf("") }

    val selectedKitchen = kitchens.firstOrNull { it.id == selectedKitchenId } ?: kitchens.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chefs_table_reservations_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, BrassAmber.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.EventSeat, contentDescription = null, tint = EmberSaffron)
                    Column {
                        Text(
                            text = "Book a Chef's Table in Pune",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Reserve an intimate home-dining tasting table with FSSAI-verified Pune kitchens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (kitchens.isEmpty()) {
                    Text(
                        text = "No approved Pune kitchens available for dining reservations yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text("Choose Host Kitchen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(kitchens, key = { it.id }) { kitchen ->
                            FilterChip(
                                selected = selectedKitchen?.id == kitchen.id,
                                onClick = { selectedKitchenId = kitchen.id },
                                label = { Text(kitchen.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it.take(60) },
                        label = { Text("Guest Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.People, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(18.dp))
                            Text("Party Size", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 4, 6, 8).forEach { count ->
                                FilterChip(
                                    selected = guestCount == count,
                                    onClick = { guestCount = count },
                                    label = { Text("$count") }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(16.dp))
                        Text("Date", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(dateOptions) { dateOpt ->
                            FilterChip(
                                selected = selectedDate == dateOpt,
                                onClick = { selectedDate = dateOpt },
                                label = { Text(dateOpt) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(16.dp))
                        Text("Seating Slot", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(slotOptions) { slotOpt ->
                            FilterChip(
                                selected = selectedSlot == slotOpt,
                                onClick = { selectedSlot = slotOpt },
                                label = { Text(slotOpt) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = specialRequest,
                        onValueChange = { specialRequest = it.take(140) },
                        label = { Text("Dietary or Celebration Note (optional)") },
                        placeholder = { Text("e.g., Pure Jain thali, anniversary dessert") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            selectedKitchen?.let { host ->
                                onBookReservation(
                                    host,
                                    guestName,
                                    guestCount,
                                    selectedDate,
                                    selectedSlot,
                                    specialRequest
                                ) {
                                    specialRequest = ""
                                }
                            }
                        },
                        enabled = !isBusy && selectedKitchen != null && guestName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("book_dining_reservation_button")
                    ) {
                        Icon(Icons.Filled.EventSeat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reserve Table for $guestCount", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (reservations.isNotEmpty()) {
            Text(
                text = "Your Dining Reservations (${reservations.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            reservations.forEach { res ->
                val accent = when (res.statusEnum) {
                    ReservationStatus.CONFIRMED -> HerbEmerald
                    ReservationStatus.SEATED -> CobaltDispatch
                    ReservationStatus.CANCELLED -> ChiliCrimson
                    ReservationStatus.REQUESTED -> BrassAmber
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reservation_card_${res.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = res.kitchenName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(text = res.statusEnum.label, accent = accent)
                        }
                        Text(
                            text = "${res.guestName} • ${res.guestCount} guests • ${res.reservationDate}, ${res.timeSlot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (res.specialRequest.isNotBlank()) {
                            Text(
                                text = "Note: ${res.specialRequest}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmberSaffron
                            )
                        }
                        if (res.statusEnum == ReservationStatus.REQUESTED || res.statusEnum == ReservationStatus.CONFIRMED) {
                            OutlinedButton(
                                onClick = { onCancelReservation(res) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Cancel Reservation", style = MaterialTheme.typography.labelSmall, color = ChiliCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
