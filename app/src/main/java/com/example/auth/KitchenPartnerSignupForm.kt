package com.example.auth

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DietaryTag
import com.example.data.PartnerSignupDishDraft
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import java.util.UUID

private val partnerDishCategories = listOf("Thali", "Daily Tiffin", "Biryani", "Snacks", "Sweets", "Healthy")
private val partnerQuickDietary = listOf(
    DietaryTag.PURE_VEG,
    DietaryTag.JAIN,
    DietaryTag.NON_VEG,
    DietaryTag.LOW_OIL,
    DietaryTag.VEGAN
)

fun countWords(text: String): Int {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
}

@Composable
fun KitchenPartnerSignupDetailsSection(
    organisationName: String,
    onOrganisationNameChange: (String) -> Unit,
    kitchenName: String,
    onKitchenNameChange: (String) -> Unit,
    gstNumber: String,
    onGstNumberChange: (String) -> Unit,
    fssaiNumber: String,
    onFssaiNumberChange: (String) -> Unit,
    contactPersonName: String,
    onContactPersonNameChange: (String) -> Unit,
    emailId: String,
    onEmailIdChange: (String) -> Unit,
    kitchenAddress: String,
    onKitchenAddressChange: (String) -> Unit,
    profileBio: String,
    onProfileBioChange: (String) -> Unit,
    dishes: List<PartnerSignupDishDraft>,
    onAddDish: (PartnerSignupDishDraft) -> Unit,
    onRemoveDish: (String) -> Unit
) {
    val bioWordCount = remember(profileBio) { countWords(profileBio) }
    val bioOverLimit = bioWordCount > 40

    var draftDishName by remember { mutableStateOf("") }
    var draftDishPrice by remember { mutableStateOf("") }
    var draftDishPortion by remember { mutableStateOf("Serves 1-2 • 450g") }
    var draftDishCategory by remember { mutableStateOf(partnerDishCategories.first()) }
    var draftDishDietary by remember { mutableStateOf(DietaryTag.PURE_VEG) }
    var dishInputError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section 1: Business & Kitchen Identity
        SectionMiniHeader(
            title = "1. Kitchen & Business Details",
            subtitle = "Organisation, Kitchen Name & GST / FSSAI credentials"
        )

        OutlinedTextField(
            value = organisationName,
            onValueChange = { onOrganisationNameChange(it.take(100)) },
            label = { Text("Organisation Name *") },
            placeholder = { Text("e.g., Annapurna Home Foods LLP") },
            leadingIcon = { Icon(Icons.Filled.Business, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_signup_org_input")
        )

        OutlinedTextField(
            value = kitchenName,
            onValueChange = { onKitchenNameChange(it.take(80)) },
            label = { Text("Name of Kitchen *") },
            placeholder = { Text("e.g., Sunita Maa Ki Rasoi") },
            leadingIcon = { Icon(Icons.Filled.Restaurant, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_signup_kitchen_name_input")
        )

        OutlinedTextField(
            value = gstNumber,
            onValueChange = { input ->
                onGstNumberChange(input.uppercase().filter { it.isLetterOrDigit() }.take(15))
            },
            label = { Text("GST Number (15-Char GSTIN)") },
            placeholder = { Text("e.g., 23AABCU9603R1ZM") },
            leadingIcon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null) },
            supportingText = { Text("Optional for home chefs under ₹20L turnover; 15 chars if GST registered") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_signup_gst_input")
        )

        OutlinedTextField(
            value = fssaiNumber,
            onValueChange = { input ->
                onFssaiNumberChange(input.filter { it.isDigit() }.take(14))
            },
            label = { Text("14-Digit FSSAI Reg. No. (Optional now)") },
            placeholder = { Text("21426000012345") },
            leadingIcon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("signup_fssai_input")
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Section 2: Contact Person, Email & Full Address
        SectionMiniHeader(
            title = "2. Contact & Kitchen Address",
            subtitle = "Contact number is linked below via +91 Mobile OTP"
        )

        OutlinedTextField(
            value = contactPersonName,
            onValueChange = { onContactPersonNameChange(it.take(60)) },
            label = { Text("Contact Person Name *") },
            placeholder = { Text("e.g., Chef Sunita Verma") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("signup_name_input")
        )

        OutlinedTextField(
            value = emailId,
            onValueChange = { onEmailIdChange(it.trim().take(100)) },
            label = { Text("Email ID *") },
            placeholder = { Text("e.g., sunita.rasoi@gmail.com") },
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_signup_email_input")
        )

        OutlinedTextField(
            value = kitchenAddress,
            onValueChange = { onKitchenAddressChange(it.take(240)) },
            label = { Text("Full Kitchen Address *") },
            placeholder = { Text("Flat/Shop No., Street, Landmark, City, Pincode") },
            leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
            minLines = 2,
            maxLines = 3,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_signup_address_input")
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Section 3: 40-Word Chef & Kitchen Profile
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionMiniHeader(
                title = "3. Define Your Profile (40 Words) *",
                subtitle = "Tell customers about your specialty & cooking style",
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    bioOverLimit -> ChiliCrimson.copy(alpha = 0.16f)
                    bioWordCount > 0 -> HerbEmerald.copy(alpha = 0.15f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        bioOverLimit -> ChiliCrimson
                        bioWordCount > 0 -> HerbEmerald
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Text(
                    text = "$bioWordCount / 40 words",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        bioOverLimit -> ChiliCrimson
                        bioWordCount > 0 -> HerbEmerald
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        OutlinedTextField(
            value = profileBio,
            onValueChange = { onProfileBioChange(it.take(400)) },
            label = { Text("Kitchen & Chef Profile (Max 40 words) *") },
            placeholder = {
                Text("e.g., Fresh homestyle Rajasthani & Malwa meals cooked daily in brass vessels with cold-pressed oils, heirloom spices, and sanitized steel tiffins...")
            },
            leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
            isError = bioOverLimit,
            supportingText = {
                Text(
                    text = if (bioOverLimit) {
                        "Please shorten your profile to 40 words or fewer ($bioWordCount words entered)."
                    } else {
                        "Keep it warm and authentic — up to 40 words."
                    }
                )
            },
            minLines = 3,
            maxLines = 5,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_signup_bio_input")
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Section 4: Add Dishes Partner Wants to Sell Through ApniRasoi
        SectionMiniHeader(
            title = "4. Add Dishes You Want to Sell *",
            subtitle = "Add your signature dishes — they publish directly to your kitchen menu"
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draftDishName,
                    onValueChange = {
                        draftDishName = it.take(80)
                        dishInputError = null
                    },
                    label = { Text("Dish Name") },
                    placeholder = { Text("e.g., Dal Tadka & 4 Phulka Steel Tiffin") },
                    leadingIcon = { Icon(Icons.Filled.RestaurantMenu, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_dish_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftDishPrice,
                        onValueChange = { input ->
                            draftDishPrice = input.filter { it.isDigit() }.take(4)
                            dishInputError = null
                        },
                        label = { Text("Price (₹)") },
                        placeholder = { Text("169") },
                        prefix = { Text("₹", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("partner_dish_price_input")
                    )

                    OutlinedTextField(
                        value = draftDishPortion,
                        onValueChange = { draftDishPortion = it.take(40) },
                        label = { Text("Portion Size") },
                        placeholder = { Text("500g / 1 Thali") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("partner_dish_portion_input")
                    )
                }

                // Category Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(partnerDishCategories) { cat ->
                        FilterChip(
                            selected = draftDishCategory == cat,
                            onClick = { draftDishCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Dietary Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(partnerQuickDietary) { diet ->
                        FilterChip(
                            selected = draftDishDietary == diet,
                            onClick = { draftDishDietary = diet },
                            label = { Text(diet.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (dishInputError != null) {
                    Text(
                        text = dishInputError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChiliCrimson
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val cleanName = draftDishName.trim()
                        val priceInt = draftDishPrice.toIntOrNull() ?: 0
                        when {
                            cleanName.length < 2 -> dishInputError = "Enter a dish name (e.g., Dal Bafla Thali)."
                            priceInt < 10 || priceInt > 5000 -> dishInputError = "Enter a fair price between ₹10 and ₹5,000."
                            else -> {
                                onAddDish(
                                    PartnerSignupDishDraft(
                                        id = UUID.randomUUID().toString(),
                                        name = cleanName,
                                        priceRupees = priceInt,
                                        category = draftDishCategory,
                                        dietaryTag = draftDishDietary,
                                        portionSize = draftDishPortion.trim().ifEmpty { "Serves 1-2 • 450g" }
                                    )
                                )
                                draftDishName = ""
                                draftDishPrice = ""
                                dishInputError = null
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("partner_add_dish_button"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = HerbEmerald.copy(alpha = 0.18f),
                        contentColor = HerbEmerald
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Dish to My Menu", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Added Dishes List Preview
        if (dishes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Dishes Added to Sell (${dishes.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = HerbEmerald,
                    fontWeight = FontWeight.Bold
                )
                dishes.forEach { dish ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, HerbEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dish.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${dish.category} • ${dish.dietaryTag.label} • ${dish.portionSize}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹${dish.priceRupees}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EmberSaffron
                                )
                                IconButton(
                                    onClick = { onRemoveDish(dish.id) },
                                    modifier = Modifier.testTag("remove_partner_dish_${dish.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove ${dish.name}",
                                        tint = ChiliCrimson,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Add at least 1 dish above so customers can discover your menu right after signup.",
                style = MaterialTheme.typography.labelSmall,
                color = BrassAmber
            )
        }
    }
}

@Composable
private fun SectionMiniHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
