package com.example.maps

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.KitchenOrder
import com.example.data.OrderStatus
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
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

@Composable
private fun rememberSyncedMarkerState(position: LatLng): MarkerState =
    remember { MarkerState(position = position) }.apply {
        this.position = position
    }

@Composable
fun OrderLiveTrackingMapCard(
    order: KitchenOrder,
    isStreamingGps: Boolean,
    onStepCourierLocation: (() -> Unit)? = null,
    onToggleLiveStream: (() -> Unit)? = null,
    onPushDeviceGps: ((LatLng) -> Unit)? = null,
    mapHeight: Dp = 230.dp,
    showRiderGpsControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot = remember(
        order.id,
        order.status,
        order.kitchenLat,
        order.kitchenLng,
        order.customerLat,
        order.customerLng,
        order.courierLat,
        order.courierLng,
        order.courierHeading,
        order.routeProgress,
        order.liveTrackingActive,
        order.deliveryAddress,
        order.pincode
    ) {
        OrderGeoTracker.resolveOrderMapSnapshot(order)
    }

    val isMapsKeyConfigured = remember { OrderGeoTracker.isGoogleMapsSdkKeyConfigured() }
    var followCourier by remember(order.id) { mutableStateOf(false) }
    var mapType by remember { mutableStateOf(MapType.NORMAL) }
    var fitTrigger by remember { mutableIntStateOf(0) }
    var showFullScreenMap by remember { mutableStateOf(false) }
    var gpsStatusNote by remember(order.id) { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = OrderGeoTracker.fetchCurrentDeviceLocation(context)
                if (loc != null) {
                    gpsStatusNote = "Device GPS locked: ${OrderGeoTracker.formatLatLng(loc)}"
                    onPushDeviceGps?.invoke(loc)
                } else {
                    gpsStatusNote = "GPS sensor unavailable on this device — using route telemetry."
                    onStepCourierLocation?.invoke()
                }
            }
        } else {
            gpsStatusNote = "Location permission denied — using live Firestore route telemetry."
        }
    }

    val isActiveOrder = order.statusEnum != OrderStatus.DELIVERED && order.statusEnum != OrderStatus.CANCELLED

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_live_map_card_${order.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, CobaltDispatch.copy(alpha = 0.45f))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Map Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LiveGpsPulseDot(active = snapshot.liveTrackingActive || isStreamingGps)
                    Column {
                        Text(
                            text = "Google Maps Live Tracker • ${snapshot.cityLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (order.statusEnum == OrderStatus.DELIVERED) {
                                "Delivered at doorstep • Route completed"
                            } else {
                                "${String.format("%.1f", snapshot.remainingDistanceKm)} km away • ETA ${snapshot.etaMinutes} min"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = CobaltDispatch
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showFullScreenMap = true },
                        modifier = Modifier.testTag("expand_live_map_${order.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = "Expand Fullscreen Google Map",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Interactive Google Map OR Live Telemetry Radar Preview (when MAPS_API_KEY not yet set)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(mapHeight)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                LiveOrderMapViewport(
                    order = order,
                    snapshot = snapshot,
                    isMapsKeyConfigured = isMapsKeyConfigured,
                    mapType = mapType,
                    followCourier = followCourier,
                    fitTrigger = fitTrigger,
                    modifier = Modifier.fillMaxSize()
                )

                // Floating Map Controls (Top-Right)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isMapsKeyConfigured) {
                        MapOverlayControlButton(
                            icon = Icons.Filled.Layers,
                            contentDescription = "Switch Google Maps layer",
                            active = mapType != MapType.NORMAL,
                            testTag = "map_toggle_layer_${order.id}",
                            onClick = {
                                mapType = when (mapType) {
                                    MapType.NORMAL -> MapType.HYBRID
                                    MapType.HYBRID -> MapType.TERRAIN
                                    else -> MapType.NORMAL
                                }
                            }
                        )
                        MapOverlayControlButton(
                            icon = Icons.Filled.CenterFocusStrong,
                            contentDescription = "Fit full delivery route",
                            active = !followCourier,
                            testTag = "map_fit_route_${order.id}",
                            onClick = {
                                followCourier = false
                                fitTrigger++
                            }
                        )
                        MapOverlayControlButton(
                            icon = Icons.Filled.MyLocation,
                            contentDescription = "Follow live courier",
                            active = followCourier,
                            testTag = "map_follow_courier_${order.id}",
                            onClick = { followCourier = !followCourier }
                        )
                    }
                }

                // Bottom-left Legend Strip
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendChipDot("Kitchen", EmberSaffron)
                        LegendChipDot("Courier", CobaltDispatch)
                        LegendChipDot("Drop", HerbEmerald)
                    }
                }
            }

            // Live GPS Coordinates & Telemetry Readout
            Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.GpsFixed,
                            contentDescription = null,
                            tint = HerbEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Courier GPS: ${OrderGeoTracker.formatLatLng(snapshot.courierLatLng)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (isStreamingGps) "STREAMING" else "${(snapshot.progress * 100).toInt()}% ROUTE",
                        accent = if (isStreamingGps) HerbEmerald else CobaltDispatch
                    )
                }

                if (!isMapsKeyConfigured) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrassAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Add MAPS_API_KEY in the AI Studio Secrets panel to enable interactive Google Maps street tiles. Live Firestore GPS telemetry and Google Maps turn-by-turn navigation are active.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                gpsStatusNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Interactive Controls: Live GPS Stream, Device GPS Sync, and Open in Google Maps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showRiderGpsControls && isActiveOrder && onToggleLiveStream != null) {
                        Button(
                            onClick = onToggleLiveStream,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isStreamingGps) EmberSaffron else CobaltDispatch
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("map_toggle_live_stream_${order.id}")
                        ) {
                            Icon(
                                imageVector = if (isStreamingGps) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isStreamingGps) "Pause GPS" else "Live Track",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }

                    if (showRiderGpsControls && isActiveOrder && onPushDeviceGps != null) {
                        OutlinedButton(
                            onClick = {
                                if (OrderGeoTracker.hasLocationPermission(context)) {
                                    scope.launch {
                                        val loc = OrderGeoTracker.fetchCurrentDeviceLocation(context)
                                        if (loc != null) {
                                            gpsStatusNote = "Synced device GPS: ${OrderGeoTracker.formatLatLng(loc)}"
                                            onPushDeviceGps(loc)
                                        } else {
                                            gpsStatusNote = "Using route step ping (no live GPS fix)."
                                            onStepCourierLocation?.invoke()
                                        }
                                    }
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("map_sync_my_gps_${order.id}")
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync GPS", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            OrderGeoTracker.openGoogleMapsNavigation(
                                context = context,
                                origin = snapshot.courierLatLng,
                                destination = snapshot.customerLatLng,
                                label = "${order.customerName} • ${order.deliveryAddress}"
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("map_open_google_maps_${order.id}")
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Navigate", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showFullScreenMap) {
        FullScreenOrderTrackingMapDialog(
            order = order,
            snapshot = snapshot,
            isMapsKeyConfigured = isMapsKeyConfigured,
            isStreamingGps = isStreamingGps,
            onToggleLiveStream = onToggleLiveStream,
            onStepCourierLocation = onStepCourierLocation,
            onDismiss = { showFullScreenMap = false }
        )
    }
}

@Composable
private fun LiveOrderMapViewport(
    order: KitchenOrder,
    snapshot: OrderMapSnapshot,
    isMapsKeyConfigured: Boolean,
    mapType: MapType,
    followCourier: Boolean,
    fitTrigger: Int,
    modifier: Modifier = Modifier
) {
    if (!isMapsKeyConfigured) {
        LiveTelemetryRouteRadarCanvas(
            order = order,
            snapshot = snapshot,
            modifier = modifier
        )
        return
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(snapshot.courierLatLng, 13.8f)
    }
    val kitchenMarkerState = rememberSyncedMarkerState(snapshot.kitchenLatLng)
    val customerMarkerState = rememberSyncedMarkerState(snapshot.customerLatLng)
    val courierMarkerState = rememberSyncedMarkerState(snapshot.courierLatLng)

    LaunchedEffect(
        order.id,
        snapshot.courierLatLng,
        followCourier,
        fitTrigger
    ) {
        try {
            if (followCourier) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(snapshot.courierLatLng, 15.4f),
                    durationMs = 650
                )
            } else {
                val bounds = LatLngBounds.Builder()
                    .include(snapshot.kitchenLatLng)
                    .include(snapshot.customerLatLng)
                    .include(snapshot.courierLatLng)
                    .build()
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(bounds, 96),
                    durationMs = 650
                )
            }
        } catch (_: Exception) {
            // Map layout may not be measured on very first frame; initial cameraPosition covers it
        }
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            mapType = mapType,
            isTrafficEnabled = true,
            isMyLocationEnabled = false
        ),
        uiSettings = MapUiSettings(
            compassEnabled = true,
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    ) {
        if (snapshot.completedPath.size >= 2) {
            Polyline(
                points = snapshot.completedPath,
                color = HerbEmerald,
                width = 12f
            )
        }
        if (snapshot.remainingPath.size >= 2) {
            Polyline(
                points = snapshot.remainingPath,
                color = CobaltDispatch,
                width = 10f
            )
        }

        Marker(
            state = kitchenMarkerState,
            title = order.kitchenName,
            snippet = "Kitchen Pickup • ${order.orderNumber}",
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
        )

        Marker(
            state = customerMarkerState,
            title = order.customerName.ifBlank { "Customer Drop-off" },
            snippet = buildString {
                append(order.deliveryAddress)
                if (order.landmark.isNotBlank()) append(" (${order.landmark})")
            },
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
        )

        Marker(
            state = courierMarkerState,
            title = order.riderName.ifBlank { "ApniRasoi Delivery Partner" },
            snippet = buildString {
                append(order.statusEnum.label)
                append(" • ${String.format("%.1f", snapshot.remainingDistanceKm)} km • ETA ${snapshot.etaMinutes}m")
            },
            rotation = snapshot.bearingDegrees,
            flat = true,
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
        )
    }
}

