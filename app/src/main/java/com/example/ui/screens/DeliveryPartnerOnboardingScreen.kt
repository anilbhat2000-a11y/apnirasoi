package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryPartnerApplication
import com.example.data.KitFulfillmentMode
import com.example.data.OnboardingPaymentMode
import com.example.data.RiderBgvStatus
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

private data class OnboardingStepSpec(
    val number: Int,
    val title: String,
    val eta: String
)

private val riderOnboardingSteps = listOf(
    OnboardingStepSpec(1, "Eligibility & OTP", "2 min"),
    OnboardingStepSpec(2, "Zone & Vehicle", "2 min"),
    OnboardingStepSpec(3, "Digital KYC", "5 min"),
    OnboardingStepSpec(4, "Onboarding Fee", "2 min"),
    OnboardingStepSpec(5, "Kit & Training", "10 min"),
    OnboardingStepSpec(6, "BGV & Go Live", "24–48h")
)

@Composable
fun DeliveryPartnerOnboardingScreen(
    existingApplication: DeliveryPartnerApplication?,
    defaultRiderName: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveApplication: (DeliveryPartnerApplication, String) -> Unit,
    onAdminApproveBgv: (DeliveryPartnerApplication) -> Unit,
    onGoLiveRiderMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember(existingApplication?.id, existingApplication?.updatedAt) {
        mutableStateOf(
            existingApplication ?: DeliveryPartnerApplication(
                fullName = defaultRiderName.substringBefore(" (").trim(),
                ageYears = 23L,
                city = "Pune",
                deliveryZone = "Hadapsar"
            )
        )
    }

    var activeStep by remember(existingApplication?.currentStep) {
        mutableIntStateOf((existingApplication?.currentStep?.toInt() ?: 1).coerceIn(1, 6))
    }

    LaunchedEffect(existingApplication) {
        if (existingApplication != null) {
            draft = existingApplication
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Progress Header & Step Chips
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delivery Partner Registration",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Step $activeStep of 6 • ${riderOnboardingSteps[activeStep - 1].title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = draft.bgvEnum.shortLabel.uppercase(),
                            accent = when (draft.bgvEnum) {
                                RiderBgvStatus.APPROVED -> HerbEmerald
                                RiderBgvStatus.BGV_IN_PROGRESS -> CobaltDispatch
                                RiderBgvStatus.REJECTED -> ChiliCrimson
                                RiderBgvStatus.DRAFT -> EmberSaffron
                            }
                        )
                    }

                    LinearProgressIndicator(
                        progress = { activeStep / 6f },
                        color = HerbEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(riderOnboardingSteps, key = { it.number }) { step ->
                            val reached = step.number <= maxOf(draft.currentStep.toInt(), activeStep)
                            FilterChip(
                                selected = activeStep == step.number,
                                onClick = {
                                    if (reached || isAdmin) {
                                        activeStep = step.number
                                    }
                                },
                                label = {
                                    Text("${step.number}. ${step.title} (${step.eta})")
                                },
                                modifier = Modifier.testTag("rider_onb_step_chip_${step.number}")
                            )
                        }
                    }
                }
            }
        }

        // Active Step Form Card
        item {
            when (activeStep) {
                1 -> Step1EligibilityAndMobileCard(
                    draft = draft,
                    onUpdateDraft = { draft = it },
                    onContinueStep2 = { updated ->
                        draft = updated
                        activeStep = 2
                        onSaveApplication(updated, "Step 1 verified! Select your Pune zone & vehicle.")
                    }
                )

                2 -> Step2CityZoneVehicleCard(
                    draft = draft,
                    onUpdateDraft = { draft = it },
                    onBack = { activeStep = 1 },
                    onContinueStep3 = { updated ->
                        draft = updated
                        activeStep = 3
                        onSaveApplication(updated, "Zone (${updated.deliveryZone}) & ${updated.vehicleEnum.shortLabel} saved.")
                    }
                )

                3 -> Step3DigitalKycCard(
                    draft = draft,
                    onUpdateDraft = { draft = it },
                    onBack = { activeStep = 2 },
                    onContinueStep4 = { updated ->
                        draft = updated
                        activeStep = 4
                        onSaveApplication(updated, "Digital KYC & live selfie verified! Proceed to onboarding fee.")
                    }
                )

                4 -> Step4OnboardingFeeCard(
                    draft = draft,
                    isBusy = isBusy,
                    onUpdateDraft = { draft = it },
                    onBack = { activeStep = 3 },
                    onPayAndUnlockKit = { updated ->
                        draft = updated
                        activeStep = 5
                        onSaveApplication(updated, "In-app receipt ${updated.feeReceiptId} generated! Order your delivery kit.")
                    }
                )

                5 -> Step5KitAndTrainingCard(
                    draft = draft,
                    isBusy = isBusy,
                    onUpdateDraft = { draft = it },
                    onBack = { activeStep = 4 },
                    onSubmitForBgv = { updated ->
                        draft = updated
                        activeStep = 6
                        onSaveApplication(updated, "Kit ordered & 100% training done! Profile submitted for BGV (24–48 hrs).")
                    }
                )

                else -> Step6BgvAndGoLiveCard(
                    draft = draft,
                    isAdmin = isAdmin,
                    isBusy = isBusy,
                    onEditApplication = { activeStep = 1 },
                    onAdminApproveBgv = { onAdminApproveBgv(draft) },
                    onGoLiveRiderMode = onGoLiveRiderMode
                )
            }
        }

        // Section 3: Post-Registration Operational Mechanics Card (Always Visible Reference)
        item {
            PostRegistrationOperationalMechanicsCard()
        }
    }
}

