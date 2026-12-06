package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CartEntry
import com.example.data.CityTier
import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.KitchenReview
import com.example.data.MealSubscriptionPlan
import com.example.data.PuneServiceability
import com.example.ui.components.DietaryBadge
import com.example.ui.components.FramedDishPhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

@DrawableRes
fun chefPortraitRes(kitchen: KitchenPartner): Int = when {
    kitchen.chefName.contains("Sunita", ignoreCase = true) ||
        kitchen.chefName.contains("Meera", ignoreCase = true) ||
        kitchen.name.contains("Dadi", ignoreCase = true) ->
        R.drawable.img_chef_sunita_1796506586416
    else ->
        R.drawable.img_chef_aarav_1796506585968
}

@DrawableRes
fun dishPhotoRes(dish: DailyMenuItem): Int = when {
    dish.category.contains("Thali", ignoreCase = true) || dish.name.contains("Thali", ignoreCase = true) || dish.name.contains("Roti", ignoreCase = true) || dish.name.contains("Maach", ignoreCase = true) ->
        R.drawable.img_dish_thali_1796505935755
    dish.category.contains("Biryani", ignoreCase = true) || dish.name.contains("Biryani", ignoreCase = true) || dish.name.contains("Pondicherry", ignoreCase = true) ->
        R.drawable.img_dish_biryani_1796503316647
    dish.dietaryEnum == DietaryTag.JAIN || dish.name.contains("Khichdi", ignoreCase = true) || dish.name.contains("Paneer", ignoreCase = true) || dish.name.contains("Ajwain", ignoreCase = true) ->
        R.drawable.img_dish_jain_bowl_1796505936309
    else ->
        R.drawable.img_indian_millet_bowl_1796566390552
}

@DrawableRes
fun kitchenCoverPhotoRes(kitchen: KitchenPartner): Int = when {
    kitchen.cuisine.contains("Jain", ignoreCase = true) || kitchen.cuisine.contains("Post-Pregnancy", ignoreCase = true) ->
        R.drawable.img_dish_jain_bowl_1796505936309
    kitchen.cuisine.contains("Pondicherry", ignoreCase = true) || kitchen.cuisine.contains("Millet", ignoreCase = true) ->
        R.drawable.img_indian_millet_bowl_1796566390552
    kitchen.cuisine.contains("Ghar", ignoreCase = true) || kitchen.cuisine.contains("Thali", ignoreCase = true) ->
        R.drawable.img_dish_thali_1796505935755
    else ->
        R.drawable.img_dish_biryani_1796503316647
}

enum class CuratedCollection(
    val title: String,
    val subtitle: String,
    val badge: String,
    @DrawableRes val imageRes: Int
) {
    NEW_PLACES(
        title = "New Home Chefs",
        subtitle = "Neighborhood kitchens to try today",
        badge = "DISCOVER NEW",
        imageRes = R.drawable.img_indian_chef_kitchen_banner_1796566394045
    ),
    COMFORT_THALI(
        title = "Ghar Ka Khaana",
        subtitle = "Warm dal, phulkas & steel tiffins",
        badge = "HOME STYLE",
        imageRes = R.drawable.img_dish_thali_1796505935755
    ),
    SATTVIK_JAIN(
        title = "Strictly Jain & No-Oil",
        subtitle = "Dedicated no-onion/garlic counters",
        badge = "PURE & LIGHT",
        imageRes = R.drawable.img_dish_jain_bowl_1796505936309
    ),
    REGIONAL_GEMS(
        title = "Regional Micro-Niches",
        subtitle = "Pondicherry, Maach Bhaat & Maa Care",
        badge = "AUTHENTIC",
        imageRes = R.drawable.img_dish_biryani_1796503316647
    ),
    HIGH_PROTEIN(
        title = "Millet & Protein Bowls",
        subtitle = "22g+ protein bowls & low-GI fuel",
        badge = "MACRO VERIFIED",
        imageRes = R.drawable.img_indian_millet_bowl_1796566390552
    ),
    TIER_2_3_GEMS(
        title = "Live Kitchen Cam Gems",
        subtitle = "Verified Pune neighborhood kitchens",
        badge = "LIVE HYGIENE",
        imageRes = R.drawable.img_kitchen_cam_snap_1796506586192
    );

    fun matchesDish(
        dish: DailyMenuItem,
        kitchen: KitchenPartner?,
        orderedKitchenIds: Set<String>
    ): Boolean = when (this) {
        NEW_PLACES -> dish.kitchenId !in orderedKitchenIds
        COMFORT_THALI -> dish.category.contains("Thali", ignoreCase = true) ||
            dish.name.contains("Dal", ignoreCase = true) ||
            dish.name.contains("Roti", ignoreCase = true) ||
            dish.name.contains("Khichdi", ignoreCase = true)
        HIGH_PROTEIN -> dish.proteinGrams >= 22L
        SATTVIK_JAIN -> dish.dietaryEnum in setOf(DietaryTag.JAIN, DietaryTag.LOW_OIL, DietaryTag.DIABETIC_FRIENDLY, DietaryTag.PURE_VEG)
        REGIONAL_GEMS -> dish.category.contains("Regional", ignoreCase = true) ||
            dish.name.contains("Pondicherry", ignoreCase = true) ||
            dish.name.contains("Maach", ignoreCase = true) ||
            dish.name.contains("Post-Pregnancy", ignoreCase = true)
        TIER_2_3_GEMS -> kitchen?.cityTierEnum in setOf(CityTier.TIER_2, CityTier.TIER_3)
    }
}

