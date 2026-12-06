package com.example.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.formatInr
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CormorantFontFamily
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

data class GuestShowcaseDish(
    val id: String,
    val name: String,
    val kitchenName: String,
    val locality: String,
    val cuisine: String,
    val rating: Double,
    val reviewCount: Int,
    val etaMinutes: Int,
    val distanceKm: Double,
    val pricePaise: Long,
    val pureVeg: Boolean,
    val jainFriendly: Boolean,
    val zeroPackagingFee: Boolean,
    val portionNote: String,
    @DrawableRes val imageRes: Int
)

private val guestPuneCatalog = listOf(
    GuestShowcaseDish(
        id = "guest_thali_kp",
        name = "Ghar-Style Dal Tadka & Millet Phulka Thali",
        kitchenName = "ApniRasoi Flagship — Koregaon Park",
        locality = "Koregaon Park",
        cuisine = "Maharashtrian & North Indian",
        rating = 4.9,
        reviewCount = 312,
        etaMinutes = 22,
        distanceKm = 1.6,
        pricePaise = 21900L,
        pureVeg = true,
        jainFriendly = false,
        zeroPackagingFee = true,
        portionNote = "480g • Steel Tiffin • 0% Markup",
        imageRes = R.drawable.img_dish_thali_1796505935755
    ),
    GuestShowcaseDish(
        id = "guest_jain_kothrud",
        name = "Pure Jain Paneer & Moong Khichdi Bowl",
        kitchenName = "Dadi Ki Sattvik Rasoi — Kothrud",
        locality = "Kothrud",
        cuisine = "Strictly Jain • Sattvik",
        rating = 4.9,
        reviewCount = 248,
        etaMinutes = 24,
        distanceKm = 2.1,
        pricePaise = 19900L,
        pureVeg = true,
        jainFriendly = true,
        zeroPackagingFee = true,
        portionNote = "440g • No Onion/Garlic • Low Oil",
        imageRes = R.drawable.img_dish_jain_bowl_1796505936309
    ),
    GuestShowcaseDish(
        id = "guest_biryani_baner",
        name = "Royal Festive Saffron Dum Biryani",
        kitchenName = "Sunita Maa Ki Rasoi — Baner",
        locality = "Baner & Balewadi",
        cuisine = "Awadhi & Royal Home Kitchen",
        rating = 4.8,
        reviewCount = 186,
        etaMinutes = 26,
        distanceKm = 2.4,
        pricePaise = 26900L,
        pureVeg = false,
        jainFriendly = false,
        zeroPackagingFee = true,
        portionNote = "520g • Raita & Salan Included",
        imageRes = R.drawable.img_dish_biryani_1796503316647
    ),
    GuestShowcaseDish(
        id = "guest_millet_wakad",
        name = "High-Protein Jowar Bhakri & Pithla Bowl",
        kitchenName = "Aai's Gavran Tiffin — Wakad",
        locality = "Wakad & Hinjewadi",
        cuisine = "Pune Gavran • Millet Meals",
        rating = 4.8,
        reviewCount = 154,
        etaMinutes = 20,
        distanceKm = 1.4,
        pricePaise = 17900L,
        pureVeg = true,
        jainFriendly = false,
        zeroPackagingFee = true,
        portionNote = "420g • 22g Protein • ₹0 Packing",
        imageRes = R.drawable.img_indian_millet_bowl_1796566390552
    ),
    GuestShowcaseDish(
        id = "guest_coastal_viman",
        name = "Pondicherry Coconut Curry & Appam Bowl",
        kitchenName = "Coastal Home Table — Viman Nagar",
        locality = "Viman Nagar",
        cuisine = "South Coastal • Home Chef",
        rating = 4.7,
        reviewCount = 119,
        etaMinutes = 28,
        distanceKm = 3.0,
        pricePaise = 24900L,
        pureVeg = false,
        jainFriendly = false,
        zeroPackagingFee = false,
        portionNote = "460g • Cold-Pressed Coconut",
        imageRes = R.drawable.img_dish_bowl_1796503338919
    ),
    GuestShowcaseDish(
        id = "guest_tiffin_hadapsar",
        name = "Executive Daily Homestyle Steel Dabba",
        kitchenName = "Annapurna Home Tiffins — Hadapsar",
        locality = "Hadapsar",
        cuisine = "Daily Office Tiffin • Homestyle",
        rating = 4.8,
        reviewCount = 205,
        etaMinutes = 21,
        distanceKm = 1.8,
        pricePaise = 16500L,
        pureVeg = true,
        jainFriendly = true,
        zeroPackagingFee = true,
        portionNote = "450g • 3 Phulkas + Sabzi + Dal + Rice",
        imageRes = R.drawable.img_indian_tiffin_banner_1796530932373
    )
)