@Composable
private fun Step4OnboardingFeeCard(
    draft: DeliveryPartnerApplication,
    isBusy: Boolean,
    onUpdateDraft: (DeliveryPartnerApplication) -> Unit,
    onBack: () -> Unit,
    onPayAndUnlockKit: (DeliveryPartnerApplication) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.55f))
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
                    text = "Step 4 • One-Time Onboarding & Kit Fee",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = "2 MIN", accent = BrassAmber)
            }

            // Anti-Fraud Digital-Only Warning
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ChiliCrimson.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = ChiliCrimson, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Safety Notice: ApniRasoi ONLY accepts digital payments inside this app (UPI, Debit Card, or Net Banking). Never pay cash to any third-party agent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("City & Vehicle", style = MaterialTheme.typography.bodySmall)
                        Text("${draft.city} (${draft.deliveryZone}) • ${draft.vehicleEnum.shortLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Kit Included", style = MaterialTheme.typography.bodySmall)
                        Text("2 T-Shirts + Thermal Tiffin Bag", style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("One-Time Onboarding Fee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "₹${draft.onboardingFeeRupees}",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmberSaffron
                        )
                    }
                }
            }

            Text("Select In-App Digital Payment Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OnboardingPaymentMode.entries) { mode ->
                    FilterChip(
                        selected = draft.paymentModeEnum == mode,
                        onClick = { onUpdateDraft(draft.copy(feePaymentMode = mode.name)) },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("rider_fee_mode_${mode.name.lowercase()}")
                    )
                }
            }

            if (draft.feePaid && draft.feeReceiptId.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HerbEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = HerbEmerald)
                        Column {
                            Text("In-App Payment Receipt Confirmed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = HerbEmerald)
                            Text(
                                text = "Receipt: ${draft.feeReceiptId} • ₹${draft.onboardingFeeRupees} via ${draft.paymentModeEnum.label}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(0.38f)
                        .height(48.dp)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = {
                        val receiptId = draft.feeReceiptId.ifBlank {
                            "APNR-ONB-${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"
                        }
                        onPayAndUnlockKit(
                            draft.copy(
                                feePaid = true,
                                feeReceiptId = receiptId,
                                currentStep = maxOf(draft.currentStep, 5L)
                            )
                        )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                    modifier = Modifier
                        .weight(0.62f)
                        .height(48.dp)
                        .testTag("rider_onb_step4_pay")
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (draft.feePaid) "Continue to Kit & Training →" else "Pay ₹${draft.onboardingFeeRupees} Online")
                }
            }
        }
    }
}