data class CravingPreset(
    val label: String,
    val queryToken: String
)

val CRAVING_PRESETS = listOf(
    CravingPreset("Ghar Ka Khaana", "thali"),
    CravingPreset("Pondicherry", "pondicherry"),
    CravingPreset("Maach Bhaat", "maach"),
    CravingPreset("Strictly Jain", "jain"),
    CravingPreset("Post-Pregnancy", "pregnancy"),
    CravingPreset("Festive Biryani", "biryani")
)

fun dishMatchesCravingOrSearch(
    dish: DailyMenuItem,
    kitchen: KitchenPartner?,
    rawQuery: String
): Boolean {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return true
    val searchable = buildString {
        append(dish.name).append(' ')
        append(dish.description).append(' ')
        append(dish.category).append(' ')
        append(dish.kitchenName).append(' ')
        append(dish.dietaryEnum.label).append(' ')
        append(dish.regionalStyleEnum.label).append(' ')
        append(dish.spiceEnum.label).append(' ')
        append(dish.oilLevel).append(' ')
        append(dish.glycemicNote).append(' ')
        if (dish.proteinGrams >= 22L) append("protein gym macro high-protein ")
        if (dish.caloriesKcal <= 450L) append("light healthy diet low-cal ")
        if (dish.category.contains("Thali", true) || dish.name.contains("Dal", true) || dish.name.contains("Khichdi", true)) {
            append("comfort home ghar khana ")
        }
        if (kitchen != null) {
            append(kitchen.cuisine).append(' ')
            append(kitchen.chefName).append(' ')
            append(kitchen.city).append(' ')
            append(kitchen.cityTierEnum.label).append(' ')
            append(kitchen.story).append(' ')
            append(kitchen.instagramHandle).append(' ')
        }
    }.lowercase()
    return q.split(" ").filter { it.isNotBlank() }.all { token -> searchable.contains(token) }
}

