package com.example.delivery

import com.example.data.FleetProvider
import com.example.data.KitchenOrder
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Represents a delivery partner courier available through ApniRasoi's dispatch interface.
 */
data class CourierPartner(
    val id: String,
    val name: String,
    val vehicleLabel: String,
    val phone: String,
    val fleetProvider: FleetProvider,
    val rating: Double,
    val distanceKm: Double,
    val etaPickupMinutes: Int,
    val zoneLabel: String,
    val completedToday: Int
) {
    /** Guaranteed <= 60 chars for firestore.rules validation. */
    val firestoreRiderName: String
        get() = name.trim().take(60)

    /** Guaranteed <= 48 chars for firestore.rules validation. */
    val firestoreVehicle: String
        get() = vehicleLabel.trim().take(48)

    /** Guaranteed <= 24 chars for firestore.rules validation. */
    val firestorePhone: String
        get() = phone.trim().take(24)
}

/**
 * Live per-order courier simulation stage shown while dispatching and syncing with Firestore.
 */
data class ActiveDispatchSimulation(
    val orderId: String,
    val stepLabel: String,
    val progress: Float,
    val matchedCourier: CourierPartner? = null
)

/**
 * Confirmation summary emitted once Firestore updates the order to OUT_FOR_DELIVERY.
 */