@Composable
fun CustomerGuestBrowsingScreen(
    guestCart: Map<String, Int>,
    onUpdateGuestCart: (String, Int) -> Unit,
    onBackToLanding: () -> Unit,
    onTriggerCustomerAuth: (checkoutRequested: Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedLocality by remember { mutableStateOf("All Pune") }
    var pureVegOnly by remember { mutableStateOf(false) }
    var under250Only by remember { mutableStateOf(false) }
    var zeroPackagingOnly by remember { mutableStateOf(false) }

    val localities = listOf("All Pune", "Baner & Balewadi", "Koregaon Park", "Kothrud", "Viman Nagar", "Hadapsar", "Wakad & Hinjewadi")

    val filteredDishes = remember(searchQuery, selectedLocality, pureVegOnly, under250Only, zeroPackagingOnly) {
        guestPuneCatalog.filter { dish ->
            val matchesQuery = searchQuery.isBlank() ||
                dish.name.contains(searchQuery, ignoreCase = true) ||
                dish.kitchenName.contains(searchQuery, ignoreCase = true) ||
                dish.cuisine.contains(searchQuery, ignoreCase = true)
            val matchesLocality = selectedLocality == "All Pune" || dish.locality == selectedLocality
            val matchesVeg = !pureVegOnly || dish.pureVeg
            val matchesPrice = !under250Only || dish.pricePaise <= 25000L
            val matchesPkg = !zeroPackagingOnly || dish.zeroPackagingFee
            matchesQuery && matchesLocality && matchesVeg && matchesPrice && matchesPkg
        }
    }

    val totalCartItems = guestCart.values.sum()
    val totalCartPaise = guestCart.entries.sumOf { (id, qty) ->
        val dish = guestPuneCatalog.firstOrNull { it.id == id }
        (dish?.pricePaise ?: 0L) * qty
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackToLanding,
                            modifier = Modifier.testTag("guest_back_to_landing")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to landing")
                        }
                        ApniRasoiLogoMedallion(size = 38.dp, ringWidth = 2.dp, shadowElevation = 3.dp)
                        Column {
                            Text(
                                text = "ApniRasoi Guest Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "PUNE NEARBY KITCHENS • NO LOGIN REQUIRED",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = HerbEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = { onTriggerCustomerAuth(false) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberSaffron,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("guest_header_login_button")
                    ) {
                        Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Login", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        bottomBar = {
            if (totalCartItems > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$totalCartItems item${if (totalCartItems > 1) "s" else ""} • ${formatInr(totalCartPaise)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MonoFontFamily
                            )
                            Text(
                                text = "₹0 platform fee • Sign in via OTP or Google at pay",
                                style = MaterialTheme.typography.labelSmall,
                                color = HerbEmerald
                            )
                        }
                        Button(
                            onClick = { onTriggerCustomerAuth(true) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmberSaffron,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("guest_checkout_trigger_auth_button")
                        ) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Proceed to Pay", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EmberSaffron.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, EmberSaffron.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Browse Free — Sign In Only When Ready to Pay",
                            fontFamily = CormorantFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Explore verified Pune home kitchens, transparent counter prices & live ETAs in Guest Mode. When you tap Proceed to Pay, enter your 10-digit mobile OTP or Google account for instant auto-account setup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search thali, Jain khichdi, biryani, Baner...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(localities) { zone ->
                        FilterChip(
                            selected = selectedLocality == zone,
                            onClick = { selectedLocality = zone },
                            leadingIcon = if (selectedLocality == zone) {
                                { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(zone) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = pureVegOnly,
                            onClick = { pureVegOnly = !pureVegOnly },
                            label = { Text("Pure Veg") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = under250Only,
                            onClick = { under250Only = !under250Only },
                            label = { Text("Under ₹250") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = zeroPackagingOnly,
                            onClick = { zeroPackagingOnly = !zeroPackagingOnly },
                            label = { Text("₹0 Packaging Fee") }
                        )
                    }
                }
            }

            items(filteredDishes, key = { it.id }) { dish ->
                val qty = guestCart[dish.id] ?: 0
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        ) {
                            Image(
                                painter = painterResource(id = dish.imageRes),
                                contentDescription = dish.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (dish.pureVeg) HerbEmerald else Color(0xFFB71C1C)
                                ) {
                                    Text(
                                        text = if (dish.jainFriendly) "PURE VEG • JAIN" else if (dish.pureVeg) "PURE VEG" else "HOME SPECIAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (dish.zeroPackagingFee) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Black.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = "₹0 Packing",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrassAmber,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${dish.rating} (${dish.reviewCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${dish.etaMinutes}m • ${dish.distanceKm} km",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontFamily = MonoFontFamily
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dish.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${dish.kitchenName} • ${dish.cuisine}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatInr(dish.pricePaise),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EmberSaffron
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = dish.portionNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerbEmerald
                                    )
                                }
                                if (qty == 0) {
                                    Button(
                                        onClick = { onUpdateGuestCart(dish.id, 1) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("guest_add_${dish.id}")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmberSaffron.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, EmberSaffron)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onUpdateGuestCart(dish.id, (qty - 1).coerceAtLeast(0)) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = EmberSaffron, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = "$qty",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = EmberSaffron
                                            )
                                            IconButton(
                                                onClick = { onUpdateGuestCart(dish.id, qty + 1) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = "Increase quantity", tint = EmberSaffron, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
