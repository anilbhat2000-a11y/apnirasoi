package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.ElectricMoped
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryPartnerApplication
import com.example.data.DeviceEligibilitySnapshot
import com.example.data.RiderKycDocStatus
import com.example.data.RiderVehicleType
import com.example.data.inspectRiderDeviceEligibility
import com.example.data.puneRiderOnboardingZones
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

@Composable
internal fun Step1EligibilityAndMobileCard(
    draft: DeliveryPartnerApplication,
    onUpdateDraft: (DeliveryPartnerApplication) -> Unit,
    onContinueStep2: (DeliveryPartnerApplication) -> Unit
) {
    val context = LocalContext.current
    val deviceCheck: DeviceEligibilitySnapshot = remember(context) {
        inspectRiderDeviceEligibility(context)
    }
    var ageText by remember(draft.ageYears) { mutableStateOf(draft.ageYears.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val languages = remember { listOf("English", "मराठी (Marathi)", "हिन्दी (Hindi)") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step 1 • Eligibility, Language & Mobile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = "2 MIN", accent = EmberSaffron)
            }

            // Eligibility & Document Checklist Summary
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Eligibility & Document Checklist",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    ChecklistRow("Age 18+ years with Android 6.0+ smartphone (min 2GB RAM)", true)
                    ChecklistRow(
                        text = "This device: ${deviceCheck.androidVersionLabel} • ${deviceCheck.totalRamGb} GB RAM",
                        verified = deviceCheck.isFullyEligible
                    )
                    ChecklistRow("Valid Aadhaar Card (linked to active mobile) & PAN Card", true)
                    ChecklistRow("Active Bank Account & IFSC (or cancelled cheque/passbook photo)", true)
                    ChecklistRow("Motorbike: DL + RC + Insurance | Bicycle / EV Rental: No DL or RC needed", true)
                }
            }

            Text("Preferred App Language", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(languages) { lang ->
                    FilterChip(
                        selected = draft.preferredLanguage == lang,
                        onClick = { onUpdateDraft(draft.copy(preferredLanguage = lang)) },
                        label = { Text(lang) },
                        modifier = Modifier.testTag("rider_lang_${lang.take(3).lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = draft.fullName,
                onValueChange = {
                    validationError = null
                    onUpdateDraft(draft.copy(fullName = it))
                },
                label = { Text("Full Name (as per Aadhaar / PAN) *") },
                placeholder = { Text("e.g., Rohan Verma") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_onb_fullname_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(2)
                        ageText = digits
                        validationError = null
                        digits.toLongOrNull()?.let { ageVal ->
                            onUpdateDraft(draft.copy(ageYears = ageVal))
                        }
                    },
                    label = { Text("Age (18+) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .width(110.dp)
                        .testTag("rider_onb_age_input")
                )

                OutlinedTextField(
                    value = draft.mobileNumber,
                    onValueChange = { input ->
                        validationError = null
                        onUpdateDraft(draft.copy(mobileNumber = input.filter { it.isDigit() || it == '+' || it == ' ' }.take(15)))
                    },
                    label = { Text("Aadhaar-Linked Mobile *") },
                    placeholder = { Text("+91 98765 43210") },
                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rider_onb_mobile_input")
                )
            }

            validationError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelMedium, color = ChiliCrimson)
            }

            Button(
                onClick = {
                    val ageVal = ageText.toLongOrNull() ?: 0L
                    val digits = draft.mobileNumber.filter { it.isDigit() }
                    when {
                        draft.fullName.trim().length < 2 -> validationError = "Enter your full name as printed on Aadhaar/PAN."
                        ageVal < 18L -> validationError = "Delivery partners must be at least 18 years old."
                        digits.length < 10 -> validationError = "Enter a valid 10-digit mobile number linked to Aadhaar."
                        else -> {
                            validationError = null
                            onContinueStep2(
                                draft.copy(
                                    ageYears = ageVal,
                                    deviceEligible = deviceCheck.isFullyEligible,
                                    mobileOtpVerified = true,
                                    currentStep = maxOf(draft.currentStep, 2L)
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("rider_onb_step1_next")
            ) {
                Text("Verify Eligibility & Choose Pune Zone →")
            }
        }
    }
}

@Composable
internal fun Step2CityZoneVehicleCard(
    draft: DeliveryPartnerApplication,
    onUpdateDraft: (DeliveryPartnerApplication) -> Unit,
    onBack: () -> Unit,
    onContinueStep3: (DeliveryPartnerApplication) -> Unit
) {
    val selectedZoneSpec = remember(draft.deliveryZone) {
        puneRiderOnboardingZones.firstOrNull { it.zoneName == draft.deliveryZone }
            ?: puneRiderOnboardingZones.first()
    }
    val selectedVehicle = draft.vehicleEnum
    val weeklyMin = selectedVehicle.estimatedWeeklyMinRupees + selectedZoneSpec.weeklyBonusRupees / 2
    val weeklyMax = selectedVehicle.estimatedWeeklyMaxRupees + selectedZoneSpec.weeklyBonusRupees

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step 2 • City, Pune Zone & Vehicle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = "2 MIN", accent = CobaltDispatch)
            }

            // City Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = HerbEmerald.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = HerbEmerald)
                    Column {
                        Text("Active City: Pune & PCMC (PIN 411xxx / 412xxx)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Select your primary work locality below", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text("Select Preferred Work Zone", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(puneRiderOnboardingZones, key = { it.zoneName }) { spec ->
                    FilterChip(
                        selected = draft.deliveryZone == spec.zoneName,
                        onClick = {
                            onUpdateDraft(
                                draft.copy(
                                    city = "Pune",
                                    deliveryZone = spec.zoneName,
                                    kitPickupHub = spec.hubAddress
                                )
                            )
                        },
                        label = { Text("${spec.zoneName} (${spec.pincodeRange})") },
                        modifier = Modifier.testTag("rider_onb_zone_${spec.pincodeRange}")
                    )
                }
            }

            Text("Select Delivery Vehicle Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RiderVehicleType.entries.forEach { vehicle ->
                    val isSelected = selectedVehicle == vehicle
                    val icon = when (vehicle) {
                        RiderVehicleType.MOTORBIKE_SCOOTER -> Icons.Filled.TwoWheeler
                        RiderVehicleType.BICYCLE -> Icons.Filled.DirectionsBike
                        RiderVehicleType.EV_RENTAL -> Icons.Filled.ElectricMoped
                    }
                    Surface(
                        onClick = {
                            onUpdateDraft(
                                draft.copy(
                                    vehicleType = vehicle.name,
                                    onboardingFeeRupees = vehicle.onboardingFeeRupees.toLong()
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) EmberSaffron.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) EmberSaffron else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rider_onb_vehicle_${vehicle.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (isSelected) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vehicle.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = vehicle.requirementSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (vehicle.requiresLicenseAndRc) MaterialTheme.colorScheme.onSurfaceVariant else HerbEmerald
                                )
                            }
                            StatusPill(
                                text = "₹${vehicle.onboardingFeeRupees} KIT",
                                accent = if (isSelected) EmberSaffron else CobaltDispatch
                            )
                        }
                    }
                }
            }

            // Verification Output Card: Estimated Earnings & Applicable Onboarding Fee
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BrassAmber.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${selectedZoneSpec.zoneName} • ${selectedZoneSpec.peakDemandTag}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Estimated Earning Potential: ₹$weeklyMin – ₹$weeklyMax / week",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = HerbEmerald
                    )
                    Text(
                        text = "Applicable One-Time Onboarding & Kit Fee: ₹${selectedVehicle.onboardingFeeRupees} (includes 2 ApniRasoi T-shirts + insulated bag${if (selectedVehicle == RiderVehicleType.EV_RENTAL) " + refundable EV pass" else ""})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(0.4f)
                        .height(48.dp)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = {
                        onContinueStep3(
                            draft.copy(
                                city = "Pune",
                                onboardingFeeRupees = selectedVehicle.onboardingFeeRupees.toLong(),
                                kitPickupHub = selectedZoneSpec.hubAddress,
                                currentStep = maxOf(draft.currentStep, 3L)
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(48.dp)
                        .testTag("rider_onb_step2_next")
                ) {
                    Text("Continue to Digital KYC →")
                }
            }
        }
    }
}

@Composable
internal fun Step3DigitalKycCard(
    draft: DeliveryPartnerApplication,
    onUpdateDraft: (DeliveryPartnerApplication) -> Unit,
    onBack: () -> Unit,
    onContinueStep4: (DeliveryPartnerApplication) -> Unit
) {
    var aadhaarRaw by remember { mutableStateOf(draft.aadhaarMasked.filter { it.isDigit() }) }
    var bankAccRaw by remember { mutableStateOf(draft.bankAccountMask.filter { it.isDigit() }) }
    var activeUploadTarget by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            validationError = null
            when (activeUploadTarget) {
                "AADHAAR" -> onUpdateDraft(draft.copy(aadhaarStatus = RiderKycDocStatus.VERIFIED.name))
                "PAN" -> onUpdateDraft(draft.copy(panStatus = RiderKycDocStatus.VERIFIED.name))
                "BANK" -> onUpdateDraft(draft.copy(bankProofStatus = RiderKycDocStatus.SUBMITTED.name))
                "DL" -> onUpdateDraft(draft.copy(dlStatus = RiderKycDocStatus.VERIFIED.name))
                "RC" -> onUpdateDraft(draft.copy(rcStatus = RiderKycDocStatus.SUBMITTED.name))
                "INSURANCE" -> onUpdateDraft(draft.copy(insuranceStatus = RiderKycDocStatus.SUBMITTED.name))
                "SELFIE" -> onUpdateDraft(draft.copy(selfieStatus = RiderKycDocStatus.VERIFIED.name))
            }
        }
    }

    fun launchDocUpload(target: String) {
        activeUploadTarget = target
        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step 3 • Digital KYC & Live Selfie",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = "5 MIN", accent = HerbEmerald)
            }

            // 1. Aadhaar & PAN
            OutlinedTextField(
                value = aadhaarRaw,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(12)
                    aadhaarRaw = digits
                    val masked = if (digits.length >= 4) "XXXX-XXXX-${digits.takeLast(4)}" else digits
                    onUpdateDraft(
                        draft.copy(
                            aadhaarMasked = masked,
                            aadhaarStatus = if (digits.length == 12) RiderKycDocStatus.VERIFIED.name else draft.aadhaarStatus
                        )
                    )
                },
                label = { Text("12-Digit Aadhaar Number *") },
                placeholder = { Text("Enter 12 digits (auto-masked)") },
                leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_onb_aadhaar_input")
            )
            KycUploadStatusRow(
                title = "Aadhaar Card Photo (DigiLocker OCR)",
                status = draft.aadhaarStatusEnum,
                testTag = "rider_upload_aadhaar",
                onUploadClick = { launchDocUpload("AADHAAR") }
            )

            OutlinedTextField(
                value = draft.panNumber,
                onValueChange = { input ->
                    val clean = input.uppercase().filter { it.isLetterOrDigit() }.take(10)
                    onUpdateDraft(
                        draft.copy(
                            panNumber = clean,
                            panStatus = if (clean.length == 10) RiderKycDocStatus.VERIFIED.name else draft.panStatus
                        )
                    )
                },
                label = { Text("10-Character PAN Number *") },
                placeholder = { Text("e.g., ABCDE1234F") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_onb_pan_input")
            )
            KycUploadStatusRow(
                title = "PAN Card Photo",
                status = draft.panStatusEnum,
                testTag = "rider_upload_pan",
                onUploadClick = { launchDocUpload("PAN") }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Bank Details
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = bankAccRaw,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(18)
                        bankAccRaw = digits
                        val masked = if (digits.length >= 4) "XXXX-${digits.takeLast(4)}" else digits
                        onUpdateDraft(
                            draft.copy(
                                bankAccountMask = masked,
                                bankProofStatus = if (digits.length >= 9 && draft.ifscCode.length == 11) {
                                    RiderKycDocStatus.SUBMITTED.name
                                } else {
                                    draft.bankProofStatus
                                }
                            )
                        )
                    },
                    label = { Text("Bank Account No *") },
                    leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("rider_onb_bank_acc_input")
                )
                OutlinedTextField(
                    value = draft.ifscCode,
                    onValueChange = { input ->
                        val clean = input.uppercase().filter { it.isLetterOrDigit() }.take(11)
                        onUpdateDraft(
                            draft.copy(
                                ifscCode = clean,
                                bankProofStatus = if (bankAccRaw.length >= 9 && clean.length == 11) {
                                    RiderKycDocStatus.SUBMITTED.name
                                } else {
                                    draft.bankProofStatus
                                }
                            )
                        )
                    },
                    label = { Text("IFSC Code *") },
                    placeholder = { Text("HDFC0000148") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("rider_onb_ifsc_input")
                )
            }
            KycUploadStatusRow(
                title = "Cancelled Cheque / Passbook Photo",
                status = draft.bankStatusEnum,
                testTag = "rider_upload_bank",
                onUploadClick = { launchDocUpload("BANK") }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Mode-Dependent Vehicle Documents
            if (draft.vehicleEnum.requiresLicenseAndRc) {
                Text(
                    text = "Motorbike / Scooter Documents (Mandatory)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = draft.drivingLicenseNumber,
                    onValueChange = { input ->
                        val clean = input.uppercase().take(20)
                        onUpdateDraft(
                            draft.copy(
                                drivingLicenseNumber = clean,
                                dlStatus = if (clean.length >= 8) RiderKycDocStatus.VERIFIED.name else draft.dlStatus
                            )
                        )
                    },
                    label = { Text("Driving Licence (DL) Number *") },
                    placeholder = { Text("MH12 20220012345") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rider_onb_dl_input")
                )
                KycUploadStatusRow(
                    title = "Driving Licence Photo",
                    status = draft.dlStatusEnum,
                    testTag = "rider_upload_dl",
                    onUploadClick = { launchDocUpload("DL") }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.vehicleRcNumber,
                        onValueChange = { input ->
                            val clean = input.uppercase().take(16)
                            onUpdateDraft(
                                draft.copy(
                                    vehicleRcNumber = clean,
                                    rcStatus = if (clean.length >= 6) RiderKycDocStatus.SUBMITTED.name else draft.rcStatus
                                )
                            )
                        },
                        label = { Text("Vehicle RC No *") },
                        placeholder = { Text("MH12AB1234") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rider_onb_rc_input")
                    )
                    OutlinedTextField(
                        value = draft.vehicleInsuranceNumber,
                        onValueChange = { input ->
                            val clean = input.uppercase().take(24)
                            onUpdateDraft(
                                draft.copy(
                                    vehicleInsuranceNumber = clean,
                                    insuranceStatus = if (clean.length >= 6) RiderKycDocStatus.SUBMITTED.name else draft.insuranceStatus
                                )
                            )
                        },
                        label = { Text("Insurance Policy *") },
                        placeholder = { Text("POL-998812") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rider_onb_insurance_input")
                    )
                }
                KycUploadStatusRow(
                    title = "Vehicle RC Photo",
                    status = draft.rcStatusEnum,
                    testTag = "rider_upload_rc",
                    onUploadClick = { launchDocUpload("RC") }
                )
                KycUploadStatusRow(
                    title = "Active Vehicle Insurance Copy",
                    status = draft.insuranceStatusEnum,
                    testTag = "rider_upload_insurance",
                    onUploadClick = { launchDocUpload("INSURANCE") }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HerbEmerald.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = HerbEmerald)
                        Column {
                            Text(
                                text = "Exempt for ${draft.vehicleEnum.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = HerbEmerald
                            )
                            Text(
                                text = "No Driving Licence, Vehicle RC, or Motor Insurance is required for Bicycle or In-App EV Rental partners.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 4. Live Selfie Facial Verification
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = EmberSaffron)
                        Column {
                            Text("Live Selfie (Facial Verification) *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Matched against Aadhaar photo via automated OCR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = draft.selfieStatusEnum.label.uppercase(),
                            accent = if (draft.selfieStatusEnum == RiderKycDocStatus.PENDING) BrassAmber else HerbEmerald
                        )
                        OutlinedButton(
                            onClick = { launchDocUpload("SELFIE") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("rider_upload_selfie")
                        ) {
                            Text(if (draft.selfieStatusEnum == RiderKycDocStatus.PENDING) "Upload" else "Retake", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            validationError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelMedium, color = ChiliCrimson)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(0.4f)
                        .height(48.dp)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = {
                        when {
                            draft.aadhaarMasked.isBlank() || draft.aadhaarStatusEnum == RiderKycDocStatus.PENDING ->
                                validationError = "Enter 12-digit Aadhaar and upload photo."
                            draft.panNumber.length != 10 || draft.panStatusEnum == RiderKycDocStatus.PENDING ->
                                validationError = "Enter valid 10-character PAN and upload photo."
                            draft.bankAccountMask.isBlank() || draft.ifscCode.length != 11 || draft.bankStatusEnum == RiderKycDocStatus.PENDING ->
                                validationError = "Enter Bank Account, 11-char IFSC & upload cheque/passbook."
                            draft.vehicleEnum.requiresLicenseAndRc &&
                                (draft.dlStatusEnum == RiderKycDocStatus.PENDING ||
                                    draft.rcStatusEnum == RiderKycDocStatus.PENDING ||
                                    draft.insuranceStatusEnum == RiderKycDocStatus.PENDING) ->
                                validationError = "Motorbike/Scooter partners must submit DL, RC & Vehicle Insurance."
                            draft.selfieStatusEnum == RiderKycDocStatus.PENDING ->
                                validationError = "Please upload a live selfie for facial verification."
                            else -> {
                                validationError = null
                                onContinueStep4(draft.copy(currentStep = maxOf(draft.currentStep, 4L)))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(48.dp)
                        .testTag("rider_onb_step3_next")
                ) {
                    Text("Submit KYC & Pay Fee →")
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(text: String, verified: Boolean) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (verified) HerbEmerald else ChiliCrimson,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun KycUploadStatusRow(
    title: String,
    status: RiderKycDocStatus,
    testTag: String,
    onUploadClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Filled.UploadFile,
                contentDescription = null,
                tint = if (status == RiderKycDocStatus.PENDING) MaterialTheme.colorScheme.onSurfaceVariant else HerbEmerald,
                modifier = Modifier.size(16.dp)
            )
            Text(title, style = MaterialTheme.typography.bodySmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
                text = status.label.uppercase(),
                accent = when (status) {
                    RiderKycDocStatus.VERIFIED -> HerbEmerald
                    RiderKycDocStatus.SUBMITTED -> CobaltDispatch
                    RiderKycDocStatus.PENDING -> BrassAmber
                }
            )
            OutlinedButton(
                onClick = onUploadClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(if (status == RiderKycDocStatus.PENDING) "Upload" else "Replace", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
