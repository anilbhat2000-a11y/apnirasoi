package com.example.delivery

import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.data.GrievanceTicket
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.MealSlot
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.RegionalStyle
import com.example.data.SpiceLevel
import com.example.maps.OrderGeoTracker
import com.google.android.gms.maps.model.LatLng
import kotlin.math.abs
import kotlin.math.roundToInt

enum class PuneHyperlocalZone(
    val label: String,
    val shortLabel: String,
    val pincodePrefix: String,
    val center: LatLng,
    val keywords: List<String>,
    val baselineIdleRiders: Int
) {
    KOREGAON_PARK(
        label = "Koregaon Park & Kalyani Nagar",
        shortLabel = "Koregaon Park",
        pincodePrefix = "411001",
        center = LatLng(18.5362, 73.8940),
        keywords = listOf("koregaon", "kalyani", "bund garden", "boat club", "411001", "411006"),
        baselineIdleRiders = 5
    ),
    KOTHRUD(
        label = "Kothrud & Karve Nagar",
        shortLabel = "Kothrud",
        pincodePrefix = "411038",
        center = LatLng(18.5074, 73.8077),
        keywords = listOf("kothrud", "karve", "paud", "warje", "bavdhan", "411038", "411052"),
        baselineIdleRiders = 6
    ),
    BANER_BALEWADI(
        label = "Baner & Balewadi High St",
        shortLabel = "Baner",
        pincodePrefix = "411045",
        center = LatLng(18.5590, 73.7868),
        keywords = listOf("baner", "balewadi", "pashan", "sus", "411045", "411021"),
        baselineIdleRiders = 5
    ),
    VIMAN_NAGAR(
        label = "Viman Nagar & Kharadi",
        shortLabel = "Viman Nagar",
        pincodePrefix = "411014",
        center = LatLng(18.5679, 73.9143),
        keywords = listOf("viman", "kharadi", "yerwada", "lohegaon", "wagholi", "411014"),
        baselineIdleRiders = 4
    ),
    WAKAD_HINJEWADI(
        label = "Wakad & Hinjewadi IT Park",
        shortLabel = "Wakad",
        pincodePrefix = "411057",
        center = LatLng(18.5987, 73.7611),
        keywords = listOf("wakad", "hinjewadi", "pimpri", "chinchwad", "punawale", "411057", "411017"),
        baselineIdleRiders = 5
    ),
    AUNDH_SHIVAJINAGAR(
        label = "Aundh, Deccan & Shivajinagar",
        shortLabel = "Aundh / Deccan",
        pincodePrefix = "411007",
        center = LatLng(18.5580, 73.8075),
        keywords = listOf("aundh", "deccan", "shivajinagar", "fc road", "jm road", "model colony", "411007", "411004", "411005"),
        baselineIdleRiders = 4
    );

    companion object {
        fun resolveFromText(text: String, pincode: String = ""): PuneHyperlocalZone {
            val combined = "$text $pincode".lowercase()
            return entries.firstOrNull { zone ->
                (pincode.isNotBlank() && zone.pincodePrefix == pincode.trim()) ||
                    zone.keywords.any { kw -> combined.contains(kw) }
            } ?: BANER_BALEWADI
        }
    }
}

data class KitchenProximityInfo(
    val kitchenId: String,
    val distanceKm: Double,
    val predictedKptMinutes: Int,
    val predictedDeliveryEtaMinutes: Int,
    val zone: PuneHyperlocalZone
)

data class KptAndJitPlan(
    val basePrepMinutes: Int,
    val loadDelayMinutes: Int,
    val complexityMinutes: Int,
    val predictedKptMinutes: Int,
    val riderTravelMinutes: Int,
    val jitDispatchWaitMinutes: Int,
    val isReadyForJitDispatch: Boolean,
    val bipartiteMatchScore: Int,
    val recommendedCourier: CourierPartner?
)

enum class ZoneHeatLevel(val label: String) {
    COOL("Low Demand"),
    BALANCED("Balanced"),
    HIGH("High Demand"),
    SURGE("Peak Surge")
}

data class PuneZoneHeatmapMetric(
    val zone: PuneHyperlocalZone,
    val activeOrders: Int,
    val availableRiders: Int,
    val demandSupplyRatio: Double,
    val heatLevel: ZoneHeatLevel,
    val recommendedSurgeMultiplier: Double
)

enum class AnomalySeverity(val label: String) {
    HIGH("HIGH RISK"),
    MEDIUM("REVIEW"),
    LOW("WATCH")
}

data class MarketplaceFraudAlert(
    val id: String,
    val orderId: String?,
    val orderNumber: String,
    val title: String,
    val detail: String,
    val severity: AnomalySeverity,
    val autoActionHint: String
)

