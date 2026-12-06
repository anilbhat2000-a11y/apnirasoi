package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AddressLabelType
import com.example.data.DeviceFingerprintRecord
import com.example.data.PuneServiceability
import com.example.data.UserAccountProfile
import com.example.maps.OrderGeoTracker
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

data class ReverseGeocodedLocation(
    val streetArea: String,
    val city: String,
    val state: String,
    val pincode: String,
    val landmarkHint: String,
    val latLng: LatLng
)

/**
 * Reverse geocodes coordinates using Android Geocoder on Dispatchers.IO,
 * falling back cleanly to the nearest Pune locality when offline or in headless emulators.
 */
@Suppress("DEPRECATION")
suspend fun reverseGeocodeCoordinates(
    context: Context,
    latLng: LatLng
): ReverseGeocodedLocation = withContext(Dispatchers.IO) {
    val geocoded = runCatching {
        if (!Geocoder.isPresent()) return@runCatching null
        val geocoder = Geocoder(context, Locale.getDefault())
        val results = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
        results?.firstOrNull()
    }.getOrNull()

    if (geocoded != null) {
        val streetParts = listOfNotNull(
            geocoded.featureName?.takeIf { !it.matches(Regex("^\\d+$")) },
            geocoded.thoroughfare,
            geocoded.subLocality
        ).distinct().joinToString(", ").ifBlank { "Baner High Street Road" }
        val city = geocoded.locality?.ifBlank { "Pune" } ?: "Pune"
        val state = geocoded.adminArea?.ifBlank { "Maharashtra" } ?: "Maharashtra"
        val postal = geocoded.postalCode?.filter { it.isDigit() }?.take(6).orEmpty()
        val resolvedPin = if (postal.length == 6) postal else "411045"
        ReverseGeocodedLocation(
            streetArea = streetParts.take(120),
            city = city.take(40),
            state = state.take(40),
            pincode = resolvedPin,
            landmarkHint = geocoded.subLocality?.let { "Near $it" } ?: "",
            latLng = latLng
        )
    } else {
        // Nearest Pune hub fallback when device geocoder service is unavailable
        val zoneFallback = when {
            latLng.latitude > 18.56 && latLng.longitude < 73.81 -> Triple("Baner Road, Balewadi", "411045", "Near Balewadi High Street")
            latLng.longitude > 73.90 && latLng.latitude > 18.54 -> Triple("Viman Nagar, Symbiosis Road", "411014", "Near Phoenix Marketcity")
            latLng.longitude > 73.91 && latLng.latitude <= 18.52 -> Triple("Magarpatta Main Road, Hadapsar", "411028", "Near Seasons Mall")
            latLng.longitude < 73.83 && latLng.latitude <= 18.52 -> Triple("Paud Road, Kothrud", "411038", "Near Karve Statue")
            else -> Triple("North Main Road, Koregaon Park", "411001", "Near Lane 6 Koregaon Park")
        }
        ReverseGeocodedLocation(
            streetArea = zoneFallback.first,
            city = "Pune",
            state = "Maharashtra",
            pincode = zoneFallback.second,
            landmarkHint = zoneFallback.third,
            latLng = latLng
        )
    }
}

/**
 * Reusable GPS permission + interactive Google Map pin + Reverse Geocoding component
 * used in both Customer Post-Signup Onboarding and Saved Delivery Address Editor.
 */
