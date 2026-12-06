package com.example.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.CormorantFontFamily
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.KaushanScriptFontFamily
import com.example.ui.theme.MonoFontFamily

internal data class LandingPromoBanner(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    @DrawableRes val imageRes: Int
)

internal val indianLandingBanners = listOf(
    LandingPromoBanner(
        id = "counter_parity",
        badge = "₹0 PLATFORM FEE • ZERO MARKUP",
        title = "Exact Counter Prices",
        subtitle = "Save 30–40% vs aggregators. Zero hidden packing fees or rain surge traps.",
        accent = BrassAmber,
        imageRes = R.drawable.img_indian_feast_banner_1796530929661
    ),
    LandingPromoBanner(
        id = "steel_dabba",
        badge = "MAA KE HAATH KA TIFFIN",
        title = "Daily Steel Dabba Plans",
        subtitle = "Hot homestyle rotis, dal tadka & seasonal sabzi in plastic-free reusable steel.",
        accent = HerbEmerald,
        imageRes = R.drawable.img_indian_tiffin_banner_1796530932373
    ),
    LandingPromoBanner(
        id = "vocal_local",
        badge = "PUNE HOME-CHEF COLLECTIVE",
        title = "Verified Home Chefs",
        subtitle = "FSSAI-checked Pune kitchens with Live Kitchen Cam & real customer reviews.",
        accent = EmberSaffron,
        imageRes = R.drawable.img_indian_chef_kitchen_banner_1796566394045
    )
)

/**
 * Handcrafted double-line brass & terracotta ornamental heritage frame with 4 lotus corner flourishes.
 */
@Composable
internal fun HeritageOrnamentalFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val outerGold = if (isDark) BrassAmber.copy(alpha = 0.55f) else BrassAmber.copy(alpha = 0.72f)
    val innerTerracotta = if (isDark) EmberSaffron.copy(alpha = 0.38f) else EmberSaffron.copy(alpha = 0.42f)
    val cardFill = if (isDark) Color(0xFF1D140E) else Color(0xFFFFFCF7)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(cardFill)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val outerStroke = 1.5.dp.toPx()
            val innerStroke = 0.9.dp.toPx()
            val insetOuter = 2.dp.toPx()
            val insetInner = 7.dp.toPx()
            val outerCorner = 26.dp.toPx()
            val innerCorner = 22.dp.toPx()

            // Outer brass border
            drawRoundRect(
                color = outerGold,
                topLeft = Offset(insetOuter, insetOuter),
                size = Size(size.width - insetOuter * 2f, size.height - insetOuter * 2f),
                cornerRadius = CornerRadius(outerCorner, outerCorner),
                style = Stroke(width = outerStroke)
            )

            // Inner warm terracotta hairline
            drawRoundRect(
                color = innerTerracotta,
                topLeft = Offset(insetInner, insetInner),
                size = Size(size.width - insetInner * 2f, size.height - insetInner * 2f),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = innerStroke)
            )

            // Subtle 4 corner heritage diamond-lotus accents
            val cornerOffset = 18.dp.toPx()
            val dotRadius = 2.4.dp.toPx()
            val corners = listOf(
                Offset(cornerOffset, cornerOffset),
                Offset(size.width - cornerOffset, cornerOffset),
                Offset(cornerOffset, size.height - cornerOffset),
                Offset(size.width - cornerOffset, size.height - cornerOffset)
            )
            corners.forEach { center ->
                val diamond = Path().apply {
                    moveTo(center.x, center.y - 5.dp.toPx())
                    lineTo(center.x + 5.dp.toPx(), center.y)
                    lineTo(center.x, center.y + 5.dp.toPx())
                    lineTo(center.x - 5.dp.toPx(), center.y)
                    close()
                }
                drawPath(path = diamond, color = outerGold, style = Stroke(width = 1.1.dp.toPx()))
                drawCircle(color = EmberSaffron.copy(alpha = 0.78f), radius = dotRadius, center = center)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            content = content
        )
    }
}

