package com.example.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.KitchenOrder
import com.example.data.OrderStatus
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class OrderGeoEndpoints(
    val kitchenLatLng: LatLng,
    val customerLatLng: LatLng,
    val cityLabel: String
)

data class OrderMapSnapshot(
    val kitchenLatLng: LatLng,
    val customerLatLng: LatLng,
    val courierLatLng: LatLng,
    val routeWaypoints: List<LatLng>,
    val completedPath: List<LatLng>,
    val remainingPath: List<LatLng>,
    val remainingDistanceKm: Double,
    val totalDistanceKm: Double,
    val etaMinutes: Int,
    val bearingDegrees: Float,
    val progress: Float,
    val cityLabel: String,
    val liveTrackingActive: Boolean
)

data class LiveLocationUpdatePayload(
    val kitchenLat: Double,
    val kitchenLng: Double,
    val customerLat: Double,
    val customerLng: Double,
    val courierLat: Double,
    val courierLng: Double,
    val courierHeading: Double,
    val routeProgress: Double,
    val remainingDistanceKm: Double,
    val liveTrackingActive: Boolean
)

object OrderGeoTracker {

    private data class CityAnchor(
        val cityName: String,
        val pincodePrefix: String,
        val keywords: List<String>,
        val kitchenBase: LatLng,
        val customerBase: LatLng
    )

    private val indianCityAnchors = listOf(
        CityAnchor(
            cityName = "Pune",
            pincodePrefix = "411",
            keywords = listOf("pune", "baner", "balewadi", "koregaon", "kothrud", "wakad", "hinjewadi", "aundh", "viman nagar", "hadapsar", "kharadi", "pimpri", "chinchwad", "shivajinagar", "deccan"),
            kitchenBase = LatLng(18.5362, 73.8940), // Koregaon Park, Pune
            customerBase = LatLng(18.5590, 73.7868) // Baner / Balewadi, Pune
        ),
        CityAnchor(
            cityName = "Pune (PCMC)",
            pincodePrefix = "412",
            keywords = listOf("pimpri", "chinchwad", "nigdi", "akurdi", "ravet", "chakan", "wagholi", "talegaon", "moshi"),
            kitchenBase = LatLng(18.6298, 73.7997), // Pimpri-Chinchwad, Pune
            customerBase = LatLng(18.5913, 73.7389) // Hinjewadi / Wakad, Pune
        ),
        CityAnchor(
            cityName = "Indore",
            pincodePrefix = "452",
            keywords = listOf("indore", "vijay nagar", "palasia", "sayaji", "scheme 54", "saket", "mp"),
            kitchenBase = LatLng(22.7533, 75.8937), // Vijay Nagar, Indore
            customerBase = LatLng(22.7244, 75.8839) // New Palasia / Saket, Indore
        ),
        CityAnchor(
            cityName = "Bengaluru",
            pincodePrefix = "560",
            keywords = listOf("bengaluru", "bangalore", "indiranagar", "koramangala", "hsr", "whitefield"),
            kitchenBase = LatLng(12.9784, 77.6408), // Indiranagar
            customerBase = LatLng(12.9352, 77.6245) // Koramangala
        ),
        CityAnchor(
            cityName = "Mumbai",
            pincodePrefix = "400",
            keywords = listOf("mumbai", "bandra", "andheri", "powai", "dadar", "juhu"),
            kitchenBase = LatLng(19.0596, 72.8295), // Bandra West
            customerBase = LatLng(19.0760, 72.8777) // BKC / Kurla
        ),
        CityAnchor(
            cityName = "New Delhi",
            pincodePrefix = "110",
            keywords = listOf("delhi", "saket", "hauz khas", "dwarka", "lajpat", "connaught"),
            kitchenBase = LatLng(28.5494, 77.2001), // Hauz Khas
            customerBase = LatLng(28.5245, 77.2066) // Saket
        ),
        CityAnchor(
            cityName = "Jaipur",
            pincodePrefix = "302",
            keywords = listOf("jaipur", "malviya", "vaishali", "c-scheme", "mansarovar"),
            kitchenBase = LatLng(26.9124, 75.7873), // C-Scheme
            customerBase = LatLng(26.8549, 75.8243) // Malviya Nagar
        ),
        CityAnchor(
            cityName = "Hyderabad",
            pincodePrefix = "500",
            keywords = listOf("hyderabad", "jubilee", "banjara", "gachibowli", "hitech", "madhapur"),
            kitchenBase = LatLng(17.4326, 78.4071), // Jubilee Hills
            customerBase = LatLng(17.4483, 78.3915) // Madhapur
        ),
        CityAnchor(
            cityName = "Ahmedabad",
            pincodePrefix = "380",
            keywords = listOf("ahmedabad", "navrangpura", "satellite", "sg highway", "bopal"),
            kitchenBase = LatLng(23.0365, 72.5611), // Navrangpura
            customerBase = LatLng(23.0258, 72.5070) // Satellite
        ),
        CityAnchor(
            cityName = "Kolkata",
            pincodePrefix = "700",
            keywords = listOf("kolkata", "salt lake", "park street", "ballygunge", "new town"),
            kitchenBase = LatLng(22.5513, 88.3527), // Park Street
            customerBase = LatLng(22.5800, 88.4179) // Salt Lake
        )
    )