@Composable
fun LocationPinTopBar(
    addressLabel: String,
    pinnedAddress: String,
    pinnedLandmark: String,
    pinnedPincode: String,
    savedAddressCount: Int,
    onClickPin: () -> Unit
) {
    val isPuneServiceable = PuneServiceability.isServiceableInPune(
        address = pinnedAddress,
        pincode = pinnedPincode
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickPin)
            .testTag("location_pin_bar"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.2.dp,
            if (isPuneServiceable) EmberSaffron.copy(alpha = 0.35f) else ChiliCrimson.copy(alpha = 0.65f)
        ),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isPuneServiceable) EmberSaffron.copy(alpha = 0.14f) else ChiliCrimson.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPuneServiceable) Icons.Filled.LocationOn else Icons.Filled.Warning,
                                contentDescription = "Delivery Address",
                                tint = if (isPuneServiceable) EmberSaffron else ChiliCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Delivering to ${addressLabel.ifBlank { "Home" }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (pinnedPincode.isNotBlank()) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "PIN $pinnedPincode",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPuneServiceable) CobaltDispatch else ChiliCrimson
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = EmberSaffron,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = buildString {
                                append(pinnedAddress)
                                if (pinnedLandmark.isNotBlank()) append(" • Landmark: $pinnedLandmark")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusPill(
                    text = if (!isPuneServiceable) {
                        "OUTSIDE PUNE"
                    } else if (savedAddressCount > 0) {
                        "PUNE • $savedAddressCount SAVED"
                    } else {
                        "PUNE ONLY"
                    },
                    accent = if (isPuneServiceable) HerbEmerald else ChiliCrimson
                )
            }
            if (!isPuneServiceable) {
                Surface(
                    color = ChiliCrimson.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_bar_out_of_pune_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Service unavailable",
                            tint = ChiliCrimson,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = PuneServiceability.OUT_OF_PUNE_MESSAGE,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChiliCrimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LocationPinDialog(
    initialAddress: String,
    initialLandmark: String,
    onDismiss: () -> Unit,
    onSave: (address: String, landmark: String) -> Unit
) {
    var address by remember { mutableStateOf(initialAddress) }
    var landmark by remember { mutableStateOf(initialLandmark) }
    var pinError by remember { mutableStateOf<String?>(null) }
    val presets = listOf(
        "Flat 402, Baner Road, Balewadi, Pune - 411045" to "Opposite Balewadi High Street Gate 2",
        "18 Paud Road, Kothrud, Pune - 411038" to "Near Karve Statue Chowk",
        "24 Lane 7, Koregaon Park, Pune - 411001" to "Next to Osho Teerth Park Gate"
    )
    val isLiveOutOfPune = address.isNotBlank() && !PuneServiceability.isServiceableInPune(address = address)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmberSaffron)
                Spacer(Modifier.width(8.dp))
                Text("Pune Delivery Pin", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pin your Pune society or home with a clear landmark so steel tiffins arrive without phone calls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                presets.forEach { (addr, lm) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                address = addr
                                landmark = lm
                                pinError = null
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (address == addr) EmberSaffron.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, if (address == addr) EmberSaffron else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(addr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Landmark: $lm", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        pinError = null
                    },
                    label = { Text("Flat / Society / Area (Pune Only)") },
                    isError = isLiveOutOfPune,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text("Nearby Landmark (Gate / Circle / Temple)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isLiveOutOfPune || pinError != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ChiliCrimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = pinError ?: PuneServiceability.OUT_OF_PUNE_MESSAGE,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ChiliCrimson,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = PuneServiceability.validateDeliveryLocation(address = address)
                    if (err != null) {
                        pinError = err
                    } else {
                        onSave(address, landmark)
                    }
                },
                modifier = Modifier.testTag("save_location_pin_button")
            ) {
                Text("Confirm Pin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MealSubscriptionCard(
    plan: MealSubscriptionPlan,
    onToggleSubscribe: () -> Unit
) {
    val accent = if (plan.subscribedByMe) HerbEmerald else EmberSaffron
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subscription_card_${plan.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (plan.subscribedByMe) 1.5.dp else 1.dp, accent.copy(alpha = if (plan.subscribedByMe) 0.7f else 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DietaryBadge(plan.dietaryEnum)
                    StatusPill(text = plan.cadenceEnum.label, accent = BrassAmber)
                }
                if (plan.subscribedByMe) {
                    StatusPill(text = "ACTIVE PLAN", accent = HerbEmerald)
                }
            }
            Text(
                text = plan.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${plan.kitchenName} • ${plan.mealType}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Repeat, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${plan.deliveryWindow} • ${plan.activeSubscribers} neighbors subscribed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatCurrency(plan.priceCents),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = EmberSaffron
                    )
                    Text(
                        text = "Free returnable steel tiffin • Pause any day",
                        style = MaterialTheme.typography.labelSmall,
                        color = HerbEmerald
                    )
                }
                Button(
                    onClick = onToggleSubscribe,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (plan.subscribedByMe) MaterialTheme.colorScheme.surfaceVariant else EmberSaffron,
                        contentColor = if (plan.subscribedByMe) MaterialTheme.colorScheme.onSurface else Color.White
                    ),
                    modifier = Modifier.testTag("toggle_sub_${plan.id}")
                ) {
                    Text(if (plan.subscribedByMe) "Subscribed ✓" else "Subscribe Now")
                }
            }
        }
    }
}

