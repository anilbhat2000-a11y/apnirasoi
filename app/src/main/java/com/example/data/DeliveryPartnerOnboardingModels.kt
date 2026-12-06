package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RiderVehicleType(
    val label: String,
    val shortLabel: String,
    val requiresLicenseAndRc: Boolean,
    val onboardingFeeRupees: Int,
    val estimatedWeeklyMinRupees: Int,
    val estimatedWeeklyMaxRupees: Int,
    val requirementSummary: String
) {
    MOTORBIKE_SCOOTER(
        label = "Motorbike / Scooter",
        shortLabel = "Motorbike",
        requiresLicenseAndRc = true,
        onboardingFeeRupees = 999,
        estimatedWeeklyMinRupees = 5200,
        estimatedWeeklyMaxRupees = 7800,
        requirementSummary = "Requires Valid DL, Vehicle RC & Active Insurance"
    ),
    BICYCLE(
        label = "Standard Bicycle",
        shortLabel = "Bicycle",
        requiresLicenseAndRc = false,
        onboardingFeeRupees = 599,
        estimatedWeeklyMinRupees = 3400,
        estimatedWeeklyMaxRupees = 5100,
        requirementSummary = "No Driving Licence or RC required • Zero fuel cost"
    ),
    EV_RENTAL(
        label = "In-App EV / Bike Rental",
        shortLabel = "EV Rental",
        requiresLicenseAndRc = false,
        onboardingFeeRupees = 1199,
        estimatedWeeklyMinRupees = 4800,
        estimatedWeeklyMaxRupees = 7200,
        requirementSummary = "No DL or RC required • Rent low-speed EV inside ApniRasoi"
    );

    companion object {
        fun fromRaw(raw: String): RiderVehicleType =
            entries.firstOrNull { it.name == raw } ?: MOTORBIKE_SCOOTER
    }
}

enum class RiderKycDocStatus(val label: String) {
    PENDING("Pending"),
    SUBMITTED("Submitted"),
    VERIFIED("Verified");

