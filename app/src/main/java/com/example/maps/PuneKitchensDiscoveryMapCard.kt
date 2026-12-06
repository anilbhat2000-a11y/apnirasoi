package com.example.maps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.PuneMapInsightUiState
import com.example.data.KitchenPartner
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.abs

data class PuneZoneAnchor(
    val name: String,
    val pincode: String,
    val latLng: LatLng
)

private val puneZoneAnchors = listOf(
    PuneZoneAnchor("Koregaon Park", "411001", LatLng(18.5362, 73.8940)),
    PuneZoneAnchor("Baner & Balewadi", "411045", LatLng(18.5590, 73.7868)),
    PuneZoneAnchor("Kothrud", "411038", LatLng(18.5074, 73.8077)),
    PuneZoneAnchor("Viman Nagar", "411014", LatLng(18.5679, 73.9143)),
    PuneZoneAnchor("Aundh", "411007", LatLng(18.5580, 73.8075)),
    PuneZoneAnchor("Wakad & Hinjewadi", "411057", LatLng(18.5913, 73.7389)),
    PuneZoneAnchor("Hadapsar", "411028", LatLng(18.5089, 73.9260))
)

private data class MappedKitchenPin(
    val kitchen: KitchenPartner,
    val zoneName: String,
    val latLng: LatLng
)

private fun resolveKitchenPin(kitchen: KitchenPartner, index: Int): MappedKitchenPin {
    val haystack = "${kitchen.address} ${kitchen.city} ${kitchen.name}".lowercase()
    val matchedZone = puneZoneAnchors.firstOrNull { zone ->
        val token = zone.name.substringBefore(" &").lowercase()
        haystack.contains(token)
    } ?: puneZoneAnchors[index % puneZoneAnchors.size]

    val hash = abs((kitchen.id + kitchen.name).hashCode())
    val latJitter = ((hash % 7) - 3) * 0.0022
    val lngJitter = (((hash / 7) % 7) - 3) * 0.0022
    return MappedKitchenPin(
        kitchen = kitchen,
        zoneName = matchedZone.name,
        latLng = LatLng(
            matchedZone.latLng.latitude + latJitter,
            matchedZone.latLng.longitude + lngJitter
        )
    )
}

