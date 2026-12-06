package com.example.auth

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.KitchenPartnerSignupDraft
import com.example.data.PartnerSignupDishDraft
import com.example.data.PortalRole
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay

enum class AuthPortalRole(
    val portalRole: PortalRole,
    val title: String,
    val shortTitle: String,
    val indianTagline: String,
    val description: String,
    val loginButtonLabel: String,
    val signUpButtonLabel: String,
    val icon: ImageVector,
    val accentColor: Color,
    @DrawableRes val bannerRes: Int,
    val highlights: List<String>,
    val namePlaceholder: String,
    val extraFieldLabel: String,
    val extraFieldPlaceholder: String
) {
    CUSTOMER(
        portalRole = PortalRole.CUSTOMER,
        title = "Customer Portal",
        shortTitle = "Customer",
        indianTagline = "Ghar Ka Khaana Order Karein",
        description = "Fresh home-cooked thalis, daily steel dabba tiffins & Jain / regional meals at exact counter prices.",
        loginButtonLabel = "Customer Log In",
        signUpButtonLabel = "Customer Sign Up",
        icon = Icons.Filled.Storefront,
        accentColor = EmberSaffron,
        bannerRes = R.drawable.img_indian_feast_banner_1796530929661,
        highlights = listOf("₹0 Platform Fee", "Steel Tiffin Return", "15m Human Help"),
        namePlaceholder = "e.g., Priya Sharma",
        extraFieldLabel = "City / Locality (Optional)",
        extraFieldPlaceholder = "e.g., Vijay Nagar, Indore"
    ),
    KITCHEN_OWNER(
        portalRole = PortalRole.CHEF_KDS,
        title = "Kitchen Owner & Home Chef",
        shortTitle = "Kitchen Owner",
        indianTagline = "Apni Rasoi Partner Banein",
        description = "Launch your home kitchen or cloud kitchen with flat 5% low fee, pre-order slots & monthly tiffin subscribers.",
        loginButtonLabel = "Partner Log In",
        signUpButtonLabel = "Register Kitchen",
        icon = Icons.Filled.Restaurant,
        accentColor = HerbEmerald,
        bannerRes = R.drawable.img_indian_chef_kitchen_banner_1796566394045,
        highlights = listOf("Flat 5% Commission", "Pre-Order Cutoffs", "Live Kitchen Cam"),
        namePlaceholder = "e.g., Chef Sunita Verma",
        extraFieldLabel = "Kitchen / Rasoi Name",
        extraFieldPlaceholder = "e.g., Sunita Maa Ki Rasoi"
    ),
    DELIVERY_RIDER(
        portalRole = PortalRole.DELIVERY,
        title = "Delivery Partner Portal",
        shortTitle = "Rider",
        indianTagline = "Pune Hyperlocal Tiffin Fleet",
        description = "Accept verified Pune kitchen dispatches, stream live GPS tracking, collect 100% customer tips & withdraw payouts instantly.",
        loginButtonLabel = "Rider Log In",
        signUpButtonLabel = "Rider Sign Up",
        icon = Icons.Filled.DeliveryDining,
        accentColor = BrassAmber,
        bannerRes = R.drawable.img_pune_rider_dispatch_1796566393202,
        highlights = listOf("100% Tips Kept", "Live Pune Maps", "Instant Payout"),
        namePlaceholder = "e.g., Rohan Verma",
        extraFieldLabel = "Vehicle / Pune Hub (Optional)",
        extraFieldPlaceholder = "e.g., EV Scooter • Kothrud / Baner"
    ),
    ADMIN(
        portalRole = PortalRole.ADMIN,
        title = "Admin Command Portal",
        shortTitle = "Admin",
        indianTagline = "Authorized Operations & Governance",
        description = "Approve FSSAI home chefs, settle weekly partner payouts with UTR, monitor Pune SLA & resolve grievance tickets.",
        loginButtonLabel = "Admin Log In",
        signUpButtonLabel = "Admin Sign Up",
        icon = Icons.Filled.AdminPanelSettings,
        accentColor = CobaltDispatch,
        bannerRes = R.drawable.img_apnirasoi_ops_banner_1796566428023,
        highlights = listOf("FSSAI KYC Desk", "Payout Settlements", "Platform Governance"),
        namePlaceholder = "e.g., Rajesh Kulkarni",
        extraFieldLabel = "Admin Hub / Zone (Optional)",
        extraFieldPlaceholder = "e.g., Pune Central Ops"
    )
}

