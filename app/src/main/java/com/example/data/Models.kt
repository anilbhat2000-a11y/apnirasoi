package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PortalRole(val label: String) {
    CUSTOMER("Customer"),
    CHEF_KDS("Chef KDS"),
    DELIVERY("Rider"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String): PortalRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class PayoutStatus(val label: String, val shortLabel: String) {
    PENDING_REVIEW("Pending Review", "Pending"),
    PROCESSING("Processing Bank Payout", "Processing"),
    SETTLED("Settled to Bank", "Settled");

    companion object {
        fun fromRaw(raw: String): PayoutStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_REVIEW
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DietaryTag(val label: String) {
    PURE_VEG("Pure Veg"),
    JAIN("Jain"),
    VEGAN("Vegan"),
    GLUTEN_FREE("Gluten-Free"),
    LOW_OIL("Low-Oil"),
    DIABETIC_FRIENDLY("Diabetic-Friendly"),
    NON_VEG("Non-Veg");

    companion object {
        fun fromRaw(raw: String): DietaryTag =
            entries.firstOrNull { it.name == raw } ?: PURE_VEG
    }
}

enum class CityTier(val label: String, val slaBadge: String) {
    METRO("Metro", "25m SLA"),
    TIER_2("Tier-2", "25m Parity"),
    TIER_3("Tier-3", "28m Parity");

    companion object {
        fun fromRaw(raw: String): CityTier =
            entries.firstOrNull { it.name == raw } ?: TIER_2
    }
}

enum class PackagingType(
    val label: String,
    val shortLabel: String,
    val feePaise: Long,
    val plasticSavedGrams: Long
) {
    REUSABLE_TIFFIN("Returnable Steel Tiffin", "Steel Tiffin", 0L, 95L),
    COMPOSTABLE_BAGASSE("Compostable Bagasse Box", "Eco Bagasse", 800L, 65L),
    STANDARD("Standard Recyclable Seal", "Standard", 1500L, 0L);

    companion object {
        fun fromRaw(raw: String): PackagingType =
            entries.firstOrNull { it.name == raw } ?: REUSABLE_TIFFIN
    }
}

enum class GrievanceCategory(val label: String, val priorityHuman: Boolean) {
    MISSING_ITEM("Missing Item", true),
    VEG_NONVEG_MIXUP("Veg / Non-Veg Mix-Up", true),
    PORTION_PRICE_MISMATCH("Portion / Above-MRP Mismatch", true),
    DELIVERY_DELAY("Delivery Delay", false),
    DEFECTIVE_FOOD("Defective / Spilled Food", true),
    REFUND_ISSUE("Refund Pending", true);

    companion object {
        fun fromRaw(raw: String): GrievanceCategory =
            entries.firstOrNull { it.name == raw } ?: MISSING_ITEM
    }
}

enum class GrievanceStatus(val label: String) {
    OPEN_HUMAN_DESK("Human Desk • <15m"),
    HUMAN_ASSIGNED("Human Specialist On Call"),
    REFUNDED_RESOLVED("Refunded & Resolved");

    companion object {
        fun fromRaw(raw: String): GrievanceStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN_HUMAN_DESK
    }
}

enum class SpiceLevel(val label: String) {
    MILD("Mild"),
    MEDIUM("Medium"),
    SPICY("Spicy"),
    EXTRA_HOT("Extra Hot");

    companion object {
        fun fromRaw(raw: String): SpiceLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class MealSlot(val label: String) {
    ALL_DAY("All Day"),
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    SNACKS("Snacks"),
    DINNER("Dinner");

    companion object {
        fun fromRaw(raw: String): MealSlot =
            entries.firstOrNull { it.name == raw } ?: ALL_DAY
    }
}

enum class OrderChannel(val label: String) {
    DIRECT_APP("ApniRasoi Direct"),
    UBER_EATS("Partner Feed A"),
    DOORDASH("Partner Feed B"),
    GRUBHUB("Partner Feed C");

    companion object {
        fun fromRaw(raw: String): OrderChannel =
            entries.firstOrNull { it.name == raw } ?: DIRECT_APP
    }
}

enum class KitchenStation(val label: String) {
    GRILL("Tandoor / Grill"),
    WOK("Tawa / Wok"),
    FRY("Fry"),
    COLD("Salads / Cold"),
    EXPO("Tiffin Expo");

    companion object {
        fun fromRaw(raw: String): KitchenStation =
            entries.firstOrNull { it.name == raw } ?: GRILL
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    CONFIRMED("Received", 0),
    PREPARING("Preparing", 1),
    READY("Ready", 2),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4),
    CANCELLED("Cancelled", -1);

    /** Maps order lifecycle onto the 4-stage live tracking pipeline: Received -> Preparing -> Out for Delivery -> Delivered. */
    val trackingStageIndex: Int
        get() = when (this) {
            CONFIRMED -> 0
            PREPARING, READY -> 1
            OUT_FOR_DELIVERY -> 2
            DELIVERED -> 3
            CANCELLED -> -1
        }

    fun nextTrackingStatus(): OrderStatus? = when (this) {
        CONFIRMED -> PREPARING
        PREPARING, READY -> OUT_FOR_DELIVERY
        OUT_FOR_DELIVERY -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class OrderPriority(val label: String) {
    STANDARD("Standard"),
    RUSH("Rush");

    companion object {
        fun fromRaw(raw: String): OrderPriority =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CARD("Card"),
    WALLET("Wallet"),
    COD("Cash on Delivery");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class InventoryCategory(val label: String) {
    PROTEIN("Protein"),
    PRODUCE("Produce"),
    DRY_GOODS("Dry Goods"),
    SAUCES("Spices & Oils"),
    PACKAGING("Tiffins & Eco Pack");

    companion object {
        fun fromRaw(raw: String): InventoryCategory =
            entries.firstOrNull { it.name == raw } ?: DRY_GOODS
    }
}

enum class RegionalStyle(val label: String) {
    GHAR_KA_KHAANA("Ghar Ka Khaana"),
    PONDICHERRY("Pondicherry Style"),
    MAACH_BHAAT("Maach Bhaat"),
    STRICTLY_JAIN("Strictly Jain"),
    NO_OIL("No-Oil / Fat"),
    POST_PREGNANCY("Post-Pregnancy Recovery"),
    FESTIVE("Festive Specials");

    companion object {
        fun fromRaw(raw: String): RegionalStyle =
            entries.firstOrNull { it.name == raw } ?: GHAR_KA_KHAANA
    }
}

enum class PartnerPricingModel(val label: String, val badge: String) {
    FLAT_SUBSCRIPTION_999("Flat ₹999/mo • 0% Commission", "Flat ₹999/mo (0% Cut)"),
    LOW_FLEX_5_PCT("Low Flex 5% Per-Order Fee", "Low Flex 5%");

    companion object {
        fun fromRaw(raw: String): PartnerPricingModel =
            entries.firstOrNull { it.name == raw } ?: LOW_FLEX_5_PCT
    }
}

enum class FleetProvider(val label: String, val shortLabel: String, val feeNote: String) {
    APNIRASOI_OWN("ApniRasoi Own Fleet", "Own Fleet", "₹55 fair pay + Weather Shield"),
    DUNZO("Dunzo Hyperlocal", "Dunzo", "On-demand 3P surge backup"),
    PORTER("Porter Express", "Porter", "Bulk & multi-tiffin carrier"),
    SHADOWFAX("Shadowfax Flex", "Shadowfax", "Tier-2/3 hyperlocal relay");

    companion object {
        fun fromRaw(raw: String): FleetProvider =
            entries.firstOrNull { it.name == raw } ?: APNIRASOI_OWN
    }
}

enum class SubscriptionCadence(val label: String, val shortLabel: String) {
    WEEKLY("Weekly (6 Days)", "Weekly"),
    MONTHLY("Monthly (26 Days)", "Monthly");

    companion object {
        fun fromRaw(raw: String): SubscriptionCadence =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

enum class AddressLabelType(val label: String) {
    HOME("Home"),
    WORK("Work"),
    FAMILY("Parents / Family"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): AddressLabelType =
            entries.firstOrNull { it.name == raw } ?: HOME
    }
}

@Keep
@IgnoreExtraProperties
data class KitchenPartner(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val chefName: String = "",
    val cuisine: String = "",
    val story: String = "",
    val firstParty: Boolean = false,
    val verificationStatus: String = VerificationStatus.APPROVED.name,
    val fssaiLicense: String = "",
    val hygieneScore: Long = 95L,
    val commissionPercent: Double = 6.0,
    val prepTimeMinutes: Long = 18L,
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val onlineOpen: Boolean = true,
    val featured: Boolean = false,
    val autoAcceptEnabled: Boolean = true,
    val autoDispatchEnabled: Boolean = true,
    val city: String = "Indore",
    val cityTier: String = CityTier.TIER_2.name,
    val counterPriceParity: Boolean = true,
    val reusableTiffinSupported: Boolean = true,
    val instagramHandle: String = "",
    val preOrderCutoff: String = "Order by 9 AM for 1 PM Lunch",
    val pricingModel: String = PartnerPricingModel.LOW_FLEX_5_PCT.name,
    val kitchenCamCaption: String = "7:30 AM Live Prep • Sanitized steel tiffins & hand-ground spices",
    val gstNumber: String = "",
    val organisationName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val address: String = "",
    val sponsoredBidCents: Long = 0L,
    val sponsoredActive: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val verificationEnum: VerificationStatus get() = VerificationStatus.fromRaw(verificationStatus)
    val cityTierEnum: CityTier get() = CityTier.fromRaw(cityTier)
    val pricingModelEnum: PartnerPricingModel get() = PartnerPricingModel.fromRaw(pricingModel)
}

@Keep
@IgnoreExtraProperties
data class DailyMenuItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kitchenId: String = "",
    val kitchenName: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Thali",
    val dietaryTag: String = DietaryTag.PURE_VEG.name,
    val spiceLevel: String = SpiceLevel.MEDIUM.name,
    val mealSlot: String = MealSlot.ALL_DAY.name,
    val portionSize: String = "Serves 1-2 • 500ml",
    val allergens: String = "None",
    val priceCents: Long = 18900L, // Stored in paise (18900 = ₹189)
    val discountPercent: Long = 0L,
    val inStock: Boolean = true,
    val todaysSpecial: Boolean = false,
    val stockQty: Long = 20L,
    val parLevel: Long = 25L,
    val caloriesKcal: Long = 430L,
    val proteinGrams: Long = 22L,
    val oilLevel: String = "Low Oil",
    val glycemicNote: String = "Low GI",
    val counterPriceCents: Long = 0L,
    val cogsCents: Long = 0L,
    val verifiedWeightGrams: Long = 450L,
    val regionalStyle: String = RegionalStyle.GHAR_KA_KHAANA.name,
    val allTimeFavorite: Boolean = false,
    val photoData: String = "",
    val photoPreset: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val dietaryEnum: DietaryTag get() = DietaryTag.fromRaw(dietaryTag)
    val spiceEnum: SpiceLevel get() = SpiceLevel.fromRaw(spiceLevel)
    val mealSlotEnum: MealSlot get() = MealSlot.fromRaw(mealSlot)
    val regionalStyleEnum: RegionalStyle get() = RegionalStyle.fromRaw(regionalStyle)
    val effectivePriceCents: Long
        get() = if (discountPercent > 0L) (priceCents * (100L - discountPercent)) / 100L else priceCents
    val resolvedCounterPriceCents: Long
        get() = if (counterPriceCents > 0L) counterPriceCents else priceCents
    val resolvedCogsCents: Long
        get() = if (cogsCents > 0L) cogsCents else (priceCents * 34L) / 100L
    val isPriceParityVerified: Boolean
        get() = priceCents <= resolvedCounterPriceCents
}

@Keep
@IgnoreExtraProperties
data class MealSubscriptionPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kitchenId: String = "",
    val kitchenName: String = "",
    val title: String = "",
    val cadence: String = SubscriptionCadence.MONTHLY.name,
    val mealType: String = "Daily Lunch Steel Tiffin",
    val priceCents: Long = 349900L,
    val activeSubscribers: Long = 18L,
    val subscribedByMe: Boolean = false,
    val deliveryWindow: String = "12:45 PM – 1:15 PM (Mon-Sat)",
    val dietaryTag: String = DietaryTag.PURE_VEG.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val cadenceEnum: SubscriptionCadence get() = SubscriptionCadence.fromRaw(cadence)
    val dietaryEnum: DietaryTag get() = DietaryTag.fromRaw(dietaryTag)
}

@Keep
@IgnoreExtraProperties
data class KitchenOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partnerUserId: String = "",
    val riderUserId: String = "",
    val orderNumber: String = "",
    val kitchenId: String = "",
    val kitchenName: String = "",
    val channel: String = OrderChannel.DIRECT_APP.name,
    val customerName: String = "",
    val deliveryAddress: String = "",
    val station: String = KitchenStation.GRILL.name,
    val status: String = OrderStatus.CONFIRMED.name,
    val priority: String = OrderPriority.STANDARD.name,
    val deliverySlot: String = "Instant (25-30m)",
    val paymentMethod: String = PaymentMethod.UPI.name,
    val promoCode: String = "",
    val discountCents: Long = 0L,
    val subtotalCents: Long = 0L,
    val totalCents: Long = 0L,
    val commissionCents: Long = 0L,
    val riderPayoutCents: Long = 5500L,
    val itemsSummary: String = "",
    val itemCount: Long = 1L,
    val cookingInstructions: String = "",
    val targetPrepMinutes: Long = 18L,
    val actualPrepMinutes: Long = 0L,
    val riderName: String = "",
    val courierVehicle: String = "",
    val courierPhone: String = "",
    val riderDistanceKm: Double = 2.0,
    val deliveryOtp: String = "4821",
    val foodRating: Long = 0L,
    val riderRating: Long = 0L,
    val reviewNote: String = "",
    val disputeFlagged: Boolean = false,
    val packagingType: String = PackagingType.REUSABLE_TIFFIN.name,
    val packagingFeeCents: Long = 0L,
    val platformFeeCents: Long = 0L,
    val riderTipCents: Long = 0L,
    val weatherBonusCents: Long = 0L,
    val cogsCents: Long = 0L,
    val cityTier: String = CityTier.TIER_2.name,
    val fleetProvider: String = FleetProvider.APNIRASOI_OWN.name,
    val groupedKitchenCount: Long = 1L,
    val landmark: String = "",
    val pincode: String = "",
    val kitchenLat: Double = 0.0,
    val kitchenLng: Double = 0.0,
    val customerLat: Double = 0.0,
    val customerLng: Double = 0.0,
    val courierLat: Double = 0.0,
    val courierLng: Double = 0.0,
    val courierHeading: Double = 0.0,
    val routeProgress: Double = 0.0,
    val liveTrackingActive: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val channelEnum: OrderChannel get() = OrderChannel.fromRaw(channel)
    val stationEnum: KitchenStation get() = KitchenStation.fromRaw(station)
    val priorityEnum: OrderPriority get() = OrderPriority.fromRaw(priority)
    val paymentEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val packagingEnum: PackagingType get() = PackagingType.fromRaw(packagingType)
    val cityTierEnum: CityTier get() = CityTier.fromRaw(cityTier)
    val fleetProviderEnum: FleetProvider get() = FleetProvider.fromRaw(fleetProvider)

    // USP #1 & #5: Typical aggregator bill = 38% menu markup + ₹17.58 platform fee + ₹25 packing + ₹35 delivery
    val estimatedAggregatorTotalCents: Long
        get() = ((subtotalCents * 138L) / 100L) + 1758L + 2500L + 3500L

    val customerSavingsVsAggregatorCents: Long
        get() = (estimatedAggregatorTotalCents - totalCents).coerceAtLeast(0L)

    // USP #6: True outlet-level profit per order (Revenue - Promo - Fair Commission - Ingredient COGS - Packaging)
    val resolvedCogsCents: Long
        get() = if (cogsCents > 0L) cogsCents else (subtotalCents * 34L) / 100L

    val outletNetProfitCents: Long
        get() = (subtotalCents - discountCents - commissionCents - resolvedCogsCents - packagingFeeCents)

    val outletMarginPercent: Int
        get() = if (subtotalCents > 0L) ((outletNetProfitCents * 100L) / subtotalCents).toInt() else 0

    // How much more the partner keeps vs standard 25% aggregator commission
    val partnerCommissionSavedCents: Long
        get() = (((subtotalCents * 25L) / 100L) - commissionCents).coerceAtLeast(0L)

    // USP #10: Total Rider Earnings = Base + Distance + Weather/Traffic Protection + 100% Tip
    val totalRiderEarningsCents: Long
        get() = riderPayoutCents + weatherBonusCents + riderTipCents
}

@Keep
@IgnoreExtraProperties
data class GrievanceTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val kitchenName: String = "",
    val category: String = GrievanceCategory.MISSING_ITEM.name,
    val description: String = "",
    val status: String = GrievanceStatus.OPEN_HUMAN_DESK.name,
    val assignedSpecialist: String = "Priya Nair • Human Desk",
    val refundCents: Long = 0L,
    val instantRefundEligible: Boolean = true,
    val slaMinutes: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: GrievanceCategory get() = GrievanceCategory.fromRaw(category)
    val statusEnum: GrievanceStatus get() = GrievanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val name: String = "",
    val category: String = InventoryCategory.DRY_GOODS.name,
    val unit: String = "kg",
    val quantity: Double = 0.0,
    val parLevel: Double = 10.0,
    val reorderThreshold: Double = 3.0,
    val unitCostCents: Long = 5000L,
    val supplierName: String = "",
    val linkedDishNames: String = "",
    val alertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: InventoryCategory get() = InventoryCategory.fromRaw(category)
    val stockRatio: Float get() = if (parLevel > 0.0) (quantity / parLevel).toFloat().coerceIn(0f, 1f) else 0f
    val isLowStock: Boolean get() = quantity <= reorderThreshold && quantity > 0.0
    val isOutOfStock: Boolean get() = quantity <= 0.0
    val linkedDishList: List<String>
        get() = linkedDishNames
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

@Keep
@IgnoreExtraProperties
data class PromoCode(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val title: String = "",
    val discountPercent: Long = 15L,
    val minOrderCents: Long = 15000L,
    val active: Boolean = true,
    val usageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerDeliveryAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val labelType: String = AddressLabelType.HOME.name,
    val customLabel: String = "",
    val recipientName: String = "",
    val contactPhone: String = "",
    val houseFlatFloor: String = "",
    val streetArea: String = "",
    val landmark: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val deliveryInstructions: String = "",
    val defaultSelected: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val labelEnum: AddressLabelType get() = AddressLabelType.fromRaw(labelType)
    val displayTag: String get() = customLabel.trim().ifEmpty { labelEnum.label }
    val formattedFullAddress: String
        get() = listOf(houseFlatFloor, streetArea, city, state)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
            .let { base -> if (pincode.isNotBlank()) "$base - ${pincode.trim()}" else base }
    val formattedCompactLine: String
        get() = listOf(houseFlatFloor, streetArea, city)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
}

@Keep
@IgnoreExtraProperties
data class KitchenReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kitchenId: String = "",
    val kitchenName: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val tasteRating: Long = 5L,
    val hygieneRating: Long = 5L,
    val packagingRating: Long = 5L,
    val comment: String = "",
    val highlightTags: String = "",
    val dishOrdered: String = "",
    val verifiedOrder: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tagList: List<String>
        get() = highlightTags
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

data class CartEntry(
    val menuItem: DailyMenuItem,
    val quantity: Int
)

data class PartnerSignupDishDraft(
    val id: String,
    val name: String,
    val priceRupees: Int,
    val category: String,
    val dietaryTag: DietaryTag,
    val portionSize: String = "Serves 1-2 • 450g"
)

data class KitchenPartnerSignupDraft(
    val organisationName: String,
    val kitchenName: String,
    val gstNumber: String,
    val fssaiLicense: String,
    val contactPersonName: String,
    val contactNumber: String,
    val emailId: String,
    val address: String,
    val profileBio40Words: String,
    val cuisine: String = "Ghar Ka Khaana & Regional Specials",
    val dishes: List<PartnerSignupDishDraft> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class UserAccountProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val role: String = PortalRole.CUSTOMER.name,
    val partnerVerified: Boolean = false,
    val profileCompleted: Boolean = true,
    val firstOrderPromoUsed: Boolean = false,
    val deviceFingerprintHash: String = "",
    val deviceTrustLabel: String = "",
    val bankAccountMask: String = "",
    val ifscCode: String = "",
    val upiId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: PortalRole get() = PortalRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class PayoutSettlement(
    @DocumentId val id: String = "",
    val partnerUserId: String = "",
    val kitchenId: String = "",
    val kitchenName: String = "",
    val organisationName: String = "",
    val gstNumber: String = "",
    val weekLabel: String = "",
    val periodStartMillis: Long = 0L,
    val periodEndMillis: Long = 0L,
    val orderCount: Long = 0L,
    val grossSalesCents: Long = 0L,
    val platformFeeCents: Long = 0L,
    val gstOnFeeCents: Long = 0L,
    val tdsCents: Long = 0L,
    val netPayoutCents: Long = 0L,
    val payoutStatus: String = PayoutStatus.PENDING_REVIEW.name,
    val utrNumber: String = "",
    val bankAccountMask: String = "",
    val ifscCode: String = "",
    val upiId: String = "",
    val invoiceNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: PayoutStatus get() = PayoutStatus.fromRaw(payoutStatus)
}

enum class ReservationStatus(val label: String) {
    REQUESTED("Requested"),
    CONFIRMED("Confirmed"),
    SEATED("Seated"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): ReservationStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

@Keep
@IgnoreExtraProperties
data class DiningReservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partnerUserId: String = "",
    val kitchenId: String = "",
    val kitchenName: String = "",
    val guestName: String = "",
    val guestCount: Long = 2L,
    val reservationDate: String = "",
    val timeSlot: String = "Sunday Lunch • 1:00 PM",
    val specialRequest: String = "",
    val status: String = ReservationStatus.REQUESTED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ReservationStatus get() = ReservationStatus.fromRaw(status)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatInr(paise: Long): String {
    val isNeg = paise < 0L
    val absPaise = kotlin.math.abs(paise)
    val rupees = absPaise / 100L
    val rem = absPaise % 100L
    val prefix = if (isNeg) "-₹" else "₹"
    return if (rem == 0L) {
        "$prefix$rupees"
    } else {
        "$prefix$rupees.${rem.toString().padStart(2, '0')}"
    }
}