data class DispatchAssignmentEvent(
    val orderId: String,
    val orderNumber: String,
    val kitchenName: String,
    val customerName: String,
    val courier: CourierPartner,
    val estimatedDeliveryMinutes: Int,
    val dispatchedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Simulates real-time courier matching across ApniRasoi Own Fleet and 3P delivery partner networks.
 */
object DeliveryPartnerDispatcher {

    val fleetRoster: List<CourierPartner> = listOf(
        CourierPartner(
            id = "cr_rohan",
            name = "Rohan Deshmukh",
            vehicleLabel = "Ather EV • MH-12-EV-4821",
            phone = "+91 98220 41209",
            fleetProvider = FleetProvider.APNIRASOI_OWN,
            rating = 4.9,
            distanceKm = 1.1,
            etaPickupMinutes = 4,
            zoneLabel = "Koregaon Park Hub",
            completedToday = 11
        ),
        CourierPartner(
            id = "cr_vikram",
            name = "Vikram Kulkarni",
            vehicleLabel = "Bajaj Chetak EV • MH-12-EV-7730",
            phone = "+91 98221 55418",
            fleetProvider = FleetProvider.APNIRASOI_OWN,
            rating = 4.9,
            distanceKm = 1.5,
            etaPickupMinutes = 5,
            zoneLabel = "Kothrud Karve Rd",
            completedToday = 9
        ),
        CourierPartner(
            id = "cr_deepak",
            name = "Deepak Jadhav",
            vehicleLabel = "Honda Activa • MH-12-SQ-3194",
            phone = "+91 97650 88214",
            fleetProvider = FleetProvider.DUNZO,
            rating = 4.8,
            distanceKm = 1.8,
            etaPickupMinutes = 6,
            zoneLabel = "Baner High Street",
            completedToday = 14
        ),
        CourierPartner(
            id = "cr_suresh",
            name = "Suresh Nair",
            vehicleLabel = "Ola S1 Pro • MH-14-EV-9023",
            phone = "+91 98500 61902",
            fleetProvider = FleetProvider.PORTER,
            rating = 4.8,
            distanceKm = 2.2,
            etaPickupMinutes = 7,
            zoneLabel = "Wakad & Hinjewadi",
            completedToday = 8
        ),
        CourierPartner(
            id = "cr_imran",
            name = "Imran Shaikh",
            vehicleLabel = "TVS iQube EV • MH-12-EV-6408",
            phone = "+91 98223 74190",
            fleetProvider = FleetProvider.SHADOWFAX,
            rating = 4.7,
            distanceKm = 1.9,
            etaPickupMinutes = 6,
            zoneLabel = "Viman Nagar Relay",
            completedToday = 12
        ),
        CourierPartner(
            id = "cr_ankit",
            name = "Ankit Joshi",
            vehicleLabel = "Ather 450X • MH-12-EV-2257",
            phone = "+91 99224 33015",
            fleetProvider = FleetProvider.APNIRASOI_OWN,
            rating = 5.0,
            distanceKm = 0.9,
            etaPickupMinutes = 3,
            zoneLabel = "Aundh & Deccan Desk",
            completedToday = 7
        ),
        CourierPartner(
            id = "cr_manoj",
            name = "Manoj Pawar",
            vehicleLabel = "Hero Electric • MH-12-EV-5120",
            phone = "+91 98501 29481",
            fleetProvider = FleetProvider.DUNZO,
            rating = 4.8,
            distanceKm = 2.4,
            etaPickupMinutes = 8,
            zoneLabel = "Kharadi IT Corridor",
            completedToday = 10
        ),
        CourierPartner(
            id = "cr_prakash",
            name = "Prakash Patil",
            vehicleLabel = "EV Tiffin Carrier • MH-14-EV-8812",
            phone = "+91 98231 67043",
            fleetProvider = FleetProvider.PORTER,
            rating = 4.9,
            distanceKm = 1.6,
            etaPickupMinutes = 5,
            zoneLabel = "Balewadi Express",
            completedToday = 6
        )
    )

    fun isCourierBusy(courier: CourierPartner, activeRiderNames: Set<String>): Boolean {
        return activeRiderNames.any { active ->
            active.equals(courier.name, ignoreCase = true) ||
                active.contains(courier.name, ignoreCase = true)
        }
    }

    /**
     * Selects the best available courier based on pinned choice, fleet filter, and distance/rating.
     */
    fun matchBestCourier(
        order: KitchenOrder,
        preferredFleet: FleetProvider? = null,
        pinnedCourierId: String? = null,
        activeRiderNames: Set<String> = emptySet()
    ): CourierPartner {
        val pinned = pinnedCourierId?.let { id -> fleetRoster.firstOrNull { it.id == id } }
        if (pinned != null) {
            return pinned.withOrderAdjustedDistance(order)
        }

        val fleetPool = if (preferredFleet != null) {
            fleetRoster.filter { it.fleetProvider == preferredFleet }
        } else {
            fleetRoster
        }.ifEmpty { fleetRoster }

        val availableInPool = fleetPool.filterNot { isCourierBusy(it, activeRiderNames) }
        val candidates = availableInPool.ifEmpty {
            fleetRoster.filterNot { isCourierBusy(it, activeRiderNames) }
        }.ifEmpty { fleetPool }

        val sorted = candidates.sortedWith(
            compareBy<CourierPartner> { it.distanceKm }
                .thenByDescending { it.rating }
        )

        // Pick from top 2 nearest couriers for natural dispatch variety
        val topSlice = sorted.take(2)
        val chosen = topSlice[Random.nextInt(topSlice.size)]
        return chosen.withOrderAdjustedDistance(order)
    }

    private fun CourierPartner.withOrderAdjustedDistance(order: KitchenOrder): CourierPartner {
        val baseKm = if (order.riderDistanceKm in 0.5..15.0) {
            ((distanceKm + order.riderDistanceKm) / 2.0)
        } else {
            distanceKm
        }
        val roundedKm = (baseKm * 10.0).roundToInt() / 10.0
        val pickupMins = (roundedKm * 2.8).roundToInt().coerceIn(3, 12)
        return copy(
            distanceKm = roundedKm.coerceIn(0.6, 12.0),
            etaPickupMinutes = pickupMins
        )
    }

    fun estimateDeliveryMinutes(distanceKm: Double, order: KitchenOrder): Int {
        val travelMins = (distanceKm * 5.2).roundToInt().coerceIn(8, 35)
        val handoffBuffer = if (order.groupedKitchenCount > 1L) 6 else 3
        return (travelMins + handoffBuffer).coerceIn(12, 45)
    }
}
