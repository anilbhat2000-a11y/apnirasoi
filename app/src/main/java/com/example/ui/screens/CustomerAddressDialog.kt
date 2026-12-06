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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MarkunreadMailbox
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AddressLabelType
import com.example.data.CustomerDeliveryAddress
import com.example.data.PuneServiceability
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

@Composable
fun SavedDeliveryAddressDialog(
    savedAddresses: List<CustomerDeliveryAddress>,
    activeAddressId: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSelectAddress: (CustomerDeliveryAddress) -> Unit,
    onDeleteAddress: (CustomerDeliveryAddress) -> Unit,
    onSaveAddress: (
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
    ) -> Unit
) {
    var showForm by remember(savedAddresses.isEmpty()) { mutableStateOf(savedAddresses.isEmpty()) }
    var editingAddress by remember { mutableStateOf<CustomerDeliveryAddress?>(null) }

    var labelType by remember { mutableStateOf(AddressLabelType.HOME) }
    var customLabel by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("Riya Deshmukh") }
    var contactPhone by remember { mutableStateOf("+91 98260 11223") }
    var houseFlatFloor by remember { mutableStateOf("") }
    var streetArea by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Pune") }
    var state by remember { mutableStateOf("Maharashtra") }
    var pincode by remember { mutableStateOf("") }
    var deliveryInstructions by remember { mutableStateOf("") }
    var defaultSelected by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun openNewAddressForm() {
        editingAddress = null
        labelType = AddressLabelType.HOME
        customLabel = ""
        recipientName = savedAddresses.firstOrNull()?.recipientName?.ifBlank { "Riya Deshmukh" } ?: "Riya Deshmukh"
        contactPhone = savedAddresses.firstOrNull()?.contactPhone?.ifBlank { "+91 98260 11223" } ?: "+91 98260 11223"
        houseFlatFloor = ""
        streetArea = ""
        landmark = ""
        city = "Pune"
        state = "Maharashtra"
        pincode = ""
        deliveryInstructions = ""
        defaultSelected = true
        validationError = null
        showForm = true
    }

    fun openEditAddressForm(addr: CustomerDeliveryAddress) {
        editingAddress = addr
        labelType = addr.labelEnum
        customLabel = addr.customLabel
        recipientName = addr.recipientName
        contactPhone = addr.contactPhone
        houseFlatFloor = addr.houseFlatFloor
        streetArea = addr.streetArea
        landmark = addr.landmark
        city = addr.city
        state = addr.state
        pincode = addr.pincode
        deliveryInstructions = addr.deliveryInstructions
        defaultSelected = addr.defaultSelected
        validationError = null
        showForm = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showForm && savedAddresses.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            showForm = false
                            validationError = null
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back to saved addresses")
                    }
                } else {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmberSaffron)
                }
                Column {
                    Text(
                        text = when {
                            !showForm -> "Saved Delivery Addresses"
                            editingAddress != null -> "Edit Delivery Address"
                            else -> "Add Detailed Address"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "HOUSE/FLAT • STREET • LANDMARK • 6-DIGIT PINCODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = HerbEmerald
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!showForm) {
                    Text(
                        text = "Tap any saved address to deliver there, or add a new detailed address with landmark & PIN code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = { openNewAddressForm() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_new_address_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add New Detailed Address")
                    }

                    savedAddresses.forEach { addr ->
                        val isSelected = addr.id == activeAddressId || (activeAddressId == null && addr.defaultSelected)
                        SavedAddressCard(
                            address = addr,
                            isSelected = isSelected,
                            onSelect = { onSelectAddress(addr) },
                            onEdit = { openEditAddressForm(addr) },
                            onDelete = { onDeleteAddress(addr) }
                        )
                    }
                } else {
                    GpsReverseGeocodePinCard(
                        onLocationResolved = { loc ->
                            streetArea = loc.streetArea
                            city = loc.city
                            state = loc.state
                            pincode = loc.pincode
                            if (landmark.isBlank() && loc.landmarkHint.isNotBlank()) {
                                landmark = loc.landmarkHint
                            }
                            validationError = null
                        }
                    )

                    // Address Label Selector Chips
                    Text(
                        text = "Save Address As",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AddressLabelType.entries) { type ->
                            FilterChip(
                                selected = labelType == type,
                                onClick = { labelType = type },
                                label = { Text(type.label) },
                                leadingIcon = {
                                    val icon = when (type) {
                                        AddressLabelType.HOME -> Icons.Filled.Home
                                        AddressLabelType.WORK -> Icons.Filled.Work
                                        else -> Icons.Filled.Place
                                    }
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("address_label_${type.name.lowercase()}")
                            )
                        }
                    }

                    if (labelType == AddressLabelType.OTHER) {
                        OutlinedTextField(
                            value = customLabel,
                            onValueChange = { customLabel = it.take(40) },
                            label = { Text("Custom Tag (e.g., Sister's Flat / Hostel)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("address_custom_label_input")
                        )
                    }

                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = {
                            recipientName = it.take(80)
                            validationError = null
                        },
                        label = { Text("Recipient Full Name *") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_recipient_input")
                    )

                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it.take(20) },
                        label = { Text("Delivery Contact Number") },
                        placeholder = { Text("+91 98260 11223") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_phone_input")
                    )

                    HorizontalDivider()

                    OutlinedTextField(
                        value = houseFlatFloor,
                        onValueChange = {
                            houseFlatFloor = it.take(120)
                            validationError = null
                        },
                        label = { Text("House / Flat No., Floor & Building / Society *") },
                        placeholder = { Text("e.g., Flat 402, Tower B, Maple Heights") },
                        leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_house_flat_input")
                    )

                    OutlinedTextField(
                        value = streetArea,
                        onValueChange = {
                            streetArea = it.take(140)
                            validationError = null
                        },
                        label = { Text("Street, Road, Colony / Locality *") },
                        placeholder = { Text("e.g., Baner Road, Balewadi / Kothrud") },
                        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_street_area_input")
                    )

                    OutlinedTextField(
                        value = landmark,
                        onValueChange = {
                            landmark = it.take(100)
                            validationError = null
                        },
                        label = { Text("Nearby Landmark *") },
                        placeholder = { Text("e.g., Opposite Balewadi High Street Gate 2 / Near FC Road") },
                        leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null, tint = EmberSaffron) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_landmark_input")
                    )

                    val livePinDigits = pincode.filter { it.isDigit() }
                    val isLiveOutOfPune = (city.isNotBlank() || livePinDigits.length == 6) &&
                        !PuneServiceability.isServiceableInPune(
                            address = "$houseFlatFloor, $streetArea",
                            city = city,
                            pincode = livePinDigits
                        )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = {
                                city = it.take(60)
                                validationError = null
                            },
                            label = { Text("City (Pune Only) *") },
                            leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
                            isError = city.isNotBlank() && isLiveOutOfPune,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("address_city_input")
                        )

                        OutlinedTextField(
                            value = pincode,
                            onValueChange = { raw ->
                                pincode = raw.filter { it.isDigit() }.take(6)
                                validationError = null
                            },
                            label = { Text("Pune PIN *") },
                            placeholder = { Text("411045") },
                            leadingIcon = { Icon(Icons.Filled.MarkunreadMailbox, contentDescription = null) },
                            supportingText = {
                                Text(
                                    text = "${pincode.length}/6 digits",
                                    fontFamily = MonoFontFamily,
                                    color = when {
                                        livePinDigits.length == 6 && PuneServiceability.isValidPunePincode(livePinDigits) -> HerbEmerald
                                        livePinDigits.length == 6 -> ChiliCrimson
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            },
                            isError = (pincode.isNotEmpty() && pincode.length != 6) ||
                                (livePinDigits.length == 6 && !PuneServiceability.isValidPunePincode(livePinDigits)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("address_pincode_input")
                        )
                    }

                    if (isLiveOutOfPune) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ChiliCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.2.dp, ChiliCrimson.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("address_out_of_pune_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Outside Pune service zone",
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
                    }

                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it.take(60) },
                        label = { Text("State") },
                        placeholder = { Text("e.g., Maharashtra") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_state_input")
                    )

                    OutlinedTextField(
                        value = deliveryInstructions,
                        onValueChange = { deliveryInstructions = it.take(160) },
                        label = { Text("Doorstep Instructions (Optional)") },
                        placeholder = { Text("e.g., Ring bell once, leave steel tiffin at security gate") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_instructions_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set as Default Delivery Address",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Auto-selected for future Pune orders & tiffin deliveries",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = defaultSelected,
                            onCheckedChange = { defaultSelected = it },
                            modifier = Modifier.testTag("address_default_switch")
                        )
                    }

                    validationError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ChiliCrimson.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelMedium,
                                color = ChiliCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (showForm) {
                Button(
                    onClick = {
                        val cleanPin = pincode.filter { it.isDigit() }
                        val puneValidationError = PuneServiceability.validateDeliveryLocation(
                            address = "$houseFlatFloor, $streetArea",
                            city = city,
                            pincode = cleanPin
                        )
                        when {
                            recipientName.isBlank() -> validationError = "Please enter the recipient's full name."
                            houseFlatFloor.isBlank() -> validationError = "Please enter house / flat no., floor & building."
                            streetArea.isBlank() -> validationError = "Please enter street, colony or locality."
                            landmark.isBlank() -> validationError = "Please add a nearby landmark for easy delivery."
                            city.isBlank() -> validationError = "Please enter your city."
                            cleanPin.length != 6 -> validationError = "Please enter a valid 6-digit Pune PIN code."
                            puneValidationError != null -> validationError = puneValidationError
                            else -> {
                                onSaveAddress(
                                    editingAddress?.id,
                                    labelType,
                                    customLabel,
                                    recipientName,
                                    contactPhone,
                                    houseFlatFloor,
                                    streetArea,
                                    landmark,
                                    city,
                                    state,
                                    cleanPin,
                                    deliveryInstructions,
                                    defaultSelected
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                    modifier = Modifier.testTag("save_detailed_address_button")
                ) {
                    Text(if (editingAddress != null) "Update Address" else "Save Delivery Address")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            if (showForm) {
                TextButton(
                    onClick = {
                        if (savedAddresses.isNotEmpty()) {
                            showForm = false
                            validationError = null
                        } else {
                            onDismiss()
                        }
                    }
                ) {
                    Text(if (savedAddresses.isNotEmpty()) "Back" else "Cancel")
                }
            }
        }
    )
}

@Composable
private fun SavedAddressCard(
    address: CustomerDeliveryAddress,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isPuneServiceable = PuneServiceability.isSavedAddressServiceable(address)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("saved_address_card_${address.id}"),
        shape = MaterialTheme.shapes.medium,
        color = when {
            !isPuneServiceable -> ChiliCrimson.copy(alpha = 0.06f)
            isSelected -> EmberSaffron.copy(alpha = 0.11f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected || !isPuneServiceable) 1.5.dp else 1.dp,
            color = when {
                !isPuneServiceable -> ChiliCrimson.copy(alpha = 0.55f)
                isSelected -> EmberSaffron
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = when (address.labelEnum) {
                            AddressLabelType.HOME -> Icons.Filled.Home
                            AddressLabelType.WORK -> Icons.Filled.Work
                            else -> Icons.Filled.Place
                        },
                        contentDescription = null,
                        tint = if (isPuneServiceable) EmberSaffron else ChiliCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = address.displayTag,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isPuneServiceable) {
                        StatusPill(text = "OUTSIDE PUNE", accent = ChiliCrimson)
                    } else if (isSelected) {
                        StatusPill(text = "DELIVER HERE", accent = HerbEmerald)
                    }
                }
                StatusPill(
                    text = "PIN ${address.pincode}",
                    accent = if (isPuneServiceable) CobaltDispatch else ChiliCrimson
                )
            }

            if (!isPuneServiceable) {
                Text(
                    text = PuneServiceability.OUT_OF_PUNE_MESSAGE,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ChiliCrimson
                )
            }

            Text(
                text = buildString {
                    append(address.recipientName)
                    if (address.contactPhone.isNotBlank()) append(" • ${address.contactPhone}")
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = address.formattedFullAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = EmberSaffron.copy(alpha = 0.10f)
            ) {
                Text(
                    text = "Landmark: ${address.landmark}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberSaffron,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (address.deliveryInstructions.isNotBlank()) {
                Text(
                    text = "Note: ${address.deliveryInstructions}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSelected && isPuneServiceable) {
                    TextButton(
                        onClick = onSelect,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Use This")
                    }
                }
                TextButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("edit_address_${address.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_address_${address.id}")
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete saved address",
                        tint = ChiliCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