@Composable
private fun Step5KitAndTrainingCard(
    draft: DeliveryPartnerApplication,
    isBusy: Boolean,
    onUpdateDraft: (DeliveryPartnerApplication) -> Unit,
    onBack: () -> Unit,
    onSubmitForBgv: (DeliveryPartnerApplication) -> Unit
) {
    var validationError by remember { mutableStateOf<String?>(null) }
    val sizes = remember { listOf("S", "M", "L", "XL", "XXL") }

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
                    text = "Step 5 • Delivery Kit & App Training",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = "10 MIN", accent = CobaltDispatch)
            }

            // Kit Delivery Method
            Text("Order ApniRasoi T-Shirts & Insulated Delivery Bag", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KitFulfillmentMode.entries.forEach { mode ->
                    FilterChip(
                        selected = draft.kitFulfillmentEnum == mode,
                        onClick = { onUpdateDraft(draft.copy(kitFulfillmentMode = mode.name)) },
                        label = { Text(if (mode == KitFulfillmentMode.COURIER) "Courier Delivery" else "Pune Hub Pickup") },
                        modifier = Modifier.testTag("rider_kit_mode_${mode.name.lowercase()}")
                    )
                }
            }

            if (draft.kitFulfillmentEnum == KitFulfillmentMode.COURIER) {
                OutlinedTextField(
                    value = draft.kitShippingAddress,
                    onValueChange = {
                        validationError = null
                        onUpdateDraft(draft.copy(kitShippingAddress = it))
                    },
                    label = { Text("Shipping Address for Delivery Kit (Pune) *") },
                    placeholder = { Text("Flat / Lane, ${draft.deliveryZone}, Pune 411xxx") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rider_kit_address_input")
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CobaltDispatch.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = CobaltDispatch)
                        Column {
                            Text("Selected Pune Onboarding Hub", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(draft.kitPickupHub, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("T-Shirt Size:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sizes) { sz ->
                        FilterChip(
                            selected = draft.tshirtSize == sz,
                            onClick = { onUpdateDraft(draft.copy(tshirtSize = sz)) },
                            label = { Text(sz) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // In-App Training Modules (must reach 100%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mandatory In-App Training Modules", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                StatusPill(
                    text = "${draft.trainingPercent}% COMPLETE",
                    accent = if (draft.trainingPercent == 100) HerbEmerald else EmberSaffron
                )
            }
            LinearProgressIndicator(
                progress = { draft.trainingPercent / 100f },
                color = HerbEmerald,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            TrainingModuleCheckboxRow(
                title = "1. Order Pickup & Spill-Proof Steel Tiffin Loading",
                subtitle = "Verify order number at home kitchen, check tamper seal, keep steel tiffins upright in thermal bag.",
                checked = draft.trainingPickupDone,
                testTag = "rider_training_pickup",
                onCheckedChange = {
                    validationError = null
                    onUpdateDraft(draft.copy(trainingPickupDone = it))
                }
            )
            TrainingModuleCheckboxRow(
                title = "2. Courteous Customer Handoff & OTP Delivery",
                subtitle = "Call on arrival, verify 4-digit OTP before marking delivered, and collect empty returnable steel tiffins cleanly.",
                checked = draft.trainingHandoffDone,
                testTag = "rider_training_handoff",
                onCheckedChange = {
                    validationError = null
                    onUpdateDraft(draft.copy(trainingHandoffDone = it))
                }
            )
            TrainingModuleCheckboxRow(
                title = "3. Road Safety, Helmet Rule & Monsoon Shield",
                subtitle = "Wear ISI helmet, follow speed limits (zero rating pressure for safe driving), and activate Monsoon Shield in rain.",
                checked = draft.trainingSafetyDone,
                testTag = "rider_training_safety",
                onCheckedChange = {
                    validationError = null
                    onUpdateDraft(draft.copy(trainingSafetyDone = it))
                }
            )

            validationError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelMedium, color = ChiliCrimson)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(0.35f)
                        .height(48.dp)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = {
                        when {
                            draft.kitFulfillmentEnum == KitFulfillmentMode.COURIER && draft.kitShippingAddress.trim().length < 8 ->
                                validationError = "Enter your complete Pune shipping address for kit courier delivery."
                            draft.trainingPercent < 100 ->
                                validationError = "Complete all 3 in-app training modules (100%) to enter BGV."
                            else -> {
                                validationError = null
                                onSubmitForBgv(
                                    draft.copy(
                                        kitOrdered = true,
                                        currentStep = 6L,
                                        bgvStatus = if (draft.bgvEnum == RiderBgvStatus.APPROVED) {
                                            RiderBgvStatus.APPROVED.name
                                        } else {
                                            RiderBgvStatus.BGV_IN_PROGRESS.name
                                        }
                                    )
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                    modifier = Modifier
                        .weight(0.65f)
                        .height(48.dp)
                        .testTag("rider_onb_step5_submit_bgv")
                ) {
                    Text("Order Kit & Start BGV →")
                }
            }
        }
    }
}

@Composable
private fun TrainingModuleCheckboxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(10.dp),
        color = if (checked) HerbEmerald.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (checked) HerbEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = if (checked) HerbEmerald else CobaltDispatch, modifier = Modifier.size(16.dp))
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Step6BgvAndGoLiveCard(
    draft: DeliveryPartnerApplication,
    isAdmin: Boolean,
    isBusy: Boolean,
    onEditApplication: () -> Unit,
    onAdminApproveBgv: () -> Unit,
    onGoLiveRiderMode: () -> Unit
) {
    val accent = when (draft.bgvEnum) {
        RiderBgvStatus.APPROVED -> HerbEmerald
        RiderBgvStatus.BGV_IN_PROGRESS -> CobaltDispatch
        RiderBgvStatus.REJECTED -> ChiliCrimson
        RiderBgvStatus.DRAFT -> EmberSaffron
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f))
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = accent)
                    Text(
                        text = "Step 6 • Background Verification & Go Live",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPill(text = draft.bgvEnum.shortLabel.uppercase(), accent = accent)
            }

            Text(
                text = when (draft.bgvEnum) {
                    RiderBgvStatus.APPROVED ->
                        "Your ApniRasoi Delivery Partner ID is active in ${draft.deliveryZone}, Pune! Toggle Online on the live map dashboard to start receiving order pings."
                    RiderBgvStatus.BGV_IN_PROGRESS ->
                        "Automated Background Verification (BGV) is in progress (typically 24–48 hours). Your Aadhaar, PAN, bank account, selfie, kit order (${draft.feeReceiptId}), and 100% training are submitted."
                    RiderBgvStatus.REJECTED ->
                        "Action needed: ${draft.reviewNote.ifBlank { "Please re-check your uploaded KYC documents and re-submit." }}"
                    RiderBgvStatus.DRAFT ->
                        "Complete Steps 1–5 to submit your profile for Background Verification."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Milestone Verification Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MilestoneTick("Zone & Vehicle: ${draft.deliveryZone}, Pune • ${draft.vehicleEnum.label}", true)
                    MilestoneTick("Digital KYC & Live Selfie: ${if (draft.isKycComplete) "Submitted / Verified" else "Incomplete"}", draft.isKycComplete)
                    MilestoneTick("Onboarding Fee Receipt: ${draft.feeReceiptId.ifBlank { "Pending" }}", draft.feePaid)
                    MilestoneTick("Delivery Kit & Training: ${draft.trainingPercent}% Complete", draft.kitOrdered && draft.trainingPercent == 100)
                }
            }

            if (draft.bgvEnum == RiderBgvStatus.APPROVED) {
                Button(
                    onClick = onGoLiveRiderMode,
                    colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rider_onb_go_live_button")
                ) {
                    Text("Go Live • Open Map & Toggle Online →")
                }
            } else {
                if (isAdmin && draft.bgvEnum == RiderBgvStatus.BGV_IN_PROGRESS) {
                    Button(
                        onClick = onAdminApproveBgv,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rider_onb_admin_approve_button")
                    ) {
                        Text("Admin: Approve BGV & Activate Rider ID Now")
                    }
                }
                OutlinedButton(
                    onClick = onEditApplication,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Review / Edit Submitted Registration Details")
                }
            }
        }
    }
}

