package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.data.KitchenPartner
import com.example.data.MealSlot
import com.example.data.RegionalStyle
import com.example.data.SpiceLevel
import com.example.ui.components.DishPhotoCodec
import com.example.ui.components.DishPhotoPreset
import com.example.ui.components.FramedDishPhoto
import com.example.ui.components.FramedDishPhotoPreview
import com.example.ui.components.formatCurrency
import com.example.ui.components.resolveDishFallbackDrawable
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DishEditorPayload(
    val kitchen: KitchenPartner,
    val name: String,
    val description: String,
    val category: String,
    val dietaryTag: DietaryTag,
    val spiceLevel: SpiceLevel,
    val mealSlot: MealSlot,
    val portionSize: String,
    val allergens: String,
    val priceCents: Int,
    val discountPercent: Int,
    val inStock: Boolean,
    val todaysSpecial: Boolean,
    val stockQty: Int,
    val caloriesKcal: Int,
    val proteinGrams: Int,
    val oilLevel: String,
    val glycemicNote: String,
    val cogsCents: Int,
    val verifiedWeightGrams: Int,
    val regionalStyle: RegionalStyle,
    val photoData: String,
    val photoPreset: String
)

@Composable
fun ChefDishEditorDialog(
    kitchens: List<KitchenPartner>,
    editingItem: DailyMenuItem?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (DishEditorPayload) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = editingItem != null

    val initialKitchen = remember(kitchens, editingItem) {
        if (editingItem != null) {
            kitchens.firstOrNull { it.id == editingItem.kitchenId } ?: kitchens.first()
        } else {
            kitchens.first()
        }
    }

    var kitchen by remember(editingItem?.id) { mutableStateOf(initialKitchen) }
    var name by remember(editingItem?.id) { mutableStateOf(editingItem?.name.orEmpty()) }
    var desc by remember(editingItem?.id) { mutableStateOf(editingItem?.description.orEmpty()) }
    var category by remember(editingItem?.id) { mutableStateOf(editingItem?.category?.ifBlank { "Thali" } ?: "Thali") }
    var dietary by remember(editingItem?.id) { mutableStateOf(editingItem?.dietaryEnum ?: DietaryTag.PURE_VEG) }
    var spice by remember(editingItem?.id) { mutableStateOf(editingItem?.spiceEnum ?: SpiceLevel.MEDIUM) }
    var slot by remember(editingItem?.id) { mutableStateOf(editingItem?.mealSlotEnum ?: MealSlot.ALL_DAY) }
    var regionalStyle by remember(editingItem?.id) { mutableStateOf(editingItem?.regionalStyleEnum ?: RegionalStyle.GHAR_KA_KHAANA) }
    var verifiedGrams by remember(editingItem?.id) {
        mutableStateOf((editingItem?.verifiedWeightGrams?.takeIf { it > 0L } ?: 450L).toString())
    }
    var calories by remember(editingItem?.id) {
        mutableStateOf((editingItem?.caloriesKcal?.takeIf { it > 0L } ?: 410L).toString())
    }
    var protein by remember(editingItem?.id) {
        mutableStateOf((editingItem?.proteinGrams?.takeIf { it > 0L } ?: 22L).toString())
    }
    var oilLevel by remember(editingItem?.id) { mutableStateOf(editingItem?.oilLevel?.ifBlank { "Low Oil" } ?: "Low Oil") }
    var glycemicNote by remember(editingItem?.id) { mutableStateOf(editingItem?.glycemicNote?.ifBlank { "Low GI" } ?: "Low GI") }
    var allergens by remember(editingItem?.id) { mutableStateOf(editingItem?.allergens?.ifBlank { "None" } ?: "None") }
    var priceRupees by remember(editingItem?.id) {
        mutableStateOf(
            if (editingItem != null) {
                val r = editingItem.priceCents / 100.0
                if (r % 1.0 == 0.0) r.toInt().toString() else String.format("%.2f", r)
            } else {
                "169"
            }
        )
    }
    var cogsRupees by remember(editingItem?.id) {
        mutableStateOf(
            if (editingItem != null) {
                val c = editingItem.cogsCents / 100.0
                if (c % 1.0 == 0.0) c.toInt().toString() else String.format("%.2f", c)
            } else {
                "56"
            }
        )
    }
    var discount by remember(editingItem?.id) {
        mutableStateOf((editingItem?.discountPercent ?: 0L).toString())
    }
    var stockQty by remember(editingItem?.id) {
        mutableStateOf((editingItem?.stockQty ?: 25L).toString())
    }
    var inStock by remember(editingItem?.id) { mutableStateOf(editingItem?.inStock ?: true) }
    var special by remember(editingItem?.id) { mutableStateOf(editingItem?.todaysSpecial ?: true) }
    var photoData by remember(editingItem?.id) { mutableStateOf(editingItem?.photoData.orEmpty()) }
    var photoPreset by remember(editingItem?.id) {
        mutableStateOf(editingItem?.photoPreset?.ifBlank { DishPhotoPreset.THALI.key } ?: DishPhotoPreset.THALI.key)
    }
    var isEncodingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingPhoto = true
            photoError = null
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    DishPhotoCodec.encodeUriToBase64(context, uri)
                }
                isEncodingPhoto = false
                if (encoded != null) {
                    photoData = encoded
                } else {
                    photoError = "Could not process selected photo. Try another image."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isEditing) "Modify Dish & Photo" else "Post New Dish",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isEditing) "INSTANT LIVE SYNC TO CUSTOMER MENU" else "UPLOAD DISH PHOTO • 0% MARKUP PARITY",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = HerbEmerald
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. DISH PHOTO SECTION (Outlined Frame + Android Photo Picker + Presets)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.2.dp, EmberSaffron.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = null,
                                    tint = EmberSaffron,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Dish Photo",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (photoData.isNotBlank()) HerbEmerald.copy(alpha = 0.16f) else BrassAmber.copy(alpha = 0.16f),
                                border = BorderStroke(
                                    1.dp,
                                    if (photoData.isNotBlank()) HerbEmerald.copy(alpha = 0.5f) else BrassAmber.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = if (photoData.isNotBlank()) "CUSTOM PHOTO" else "CURATED STYLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = if (photoData.isNotBlank()) HerbEmerald else Color(0xFF9A6700),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FramedDishPhotoPreview(
                                photoData = photoData,
                                photoPreset = photoPreset,
                                fallbackRes = editingItem?.let { resolveDishFallbackDrawable(it) }
                                    ?: DishPhotoPreset.THALI.drawableRes,
                                contentDescription = name.ifBlank { "Dish photo preview" },
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(14.dp),
                                borderColor = EmberSaffron.copy(alpha = 0.7f),
                                borderWidth = 1.5.dp,
                                shadowElevation = 3.dp
                            )
                            if (isEncodingPhoto) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xCC1E120A)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Optimizing photo...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isEncodingPhoto,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dish_editor_pick_photo")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (photoData.isNotBlank()) "Change Photo" else "Upload Dish Photo", maxLines = 1)
                            }
                            if (photoData.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { photoData = "" },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("dish_editor_clear_photo")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove uploaded photo", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }
                        }

                        if (photoError != null) {
                            Text(
                                text = photoError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChiliCrimson
                            )
                        }

                        Text(
                            text = "Or pick a studio dish cover:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DishPhotoPreset.entries, key = { it.key }) { preset ->
                                val isChosen = photoData.isBlank() && photoPreset.equals(preset.key, ignoreCase = true)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clickable {
                                            photoData = ""
                                            photoPreset = preset.key
                                        }
                                        .testTag("dish_preset_${preset.key.lowercase()}")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            width = if (isChosen) 2.dp else 1.dp,
                                            color = if (isChosen) EmberSaffron else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.size(54.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                painter = painterResource(id = preset.drawableRes),
                                                contentDescription = preset.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isChosen) {
                                                Surface(
                                                    color = EmberSaffron,
                                                    shape = RoundedCornerShape(bottomStart = 6.dp),
                                                    modifier = Modifier.align(Alignment.TopEnd)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .padding(2.dp)
                                                            .size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isChosen) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. CORE DISH DETAILS
                if (!isEditing && kitchens.size > 1) {
                    Text("Select Kitchen", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(kitchens, key = { it.id }) { k ->
                            FilterChip(
                                selected = kitchen.id == k.id,
                                onClick = { kitchen = k },
                                label = { Text(k.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dish Name *") },
                    placeholder = { Text("e.g., Puneri Puran Poli & Katachi Amti") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dish_editor_name_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Dish Details & Home-Style Story") },
                    placeholder = { Text("Fresh ingredients, ghee tadka, serving notes...") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dish_editor_desc_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceRupees,
                        onValueChange = { priceRupees = it },
                        label = { Text("Price (₹) *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dish_editor_price_input")
                    )
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it },
                        label = { Text("Disc %") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it },
                        label = { Text("Qty") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cogsRupees,
                        onValueChange = { cogsRupees = it },
                        label = { Text("Ing. COGS (₹)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3. PORTION & NUTRITION
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = verifiedGrams,
                        onValueChange = { verifiedGrams = it },
                        label = { Text("Weight (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it },
                        label = { Text("kcal") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oilLevel,
                        onValueChange = { oilLevel = it },
                        label = { Text("Oil Level") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = glycemicNote,
                        onValueChange = { glycemicNote = it },
                        label = { Text("Glycemic Note") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = allergens,
                    onValueChange = { allergens = it },
                    label = { Text("Allergens") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 4. TAGS & VISIBILITY
                Text("Dietary Seal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DietaryTag.entries) { tag ->
                        FilterChip(
                            selected = dietary == tag,
                            onClick = { dietary = tag },
                            label = { Text(tag.label) }
                        )
                    }
                }

                Text("Regional Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RegionalStyle.entries) { style ->
                        FilterChip(
                            selected = regionalStyle == style,
                            onClick = { regionalStyle = style },
                            label = { Text(style.label) }
                        )
                    }
                }

                Text("Spice & Meal Slot", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SpiceLevel.entries) { sp ->
                        FilterChip(selected = spice == sp, onClick = { spice = sp }, label = { Text(sp.label) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MealSlot.entries) { ms ->
                        FilterChip(selected = slot == ms, onClick = { slot = ms }, label = { Text(ms.label) })
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Feature as Today's Special", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = special, onCheckedChange = { special = it })
                        }
                        if (isEditing) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Available In Stock", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = inStock, onCheckedChange = { inStock = it })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && !isEncodingPhoto && name.isNotBlank(),
                onClick = {
                    val pricePaise = ((priceRupees.toDoubleOrNull() ?: 169.0) * 100.0).toInt().coerceIn(100, 1_000_000)
                    val cogsPaise = ((cogsRupees.toDoubleOrNull() ?: 55.0) * 100.0).toInt().coerceIn(0, pricePaise)
                    val grams = verifiedGrams.toIntOrNull()?.coerceIn(50, 5000) ?: 450
                    onSubmit(
                        DishEditorPayload(
                            kitchen = kitchen,
                            name = name.trim(),
                            description = desc.trim(),
                            category = category.trim().ifBlank { "Specials" },
                            dietaryTag = dietary,
                            spiceLevel = spice,
                            mealSlot = slot,
                            portionSize = "${grams}g net • Verified",
                            allergens = allergens.trim().ifBlank { "None" },
                            priceCents = pricePaise,
                            discountPercent = (discount.toIntOrNull() ?: 0).coerceIn(0, 80),
                            inStock = inStock,
                            todaysSpecial = special,
                            stockQty = (stockQty.toIntOrNull() ?: 20).coerceIn(0, 10_000),
                            caloriesKcal = (calories.toIntOrNull() ?: 410).coerceIn(0, 5000),
                            proteinGrams = (protein.toIntOrNull() ?: 22).coerceIn(0, 300),
                            oilLevel = oilLevel.trim().ifBlank { "Low Oil" },
                            glycemicNote = glycemicNote.trim().ifBlank { "Low GI" },
                            cogsCents = cogsPaise,
                            verifiedWeightGrams = grams,
                            regionalStyle = regionalStyle,
                            photoData = photoData,
                            photoPreset = photoPreset
                        )
                    )
                },
                modifier = Modifier.testTag("dish_editor_submit_button")
            ) {
                Text(if (isEditing) "Save Changes" else "Post Dish Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DeleteDishConfirmDialog(
    dish: DailyMenuItem,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = "Delete dish warning",
                tint = ChiliCrimson,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Delete Dish from Menu?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ChiliCrimson.copy(alpha = 0.35f))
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
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(10.dp),
                            borderWidth = 1.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dish.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${dish.kitchenName} • ${formatCurrency(dish.effectivePriceCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = "This dish and its photo will be permanently removed from your live customer menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ChiliCrimson),
                modifier = Modifier.testTag("confirm_delete_dish_button")
            ) {
                Text("Delete Dish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Dish") }
        }
    )
}