data class QuickCommerceItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val weightLabel: String,
    val priceCents: Int,
    val deliveryMinutes: Int,
    val dietaryTag: DietaryTag,
    val photoPreset: String
)

object HyperlocalMarketplaceEngine {

    val rasoiMartEssentials: List<QuickCommerceItem> = listOf(
        QuickCommerceItem(
            id = "mart_a2_ghee",
            name = "A2 Bilona Gir Cow Ghee",
            subtitle = "Small-batch cultured farm ghee from Mulshi dairy, Pune",
            category = "RasoiMart 15m",
            weightLabel = "250ml Glass Jar",
            priceCents = 42500,
            deliveryMinutes = 14,
            dietaryTag = DietaryTag.PURE_VEG,
            photoPreset = "THALI"
        ),
        QuickCommerceItem(
            id = "mart_malai_paneer",
            name = "Fresh Homemade Malai Paneer",
            subtitle = "Pressed this morning • Zero preservatives • Ready to cook",
            category = "RasoiMart 15m",
            weightLabel = "250g Fresh Pack",
            priceCents = 13500,
            deliveryMinutes = 12,
            dietaryTag = DietaryTag.PURE_VEG,
            photoPreset = "JAIN_THALI"
        ),
        QuickCommerceItem(
            id = "mart_goda_masala",
            name = "Puneri Hand-Pounded Goda Masala",
            subtitle = "Sun-dried heirloom spices roasted by home chef collective",
            category = "RasoiMart 15m",
            weightLabel = "200g Tin",
            priceCents = 16500,
            deliveryMinutes = 15,
            dietaryTag = DietaryTag.JAIN,
            photoPreset = "KHICHDI"
        ),
        QuickCommerceItem(
            id = "mart_indrayani_rice",
            name = "Maval Fragrant Indrayani Rice",
            subtitle = "Unpolished sticky aromatic Pune heritage rice",
            category = "RasoiMart 15m",
            weightLabel = "1 kg Pouch",
            priceCents = 14900,
            deliveryMinutes = 15,
            dietaryTag = DietaryTag.GLUTEN_FREE,
            photoPreset = "BIRYANI"
        ),
        QuickCommerceItem(
            id = "mart_mango_chunda",
            name = "Aai's Sweet Mango Chunda & Thecha",
            subtitle = "Stone-ground green chili thecha + jaggery mango pickle duo",
            category = "RasoiMart 15m",
            weightLabel = "300g Combo Jar",
            priceCents = 18900,
            deliveryMinutes = 13,
            dietaryTag = DietaryTag.PURE_VEG,
            photoPreset = "FEAST_PLATTER"
        ),
        QuickCommerceItem(
            id = "mart_cold_mustard_oil",
            name = "Wood-Pressed Kachi Ghani Mustard Oil",
            subtitle = "Pure cold-pressed cooking oil for authentic tadka",
            category = "RasoiMart 15m",
            weightLabel = "500ml Bottle",
            priceCents = 21000,
            deliveryMinutes = 15,
            dietaryTag = DietaryTag.VEGAN,
            photoPreset = "FISH_CURRY"
        )
    )

    fun toCartMenuItem(martItem: QuickCommerceItem, fallbackKitchen: KitchenPartner?): DailyMenuItem {
        return DailyMenuItem(
            id = martItem.id,
            userId = fallbackKitchen?.userId.orEmpty(),
            kitchenId = fallbackKitchen?.id ?: "rasoimart_pune_hub",
            kitchenName = "RasoiMart Pune (15-Min Dark Store)",
            name = martItem.name,
            description = martItem.subtitle,
            category = martItem.category,
            dietaryTag = martItem.dietaryTag.name,
            spiceLevel = SpiceLevel.MILD.name,
            mealSlot = MealSlot.ALL_DAY.name,
            portionSize = martItem.weightLabel,
            allergens = "Fresh pantry staple",
            priceCents = martItem.priceCents.toLong(),
            counterPriceCents = martItem.priceCents.toLong(),
            cogsCents = (martItem.priceCents * 0.68).roundToInt().toLong(),
            verifiedWeightGrams = 300L,
            discountPercent = 0L,
            inStock = true,
            todaysSpecial = false,
            stockQty = 50L,
            parLevel = 50L,
            caloriesKcal = 240L,
            proteinGrams = 8L,
            oilLevel = "Artisan Staple",
            glycemicNote = "15-Min Express",
            regionalStyle = RegionalStyle.GHAR_KA_KHAANA.name,
            photoPreset = martItem.photoPreset
        )
    }

    fun resolveKitchenLatLng(kitchen: KitchenPartner): LatLng {
        val zone = PuneHyperlocalZone.resolveFromText("${kitchen.name} ${kitchen.address} ${kitchen.city}")
        val hash = abs(kitchen.id.ifBlank { kitchen.name }.hashCode())
        val latOffset = ((hash % 7) - 3) * 0.0022
        val lngOffset = (((hash / 7) % 7) - 3) * 0.0022
        return LatLng(zone.center.latitude + latOffset, zone.center.longitude + lngOffset)
    }