internal data class CountryDialOption(val code: String, val label: String)

internal val countryDialOptions = listOf(
    CountryDialOption("+91", "🇮🇳 IN +91"),
    CountryDialOption("+971", "UAE +971"),
    CountryDialOption("+1", "US/CA +1"),
    CountryDialOption("+44", "UK +44"),
    CountryDialOption("+61", "AU +61")
)

/**
 * Properly framed, balanced circular ApniRasoi emblem medallion with warm Indian gold-terracotta double ring.
 */
@Composable
fun ApniRasoiLogoMedallion(
    size: Dp,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 3.dp,
    shadowElevation: Dp = 10.dp
) {
    Surface(
        color = Color(0xFFFFF9F2),
        shape = CircleShape,
        shadowElevation = shadowElevation,
        modifier = modifier
            .size(size)
            .border(
                width = ringWidth,
                brush = Brush.linearGradient(
                    colors = listOf(BrassAmber, EmberSaffron, BrassAmber)
                ),
                shape = CircleShape
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(ringWidth)
                .clip(CircleShape)
                .background(Color(0xFFFFF9F2)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_apnirasoi_badge),
                contentDescription = "ApniRasoi — Ghar Se, Dil Se logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (size <= 56.dp) 1.dp else 2.dp)
                    .clip(CircleShape)
            )
        }
    }
}

/**
 * Subtle Indian festive toran / marigold arch decorative divider rendered via Compose Canvas.
 */
@Composable
fun IndianToranDivider(
    modifier: Modifier = Modifier,
    accentColor: Color = EmberSaffron,
    goldColor: Color = BrassAmber
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val archCount = 9
        val archWidth = size.width / archCount
        val midY = 3.dp.toPx()
        val dipY = size.height - 4.dp.toPx()

        drawLine(
            color = goldColor.copy(alpha = 0.55f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.2.dp.toPx()
        )

        val path = Path()
        for (i in 0 until archCount) {
            val startX = i * archWidth
            val endX = startX + archWidth
            val ctrlX = startX + archWidth / 2f
            path.moveTo(startX, midY)
            path.quadraticTo(ctrlX, dipY, endX, midY)
            drawCircle(
                color = if (i % 2 == 0) accentColor else goldColor,
                radius = 2.4.dp.toPx(),
                center = Offset(ctrlX, dipY - 1.5.dp.toPx())
            )
        }
        drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.65f),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}