@Composable
fun GoldMembershipBanner(
    goldMember: Boolean,
    onToggleGold: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleGold)
            .testTag("gold_membership_banner"),
        shape = MaterialTheme.shapes.medium,
        color = if (goldMember) BrassAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (goldMember) BrassAmber else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = BrassAmber.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = "ApniRasoi Gold",
                            tint = BrassAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (goldMember) "ApniRasoi Gold • VIP Priority Active" else "Unlock ApniRasoi Gold",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (goldMember) Color(0xFF9A6700) else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (goldMember) "Peak-hour VIP slots (15–18m Express KDS) + Free Group Kitchen Delivery"
                        else "Tap to enable VIP Priority Slots during lunch & dinner rush",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                text = if (goldMember) "VIP ON" else "TRY",
                accent = if (goldMember) BrassAmber else EmberSaffron
            )
        }
    }
}

@Composable
fun CuratedCollectionsCarousel(
    selectedCollection: CuratedCollection?,
    menuItems: List<DailyMenuItem>,
    kitchensById: Map<String, KitchenPartner>,
    orderedKitchenIds: Set<String>,
    onSelectCollection: (CuratedCollection?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Explore, contentDescription = null, tint = EmberSaffron, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Curated Collections • Explore New Kitchens",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (selectedCollection != null) {
                TextButton(onClick = { onSelectCollection(null) }) {
                    Text("Clear")
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(CuratedCollection.entries) { col ->
                val isSelected = selectedCollection == col
                val matchCount = menuItems.count { col.matchesDish(it, kitchensById[it.kitchenId], orderedKitchenIds) }
                Surface(
                    modifier = Modifier
                        .width(206.dp)
                        .height(122.dp)
                        .clickable { onSelectCollection(if (isSelected) null else col) }
                        .testTag("collection_card_${col.name.lowercase()}"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.5.dp,
                        color = if (isSelected) EmberSaffron else BrassAmber.copy(alpha = 0.65f)
                    ),
                    shadowElevation = if (isSelected) 4.dp else 2.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = col.imageRes),
                            contentDescription = col.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x442B1B12), Color(0xD92B1B12))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isSelected) EmberSaffron else Color(0xCC2B1B12),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = col.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "$matchCount dishes",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = Color(0xFFFDE293),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = col.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = col.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF5ECE0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun shareKitchenToSociety(context: android.content.Context, kitchen: KitchenPartner) {
    val shareText = buildString {
        append("Namaste neighbors! Try authentic home-cooked food from ${kitchen.name} (${kitchen.chefName}) on ApniRasoi.\n")
        append("• FSSAI Verified: ${kitchen.fssaiLicense} | Hygiene ${kitchen.hygieneScore}/100\n")
        append("• ${kitchen.preOrderCutoff}\n")
        append("• Exact Counter Prices + ₹0 Platform Fee + Reusable Steel Tiffin!\n")
        if (kitchen.instagramHandle.isNotBlank()) append("• Follow Kitchen Story: ${kitchen.instagramHandle}\n")
        append("Use code ZEROFEES for 10% off + ₹50 Society Referral Credit!")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "ApniRasoi Home Chef Recommendation: ${kitchen.name}")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share ${kitchen.name} with WhatsApp / Society Group"))
    }
}