@SuppressLint("MissingPermission")
@Composable
fun GpsReverseGeocodePinCard(
    onLocationResolved: (ReverseGeocodedLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultPune = remember { LatLng(18.5590, 73.7868) } // Baner / Balewadi, Pune
    var pinnedLatLng by remember { mutableStateOf(defaultPune) }
    var isLocating by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Tap Detect GPS or tap anywhere on the map to pin & reverse-geocode.") }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultPune, 14.5f)
    }
    val markerState = remember(pinnedLatLng) { MarkerState(position = pinnedLatLng) }

    fun resolvePin(target: LatLng, sourceLabel: String) {
        pinnedLatLng = target
        scope.launch {
            isLocating = true
            runCatching {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(target, 15.5f))
            }
            val geocoded = reverseGeocodeCoordinates(context, target)
            statusText = "$sourceLabel • ${geocoded.streetArea}, ${geocoded.city} ${geocoded.pincode}"
            onLocationResolved(geocoded)
            isLocating = false
        }
    }

    fun fetchCurrentGps() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        scope.launch {
            isLocating = true
            statusText = "Fetching live GPS coordinates..."
            val client = LocationServices.getFusedLocationProviderClient(context)
            val loc = runCatching {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
                    ?: client.lastLocation.await()
            }.getOrNull()

            if (loc != null) {
                resolvePin(LatLng(loc.latitude, loc.longitude), "GPS Pin Resolved")
            } else {
                resolvePin(defaultPune, "Pune Map Pin Ready")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentGps()
        } else {
            statusText = "GPS permission denied — tap anywhere on the Pune map below to pin manually."
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CobaltDispatch.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GPS Pin & Reverse Geocoding",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CobaltDispatch
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            fetchCurrentGps()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isLocating,
                    modifier = Modifier.testTag("gps_detect_location_button")
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Detect GPS", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }

            val isMapsKeyConfigured = remember { OrderGeoTracker.isGoogleMapsSdkKeyConfigured() }
            if (isMapsKeyConfigured) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            compassEnabled = false,
                            myLocationButtonEnabled = false
                        ),
                        onMapClick = { tapped ->
                            resolvePin(tapped, "Map Pin Updated")
                        }
                    ) {
                        Marker(
                            state = markerState,
                            title = "Delivery Pin",
                            snippet = "${String.format(Locale.US, "%.4f", pinnedLatLng.latitude)}, ${String.format(Locale.US, "%.4f", pinnedLatLng.longitude)}"
                        )
                    }
                }
            } else {
                val quickZones = remember {
                    listOf(
                        "Baner" to LatLng(18.5590, 73.7868),
                        "Kothrud" to LatLng(18.5074, 73.8077),
                        "Koregaon Park" to LatLng(18.5362, 73.8940),
                        "Wakad" to LatLng(18.5987, 73.7688),
                        "Viman Nagar" to LatLng(18.5679, 73.9143)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = CobaltDispatch,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Pinned: ${String.format(Locale.US, "%.4f", pinnedLatLng.latitude)}, ${String.format(Locale.US, "%.4f", pinnedLatLng.longitude)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickZones) { (zoneName, coords) ->
                                FilterChip(
                                    selected = kotlin.math.abs(pinnedLatLng.latitude - coords.latitude) < 0.005 &&
                                        kotlin.math.abs(pinnedLatLng.longitude - coords.longitude) < 0.005,
                                    onClick = { resolvePin(coords, "Pinned $zoneName") },
                                    label = { Text(zoneName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2-Step Post-Auth Customer Registration Dialog:
 * Step 1: Basic Profile Setup (Full Name + optional Email for GST invoices & recovery)
 * Step 2: Geolocation & Address Tagging (GPS Pin + Reverse Geocoding + Flat/Floor/Landmark + Home/Work/Other)
 */
@Composable
fun CustomerOnboardingFlowDialog(
    userProfile: UserAccountProfile?,
    deviceTrust: DeviceFingerprintRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveProfile: (fullName: String, email: String, phoneNumber: String, onDone: () -> Unit) -> Unit,
    onSaveInitialAddress: (
        labelType: AddressLabelType,
        customLabel: String,
        recipientName: String,
        contactPhone: String,
        houseFlatFloor: String,
        streetArea: String,
        landmark: String,
        city: String,
        state: String,
        pincode: String
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var fullName by remember(userProfile?.displayName) {
        val existing = userProfile?.displayName.orEmpty()
        mutableStateOf(if (existing == "ApniRasoi User") "" else existing)
    }
    var email by remember(userProfile?.email) { mutableStateOf(userProfile?.email.orEmpty()) }
    var phone by remember(userProfile?.phoneNumber) { mutableStateOf(userProfile?.phoneNumber.orEmpty()) }

    // Step 2 address state
    var labelType by remember { mutableStateOf(AddressLabelType.HOME) }
    var customLabel by remember { mutableStateOf("") }
    var houseFlatFloor by remember { mutableStateOf("") }
    var streetArea by remember { mutableStateOf("Baner Road, Balewadi") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Pune") }
    var stateName by remember { mutableStateOf("Maharashtra") }
    var pincode by remember { mutableStateOf("411045") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (step == 1) "Step 1 of 2 • Basic Profile Setup" else "Step 2 of 2 • Pin Delivery Address",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (step == 1) {
                        "AUTO-PROVISIONED ACCOUNT • INVOICES & RECOVERY"
                    } else {
                        "GPS REVERSE GEOCODING • HOME / WORK / OTHER"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step == 1) {
                    Text(
                        text = "Your ApniRasoi profile was created automatically. Confirm your Full Name and optional Email Address for GST order invoices and account recovery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; validationError = null },
                        label = { Text("Full Name *") },
                        placeholder = { Text("e.g., Priya Sharma") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_setup_name_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; validationError = null },
                        label = { Text("Email Address (Optional — for GST Invoices)") },
                        placeholder = { Text("priya.sharma@example.com") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_setup_email_input")
                    )

                    if (phone.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HerbEmerald.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "OTP Verified Mobile: $phone",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    color = HerbEmerald
                                )
                            }
                        }
                    }

                    if (deviceTrust != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CobaltDispatch.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(16.dp))
                                Column {
                                    Text(
                                        text = if (deviceTrust.promoClaimed) {
                                            "Device Verified • Welcome offer already claimed on this device"
                                        } else {
                                            "Device Verified • Eligible for 1st-Order Welcome Offer"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CobaltDispatch
                                    )
                                    Text(
                                        text = "${deviceTrust.deviceLabel} • ${deviceTrust.networkTag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    GpsReverseGeocodePinCard(
                        onLocationResolved = { loc ->
                            streetArea = loc.streetArea
                            city = loc.city
                            stateName = loc.state
                            pincode = loc.pincode
                            if (landmark.isBlank() && loc.landmarkHint.isNotBlank()) {
                                landmark = loc.landmarkHint
                            }
                            validationError = null
                        }
                    )

                    Text("Tag Address As", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(AddressLabelType.HOME, AddressLabelType.WORK, AddressLabelType.OTHER)) { type ->
                            FilterChip(
                                selected = labelType == type,
                                onClick = { labelType = type },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (type) {
                                            AddressLabelType.HOME -> Icons.Filled.Home
                                            AddressLabelType.WORK -> Icons.Filled.Work
                                            else -> Icons.Filled.Place
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(type.label) },
                                modifier = Modifier.testTag("onboarding_addr_label_${type.name.lowercase()}")
                            )
                        }
                    }

                    if (labelType == AddressLabelType.OTHER) {
                        OutlinedTextField(
                            value = customLabel,
                            onValueChange = { customLabel = it.take(32) },
                            label = { Text("Custom Label (e.g., Parents' Home)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = houseFlatFloor,
                        onValueChange = { houseFlatFloor = it; validationError = null },
                        label = { Text("Flat / House No. & Floor *") },
                        placeholder = { Text("Flat 402, 4th Floor, Lotus Residency") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_flat_input")
                    )

                    OutlinedTextField(
                        value = streetArea,
                        onValueChange = { streetArea = it; validationError = null },
                        label = { Text("Street / Area (Auto-filled from GPS) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it; validationError = null },
                        label = { Text("Nearby Landmark *") },
                        placeholder = { Text("Opposite Balewadi High Street Gate 2") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_landmark_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pincode,
                            onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6); validationError = null },
                            label = { Text("Pune PIN *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChiliCrimson,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = {
                        if (fullName.trim().length < 2) {
                            validationError = "Please enter your Full Name."
                            return@Button
                        }
                        val cleanEmail = email.trim()
                        if (cleanEmail.isNotEmpty() && (!cleanEmail.contains("@") || !cleanEmail.contains("."))) {
                            validationError = "Please enter a valid email address or leave it blank."
                            return@Button
                        }
                        onSaveProfile(fullName.trim(), cleanEmail, phone.trim()) {
                            step = 2
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron, contentColor = Color.White),
                    modifier = Modifier.testTag("onboarding_save_profile_next")
                ) {
                    Text("Save & Pin Address")
                }
            } else {
                Button(
                    onClick = {
                        if (houseFlatFloor.trim().length < 2) {
                            validationError = "Enter your Flat / House No. & Floor."
                            return@Button
                        }
                        if (streetArea.trim().length < 3) {
                            validationError = "Enter or detect your street/area."
                            return@Button
                        }
                        if (landmark.trim().length < 2) {
                            validationError = "Add a landmark to help our rider reach faster."
                            return@Button
                        }
                        val puneErr = PuneServiceability.validateDeliveryLocation(
                            address = "$houseFlatFloor, $streetArea, $city",
                            pincode = pincode
                        )
                        if (puneErr != null) {
                            validationError = puneErr
                            return@Button
                        }
                        onSaveInitialAddress(
                            labelType,
                            customLabel.trim(),
                            fullName.trim().ifBlank { userProfile?.displayName.orEmpty().ifBlank { "Customer" } },
                            phone.trim().ifBlank { "+91 98260 11223" },
                            houseFlatFloor.trim(),
                            streetArea.trim(),
                            landmark.trim(),
                            city.trim().ifBlank { "Pune" },
                            stateName.trim().ifBlank { "Maharashtra" },
                            pincode
                        )
                        onDismiss()
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald, contentColor = Color.White),
                    modifier = Modifier.testTag("onboarding_save_address_finish")
                ) {
                    Text("Save Address & Start Ordering")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (step == 1) "Skip for Now" else "Do Later")
            }
        }
    )
}