@Composable
fun RoleDedicatedAuthPage(
    role: AuthPortalRole,
    initialSignUpMode: Boolean,
    guestCartItemCount: Int = 0,
    checkoutTriggered: Boolean = false,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSwitchRole: (AuthPortalRole) -> Unit,
    onBackToLanding: () -> Unit,
    onAuthSuccess: (PortalRole, KitchenPartnerSignupDraft?) -> Unit
) {
    val context = LocalContext.current
    val deviceTrust = remember(context) { DeviceTrustFingerprinter.capture(context) }
    val isUnifiedCustomerAuth = role == AuthPortalRole.CUSTOMER

    var isSignUpMode by remember(role, initialSignUpMode) { mutableStateOf(initialSignUpMode) }
    var preferWhatsAppUpdates by remember { mutableStateOf(true) }
    var fullName by remember { mutableStateOf("") }
    var extraRoleField by remember { mutableStateOf("") }
    var organisationName by remember { mutableStateOf("") }
    var gstNumber by remember { mutableStateOf("") }
    var fssaiOptional by remember { mutableStateOf("") }
    var partnerEmailId by remember { mutableStateOf("") }
    var partnerAddress by remember { mutableStateOf("") }
    var partnerBio40Words by remember { mutableStateOf("") }
    var partnerDishes by remember { mutableStateOf<List<PartnerSignupDishDraft>>(emptyList()) }
    var selectedDial by remember { mutableStateOf(countryDialOptions.first()) }
    var localPhone by remember { mutableStateOf("") }

    // OTP verification state
    var verificationId by remember(role) { mutableStateOf<String?>(null) }
    var resendToken by remember(role) { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpCode by remember(role) { mutableStateOf("") }
    var resendCountdownSec by remember(role) { mutableIntStateOf(0) }

    var isPhoneLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(role) { mutableStateOf<String?>(null) }
    var infoMessage by remember(role) { mutableStateOf<String?>(null) }

    LaunchedEffect(resendCountdownSec) {
        if (resendCountdownSec > 0) {
            delay(1000L)
            resendCountdownSec -= 1
        }
    }

    val cleanDigits = localPhone.filter { it.isDigit() }
    val fullE164Number = "${selectedDial.code}$cleanDigits"
    val isOtpStage = verificationId != null
    val isKitchenPartnerSignup = role == AuthPortalRole.KITCHEN_OWNER && isSignUpMode

    fun validatePartnerSignupForm(requirePhone: Boolean): String? {
        if (!isKitchenPartnerSignup) return null
        if (organisationName.trim().length < 2) return "Please enter your Organisation Name."
        if (extraRoleField.trim().length < 2) return "Please enter the Name of your Kitchen."
        if (gstNumber.isNotBlank() && gstNumber.length != 15) return "GST Number should be 15 characters (or leave blank if exempt)."
        if (fullName.trim().length < 2) return "Please enter the Contact Person Name."
        if (requirePhone && cleanDigits.length < 7) return "Please enter a valid Contact Number."
        val email = partnerEmailId.trim()
        if (!email.contains("@") || !email.contains(".")) return "Please enter a valid Email ID."
        if (partnerAddress.trim().length < 8) return "Please enter your complete Kitchen Address."
        val words = countWords(partnerBio40Words)
        if (words == 0) return "Please define your kitchen profile (up to 40 words)."
        if (words > 40) return "Please keep your kitchen profile within 40 words (currently $words words)."
        if (partnerDishes.isEmpty()) return "Please add at least 1 dish that you want to sell on ApniRasoi."
        return null
    }

    fun buildPartnerDraftOrNull(): KitchenPartnerSignupDraft? {
        if (!isKitchenPartnerSignup) return null
        val contactPhoneText = if (cleanDigits.length >= 7) fullE164Number else localPhone.trim()
        return KitchenPartnerSignupDraft(
            organisationName = organisationName.trim(),
            kitchenName = extraRoleField.trim(),
            gstNumber = gstNumber.trim().uppercase(),
            fssaiLicense = fssaiOptional.trim().ifEmpty { "FSSAI-PENDING" },
            contactPersonName = fullName.trim(),
            contactNumber = contactPhoneText,
            emailId = partnerEmailId.trim(),
            address = partnerAddress.trim(),
            profileBio40Words = partnerBio40Words.trim(),
            dishes = partnerDishes
        )
    }

    val signupDisplayName = remember(fullName, extraRoleField, role) {
        val baseName = fullName.trim()
        val extra = extraRoleField.trim()
        when {
            baseName.isEmpty() -> null
            role == AuthPortalRole.KITCHEN_OWNER && extra.isNotEmpty() -> "$baseName • $extra"
            else -> baseName
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .imePadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Role-Specific Indian Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = role.bannerRes),
                    contentDescription = "${role.title} banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xA81D110A),
                                    Color(0x8824140B),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )

                // Top Navigation Bar over Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0xCC24150C),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.55f))
                    ) {
                        IconButton(
                            onClick = onBackToLanding,
                            modifier = Modifier.testTag("role_auth_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to ApniRasoi landing page",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        color = role.accentColor.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = role.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = role.shortTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    ApniRasoiLogoMedallion(
                        size = 46.dp,
                        ringWidth = 2.dp,
                        shadowElevation = 6.dp
                    )
                }

                // Role Hero Title at bottom of banner
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = role.indianTagline.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = BrassAmber,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = role.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("role_auth_title_${role.name.lowercase()}")
                    )
                    Text(
                        text = role.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IndianToranDivider(
                accentColor = role.accentColor,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Role Perks Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(role.highlights) { perk ->
                    Surface(
                        color = role.accentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, role.accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "✦ $perk",
                            style = MaterialTheme.typography.labelSmall,
                            color = role.accentColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (checkoutTriggered && guestCartItemCount > 0) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = HerbEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_auth_trigger_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "$guestCartItemCount dish${if (guestCartItemCount > 1) "es" else ""} waiting in your bag — verify via 10-digit OTP or Google to continue to checkout.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Login / Sign Up Switcher (Hidden for Customer because Customer uses Unified Auth Upsert)
                if (!isOtpStage && !isUnifiedCustomerAuth) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isSignUpMode,
                            onClick = {
                                isSignUpMode = false
                                errorMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("auth_mode_login")
                        ) {
                            Text(role.loginButtonLabel, maxLines = 1)
                        }
                        SegmentedButton(
                            selected = isSignUpMode,
                            onClick = {
                                isSignUpMode = true
                                errorMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("auth_mode_signup")
                        ) {
                            Text(role.signUpButtonLabel, maxLines = 1)
                        }
                    }
                }

                // Main Phone OTP + Role Signup Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, role.accentColor.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp
                ) {
                    AnimatedContent(
                        targetState = isOtpStage,
                        label = "RoleOtpTransition"
                    ) { inOtpStep ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            if (!inOtpStep) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = role.accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            isUnifiedCustomerAuth -> "Login or Sign Up (Unified)"
                                            isSignUpMode -> "Create ${role.shortTitle} Account"
                                            else -> "${role.shortTitle} Mobile OTP Login"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (isUnifiedCustomerAuth) {
                                        "Enter your 10-digit Indian mobile number (+91) or Continue with Google. Existing accounts sign in automatically; new numbers provision a fresh profile in one step."
                                    } else {
                                        "Verify with your Indian mobile number (+91) for instant OTP & WhatsApp updates."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (isUnifiedCustomerAuth) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CobaltDispatch.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("customer_unified_upsert_info")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "SMS RETRIEVER AUTO-OTP • DEVICE ABUSE SHIELD",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = CobaltDispatch
                                            )
                                            Text(
                                                text = "Device ${deviceTrust.deviceLabel} (${deviceTrust.fingerprintHash.take(12)}…) • ${deviceTrust.networkSignature}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                FilterChip(
                                    selected = preferWhatsAppUpdates,
                                    onClick = { preferWhatsAppUpdates = !preferWhatsAppUpdates },
                                    label = {
                                        Text(
                                            text = when {
                                                !preferWhatsAppUpdates -> "OTP via SMS Only (Tap for WhatsApp)"
                                                role == AuthPortalRole.KITCHEN_OWNER -> "WhatsApp New Order & Payout Alerts: ON"
                                                role == AuthPortalRole.DELIVERY_RIDER -> "WhatsApp Pune Dispatch & Earnings Alerts: ON"
                                                role == AuthPortalRole.ADMIN -> "WhatsApp Escalation & KYC Alerts: ON"
                                                else -> "SMS + WhatsApp OTP & Live Order Alerts: ON"
                                            },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.testTag("whatsapp_updates_chip")
                                )

                                if (isSignUpMode && !isUnifiedCustomerAuth) {
                                    if (isKitchenPartnerSignup) {
                                        KitchenPartnerSignupDetailsSection(
                                            organisationName = organisationName,
                                            onOrganisationNameChange = {
                                                organisationName = it
                                                errorMessage = null
                                            },
                                            kitchenName = extraRoleField,
                                            onKitchenNameChange = {
                                                extraRoleField = it
                                                errorMessage = null
                                            },
                                            gstNumber = gstNumber,
                                            onGstNumberChange = {
                                                gstNumber = it
                                                errorMessage = null
                                            },
                                            fssaiNumber = fssaiOptional,
                                            onFssaiNumberChange = { fssaiOptional = it },
                                            contactPersonName = fullName,
                                            onContactPersonNameChange = {
                                                fullName = it
                                                errorMessage = null
                                            },
                                            emailId = partnerEmailId,
                                            onEmailIdChange = {
                                                partnerEmailId = it
                                                errorMessage = null
                                            },
                                            kitchenAddress = partnerAddress,
                                            onKitchenAddressChange = {
                                                partnerAddress = it
                                                errorMessage = null
                                            },
                                            profileBio = partnerBio40Words,
                                            onProfileBioChange = {
                                                partnerBio40Words = it
                                                errorMessage = null
                                            },
                                            dishes = partnerDishes,
                                            onAddDish = { dish ->
                                                partnerDishes = partnerDishes + dish
                                                errorMessage = null
                                            },
                                            onRemoveDish = { dishId ->
                                                partnerDishes = partnerDishes.filterNot { it.id == dishId }
                                            }
                                        )
                                    } else {
                                        OutlinedTextField(
                                            value = fullName,
                                            onValueChange = { fullName = it },
                                            label = { Text("Full Name") },
                                            placeholder = { Text(role.namePlaceholder) },
                                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("signup_name_input")
                                        )

                                        OutlinedTextField(
                                            value = extraRoleField,
                                            onValueChange = { extraRoleField = it },
                                            label = { Text(role.extraFieldLabel) },
                                            placeholder = { Text(role.extraFieldPlaceholder) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = when (role) {
                                                        AuthPortalRole.KITCHEN_OWNER -> Icons.Filled.Restaurant
                                                        AuthPortalRole.DELIVERY_RIDER -> Icons.Filled.DeliveryDining
                                                        AuthPortalRole.ADMIN -> Icons.Filled.AdminPanelSettings
                                                        AuthPortalRole.CUSTOMER -> Icons.Filled.LocationCity
                                                    },
                                                    contentDescription = null
                                                )
                                            },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("signup_role_extra_input")
                                        )

                                        if (role == AuthPortalRole.DELIVERY_RIDER) {
                                            Surface(
                                                shape = MaterialTheme.shapes.medium,
                                                color = BrassAmber.copy(alpha = 0.1f),
                                                border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("rider_signup_eligibility_preview")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "6-Step Partner Registration & Eligibility",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "• Age 18+ with Android 6.0+ smartphone (min 2GB RAM)\n" +
                                                            "• Aadhaar (linked to mobile), PAN & Bank Account / IFSC\n" +
                                                            "• Motorbike: DL + RC + Insurance | Bicycle / EV Rental: No DL or RC needed\n" +
                                                            "• Steps after OTP: Pune Zone & Vehicle → Digital KYC + Live Selfie → Online Kit Fee (no cash to agents) → Kit & 100% Training → 24–48h BGV & Go Live\n" +
                                                            "• Includes flexible shifts & free accidental/medical insurance while online",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Country Code Chips (India +91 primary)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(countryDialOptions) { opt ->
                                        FilterChip(
                                            selected = selectedDial.code == opt.code,
                                            onClick = { selectedDial = opt },
                                            label = {
                                                Text(
                                                    text = opt.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = MonoFontFamily
                                                )
                                            }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = localPhone,
                                    onValueChange = { input ->
                                        localPhone = input.filter { it.isDigit() || it == ' ' || it == '-' }.take(15)
                                        errorMessage = null
                                    },
                                    label = {
                                        Text(if (isKitchenPartnerSignup) "Contact Number (OTP Verified) *" else "Mobile Number")
                                    },
                                    placeholder = { Text("98765 43210") },
                                    prefix = {
                                        Text(
                                            text = "${selectedDial.code} ",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = role.accentColor
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("phone_number_input")
                                )

                                AuthFeedbackBanners(errorMessage = errorMessage, infoMessage = infoMessage)

                                Button(
                                    onClick = {
                                        if (isKitchenPartnerSignup) {
                                            val validationErr = validatePartnerSignupForm(requirePhone = true)
                                            if (validationErr != null) {
                                                errorMessage = validationErr
                                                return@Button
                                            }
                                        } else {
                                            if (selectedDial.code == "+91" && cleanDigits.length != 10) {
                                                errorMessage = "Enter a valid 10-digit Indian mobile number."
                                                return@Button
                                            } else if (cleanDigits.length < 7) {
                                                errorMessage = "Enter a valid mobile number (at least 7 digits)."
                                                return@Button
                                            }
                                            if (isSignUpMode && !isUnifiedCustomerAuth && fullName.trim().length < 2) {
                                                errorMessage = "Please enter your name to create your ${role.shortTitle} account."
                                                return@Button
                                            }
                                        }
                                        errorMessage = null
                                        infoMessage = null
                                        isPhoneLoading = true
                                        sendPhoneOtp(
                                            context = context,
                                            e164PhoneNumber = fullE164Number,
                                            resendToken = null,
                                            displayNameForSignup = if (isSignUpMode && !isUnifiedCustomerAuth) signupDisplayName else null,
                                            scope = scope,
                                            onCodeSent = { verId, token ->
                                                isPhoneLoading = false
                                                verificationId = verId
                                                resendToken = token
                                                otpCode = ""
                                                resendCountdownSec = 60
                                                infoMessage = "6-digit OTP sent to $fullE164Number • Android SMS Retriever listening for auto-fill"
                                            },
                                            onAutoVerified = {
                                                isPhoneLoading = false
                                                onAuthSuccess(role.portalRole, buildPartnerDraftOrNull())
                                            },
                                            onError = { msg ->
                                                isPhoneLoading = false
                                                errorMessage = msg
                                            }
                                        )
                                    },
                                    enabled = !isPhoneLoading && !isGoogleLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("send_otp_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = role.accentColor,
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isPhoneLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Sending OTP...")
                                    } else {
                                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                isUnifiedCustomerAuth -> "Continue with OTP"
                                                isSignUpMode -> "Send ${role.shortTitle} Sign-Up OTP"
                                                else -> "Send ${role.shortTitle} Login OTP"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                // STEP 2: 6-DIGIT OTP VERIFICATION
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            verificationId = null
                                            otpCode = ""
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        modifier = Modifier.testTag("change_phone_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Change phone number")
                                    }
                                    Column {
                                        Text(
                                            text = "Enter 6-Digit OTP",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Sent to $fullE164Number",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = MonoFontFamily,
                                            color = role.accentColor
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(6) { index ->
                                        val char = otpCode.getOrNull(index)?.toString() ?: ""
                                        val isFocused = index == otpCode.length.coerceAtMost(5)
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                width = if (isFocused) 2.dp else 1.dp,
                                                color = if (char.isNotEmpty()) HerbEmerald
                                                else if (isFocused) role.accentColor
                                                else MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = char.ifEmpty { "•" },
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontFamily = MonoFontFamily,
                                                    color = if (char.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { input ->
                                        otpCode = input.filter { it.isDigit() }.take(6)
                                        errorMessage = null
                                    },
                                    label = { Text("Verification Code") },
                                    placeholder = { Text("123456") },
                                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("otp_code_input")
                                )

                                AuthFeedbackBanners(errorMessage = errorMessage, infoMessage = infoMessage)

                                Button(
                                    onClick = {
                                        val verId = verificationId ?: return@Button
                                        if (otpCode.length != 6) {
                                            errorMessage = "Please enter all 6 digits from your SMS."
                                            return@Button
                                        }
                                        errorMessage = null
                                        isPhoneLoading = true
                                        verifyPhoneOtp(
                                            verificationId = verId,
                                            otpCode = otpCode,
                                            displayNameForSignup = if (isSignUpMode) signupDisplayName else null,
                                            scope = scope,
                                            onSuccess = {
                                                isPhoneLoading = false
                                                onAuthSuccess(role.portalRole, buildPartnerDraftOrNull())
                                            },
                                            onError = { msg ->
                                                isPhoneLoading = false
                                                errorMessage = msg
                                            }
                                        )
                                    },
                                    enabled = !isPhoneLoading && otpCode.length == 6,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("verify_otp_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HerbEmerald,
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isPhoneLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Verifying...")
                                    } else {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Verify & Enter ${role.shortTitle} Portal",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (resendCountdownSec > 0) "Resend in ${resendCountdownSec}s" else "Didn't receive SMS?",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(
                                        enabled = resendCountdownSec == 0 && !isPhoneLoading,
                                        onClick = {
                                            errorMessage = null
                                            infoMessage = null
                                            isPhoneLoading = true
                                            sendPhoneOtp(
                                                context = context,
                                                e164PhoneNumber = fullE164Number,
                                                resendToken = resendToken,
                                                displayNameForSignup = if (isSignUpMode) signupDisplayName else null,
                                                scope = scope,
                                                onCodeSent = { verId, token ->
                                                    isPhoneLoading = false
                                                    verificationId = verId
                                                    resendToken = token
                                                    resendCountdownSec = 60
                                                    infoMessage = "New OTP resent to $fullE164Number"
                                                },
                                                onAutoVerified = {
                                                    isPhoneLoading = false
                                                    onAuthSuccess(role.portalRole, buildPartnerDraftOrNull())
                                                },
                                                onError = { msg ->
                                                    isPhoneLoading = false
                                                    errorMessage = msg
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("resend_otp_button")
                                    ) {
                                        Text("Resend OTP")
                                    }
                                }
                            }
                        }
                    }
                }

                // Divider between Phone OTP and Google Sign-In
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "  OR CONTINUE WITH GOOGLE  ",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                }

                // Provisioned Google Sign-In Button (Jetpack Credential Manager)
                OutlinedButton(
                    onClick = {
                        if (isKitchenPartnerSignup) {
                            val validationErr = validatePartnerSignupForm(requirePhone = false)
                            if (validationErr != null) {
                                errorMessage = validationErr
                                return@OutlinedButton
                            }
                        }
                        errorMessage = null
                        infoMessage = null
                        isGoogleLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isGoogleLoading = false
                                onAuthSuccess(role.portalRole, buildPartnerDraftOrNull())
                            },
                            onAuthError = { msg ->
                                isGoogleLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isGoogleLoading = false
                            }
                        )
                    },
                    enabled = !isGoogleLoading && !isPhoneLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.2.dp, role.accentColor.copy(alpha = 0.55f))
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Signing in with Google...")
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(role.accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Continue with Google as ${role.shortTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Quick Switch to Other Portals
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Need a different ApniRasoi portal?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AuthPortalRole.entries.filter { it != role }.forEach { other ->
                                OutlinedButton(
                                    onClick = { onSwitchRole(other) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("switch_portal_${other.name.lowercase()}"),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, other.accentColor.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = other.icon,
                                        contentDescription = null,
                                        tint = other.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = other.shortTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = other.accentColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
internal fun AuthFeedbackBanners(
    errorMessage: String?,
    infoMessage: String?
) {
    if (errorMessage != null) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
    if (infoMessage != null) {
        Surface(
            color = HerbEmerald.copy(alpha = 0.14f),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = infoMessage,
                style = MaterialTheme.typography.bodySmall,
                color = HerbEmerald,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