@Composable
private fun LiveTelemetryRouteRadarCanvas(
    order: KitchenOrder,
    snapshot: OrderMapSnapshot,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow
    val pulse = rememberInfiniteTransition(label = "CourierRadarPulse")
    val haloRadius by pulse.animateFloat(
        initialValue = 16f,
        targetValue = 34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HaloRadius"
    )
    val haloAlpha by pulse.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HaloAlpha"
    )

    Box(
        modifier = modifier
            .background(surfaceBg)
            .testTag("live_route_radar_${order.id}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = size.width * 0.14f
            val padY = size.height * 0.22f
            val drawW = (size.width - padX * 2f).coerceAtLeast(1f)
            val drawH = (size.height - padY * 2f).coerceAtLeast(1f)

            // Subtle city street grid lines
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

            val allPts = snapshot.routeWaypoints + snapshot.courierLatLng
            val minLat = allPts.minOf { it.latitude }
            val maxLat = allPts.maxOf { it.latitude }
            val minLng = allPts.minOf { it.longitude }
            val maxLng = allPts.maxOf { it.longitude }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.005)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.005)

            fun project(pt: LatLng): Offset {
                val nx = ((pt.longitude - minLng) / lngSpan).toFloat().coerceIn(0f, 1f)
                val ny = 1f - ((pt.latitude - minLat) / latSpan).toFloat().coerceIn(0f, 1f)
                return Offset(padX + nx * drawW, padY + ny * drawH)
            }

            // Remaining dashed route path
            val remPts = snapshot.remainingPath.map(::project)
            for (i in 0 until remPts.lastIndex) {
                drawLine(
                    color = CobaltDispatch.copy(alpha = 0.7f),
                    start = remPts[i],
                    end = remPts[i + 1],
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )
            }

            // Completed solid path
            val compPts = snapshot.completedPath.map(::project)
            for (i in 0 until compPts.lastIndex) {
                drawLine(
                    color = HerbEmerald,
                    start = compPts[i],
                    end = compPts[i + 1],
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
            }

            val kitchenPt = project(snapshot.kitchenLatLng)
            val customerPt = project(snapshot.customerLatLng)
            val courierPt = project(snapshot.courierLatLng)

            // Kitchen Marker
            drawCircle(color = Color.White, radius = 15f, center = kitchenPt)
            drawCircle(color = EmberSaffron, radius = 11f, center = kitchenPt)

            // Customer Drop-off Marker
            drawCircle(color = Color.White, radius = 15f, center = customerPt)
            drawCircle(color = HerbEmerald, radius = 11f, center = customerPt)

            // Live Courier Pulsing Marker
            drawCircle(
                color = CobaltDispatch.copy(alpha = haloAlpha),
                radius = haloRadius,
                center = courierPt
            )
            drawCircle(color = Color.White, radius = 16f, center = courierPt)
            drawCircle(color = CobaltDispatch, radius = 11f, center = courierPt)
        }

        // Top-left Route Telemetry Badge
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.TwoWheeler, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(14.dp))
                Text(
                    text = "${order.riderName.ifBlank { "Courier" }} • ${String.format("%.1f", snapshot.remainingDistanceKm)} km",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FullScreenOrderTrackingMapDialog(
    order: KitchenOrder,
    snapshot: OrderMapSnapshot,
    isMapsKeyConfigured: Boolean,
    isStreamingGps: Boolean,
    onToggleLiveStream: (() -> Unit)?,
    onStepCourierLocation: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mapType by remember { mutableStateOf(MapType.NORMAL) }
    var followCourier by remember { mutableStateOf(true) }
    var fitTrigger by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Google Maps • ${order.orderNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${order.kitchenName} → ${order.deliveryAddress}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_fullscreen_map_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Fullscreen Map")
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    LiveOrderMapViewport(
                        order = order,
                        snapshot = snapshot,
                        isMapsKeyConfigured = isMapsKeyConfigured,
                        mapType = mapType,
                        followCourier = followCourier,
                        fitTrigger = fitTrigger,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isMapsKeyConfigured) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MapOverlayControlButton(
                                icon = Icons.Filled.Layers,
                                contentDescription = "Toggle Map Layer",
                                active = mapType != MapType.NORMAL,
                                testTag = "fullscreen_map_layer",
                                onClick = {
                                    mapType = if (mapType == MapType.NORMAL) MapType.HYBRID else MapType.NORMAL
                                }
                            )
                            MapOverlayControlButton(
                                icon = Icons.Filled.CenterFocusStrong,
                                contentDescription = "Fit Route",
                                active = !followCourier,
                                testTag = "fullscreen_map_fit",
                                onClick = {
                                    followCourier = false
                                    fitTrigger++
                                }
                            )
                            MapOverlayControlButton(
                                icon = Icons.Filled.MyLocation,
                                contentDescription = "Follow Courier",
                                active = followCourier,
                                testTag = "fullscreen_map_follow",
                                onClick = { followCourier = !followCourier }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(16.dp))
                            Text(
                                text = "ETA ${snapshot.etaMinutes} min • ${String.format("%.1f", snapshot.remainingDistanceKm)} km left",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        StatusPill(text = order.statusEnum.label, accent = CobaltDispatch)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onToggleLiveStream != null && order.statusEnum != OrderStatus.DELIVERED) {
                            Button(
                                onClick = onToggleLiveStream,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isStreamingGps) EmberSaffron else CobaltDispatch
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isStreamingGps) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isStreamingGps) "Pause Live GPS" else "Stream Live GPS")
                            }
                        } else if (onStepCourierLocation != null && order.statusEnum != OrderStatus.DELIVERED) {
                            Button(
                                onClick = onStepCourierLocation,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ping Courier")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                OrderGeoTracker.openGoogleMapsNavigation(
                                    context = context,
                                    origin = snapshot.courierLatLng,
                                    destination = snapshot.customerLatLng,
                                    label = "${order.customerName} • ${order.deliveryAddress}"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Google Maps")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapOverlayControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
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
                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LegendChipDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LiveGpsPulseDot(active: Boolean) {
    val pulse = rememberInfiniteTransition(label = "GpsDotPulse")
    val alpha by pulse.animateFloat(
        initialValue = if (active) 0.35f else 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GpsDotAlpha"
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(if (active) HerbEmerald else BrassAmber)
    )
}