@Composable
private fun MilestoneTick(label: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (done) HerbEmerald else BrassAmber,
            modifier = Modifier.size(15.dp)
        )
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun PostRegistrationOperationalMechanicsCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Partner Benefits & Operational Mechanics",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = "ZERO EXTRA COST", accent = HerbEmerald)
            }

            OperationalPerkRow(
                icon = Icons.Filled.Schedule,
                tint = CobaltDispatch,
                title = "Shift Flexibility (No Mandatory Hours)",
                body = "Log in anytime during lunch (12–3 PM), dinner (7–10 PM), or weekend peaks to maximize surge incentives."
            )
            OperationalPerkRow(
                icon = Icons.Filled.AccountBalanceWallet,
                tint = EmberSaffron,
                title = "Transparent Payout Structure",
                body = "Base per-order fee (₹35) + Distance pay (₹8/km) + Peak-hour surge bonuses + 100% Customer Tips — withdraw instantly via UPI or weekly bank transfer."
            )
            OperationalPerkRow(
                icon = Icons.Filled.HealthAndSafety,
                tint = HerbEmerald,
                title = "Free Accidental & Medical Insurance",
                body = "Active partners automatically receive ₹5L accidental & ₹1L medical insurance coverage during active login hours at ₹0 extra cost."
            )
        }
    }
}

@Composable
private fun OperationalPerkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(top = 2.dp).size(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