    fun resolveCustomerLatLng(pinnedAddress: String, pinnedPincode: String): LatLng {
        val zone = PuneHyperlocalZone.resolveFromText(pinnedAddress, pinnedPincode)
        return zone.center
    }

    fun computeKitchenProximity(
        kitchen: KitchenPartner,
        customerAddress: String,
        customerPincode: String,
        allOrders: List<KitchenOrder>
    ): KitchenProximityInfo {
        val customerLatLng = resolveCustomerLatLng(customerAddress, customerPincode)
        val kitchenLatLng = resolveKitchenLatLng(kitchen)
        val zone = PuneHyperlocalZone.resolveFromText("${kitchen.name} ${kitchen.address} ${kitchen.city}")
        val rawDist = OrderGeoTracker.haversineDistanceKm(customerLatLng, kitchenLatLng)
        val clampedDist = ((rawDist.coerceIn(0.8, 12.5)) * 10.0).roundToInt() / 10.0
        val activeLoad = allOrders.count {
            it.kitchenId == kitchen.id &&
                it.statusEnum in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING)
        }
        val kpt = (kitchen.prepTimeMinutes.toInt().coerceIn(10, 45) + (activeLoad * 3)).coerceAtMost(55)
        val travelMins = (clampedDist * 3.8).roundToInt().coerceIn(5, 28)
        val eta = (kpt + travelMins - 4).coerceIn(16, 65) // JIT overlap saves ~4 mins idle time
        return KitchenProximityInfo(
            kitchenId = kitchen.id,
            distanceKm = clampedDist,
            predictedKptMinutes = kpt,
            predictedDeliveryEtaMinutes = eta,
            zone = zone
        )
    }

    fun computeKptAndJitPlan(
        order: KitchenOrder,
        allOrders: List<KitchenOrder>,
        activeRiderNames: Set<String> = emptySet()
    ): KptAndJitPlan {
        val basePrep = order.targetPrepMinutes.toInt().coerceIn(10, 45)
        val concurrentKitchenTickets = allOrders.count {
            it.id != order.id &&
                it.kitchenId == order.kitchenId &&
                it.statusEnum in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING)
        }
        val loadDelay = (concurrentKitchenTickets * 3).coerceAtMost(15)
        val complexity = when {
            order.itemCount >= 4L -> 6
            order.itemCount >= 2L -> 3
            else -> 0
        }
        val predictedKpt = (basePrep + loadDelay + complexity).coerceIn(10, 60)

        val recommended = DeliveryPartnerDispatcher.matchBestCourier(
            order = order,
            activeRiderNames = activeRiderNames
        )
        val riderTravel = recommended.etaPickupMinutes.coerceIn(3, 15)

        val elapsedMinutes = order.createdAt?.let { ts ->
            ((System.currentTimeMillis() - ts.toDate().time) / 60_000L).toInt().coerceAtLeast(0)
        } ?: 0
        val remainingKpt = (predictedKpt - elapsedMinutes).coerceAtLeast(0)
        val jitWait = (remainingKpt - riderTravel).coerceAtLeast(0)
        val readyForJit = order.statusEnum == OrderStatus.READY || jitWait <= 4

        // Bipartite matching score (proximity + rating + JIT arrival alignment)
        val distScore = (42.0 - recommended.distanceKm * 6.0).coerceIn(10.0, 42.0)
        val ratingScore = (recommended.rating / 5.0) * 33.0
        val jitSyncScore = if (readyForJit) 25.0 else (25.0 - jitWait * 1.4).coerceIn(8.0, 25.0)
        val matchScore = (distScore + ratingScore + jitSyncScore).roundToInt().coerceIn(68, 99)

        return KptAndJitPlan(
            basePrepMinutes = basePrep,
            loadDelayMinutes = loadDelay,
            complexityMinutes = complexity,
            predictedKptMinutes = predictedKpt,
            riderTravelMinutes = riderTravel,
            jitDispatchWaitMinutes = jitWait,
            isReadyForJitDispatch = readyForJit,
            bipartiteMatchScore = matchScore,
            recommendedCourier = recommended
        )
    }

    fun computePuneHeatmapZones(
        orders: List<KitchenOrder>,
        baseSurgeMultiplier: Double = 1.0
    ): List<PuneZoneHeatmapMetric> {
        val activeOrders = orders.filter {
            it.statusEnum !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
        }
        return PuneHyperlocalZone.entries.map { zone ->
            val zoneOrders = activeOrders.count { order ->
                PuneHyperlocalZone.resolveFromText(
                    "${order.deliveryAddress} ${order.kitchenName} ${order.landmark}",
                    order.pincode
                ) == zone
            }
            val busyInZone = activeOrders.count { order ->
                order.statusEnum == OrderStatus.OUT_FOR_DELIVERY &&
                    PuneHyperlocalZone.resolveFromText(order.deliveryAddress, order.pincode) == zone
            }
            val availableRiders = (zone.baselineIdleRiders - busyInZone).coerceAtLeast(1)
            val ratio = (zoneOrders.toDouble() / availableRiders.toDouble())
            val heat = when {
                ratio >= 1.5 || zoneOrders >= 4 -> ZoneHeatLevel.SURGE
                ratio >= 0.8 || zoneOrders >= 2 -> ZoneHeatLevel.HIGH
                zoneOrders >= 1 -> ZoneHeatLevel.BALANCED
                else -> ZoneHeatLevel.COOL
            }
            val recommendedSurge = when (heat) {
                ZoneHeatLevel.SURGE -> maxOf(1.4, baseSurgeMultiplier)
                ZoneHeatLevel.HIGH -> maxOf(1.2, baseSurgeMultiplier)
                ZoneHeatLevel.BALANCED -> maxOf(1.0, baseSurgeMultiplier)
                ZoneHeatLevel.COOL -> 1.0
            }
            PuneZoneHeatmapMetric(
                zone = zone,
                activeOrders = zoneOrders,
                availableRiders = availableRiders,
                demandSupplyRatio = (ratio * 10.0).roundToInt() / 10.0,
                heatLevel = heat,
                recommendedSurgeMultiplier = recommendedSurge
            )
        }
    }

    fun detectMarketplaceAnomalies(
        orders: List<KitchenOrder>,
        grievances: List<GrievanceTicket>
    ): List<MarketplaceFraudAlert> {
        val alerts = mutableListOf<MarketplaceFraudAlert>()
        val nowMs = System.currentTimeMillis()

        // 1. High-Value COD Verification Risk
        orders.filter {
            it.paymentEnum == PaymentMethod.COD &&
                it.totalCents >= 80000L &&
                it.statusEnum !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
        }.forEach { order ->
            alerts += MarketplaceFraudAlert(
                id = "cod_${order.id}",
                orderId = order.id,
                orderNumber = order.orderNumber,
                title = "High-Value COD Risk",
                detail = "${order.customerName} placed a Cash-on-Delivery order worth ₹${order.totalCents / 100}. Verify OTP before dispatch.",
                severity = AnomalySeverity.HIGH,
                autoActionHint = "Require mandatory OTP + phone verification"
            )
        }

        // 2. KPT / SLA Breach Radar
        orders.filter {
            it.statusEnum in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING)
        }.forEach { order ->
            val createdMs = order.createdAt?.toDate()?.time ?: return@forEach
            val elapsedMins = ((nowMs - createdMs) / 60_000L).toInt()
            if (elapsedMins > order.targetPrepMinutes + 12) {
                alerts += MarketplaceFraudAlert(
                    id = "sla_${order.id}",
                    orderId = order.id,
                    orderNumber = order.orderNumber,
                    title = "KPT SLA Overrun (+${elapsedMins - order.targetPrepMinutes}m)",
                    detail = "${order.kitchenName} ticket ${order.orderNumber} is overdue. Auto-refund voucher threshold triggered.",
                    severity = AnomalySeverity.MEDIUM,
                    autoActionHint = "Issue ₹50 delay credit & nudge kitchen"
                )
            }
        }

        // 3. Disputed or High-Refund Velocity Detection
        orders.filter { it.disputeFlagged }.forEach { order ->
            alerts += MarketplaceFraudAlert(
                id = "disp_${order.id}",
                orderId = order.id,
                orderNumber = order.orderNumber,
                title = "Active Dispute Flagged",
                detail = "${order.orderNumber} (${order.kitchenName}) flagged for manual review before weekly partner payout release.",
                severity = AnomalySeverity.HIGH,
                autoActionHint = "Hold payout slice until human resolution"
            )
        }

        // 4. Repeat Grievance Pattern
        val grievancesByUser = grievances.groupBy { it.userId }
        grievancesByUser.filter { it.value.size >= 2 }.forEach { (_, list) ->
            val latest = list.first()
            alerts += MarketplaceFraudAlert(
                id = "repeat_grv_${latest.id}",
                orderId = latest.orderId,
                orderNumber = latest.orderNumber,
                title = "Repeat Refund Claim Pattern (${list.size} tickets)",
                detail = "Account filed ${list.size} refund/grievance claims. Switch from instant auto-refund to specialist verification.",
                severity = AnomalySeverity.LOW,
                autoActionHint = "Route future refunds to Human Desk"
            )
        }

        return alerts
    }
}