    companion object {
        fun fromRaw(raw: String): RiderKycDocStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class RiderBgvStatus(val label: String, val shortLabel: String) {
    DRAFT("Registration In Progress", "Draft"),
    BGV_IN_PROGRESS("Background Verification (24–48 hrs)", "BGV Pending"),
    APPROVED("Approved • Ready to Go Live", "Active ID"),
    REJECTED("Verification Needs Re-Submission", "Action Needed");

    companion object {
        fun fromRaw(raw: String): RiderBgvStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class KitFulfillmentMode(val label: String) {
    COURIER("Courier to Shipping Address"),
    HUB_PICKUP("Pickup at Pune Onboarding Hub");

    companion object {
        fun fromRaw(raw: String): KitFulfillmentMode =
            entries.firstOrNull { it.name == raw } ?: COURIER
    }
}

enum class OnboardingPaymentMode(val label: String) {
    UPI("UPI (GPay / PhonePe / Paytm)"),
    DEBIT_CARD("Debit Card"),
    NET_BANKING("Net Banking");

    companion object {
        fun fromRaw(raw: String): OnboardingPaymentMode =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

data class RiderZoneOnboardingSpec(
    val zoneName: String,
    val pincodeRange: String,
    val weeklyBonusRupees: Int,
    val hubAddress: String,
    val peakDemandTag: String
)

val puneRiderOnboardingZones = listOf(
    RiderZoneOnboardingSpec("Hadapsar", "411028", 1200, "Hadapsar Hub • Magarpatta Main Rd", "High Lunch & IT Park Peak"),
    RiderZoneOnboardingSpec("Koregaon Park", "411001", 1500, "Koregaon Park Hub • Lane 6", "Top Tips & Dinner Surge"),
    RiderZoneOnboardingSpec("Mundhwa", "411036", 1100, "Mundhwa Hub • Keshav Nagar Cross", "Fast-Growing Home Kitchens"),
    RiderZoneOnboardingSpec("Baner & Balewadi", "411045", 1450, "Baner Hub • High Street Square", "High Tiffin Subscriptions"),
    RiderZoneOnboardingSpec("Kothrud", "411038", 1150, "Kothrud Hub • Paud Road", "Steady All-Day Orders"),
    RiderZoneOnboardingSpec("Viman Nagar", "411014", 1350, "Viman Nagar Hub • Datta Mandir Chowk", "High Evening Surge"),
    RiderZoneOnboardingSpec("Wakad & Hinjewadi", "411057", 1550, "Wakad Hub • Bhumkar Chowk", "Highest Weekday Peak")
)

data class DeviceEligibilitySnapshot(
    val androidVersionLabel: String,
    val androidVersionMeetsMin: Boolean,
    val totalRamGb: Double,
    val ramMeetsMin: Boolean
) {
    val isFullyEligible: Boolean get() = androidVersionMeetsMin && ramMeetsMin
}

fun inspectRiderDeviceEligibility(context: Context): DeviceEligibilitySnapshot {
    val androidMeets = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val ramGb = if (memInfo.totalMem > 0L) {
        memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
    } else {
        4.0
    }
    return DeviceEligibilitySnapshot(
        androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        androidVersionMeetsMin = androidMeets,
        totalRamGb = (ramGb * 10.0).toInt() / 10.0,
        ramMeetsMin = ramGb >= 1.85
    )
}

@Keep
@IgnoreExtraProperties
data class DeliveryPartnerApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredLanguage: String = "English",
    val fullName: String = "",
    val ageYears: Long = 22L,
    val mobileNumber: String = "",
    val mobileOtpVerified: Boolean = true,
    val deviceEligible: Boolean = true,
    val city: String = "Pune",
    val deliveryZone: String = "Hadapsar",
    val vehicleType: String = RiderVehicleType.MOTORBIKE_SCOOTER.name,
    val aadhaarMasked: String = "",
    val aadhaarStatus: String = RiderKycDocStatus.PENDING.name,
    val panNumber: String = "",
    val panStatus: String = RiderKycDocStatus.PENDING.name,
    val bankAccountMask: String = "",
    val ifscCode: String = "",
    val bankProofStatus: String = RiderKycDocStatus.PENDING.name,
    val drivingLicenseNumber: String = "",
    val dlStatus: String = RiderKycDocStatus.PENDING.name,
    val vehicleRcNumber: String = "",
    val rcStatus: String = RiderKycDocStatus.PENDING.name,
    val vehicleInsuranceNumber: String = "",
    val insuranceStatus: String = RiderKycDocStatus.PENDING.name,
    val selfieStatus: String = RiderKycDocStatus.PENDING.name,
    val onboardingFeeRupees: Long = 999L,
    val feePaymentMode: String = OnboardingPaymentMode.UPI.name,
    val feePaid: Boolean = false,
    val feeReceiptId: String = "",
    val kitFulfillmentMode: String = KitFulfillmentMode.COURIER.name,
    val kitShippingAddress: String = "",
    val kitPickupHub: String = "Hadapsar Hub • Magarpatta Main Rd",
    val tshirtSize: String = "L",
    val kitOrdered: Boolean = false,
    val trainingPickupDone: Boolean = false,
    val trainingHandoffDone: Boolean = false,
    val trainingSafetyDone: Boolean = false,
    val currentStep: Long = 1L,
    val bgvStatus: String = RiderBgvStatus.DRAFT.name,
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val vehicleEnum: RiderVehicleType get() = RiderVehicleType.fromRaw(vehicleType)
    val bgvEnum: RiderBgvStatus get() = RiderBgvStatus.fromRaw(bgvStatus)
    val kitFulfillmentEnum: KitFulfillmentMode get() = KitFulfillmentMode.fromRaw(kitFulfillmentMode)
    val paymentModeEnum: OnboardingPaymentMode get() = OnboardingPaymentMode.fromRaw(feePaymentMode)
    val aadhaarStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(aadhaarStatus)
    val panStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(panStatus)
    val bankStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(bankProofStatus)
    val dlStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(dlStatus)
    val rcStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(rcStatus)
    val insuranceStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(insuranceStatus)
    val selfieStatusEnum: RiderKycDocStatus get() = RiderKycDocStatus.fromRaw(selfieStatus)

    val trainingCompletedCount: Int
        get() = listOf(trainingPickupDone, trainingHandoffDone, trainingSafetyDone).count { it }

    val trainingPercent: Int
        get() = (trainingCompletedCount * 100) / 3

    val isKycComplete: Boolean
        get() {
            val baseDocsReady = aadhaarStatusEnum != RiderKycDocStatus.PENDING &&
                panStatusEnum != RiderKycDocStatus.PENDING &&
                bankStatusEnum != RiderKycDocStatus.PENDING &&
                selfieStatusEnum != RiderKycDocStatus.PENDING
            if (!baseDocsReady) return false
            return if (vehicleEnum.requiresLicenseAndRc) {
                dlStatusEnum != RiderKycDocStatus.PENDING &&
                    rcStatusEnum != RiderKycDocStatus.PENDING &&
                    insuranceStatusEnum != RiderKycDocStatus.PENDING
            } else {
                true
            }
        }
}
