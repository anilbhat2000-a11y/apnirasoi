package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

private data class UspCharterItem(
    val title: String,
    val detail: String,
    val accent: Color,
    val icon: ImageVector
)

@Composable
fun ApniRasoiUspCharterDialog(
    onDismiss: () -> Unit
) {
    val charterItems = listOf(
        UspCharterItem(
            title = "1. ₹0 Platform Fee & 0% Menu Markup",
            detail = "Pay exact counter price with ₹0 platform fee — avoiding 40–50% stacked markups and ₹14.90–₹17.58 aggregator platform fees.",
            accent = HerbEmerald,
            icon = Icons.Filled.MonetizationOn
        ),
        UspCharterItem(
            title = "2. 15-Min Human Grievance SLA",
            detail = "NCH-compliant fast-track redressal with instant auto-refunds for missing items, defective food, delays, or over-MRP charges.",
            accent = EmberSaffron,
            icon = Icons.Filled.Shield
        ),
        UspCharterItem(
            title = "3. Zero AI Chatbot Loops",
            detail = "Veg/non-veg mix-ups, missing items, and wrong portions escalate directly to a named human specialist in under 90 seconds.",
            accent = ChiliCrimson,
            icon = Icons.Filled.SupportAgent
        ),
        UspCharterItem(
            title = "4. Verified Net Weight & MRP Parity",
            detail = "Every dish publishes verified net grams and matches counter pricing — never shrunk portions or inflated app prices.",
            accent = BrassAmber,
            icon = Icons.Filled.Scale
        ),
        UspCharterItem(
            title = "5. True Everyday Value",
            detail = "Direct-from-kitchen thalis and bowls under ₹199 make ordering genuinely better value than eating out.",
            accent = HerbEmerald,
            icon = Icons.Filled.CheckCircle
        ),
        UspCharterItem(
            title = "6. Outlet-Level Profit Transparency",
            detail = "Partner chefs pay 5–8% fair commission (vs 15–30%) and see exact per-order net profit after COGS, packaging, and fees.",
            accent = CobaltDispatch,
            icon = Icons.Filled.Verified
        ),
        UspCharterItem(
            title = "7. Tier-2 & Tier-3 City Parity",
            detail = "Same 25-minute SLA, curated kitchens, and full daily menus across Indore, Jaipur, Nashik, and metros alike.",
            accent = EmberSaffron,
            icon = Icons.Filled.LocationCity
        ),
        UspCharterItem(
            title = "8. Reusable Steel Tiffin Loop",
            detail = "₹0 returnable stainless-steel tiffins and ₹8 compostable bagasse boxes cut single-use plastic waste at scale.",
            accent = HerbEmerald,
            icon = Icons.Filled.Eco
        ),
        UspCharterItem(
            title = "9. Nutrition-Led Discovery",
            detail = "First-class filters for Jain, Vegan, Gluten-Free, Low-Oil, and Diabetic-Friendly meals with verified calories & protein.",
            accent = CobaltDispatch,
            icon = Icons.Filled.Favorite
        ),
        UspCharterItem(
            title = "10. Delivery Partner Welfare Charter",
            detail = "₹55 guaranteed base pay, +₹25 rain/heatwave surge protection, 100% direct tips, paid rest breaks, and zero traffic-delay rating penalties.",
            accent = BrassAmber,
            icon = Icons.Filled.Shield
        )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Why ApniRasoi?", style = MaterialTheme.typography.titleLarge)
                Text(
                    "10-Point Honest Food-Tech Charter",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = EmberSaffron
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                charterItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.accent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Candid Quick Pick Guide
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltDispatch.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "HONEST QUICK PICK GUIDE",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            color = CobaltDispatch,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• Choose ApniRasoi for ₹0 platform fees, exact counter prices, verified nutrition/portions, steel tiffins, direct human support & fair partner/rider pay.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Choose Zomato + Blinkit if you want widest multi-city discovery and 10-min instant grocery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Choose Swiggy + Instamart if you want one membership covering food, grocery and dining-out.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got It")
            }
        }
    )
}