@Composable
fun PuneKitchensDiscoveryMapTab(
    kitchens: List<KitchenPartner>,
    mapInsightState: PuneMapInsightUiState,
    onAskMapsAdvisor: (query: String, selectedZone: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isMapsKeyConfigured = remember { OrderGeoTracker.isGoogleMapsSdkKeyConfigured() }
    val kitchenPins = remember(kitchens) {
        kitchens.mapIndexed { idx, kitchen -> resolveKitchenPin(kitchen, idx) }
    }

    var selectedZone by remember { mutableStateOf(puneZoneAnchors.first()) }
    var selectedPin by remember(kitchenPins) { mutableStateOf(kitchenPins.firstOrNull()) }
    var mapType by remember { mutableStateOf(MapType.NORMAL) }
    var fitAllTrigger by remember { mutableIntStateOf(0) }
    var mapsQuery by remember { mutableStateOf("") }

    val quickMapQuestions = remember(selectedZone) {
        listOf(
            "Best home-kitchen delivery timing around ${selectedZone.name} right now?",
            "Peak traffic corridors & landmarks near ${selectedZone.name} (${selectedZone.pincode})",
            "Which ApniRasoi kitchens serve ${selectedZone.name} fastest?"
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zone Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(puneZoneAnchors, key = { it.name }) { zone ->
                FilterChip(
                    selected = selectedZone.name == zone.name,
                    onClick = { selectedZone = zone },
                    label = { Text("${zone.name} (${zone.pincode})") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("pune_map_zone_${zone.pincode}")
                )
            }
        }

        // Interactive Google Map Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, CobaltDispatch.copy(alpha = 0.4f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pune Home-Kitchens Map",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${kitchenPins.size} live kitchens • Focus: ${selectedZone.name}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = CobaltDispatch
                        )
                    }
                    StatusPill(
                        text = if (isMapsKeyConfigured) "GOOGLE MAPS LIVE" else "PUNE RADAR",
                        accent = if (isMapsKeyConfigured) HerbEmerald else BrassAmber
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    if (isMapsKeyConfigured) {
                        val cameraPositionState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(selectedZone.latLng, 12.4f)
                        }

                        LaunchedEffect(selectedZone) {
                            runCatching {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(selectedZone.latLng, 13.0f),
                                    durationMs = 550
                                )
                            }
                        }

                        LaunchedEffect(fitAllTrigger) {
                            if (fitAllTrigger > 0 && kitchenPins.isNotEmpty()) {
                                runCatching {
                                    val builder = LatLngBounds.Builder()
                                    kitchenPins.forEach { builder.include(it.latLng) }
                                    puneZoneAnchors.forEach { builder.include(it.latLng) }
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngBounds(builder.build(), 80),
                                        durationMs = 600
                                    )
                                }
                            }
                        }

                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            properties = MapProperties(
                                mapType = mapType,
                                isTrafficEnabled = true
                            ),
                            uiSettings = MapUiSettings(
                                compassEnabled = true,
                                zoomControlsEnabled = false,
                                mapToolbarEnabled = false
                            )
                        ) {
                            Marker(
                                state = remember(selectedZone.name) { MarkerState(position = selectedZone.latLng) },
                                title = "${selectedZone.name} Zone Hub",
                                snippet = "Pune PIN ${selectedZone.pincode} • Serviceable",
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                            )

                            kitchenPins.forEach { pin ->
                                Marker(
                                    state = remember(pin.kitchen.id, pin.latLng) { MarkerState(position = pin.latLng) },
                                    title = pin.kitchen.name,
                                    snippet = "${pin.kitchen.cuisine} • ★${String.format("%.1f", pin.kitchen.rating)} • ${pin.kitchen.prepTimeMinutes}m prep",
                                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
                                    onClick = {
                                        selectedPin = pin
                                        false
                                    }
                                )
                            }
                        }

                        // Floating Map Controls
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SmallMapControlBtn(
                                icon = Icons.Filled.Layers,
                                contentDescription = "Switch Google Maps layer",
                                testTag = "pune_map_toggle_layer",
                                onClick = {
                                    mapType = when (mapType) {
                                        MapType.NORMAL -> MapType.HYBRID
                                        MapType.HYBRID -> MapType.TERRAIN
                                        else -> MapType.NORMAL
                                    }
                                }
                            )
                            SmallMapControlBtn(
                                icon = Icons.Filled.CenterFocusStrong,
                                contentDescription = "Fit all Pune kitchens",
                                testTag = "pune_map_fit_all",
                                onClick = { fitAllTrigger++ }
                            )
                        }
                    } else {
                        PuneKitchensRadarCanvas(
                            selectedZone = selectedZone,
                            kitchenPins = kitchenPins,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (!isMapsKeyConfigured) {
                    Text(
                        text = "Tip: Add MAPS_API_KEY in the AI Studio Secrets panel for interactive Google Maps street tiles. Turn-by-turn Google Maps navigation works now.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // Selected Kitchen Card + Direct Google Maps Navigation
                selectedPin?.let { pin ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Restaurant, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = pin.kitchen.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pin.zoneName} • ${pin.kitchen.cuisine} • ${pin.kitchen.prepTimeMinutes}m prep",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    OrderGeoTracker.openGoogleMapsNavigation(
                                        context = context,
                                        destination = pin.latLng,
                                        label = "${pin.kitchen.name}, ${pin.zoneName}, Pune"
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("pune_map_navigate_kitchen")
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Maps", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Google Search / Maps Grounded Pune Locality Advisor
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Explore, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(20.dp))
            Column {
                Text(
                    text = "Pune Locality & Maps Intelligence",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "GROUNDED LOCAL LANDMARKS, ROUTES & ZONE INSIGHTS",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickMapQuestions) { q ->
                AssistChip(
                    onClick = {
                        mapsQuery = q
                        onAskMapsAdvisor(q, "${selectedZone.name} (${selectedZone.pincode})")
                    },
                    label = { Text(q, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = mapsQuery,
                onValueChange = { mapsQuery = it },
                placeholder = { Text("Ask about ${selectedZone.name} routes, areas, or kitchens...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pune_map_advisor_input")
            )
            Button(
                onClick = {
                    if (mapsQuery.isNotBlank()) {
                        onAskMapsAdvisor(mapsQuery, "${selectedZone.name} (${selectedZone.pincode})")
                    }
                },
                enabled = mapInsightState !is PuneMapInsightUiState.Loading && mapsQuery.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                modifier = Modifier.testTag("pune_map_advisor_send")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask Pune Maps Advisor", modifier = Modifier.size(18.dp))
            }
        }

        when (mapInsightState) {
            PuneMapInsightUiState.Idle -> {}
            PuneMapInsightUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CobaltDispatch)
                    Text("Checking Pune locality data & kitchen coverage...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is PuneMapInsightUiState.Error -> {
                ErrorBannerCard(message = mapInsightState.message)
            }
            is PuneMapInsightUiState.Success -> {
                val insight = mapInsightState.insight
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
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
                                text = insight.localityFocus,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CobaltDispatch
                            )
                            StatusPill(
                                text = if (insight.groundedWithSearch) "LIVE GROUNDED" else "LOCAL GUIDE",
                                accent = HerbEmerald
                            )
                        }
                        Text(
                            text = insight.answerText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallMapControlBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(40.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PuneKitchensRadarCanvas(
    selectedZone: PuneZoneAnchor,
    kitchenPins: List<MappedKitchenPin>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLow

    Box(modifier = modifier.background(bgColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 6
            val rows = 4
            for (i in 1 until cols) {
                val x = size.width * (i.toFloat() / cols)
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
            }
            for (j in 1 until rows) {
                val y = size.height * (j.toFloat() / rows)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
            }

            val allPts = (puneZoneAnchors.map { it.latLng } + kitchenPins.map { it.latLng })
            val minLat = allPts.minOf { it.latitude }
            val maxLat = allPts.maxOf { it.latitude }
            val minLng = allPts.minOf { it.longitude }
            val maxLng = allPts.maxOf { it.longitude }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.02)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.02)
            val padX = size.width * 0.12f
            val padY = size.height * 0.18f

            fun project(pt: LatLng): Offset {
                val nx = ((pt.longitude - minLng) / lngSpan).toFloat().coerceIn(0f, 1f)
                val ny = 1f - ((pt.latitude - minLat) / latSpan).toFloat().coerceIn(0f, 1f)
                return Offset(padX + nx * (size.width - padX * 2f), padY + ny * (size.height - padY * 2f))
            }

            val hubPt = project(selectedZone.latLng)
            drawCircle(color = CobaltDispatch.copy(alpha = 0.2f), radius = 38f, center = hubPt)
            drawCircle(color = Color.White, radius = 13f, center = hubPt)
            drawCircle(color = CobaltDispatch, radius = 9f, center = hubPt)

            kitchenPins.forEach { pin ->
                val pt = project(pin.latLng)
                drawCircle(color = Color.White, radius = 12f, center = pt)
                drawCircle(color = EmberSaffron, radius = 8f, center = pt)
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
            Text(
                text = "Orange: Pune Home Kitchens • Blue: ${selectedZone.name}",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
