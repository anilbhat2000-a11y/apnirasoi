package com.example.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.KitchenPartnerSignupDraft
import com.example.data.PortalRole
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CormorantFontFamily
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.KaushanScriptFontFamily
import com.example.ui.theme.MonoFontFamily

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import com.example.ui.theme.HerbEmerald

private data class AuthScreenRoute(
    val role: AuthPortalRole?,
    val startInSignUp: Boolean = false,
    val browsingAsGuest: Boolean = false,
    val checkoutTriggered: Boolean = false
)

@Composable
fun AuthScreen(
    onAuthSuccess: (PortalRole, KitchenPartnerSignupDraft?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var checkingSilent by remember { mutableStateOf(true) }
    var route by remember { mutableStateOf(AuthScreenRoute(role = null)) }
    var guestCart by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    BackHandler(enabled = route.role != null || route.browsingAsGuest) {
        route = AuthScreenRoute(role = null)
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                checkingSilent = false
                onAuthSuccess(PortalRole.CUSTOMER, null)
            },
            onUnauthenticated = {
                checkingSilent = false
            },
            scope = scope
        )
    }

    AnimatedContent(
        targetState = route,
        label = "ApniRasoiLandingToRoleAuth"
    ) { currentRoute ->
        val selectedRole = currentRoute.role
        when {
            currentRoute.browsingAsGuest -> {
                CustomerGuestBrowsingScreen(
                    guestCart = guestCart,
                    onUpdateGuestCart = { dishId, newQty ->
                        guestCart = if (newQty <= 0) guestCart - dishId else guestCart + (dishId to newQty)
                    },
                    onBackToLanding = { route = AuthScreenRoute(role = null) },
                    onTriggerCustomerAuth = { checkoutRequested ->
                        route = AuthScreenRoute(
                            role = AuthPortalRole.CUSTOMER,
                            startInSignUp = false,
                            browsingAsGuest = false,
                            checkoutTriggered = checkoutRequested
                        )
                    }
                )
            }
            selectedRole == null -> {
                ApniRasoiIndianLandingPage(
                    checkingSilent = checkingSilent,
                    guestCartCount = guestCart.values.sum(),
                    onBrowseAsGuest = {
                        route = AuthScreenRoute(role = null, browsingAsGuest = true)
                    },
                    onOpenRoleAuth = { role, signUp ->
                        route = AuthScreenRoute(role = role, startInSignUp = signUp)
                    }
                )
            }
            else -> {
                RoleDedicatedAuthPage(
                    role = selectedRole,
                    initialSignUpMode = currentRoute.startInSignUp,
                    guestCartItemCount = if (selectedRole == AuthPortalRole.CUSTOMER) guestCart.values.sum() else 0,
                    checkoutTriggered = currentRoute.checkoutTriggered,
                    credentialManager = credentialManager,
                    scope = scope,
                    onSwitchRole = { newRole ->
                        route = AuthScreenRoute(role = newRole, startInSignUp = currentRoute.startInSignUp)
                    },
                    onBackToLanding = {
                        route = if (currentRoute.checkoutTriggered) {
                            AuthScreenRoute(role = null, browsingAsGuest = true)
                        } else {
                            AuthScreenRoute(role = null)
                        }
                    },
                    onAuthSuccess = onAuthSuccess
                )
            }
        }
    }
}

@Composable
private fun ApniRasoiIndianLandingPage(
    checkingSilent: Boolean,
    guestCartCount: Int = 0,
    onBrowseAsGuest: () -> Unit,
    onOpenRoleAuth: (AuthPortalRole, Boolean) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val ambientBg = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF1A110C), Color(0xFF140D09), Color(0xFF1D130D))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFDF8), Color(0xFFFAF0E1), Color(0xFFF5E6D0))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. JHAROKHA-FRAMED BRASS THALI HERO + BRASS HALO MEDALLION
            HeritageHeroFrameSection()

            Spacer(Modifier.height(10.dp))

            // 2. EDITORIAL BRAND MASTHEAD (Cormorant Garamond + Kaushan Script)
            HeritageBrandMasthead()

            Spacer(Modifier.height(12.dp))

            HeritageLotusDivider(
                modifier = Modifier.padding(horizontal = 28.dp)
            )

            Spacer(Modifier.height(14.dp))

            // 3. ORNAMENTAL HERITAGE FRAME: KEY PILLARS + STORY BANNERS CAROUSEL
            HeritageOrnamentalFrame(
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HeritageTrustPillarsBar()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Why Pune Loves ApniRasoi",
                                fontFamily = CormorantFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Handcrafted kitchens, honest pricing",
                                fontFamily = BodyFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EmberSaffron.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, EmberSaffron.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "SWIPE →",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = EmberSaffron,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("landing_banners_carousel")
                    ) {
                        items(indianLandingBanners, key = { it.id }) { banner ->
                            LandingIndianBannerCard(banner = banner)
                        }
                    }
                }
            }

            // 3B. GUEST BROWSING ENTRY CARD (No Account Needed to Explore Kitchens & Menus)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, HerbEmerald.copy(alpha = 0.5f)),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INSTANT GUEST BROWSING",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = HerbEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Explore Pune Kitchens Without Signing Up",
                                fontFamily = CormorantFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = "Browse live menus, counter-parity prices, and delivery ETAs right away. Phone OTP or Google Sign-In only triggers when you tap Proceed to Pay.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onBrowseAsGuest,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HerbEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("landing_browse_as_guest_button")
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = if (guestCartCount > 0) {
                                "Resume Guest Browsing ($guestCartCount in Cart)"
                            } else {
                                "Browse Nearby Kitchens as Guest"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 4. DEDICATED PHOTO-BACKED ROLE PORTALS (Customer, Kitchen Owner, Rider & Admin)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "ENTER THE COLLECTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = EmberSaffron,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Choose Your Portal",
                        fontFamily = CormorantFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Tailored Sign-In & Sign-Up for Diners, Home Chefs, Riders & Admins",
                        fontFamily = BodyFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (checkingSilent) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmberSaffron
                            )
                            Text(
                                text = "Checking existing ApniRasoi session...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                AuthPortalRole.entries.forEach { role ->
                    PortalRoleEntryCard(
                        role = role,
                        enabled = !checkingSilent,
                        onLoginClick = { onOpenRoleAuth(role, false) },
                        onSignUpClick = { onOpenRoleAuth(role, true) }
                    )
                }

                // Warm Heritage Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IndianToranDivider(modifier = Modifier.padding(horizontal = 24.dp))
                    Text(
                        text = "Ghar Se, Dil Se — Made with warmth in Pune",
                        fontFamily = KaushanScriptFontFamily,
                        fontSize = 17.sp,
                        color = EmberSaffron,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "BANER • KOTHRUD • KOREGAON PARK • WAKAD • VIMAN NAGAR",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}