/**
 * Regal Lotus & Brass Filigree Section Divider.
 */
@Composable
internal fun HeritageLotusDivider(
    modifier: Modifier = Modifier,
    goldColor: Color = BrassAmber,
    accentColor: Color = EmberSaffron
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val gap = 22.dp.toPx()

        // Left & right tapered brass rules
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, goldColor.copy(alpha = 0.85f)),
                startX = 0f,
                endX = midX - gap
            ),
            start = Offset(0f, midY),
            end = Offset(midX - gap, midY),
            strokeWidth = 1.2.dp.toPx()
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(goldColor.copy(alpha = 0.85f), Color.Transparent),
                startX = midX + gap,
                endX = size.width
            ),
            start = Offset(midX + gap, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.2.dp.toPx()
        )

        // Center brass diamond lotus motif
        val d = 6.dp.toPx()
        val diamond = Path().apply {
            moveTo(midX, midY - d)
            lineTo(midX + d * 1.15f, midY)
            lineTo(midX, midY + d)
            lineTo(midX - d * 1.15f, midY)
            close()
        }
        drawPath(path = diamond, color = accentColor.copy(alpha = 0.22f))
        drawPath(path = diamond, color = goldColor, style = Stroke(width = 1.3.dp.toPx()))
        drawCircle(color = accentColor, radius = 2.2.dp.toPx(), center = Offset(midX, midY))
        drawCircle(color = goldColor, radius = 2.dp.toPx(), center = Offset(midX - 14.dp.toPx(), midY))
        drawCircle(color = goldColor, radius = 2.dp.toPx(), center = Offset(midX + 14.dp.toPx(), midY))
    }
}

/**
 * Framed Jharokha-inspired Hero Showcase with ApniRasoi Brass Halo Medallion.
 */
@Composable
internal fun HeritageHeroFrameSection() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Framed Feast Photography Card with Double Brass Border
        Surface(
            shape = RoundedCornerShape(
                topStart = 32.dp,
                topEnd = 32.dp,
                bottomStart = 24.dp,
                bottomEnd = 24.dp
            ),
            border = BorderStroke(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(BrassAmber, EmberSaffron, BrassAmber)
                )
            ),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(238.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_indian_feast_banner_1796530929661),
                    contentDescription = "Authentic Indian home-cooked brass thali feast",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Warm candlelight gradient scrim framing the brass thali
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xBA1E0E06),
                                    0.36f to Color(0x301E0E06),
                                    0.74f to Color(0x661E0E06),
                                    1.0f to Color(0xDE1A0D06)
                                )
                            )
                        )
                )

                // Subtle inner gold filigree arch frame over hero photo
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val inset = 8.dp.toPx()
                    drawRoundRect(
                        color = BrassAmber.copy(alpha = 0.55f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Top Royal Heritage Pill
                Surface(
                    color = Color(0xDB241108),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                ) {
                    Text(
                        text = "✦ NAMASTE PUNE • SHUDDH GHAR KA KHAANA ✦",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = Color(0xFFFFDF8E),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                // Warm Handwritten Flourish floating near bottom of photo behind crest
                Text(
                    text = "Swad Maa Ke Haath Ka",
                    fontFamily = KaushanScriptFontFamily,
                    fontSize = 18.sp,
                    color = Color(0xFFFFEBC1),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 52.dp)
                )
            }
        }

        // Radial Brass Halo + ApniRasoi Medallion straddling the hero frame bottom
        Box(
            modifier = Modifier.padding(top = 182.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.5.dp, BrassAmber.copy(alpha = 0.65f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(128.dp)
            ) {}
            ApniRasoiLogoMedallion(
                size = 114.dp,
                ringWidth = 3.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.testTag("apnirasoi_landing_logo")
            )
        }
    }
}

/**
 * Editorial Masthead using Cormorant Garamond + Kaushan Script + Plus Jakarta Sans.
 */