@Composable
fun KitchenDetailMenuAndReviewsDialog(
    kitchen: KitchenPartner,
    kitchenDishes: List<DailyMenuItem>,
    kitchenOrders: List<KitchenOrder>,
    kitchenReviews: List<KitchenReview>,
    currentUserId: String = "",
    isAdmin: Boolean = false,
    cart: Map<String, CartEntry>,
    onAddToCart: (DailyMenuItem) -> Unit,
    onDecrementCart: (String) -> Unit,
    onSharedKitchen: (String) -> Unit,
    onOpenWriteReview: () -> Unit,
    onDeleteReview: (KitchenReview) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ratingStats = remember(kitchen, kitchenReviews) {
        computeKitchenRatingStats(kitchen, kitchenReviews)
    }
    val liveAvgRating = ratingStats.averageRating

    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Human-First Chef Portrait & Kitchen Header with Live Average Rating
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(2.dp, BrassAmber.copy(alpha = 0.85f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Image(
                            painter = painterResource(id = chefPortraitRes(kitchen)),
                            contentDescription = kitchen.chefName,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = kitchen.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrassAmber.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("kitchen_profile_avg_rating_${kitchen.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = BrassAmber, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (ratingStats.reviewCount > 0) {
                                            "${String.format("%.1f", liveAvgRating)} (${ratingStats.reviewCount})"
                                        } else {
                                            String.format("%.1f", liveAvgRating)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${kitchen.chefName} • ${kitchen.city}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmberSaffron,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (kitchen.instagramHandle.isNotBlank()) {
                            Text(
                                text = "Instagram Story: ${kitchen.instagramHandle}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = CobaltDispatch
                            )
                        }
                    }
                }

                // Chef Story + Pre-Order Cutoff
                if (kitchen.story.isNotBlank()) {
                    Text(
                        text = "\"${kitchen.story}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrassAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color(0xFF9A6700), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pre-Order Engine: ${kitchen.preOrderCutoff}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Phase 2B: Kitchen Camera Live Prep Snapshot & FSSAI Hygiene Transparency
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.45f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(116.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kitchen_cam_snap_1796506586192),
                                contentDescription = "Live Kitchen Camera hygiene snapshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color(0xCC23663E),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "KITCHEN CAM • HYGIENE ${kitchen.hygieneScore}/100",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = kitchen.kitchenCamCaption,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "FSSAI: ${kitchen.fssaiLicense} • Rating ${String.format("%.1f", liveAvgRating)}★ • ${kitchen.pricingModelEnum.badge}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = HerbEmerald
                            )
                        }
                    }
                }

                // Hyper-local WhatsApp / Society Group Share Button
                OutlinedButton(
                    onClick = {
                        shareKitchenToSociety(context, kitchen)
                        onSharedKitchen("Shared ${kitchen.name} to Society / WhatsApp — earn ₹50 credit on neighbor orders!")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_kitchen_whatsapp_${kitchen.id}")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share with Society / WhatsApp (+₹50 Credit)", color = HerbEmerald)
                }

                HorizontalDivider()

                // Detailed Full Menu
                Text(
                    text = "Today's Home Kitchen Menu (${kitchenDishes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (kitchenDishes.isEmpty()) {
                    Text(
                        text = "No daily dishes published for this kitchen yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    kitchenDishes.forEach { dish ->
                        val qty = cart[dish.id]?.quantity ?: 0
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FramedDishPhoto(
                                    dish = dish,
                                    modifier = Modifier.size(70.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    borderColor = BrassAmber.copy(alpha = 0.65f),
                                    borderWidth = 1.2.dp,
                                    shadowElevation = 1.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    DietaryBadge(dish.dietaryEnum)
                                    Text(dish.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${dish.portionSize} • ${dish.caloriesKcal} kcal",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        formatCurrency(dish.effectivePriceCents),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = MonoFontFamily,
                                        color = EmberSaffron,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (!dish.inStock) {
                                    Text("Sold Out", style = MaterialTheme.typography.labelSmall, color = ChiliCrimson)
                                } else if (qty == 0) {
                                    Button(
                                        onClick = { onAddToCart(dish) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text("Add")
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onDecrementCart(dish.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                                        }
                                        Text("$qty", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = { onAddToCart(dish) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Filled.Add, contentDescription = "Increase")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Customer Ratings & Firestore Reviews Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RateReview, contentDescription = null, tint = CobaltDispatch, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Customer Ratings & Reviews", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    StatusPill(
                        text = "${String.format("%.1f", liveAvgRating)} ★ (${ratingStats.reviewCount})",
                        accent = BrassAmber
                    )
                }

                KitchenRatingSummaryCard(
                    kitchen = kitchen,
                    stats = ratingStats,
                    onWriteReviewClick = onOpenWriteReview
                )

                if (kitchenReviews.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Be the first neighbor to review ${kitchen.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Tap 'Write a Review' above to share your feedback on taste, hygiene, and steel tiffin packaging. Reviews sync live to Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    kitchenReviews.forEach { review ->
                        KitchenReviewItemCard(
                            review = review,
                            canDelete = review.userId == currentUserId || isAdmin,
                            onDeleteReview = { onDeleteReview(review) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