    fun isGoogleMapsSdkKeyConfigured(): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        return key.isNotEmpty() &&
            key != "MAPS_API_KEY_DEFAULT_VALUE" &&
            !key.startsWith("YOUR_") &&
            key.length >= 20
    }

    fun computeInitialEndpoints(
        kitchenName: String,
        deliveryAddress: String,
        pincode: String,
        seedKey: String = "$kitchenName|$deliveryAddress|$pincode"
    ): OrderGeoEndpoints {
        val combined = "$kitchenName $deliveryAddress $pincode".lowercase()
        val cleanPin = pincode.filter { it.isDigit() }
        val anchor = indianCityAnchors.firstOrNull { candidate ->
            (cleanPin.length >= 3 && cleanPin.startsWith(candidate.pincodePrefix)) ||
                candidate.keywords.any { kw -> combined.contains(kw) }
        } ?: indianCityAnchors.first()

        val hash = abs(seedKey.hashCode())
        val kLatOffset = ((hash % 11) - 5) * 0.0014
        val kLngOffset = (((hash / 11) % 11) - 5) * 0.0014
        val cLatOffset = (((hash / 121) % 13) - 6) * 0.0018
        val cLngOffset = (((hash / 1573) % 13) - 6) * 0.0018

        val kitchen = LatLng(
            (anchor.kitchenBase.latitude + kLatOffset).coerceIn(-85.0, 85.0),
            (anchor.kitchenBase.longitude + kLngOffset).coerceIn(-179.0, 179.0)
        )
        var customer = LatLng(
            (anchor.customerBase.latitude + cLatOffset).coerceIn(-85.0, 85.0),
            (anchor.customerBase.longitude + cLngOffset).coerceIn(-179.0, 179.0)
        )
        if (haversineDistanceKm(kitchen, customer) < 1.0) {
            customer = LatLng(kitchen.latitude - 0.022, kitchen.longitude - 0.016)
        }
        return OrderGeoEndpoints(
            kitchenLatLng = kitchen,
            customerLatLng = customer,
            cityLabel = anchor.cityName
        )
    }

    fun resolveOrderMapSnapshot(order: KitchenOrder): OrderMapSnapshot {
        val fallback = computeInitialEndpoints(
            kitchenName = order.kitchenName,
            deliveryAddress = order.deliveryAddress,
            pincode = order.pincode,
            seedKey = order.id.ifBlank { order.orderNumber }
        )

        val kitchenLatLng = if (hasValidCoords(order.kitchenLat, order.kitchenLng)) {
            LatLng(order.kitchenLat, order.kitchenLng)
        } else {
            fallback.kitchenLatLng
        }
        val customerLatLng = if (hasValidCoords(order.customerLat, order.customerLng)) {
            LatLng(order.customerLat, order.customerLng)
        } else {
            fallback.customerLatLng
        }

        val routeWaypoints = buildCurvedStreetRoute(kitchenLatLng, customerLatLng, segments = 16)
        val defaultProgress = when (order.statusEnum) {
            OrderStatus.CONFIRMED -> 0.0
            OrderStatus.PREPARING -> 0.04
            OrderStatus.READY -> 0.10
            OrderStatus.OUT_FOR_DELIVERY -> if (order.routeProgress > 0.05) order.routeProgress.coerceIn(0.08, 0.96) else 0.34
            OrderStatus.DELIVERED -> 1.0
            OrderStatus.CANCELLED -> 0.0
        }

        val effectiveProgress = when {
            order.statusEnum == OrderStatus.DELIVERED -> 1.0
            order.routeProgress > 0.0 -> order.routeProgress.coerceIn(0.0, 1.0)
            else -> defaultProgress
        }

        val courierLatLng = if (hasValidCoords(order.courierLat, order.courierLng) &&
            (order.liveTrackingActive || order.statusEnum == OrderStatus.OUT_FOR_DELIVERY || order.statusEnum == OrderStatus.DELIVERED)
        ) {
            LatLng(order.courierLat, order.courierLng)
        } else {
            interpolateAlongPolyline(routeWaypoints, effectiveProgress)
        }

        val splitIndex = ((routeWaypoints.size - 1) * effectiveProgress).roundToInt()
            .coerceIn(0, routeWaypoints.lastIndex)

        val completedPath = buildList {
            for (i in 0..splitIndex) add(routeWaypoints[i])
            if (lastOrNull() != courierLatLng) add(courierLatLng)
        }
        val remainingPath = buildList {
            add(courierLatLng)
            for (i in (splitIndex + 1)..routeWaypoints.lastIndex) add(routeWaypoints[i])
            if (lastOrNull() != customerLatLng) add(customerLatLng)
        }

        val totalKm = haversineDistanceKm(kitchenLatLng, customerLatLng).coerceAtLeast(0.5)
        val remainingKm = if (order.statusEnum == OrderStatus.DELIVERED) {
            0.0
        } else {
            haversineDistanceKm(courierLatLng, customerLatLng).coerceAtLeast(0.1)
        }

        val bearing = if (order.courierHeading > 0.0) {
            order.courierHeading.toFloat()
        } else {
            val nextTarget = remainingPath.getOrNull(1) ?: customerLatLng
            computeBearingDegrees(courierLatLng, nextTarget).toFloat()
        }

        val etaMinutes = when (order.statusEnum) {
            OrderStatus.DELIVERED -> 0
            OrderStatus.OUT_FOR_DELIVERY -> (remainingKm * 4.4).roundToInt().coerceIn(2, 35)
            OrderStatus.READY -> ((totalKm * 4.4).roundToInt() + 4).coerceIn(6, 40)
            OrderStatus.PREPARING -> (order.targetPrepMinutes.toInt() / 2 + (totalKm * 4.2).roundToInt()).coerceIn(10, 48)
            else -> (order.targetPrepMinutes.toInt() + (totalKm * 4.2).roundToInt()).coerceIn(14, 55)
        }

        return OrderMapSnapshot(
            kitchenLatLng = kitchenLatLng,
            customerLatLng = customerLatLng,
            courierLatLng = courierLatLng,
            routeWaypoints = routeWaypoints,
            completedPath = completedPath,
            remainingPath = remainingPath,
            remainingDistanceKm = (remainingKm * 10.0).roundToInt() / 10.0,
            totalDistanceKm = (totalKm * 10.0).roundToInt() / 10.0,
            etaMinutes = etaMinutes,
            bearingDegrees = bearing,
            progress = effectiveProgress.toFloat(),
            cityLabel = fallback.cityLabel,
            liveTrackingActive = order.liveTrackingActive || order.statusEnum == OrderStatus.OUT_FOR_DELIVERY
        )
    }

    fun computeNextRouteStep(
        order: KitchenOrder,
        stepIncrement: Double = 0.16
    ): LiveLocationUpdatePayload {
        val snapshot = resolveOrderMapSnapshot(order)
        val currentProgress = if (order.routeProgress > 0.0) order.routeProgress else snapshot.progress.toDouble()
        val nextProgress = (currentProgress + stepIncrement).coerceIn(0.12, 0.96)
        val nextCourier = interpolateAlongPolyline(snapshot.routeWaypoints, nextProgress)
        val bearing = computeBearingDegrees(snapshot.courierLatLng, nextCourier)
        val remainingKm = haversineDistanceKm(nextCourier, snapshot.customerLatLng).coerceIn(0.2, 100.0)

        return LiveLocationUpdatePayload(
            kitchenLat = snapshot.kitchenLatLng.latitude,
            kitchenLng = snapshot.kitchenLatLng.longitude,
            customerLat = snapshot.customerLatLng.latitude,
            customerLng = snapshot.customerLatLng.longitude,
            courierLat = nextCourier.latitude,
            courierLng = nextCourier.longitude,
            courierHeading = bearing,
            routeProgress = nextProgress,
            remainingDistanceKm = (remainingKm * 10.0).roundToInt() / 10.0,
            liveTrackingActive = true
        )
    }

    fun computeFromRealDeviceLocation(
        order: KitchenOrder,
        deviceLatLng: LatLng
    ): LiveLocationUpdatePayload {
        val snapshot = resolveOrderMapSnapshot(order)
        val totalKm = haversineDistanceKm(snapshot.kitchenLatLng, snapshot.customerLatLng).coerceAtLeast(0.5)
        val remainingKm = haversineDistanceKm(deviceLatLng, snapshot.customerLatLng).coerceIn(0.2, 100.0)
        val progress = (1.0 - (remainingKm / totalKm)).coerceIn(0.05, 0.98)
        val bearing = computeBearingDegrees(deviceLatLng, snapshot.customerLatLng)

        return LiveLocationUpdatePayload(
            kitchenLat = snapshot.kitchenLatLng.latitude,
            kitchenLng = snapshot.kitchenLatLng.longitude,
            customerLat = snapshot.customerLatLng.latitude,
            customerLng = snapshot.customerLatLng.longitude,
            courierLat = deviceLatLng.latitude,
            courierLng = deviceLatLng.longitude,
            courierHeading = bearing,
            routeProgress = progress,
            remainingDistanceKm = (remainingKm * 10.0).roundToInt() / 10.0,
            liveTrackingActive = true
        )
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentDeviceLocation(context: Context): LatLng? {
        if (!hasLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return try {
            val tokenSource = CancellationTokenSource()
            val current = client.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).await()
            val resolved = current ?: client.lastLocation.await()
            resolved?.let { LatLng(it.latitude, it.longitude) }
        } catch (_: Exception) {
            null
        }
    }

    fun openGoogleMapsNavigation(
        context: Context,
        destination: LatLng,
        origin: LatLng? = null,
        label: String = "ApniRasoi Delivery"
    ) {
        val uri = if (origin != null) {
            Uri.parse(
                "https://www.google.com/maps/dir/?api=1" +
                    "&origin=${origin.latitude},${origin.longitude}" +
                    "&destination=${destination.latitude},${destination.longitude}" +
                    "&travelmode=driving"
            )
        } else {
            Uri.parse(
                "geo:${destination.latitude},${destination.longitude}" +
                    "?q=${destination.latitude},${destination.longitude}(${Uri.encode(label)})"
            )
        }
        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(mapIntent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallbackIntent)
            } catch (_: Exception) {
                // No map or browser handler installed
            }
        }
    }

    fun formatLatLng(latLng: LatLng): String {
        val latDir = if (latLng.latitude >= 0) "N" else "S"
        val lngDir = if (latLng.longitude >= 0) "E" else "W"
        return String.format("%.4f°%s, %.4f°%s", abs(latLng.latitude), latDir, abs(latLng.longitude), lngDir)
    }

    private fun hasValidCoords(lat: Double, lng: Double): Boolean {
        return !(lat == 0.0 && lng == 0.0) && lat in -90.0..90.0 && lng in -180.0..180.0
    }

    private fun buildCurvedStreetRoute(start: LatLng, end: LatLng, segments: Int): List<LatLng> {
        val midLat = (start.latitude + end.latitude) / 2.0
        val midLng = (start.longitude + end.longitude) / 2.0
        val dLat = end.latitude - start.latitude
        val dLng = end.longitude - start.longitude
        // Subtle arterial bend perpendicular to straight chord for a realistic city road corridor
        val control = LatLng(
            (midLat - dLng * 0.18).coerceIn(-85.0, 85.0),
            (midLng + dLat * 0.18).coerceIn(-179.0, 179.0)
        )
        return (0..segments).map { step ->
            val t = step.toDouble() / segments.toDouble()
            val inv = 1.0 - t
            val lat = inv * inv * start.latitude + 2 * inv * t * control.latitude + t * t * end.latitude
            val lng = inv * inv * start.longitude + 2 * inv * t * control.longitude + t * t * end.longitude
            LatLng(lat, lng)
        }
    }

    private fun interpolateAlongPolyline(points: List<LatLng>, progress: Double): LatLng {
        if (points.isEmpty()) return LatLng(18.5362, 73.8940)
        if (points.size == 1) return points.first()
        val clamped = progress.coerceIn(0.0, 1.0)
        val scaled = clamped * (points.size - 1)
        val lower = scaled.toInt().coerceIn(0, points.lastIndex - 1)
        val upper = (lower + 1).coerceAtMost(points.lastIndex)
        val frac = scaled - lower
        val a = points[lower]
        val b = points[upper]
        return LatLng(
            a.latitude + (b.latitude - a.latitude) * frac,
            a.longitude + (b.longitude - a.longitude) * frac
        )
    }

    fun haversineDistanceKm(a: LatLng, b: LatLng): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    fun computeBearingDegrees(from: LatLng, to: LatLng): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLng = Math.toRadians(to.longitude - from.longitude)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }
}