@Composable
internal fun HeritageBrandMasthead() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "ApniRasoi",
            fontFamily = CormorantFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            lineHeight = 46.sp,
            letterSpacing = 0.5.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("apnirasoi_landing_title")
        )
        Text(
            text = "Ghar Se, Dil Se",
            fontFamily = KaushanScriptFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 23.sp,
            lineHeight = 28.sp,
            color = EmberSaffron,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Pune's curated collective of FSSAI-verified home kitchens, hot steel tiffins & exact counter prices.",
            fontFamily = BodyFontFamily,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

/**
 * 3-Pillar Heritage Seal Bar showcasing core ApniRasoi guarantees.
 */
@Composable
internal fun HeritageTrustPillarsBar(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.1.dp, BrassAmber.copy(alpha = 0.55f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeritageStatPillar(
                metric = "₹0",
                label = "Platform Fee",
                icon = Icons.Filled.Eco,
                accent = HerbEmerald,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(BrassAmber.copy(alpha = 0.35f))
            )
            HeritageStatPillar(
                metric = "100%",
                label = "FSSAI Verified",
                icon = Icons.Filled.VerifiedUser,
                accent = EmberSaffron,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(BrassAmber.copy(alpha = 0.35f))
            )
            HeritageStatPillar(
                metric = "<15m",
                label = "Human Help",
                icon = Icons.Filled.SupportAgent,
                accent = CobaltDispatch,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HeritageStatPillar(
    metric: String,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = metric,
                fontFamily = CormorantFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = accent
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Framed Editorial Story Banner Card for the Landing Carousel.
 */
@Composable
internal fun LandingIndianBannerCard(banner: LandingPromoBanner) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.4.dp, banner.accent.copy(alpha = 0.78f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .width(304.dp)
            .height(166.dp)
            .testTag("landing_banner_${banner.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = banner.imageRes),
                contentDescription = banner.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xF01C0E07),
                                Color(0xBF241309),
                                Color(0x28241309)
                            )
                        )
                    )
            )
            // Delicate inner hairline frame
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 6.dp.toPx()
                drawRoundRect(
                    color = BrassAmber.copy(alpha = 0.36f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color(0xD4241209),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, banner.accent.copy(alpha = 0.85f))
                ) {
                    Text(
                        text = banner.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = Color(0xFFFFF3DC),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = banner.title,
                        fontFamily = CormorantFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 26.sp,
                        color = Color.White
                    )
                    Text(
                        text = banner.subtitle,
                        fontFamily = BodyFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF3E5D8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Photo-Backed Framed Role Portal Entry Card for Customer, Kitchen Owner, Rider & Admin.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortalRoleEntryCard(
    role: AuthPortalRole,
    enabled: Boolean,
    onLoginClick: () -> Unit,
    onSignUpClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_card_${role.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, role.accentColor.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Photo Header Ribbon with Role Icon Crest
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                Image(
                    painter = painterResource(id = role.bannerRes),
                    contentDescription = role.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEE1B0D06),
                                    Color(0xBD241309),
                                    Color(0x38241309)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xE6241309),
                        border = BorderStroke(1.5.dp, role.accentColor),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = role.icon,
                                contentDescription = role.title,
                                tint = Color(0xFFFFF1DA),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = role.indianTagline.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = Color(0xFFFFDF8E),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = role.title,
                            fontFamily = CormorantFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            lineHeight = 25.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Card Body: Description, Highlight Pills & Action Buttons
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = role.description,
                    fontFamily = BodyFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    role.highlights.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = role.accentColor.copy(alpha = 0.11f),
                            border = BorderStroke(0.8.dp, role.accentColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = role.accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onLoginClick,
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("portal_login_${role.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = role.accentColor,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Log In",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onSignUpClick,
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("portal_signup_${role.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, role.accentColor),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            tint = role.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Sign Up",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = role.accentColor
                        )
                    }
                }
            }
        }
    }
}
