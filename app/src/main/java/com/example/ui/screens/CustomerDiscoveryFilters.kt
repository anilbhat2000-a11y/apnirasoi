package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TakeoutDining
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.data.KitchenPartner
import com.example.data.RegionalStyle
import com.example.delivery.KitchenProximityInfo
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily

enum class CustomerSortOption(
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    RELEVANCE("Relevance", "Relevance", "Recommended kitchens & specials"),
    DISTANCE("Distance", "Nearest", "Closest Pune kitchens first"),
    RATING("Rating", "Top Rated", "Highest customer-rated kitchens"),
    DELIVERY_TIME("Delivery Time", "Fastest", "Shortest predicted delivery ETA"),
    COST_LOW_TO_HIGH("Cost for One: Low to High", "Cost: Low → High", "Most budget-friendly meals first"),
    COST_HIGH_TO_LOW("Cost for One: High to Low", "Cost: High → Low", "Premium & festive meals first")
}

enum class CustomerOfferFilter(
    val label: String,
    val badgeText: String
) {
    DEALS_OF_THE_DAY("Deals of the Day", "DEAL OF THE DAY"),
    WEEKEND_DEAL("Weekend Deal", "WEEKEND DEAL")
}

enum class DishPriceBucket(
    val label: String,
    val shortLabel: String
) {
    UNDER_100("Under ₹100", "Under ₹100"),
    BETWEEN_100_250("₹100 – ₹250", "₹100–₹250"),
    BETWEEN_250_450("₹250 – ₹450", "₹250–₹450"),
    ABOVE_450("Above ₹450", "Above ₹450");

    fun matches(effectivePriceCents: Long): Boolean = when (this) {
        UNDER_100 -> effectivePriceCents < 10_000L
        BETWEEN_100_250 -> effectivePriceCents in 10_000L..24_999L
        BETWEEN_250_450 -> effectivePriceCents in 25_000L..45_000L
        ABOVE_450 -> effectivePriceCents > 45_000L
    }
}

enum class AuthHighlighterFilter(
    val label: String,
    val badgeText: String,
    val description: String
) {
    PURE_VEG(
        label = "Pure Veg",
        badgeText = "Pure Veg",
        description = "Verified 100% vegetarian kitchen & dishes"
    ),
    NO_PACKAGING_CHARGES(
        label = "No Packaging Charges",
        badgeText = "₹0 Packaging",
        description = "Returnable stainless-steel tiffin • ₹0 packaging fee"
    ),
    LOW_PLASTIC_CHARGES(
        label = "Low Plastic Charges",
        badgeText = "Low Plastic",
        description = "Compostable eco bagasse or zero-plastic steel tiffin"
    )
}

data class CustomerDiscoveryFilterState(
    val sortOption: CustomerSortOption = CustomerSortOption.RELEVANCE,
    val selectedOffers: Set<CustomerOfferFilter> = emptySet(),
    val selectedPriceBuckets: Set<DishPriceBucket> = emptySet(),
    val selectedHighlighters: Set<AuthHighlighterFilter> = emptySet()
) {
    val activeFilterCount: Int
        get() = selectedOffers.size +
            selectedPriceBuckets.size +
            selectedHighlighters.size +
            if (sortOption != CustomerSortOption.RELEVANCE) 1 else 0

    val hasAnyActive: Boolean
        get() = activeFilterCount > 0
}

data class KitchenAuthProfile(
    val isPureVeg: Boolean,
    val noPackagingCharges: Boolean,
    val lowPlasticCharges: Boolean,
    val avgCostForOneCents: Long
)

fun dishIsDealOfTheDay(dish: DailyMenuItem): Boolean =
    dish.todaysSpecial || dish.discountPercent > 0L

fun dishIsWeekendDeal(dish: DailyMenuItem): Boolean =
    dish.discountPercent >= 10L ||
        dish.regionalStyleEnum == RegionalStyle.FESTIVE ||
        dish.allTimeFavorite

fun dishMatchesOfferFilters(
    dish: DailyMenuItem,
    selectedOffers: Set<CustomerOfferFilter>
): Boolean {
    if (selectedOffers.isEmpty()) return true
    return selectedOffers.any { offer ->
        when (offer) {
            CustomerOfferFilter.DEALS_OF_THE_DAY -> dishIsDealOfTheDay(dish)
            CustomerOfferFilter.WEEKEND_DEAL -> dishIsWeekendDeal(dish)
        }
    }
}

fun dishMatchesPriceBuckets(
    dish: DailyMenuItem,
    selectedPriceBuckets: Set<DishPriceBucket>
): Boolean {
    if (selectedPriceBuckets.isEmpty()) return true
    return selectedPriceBuckets.any { it.matches(dish.effectivePriceCents) }
}

fun computeKitchenAuthProfile(
    kitchen: KitchenPartner,
    kitchenDishes: List<DailyMenuItem>
): KitchenAuthProfile {
    val isPureVeg = if (kitchenDishes.isNotEmpty()) {
        kitchenDishes.all { it.dietaryEnum != DietaryTag.NON_VEG }
    } else {
        val lowerCuisine = kitchen.cuisine.lowercase()
        !lowerCuisine.contains("non-veg") &&
            !lowerCuisine.contains("chicken") &&
            !lowerCuisine.contains("mutton") &&
            !lowerCuisine.contains("fish") &&
            !lowerCuisine.contains("seafood")
    }
    val noPackagingCharges = kitchen.reusableTiffinSupported
    val lowPlasticCharges = kitchen.reusableTiffinSupported || kitchen.counterPriceParity
    val avgCost = if (kitchenDishes.isNotEmpty()) {
        kitchenDishes.map { it.effectivePriceCents }.average().toLong()
    } else {
        18_000L
    }
    return KitchenAuthProfile(
        isPureVeg = isPureVeg,
        noPackagingCharges = noPackagingCharges,
        lowPlasticCharges = lowPlasticCharges,
        avgCostForOneCents = avgCost
    )
}

fun dishMatchesHighlighters(
    dish: DailyMenuItem,
    kitchen: KitchenPartner?,
    kitchenProfile: KitchenAuthProfile?,
    selectedHighlighters: Set<AuthHighlighterFilter>
): Boolean {
    if (selectedHighlighters.isEmpty()) return true
    return selectedHighlighters.all { highlighter ->
        when (highlighter) {
            AuthHighlighterFilter.PURE_VEG -> dish.dietaryEnum != DietaryTag.NON_VEG
            AuthHighlighterFilter.NO_PACKAGING_CHARGES ->
                kitchenProfile?.noPackagingCharges ?: (kitchen?.reusableTiffinSupported == true)
            AuthHighlighterFilter.LOW_PLASTIC_CHARGES ->
                kitchenProfile?.lowPlasticCharges ?: (kitchen?.reusableTiffinSupported == true || kitchen?.counterPriceParity == true)
        }
    }
}

fun filterAndSortKitchens(
    kitchens: List<KitchenPartner>,
    dishesByKitchenId: Map<String, List<DailyMenuItem>>,
    authProfilesByKitchenId: Map<String, KitchenAuthProfile>,
    proximityByKitchenId: Map<String, KitchenProximityInfo>,
    ratingByKitchenId: Map<String, Double>,
    filterState: CustomerDiscoveryFilterState
): List<KitchenPartner> {
    val filtered = kitchens.filter { kitchen ->
        val profile = authProfilesByKitchenId[kitchen.id]
            ?: computeKitchenAuthProfile(kitchen, dishesByKitchenId[kitchen.id].orEmpty())
        val kitchenDishes = dishesByKitchenId[kitchen.id].orEmpty()

        val matchesHighlighters = filterState.selectedHighlighters.all { highlighter ->
            when (highlighter) {
                AuthHighlighterFilter.PURE_VEG -> profile.isPureVeg
                AuthHighlighterFilter.NO_PACKAGING_CHARGES -> profile.noPackagingCharges
                AuthHighlighterFilter.LOW_PLASTIC_CHARGES -> profile.lowPlasticCharges
            }
        }
        val matchesOffers = filterState.selectedOffers.isEmpty() ||
            kitchenDishes.isEmpty() ||
            kitchenDishes.any { dishMatchesOfferFilters(it, filterState.selectedOffers) }
        val matchesPrice = filterState.selectedPriceBuckets.isEmpty() ||
            kitchenDishes.isEmpty() ||
            kitchenDishes.any { dishMatchesPriceBuckets(it, filterState.selectedPriceBuckets) }

        matchesHighlighters && matchesOffers && matchesPrice
    }

    return when (filterState.sortOption) {
        CustomerSortOption.RELEVANCE -> filtered.sortedWith(
            compareByDescending<KitchenPartner> { it.sponsoredActive }
                .thenByDescending { if (it.sponsoredActive) it.sponsoredBidCents else 0L }
                .thenBy { proximityByKitchenId[it.id]?.distanceKm ?: 99.0 }
                .thenByDescending { ratingByKitchenId[it.id] ?: it.rating }
        )
        CustomerSortOption.DISTANCE -> filtered.sortedWith(
            compareBy<KitchenPartner> { proximityByKitchenId[it.id]?.distanceKm ?: 99.0 }
                .thenByDescending { ratingByKitchenId[it.id] ?: it.rating }
        )
        CustomerSortOption.RATING -> filtered.sortedWith(
            compareByDescending<KitchenPartner> { ratingByKitchenId[it.id] ?: it.rating }
                .thenBy { proximityByKitchenId[it.id]?.distanceKm ?: 99.0 }
        )
        CustomerSortOption.DELIVERY_TIME -> filtered.sortedWith(
            compareBy<KitchenPartner> {
                proximityByKitchenId[it.id]?.predictedDeliveryEtaMinutes ?: (it.prepTimeMinutes.toInt() + 14)
            }.thenBy { proximityByKitchenId[it.id]?.distanceKm ?: 99.0 }
        )
        CustomerSortOption.COST_LOW_TO_HIGH -> filtered.sortedWith(
            compareBy<KitchenPartner> {
                authProfilesByKitchenId[it.id]?.avgCostForOneCents ?: 18_000L
            }.thenByDescending { ratingByKitchenId[it.id] ?: it.rating }
        )
        CustomerSortOption.COST_HIGH_TO_LOW -> filtered.sortedWith(
            compareByDescending<KitchenPartner> {
                authProfilesByKitchenId[it.id]?.avgCostForOneCents ?: 18_000L
            }.thenByDescending { ratingByKitchenId[it.id] ?: it.rating }
        )
    }
}

fun filterAndSortDishes(
    dishes: List<DailyMenuItem>,
    kitchensById: Map<String, KitchenPartner>,
    authProfilesByKitchenId: Map<String, KitchenAuthProfile>,
    proximityByKitchenId: Map<String, KitchenProximityInfo>,
    ratingByKitchenId: Map<String, Double>,
    filterState: CustomerDiscoveryFilterState
): List<DailyMenuItem> {
    val filtered = dishes.filter { dish ->
        val kitchen = kitchensById[dish.kitchenId]
        val profile = authProfilesByKitchenId[dish.kitchenId]
        dishMatchesOfferFilters(dish, filterState.selectedOffers) &&
            dishMatchesPriceBuckets(dish, filterState.selectedPriceBuckets) &&
            dishMatchesHighlighters(dish, kitchen, profile, filterState.selectedHighlighters)
    }

    return when (filterState.sortOption) {
        CustomerSortOption.RELEVANCE -> filtered.sortedWith(
            compareByDescending<DailyMenuItem> { kitchensById[it.kitchenId]?.sponsoredActive == true }
                .thenByDescending { it.todaysSpecial }
                .thenByDescending { it.discountPercent }
                .thenByDescending { ratingByKitchenId[it.kitchenId] ?: kitchensById[it.kitchenId]?.rating ?: 0.0 }
        )
        CustomerSortOption.DISTANCE -> filtered.sortedWith(
            compareBy<DailyMenuItem> { proximityByKitchenId[it.kitchenId]?.distanceKm ?: 99.0 }
                .thenBy { it.effectivePriceCents }
        )
        CustomerSortOption.RATING -> filtered.sortedWith(
            compareByDescending<DailyMenuItem> {
                ratingByKitchenId[it.kitchenId] ?: kitchensById[it.kitchenId]?.rating ?: 0.0
            }.thenByDescending { it.todaysSpecial }
        )
        CustomerSortOption.DELIVERY_TIME -> filtered.sortedWith(
            compareBy<DailyMenuItem> {
                proximityByKitchenId[it.kitchenId]?.predictedDeliveryEtaMinutes
                    ?: ((kitchensById[it.kitchenId]?.prepTimeMinutes?.toInt() ?: 20) + 14)
            }.thenBy { proximityByKitchenId[it.kitchenId]?.distanceKm ?: 99.0 }
        )
        CustomerSortOption.COST_LOW_TO_HIGH -> filtered.sortedWith(
            compareBy<DailyMenuItem> { it.effectivePriceCents }
                .thenByDescending { ratingByKitchenId[it.kitchenId] ?: 0.0 }
        )
        CustomerSortOption.COST_HIGH_TO_LOW -> filtered.sortedWith(
            compareByDescending<DailyMenuItem> { it.effectivePriceCents }
                .thenByDescending { ratingByKitchenId[it.kitchenId] ?: 0.0 }
        )
    }
}

@Composable
fun CustomerQuickSortAndFilterStrip(
    filterState: CustomerDiscoveryFilterState,
    extraFilterCount: Int,
    onSelectSort: (CustomerSortOption) -> Unit,
    onToggleOffer: (CustomerOfferFilter) -> Unit,
    onTogglePriceBucket: (DishPriceBucket) -> Unit,
    onToggleHighlighter: (AuthHighlighterFilter) -> Unit,
    onOpenFullFilterModal: () -> Unit
) {
    var sortDropdownExpanded by remember { mutableStateOf(false) }
    val totalActiveCount = filterState.activeFilterCount + extraFilterCount

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        // 1. Sort By Quick Dropdown Pill
        item {
            Box {
                val isCustomSort = filterState.sortOption != CustomerSortOption.RELEVANCE
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isCustomSort) EmberSaffron.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isCustomSort) 1.4.dp else 1.dp,
                        color = if (isCustomSort) EmberSaffron else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable { sortDropdownExpanded = true }
                        .testTag("customer_sort_dropdown_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort options",
                            tint = if (isCustomSort) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Sort: ${filterState.sortOption.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isCustomSort) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isCustomSort) EmberSaffron else MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = if (isCustomSort) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = sortDropdownExpanded,
                    onDismissRequest = { sortDropdownExpanded = false }
                ) {
                    CustomerSortOption.entries.forEach { option ->
                        val selected = filterState.sortOption == option
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) EmberSaffron else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = sortOptionIcon(option),
                                    contentDescription = null,
                                    tint = if (selected) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = EmberSaffron,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                onSelectSort(option)
                                sortDropdownExpanded = false
                            },
                            modifier = Modifier.testTag("sort_option_${option.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. All Filters Shortcut Pill
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (totalActiveCount > 0) BrassAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (totalActiveCount > 0) 1.4.dp else 1.dp,
                    color = if (totalActiveCount > 0) BrassAmber else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clickable(onClick = onOpenFullFilterModal)
                    .testTag("quick_open_all_filters")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Open all filters",
                        tint = if (totalActiveCount > 0) BrassAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (totalActiveCount > 0) "All Filters ($totalActiveCount)" else "All Filters",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (totalActiveCount > 0) BrassAmber else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 3. Offers Quick Chips (Deals of the Day, Weekend Deal)
        items(CustomerOfferFilter.entries, key = { it.name }) { offer ->
            val selected = offer in filterState.selectedOffers
            FilterChip(
                selected = selected,
                onClick = { onToggleOffer(offer) },
                leadingIcon = {
                    Icon(
                        imageVector = if (offer == CustomerOfferFilter.DEALS_OF_THE_DAY) {
                            Icons.Filled.LocalOffer
                        } else {
                            Icons.Filled.Weekend
                        },
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = offer.label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ChiliCrimson.copy(alpha = 0.14f),
                    selectedLabelColor = ChiliCrimson,
                    selectedLeadingIconColor = ChiliCrimson
                ),
                modifier = Modifier.testTag("quick_offer_${offer.name.lowercase()}")
            )
        }

        // 4. Authentication Highlighters Quick Chips
        items(AuthHighlighterFilter.entries, key = { it.name }) { highlighter ->
            val selected = highlighter in filterState.selectedHighlighters
            FilterChip(
                selected = selected,
                onClick = { onToggleHighlighter(highlighter) },
                leadingIcon = {
                    Icon(
                        imageVector = highlighterIcon(highlighter),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = highlighter.badgeText,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HerbEmerald.copy(alpha = 0.16f),
                    selectedLabelColor = HerbEmerald,
                    selectedLeadingIconColor = HerbEmerald
                ),
                modifier = Modifier.testTag("quick_auth_${highlighter.name.lowercase()}")
            )
        }

        // 5. Dish Price Quick Chips
        items(DishPriceBucket.entries, key = { it.name }) { bucket ->
            val selected = bucket in filterState.selectedPriceBuckets
            FilterChip(
                selected = selected,
                onClick = { onTogglePriceBucket(bucket) },
                label = {
                    Text(
                        text = bucket.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CobaltDispatch.copy(alpha = 0.14f),
                    selectedLabelColor = CobaltDispatch
                ),
                modifier = Modifier.testTag("quick_price_${bucket.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerSortAndFilterDialog(
    initialState: CustomerDiscoveryFilterState,
    selectedRegional: RegionalStyle?,
    selectedDietary: DietaryTag?,
    onApply: (
        filterState: CustomerDiscoveryFilterState,
        regional: RegionalStyle?,
        dietary: DietaryTag?
    ) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var draftState by remember(initialState) { mutableStateOf(initialState) }
    var draftRegional by remember(selectedRegional) { mutableStateOf(selectedRegional) }
    var draftDietary by remember(selectedDietary) { mutableStateOf(selectedDietary) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, BrassAmber.copy(alpha = 0.55f)),
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Sort & Filter",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sort by speed, rating or price & pick verified kitchen badges",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_sort_filter_dialog")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close sort and filter")
                    }
                }
                HorizontalDivider()

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Section 1: Sort By
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterSectionHeading(
                            icon = Icons.AutoMirrored.Filled.Sort,
                            title = "Sort By",
                            accent = EmberSaffron
                        )
                        CustomerSortOption.entries.forEach { option ->
                            val selected = draftState.sortOption == option
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) EmberSaffron.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (selected) 1.4.dp else 0.8.dp,
                                    color = if (selected) EmberSaffron else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        draftState = draftState.copy(sortOption = option)
                                    }
                                    .testTag("dialog_sort_${option.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = sortOptionIcon(option),
                                            contentDescription = null,
                                            tint = if (selected) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) EmberSaffron else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = option.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (selected) {
                                            Icons.Filled.RadioButtonChecked
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = if (selected) "Selected" else "Not selected",
                                        tint = if (selected) EmberSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Section 2: Offers (Deals of the Day, Weekend Deal)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterSectionHeading(
                            icon = Icons.Filled.LocalOffer,
                            title = "Offers",
                            accent = ChiliCrimson
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomerOfferFilter.entries.forEach { offer ->
                                val selected = offer in draftState.selectedOffers
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) {
                                            draftState.selectedOffers - offer
                                        } else {
                                            draftState.selectedOffers + offer
                                        }
                                        draftState = draftState.copy(selectedOffers = next)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (offer == CustomerOfferFilter.DEALS_OF_THE_DAY) {
                                                Icons.Filled.LocalOffer
                                            } else {
                                                Icons.Filled.Weekend
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = offer.label,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChiliCrimson.copy(alpha = 0.14f),
                                        selectedLabelColor = ChiliCrimson,
                                        selectedLeadingIconColor = ChiliCrimson
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dialog_offer_${offer.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    // Section 3: Dish Price (Cost for One)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterSectionHeading(
                            icon = Icons.Filled.CurrencyRupee,
                            title = "Dish Price (Cost for One)",
                            accent = CobaltDispatch
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DishPriceBucket.entries.forEach { bucket ->
                                val selected = bucket in draftState.selectedPriceBuckets
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) {
                                            draftState.selectedPriceBuckets - bucket
                                        } else {
                                            draftState.selectedPriceBuckets + bucket
                                        }
                                        draftState = draftState.copy(selectedPriceBuckets = next)
                                    },
                                    label = {
                                        Text(
                                            text = bucket.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = MonoFontFamily
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CobaltDispatch.copy(alpha = 0.14f),
                                        selectedLabelColor = CobaltDispatch
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dialog_price_${bucket.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    // Section 4: Authentication Highlighters
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterSectionHeading(
                            icon = Icons.Filled.Verified,
                            title = "Authentication Highlighters",
                            accent = HerbEmerald
                        )
                        AuthHighlighterFilter.entries.forEach { highlighter ->
                            val selected = highlighter in draftState.selectedHighlighters
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) HerbEmerald.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.9.dp,
                                    color = if (selected) HerbEmerald else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable {
                                        val next = if (selected) {
                                            draftState.selectedHighlighters - highlighter
                                        } else {
                                            draftState.selectedHighlighters + highlighter
                                        }
                                        draftState = draftState.copy(selectedHighlighters = next)
                                    }
                                    .testTag("dialog_auth_${highlighter.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = highlighterIcon(highlighter),
                                            contentDescription = null,
                                            tint = if (selected) HerbEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = highlighter.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) HerbEmerald else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = highlighter.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (selected) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = if (selected) "Selected" else "Not selected",
                                        tint = if (selected) HerbEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Section 5: Home & Regional Style + Dietary Seal
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Home & Regional Style",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RegionalStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = draftRegional == style,
                                    onClick = {
                                        draftRegional = if (draftRegional == style) null else style
                                    },
                                    label = { Text(style.label) },
                                    modifier = Modifier.testTag("filter_regional_${style.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Dietary Seal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DietaryTag.entries.forEach { tag ->
                                FilterChip(
                                    selected = draftDietary == tag,
                                    onClick = {
                                        draftDietary = if (draftDietary == tag) null else tag
                                    },
                                    label = { Text(tag.label) },
                                    modifier = Modifier.testTag("filter_diet_${tag.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Sticky Action Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetAll()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dialog_clear_all_filters")
                    ) {
                        Text("Clear All")
                    }
                    Button(
                        onClick = {
                            onApply(draftState, draftRegional, draftDietary)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("dialog_apply_filters")
                    ) {
                        val badge = draftState.activeFilterCount +
                            listOfNotNull(draftRegional, draftDietary).size
                        Text(
                            text = if (badge > 0) "Apply ($badge)" else "Apply",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthenticationHighlightersRow(
    isPureVeg: Boolean,
    noPackagingCharges: Boolean,
    lowPlasticCharges: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isPureVeg && !noPackagingCharges && !lowPlasticCharges) return
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isPureVeg) {
            AuthHighlighterBadge(
                icon = Icons.Filled.Eco,
                label = "Pure Veg",
                accent = HerbEmerald
            )
        }
        if (noPackagingCharges) {
            AuthHighlighterBadge(
                icon = Icons.Filled.TakeoutDining,
                label = "₹0 Packaging",
                accent = CobaltDispatch
            )
        }
        if (lowPlasticCharges) {
            AuthHighlighterBadge(
                icon = Icons.Filled.Recycling,
                label = "Low Plastic",
                accent = BrassAmber
            )
        }
    }
}

@Composable
private fun AuthHighlighterBadge(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OfferDealPill(
    label: String,
    accent: Color = ChiliCrimson
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalOffer,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
fun EmptyFilteredResultsCard(
    activeSummary: String,
    onResetFilters: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, BrassAmber.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = null,
                tint = EmberSaffron,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "No matching dishes for these filters",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = activeSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onResetFilters,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("empty_results_reset_filters")
            ) {
                Text("Reset Sort & Filters", fontWeight = FontWeight.Bold, color = EmberSaffron)
            }
        }
    }
}

@Composable
private fun FilterSectionHeading(
    icon: ImageVector,
    title: String,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun sortOptionIcon(option: CustomerSortOption): ImageVector = when (option) {
    CustomerSortOption.RELEVANCE -> Icons.Filled.Verified
    CustomerSortOption.DISTANCE -> Icons.Filled.NearMe
    CustomerSortOption.RATING -> Icons.Filled.Star
    CustomerSortOption.DELIVERY_TIME -> Icons.Filled.Schedule
    CustomerSortOption.COST_LOW_TO_HIGH -> Icons.Filled.CurrencyRupee
    CustomerSortOption.COST_HIGH_TO_LOW -> Icons.Filled.CurrencyRupee
}

private fun highlighterIcon(highlighter: AuthHighlighterFilter): ImageVector = when (highlighter) {
    AuthHighlighterFilter.PURE_VEG -> Icons.Filled.Eco
    AuthHighlighterFilter.NO_PACKAGING_CHARGES -> Icons.Filled.TakeoutDining
    AuthHighlighterFilter.LOW_PLASTIC_CHARGES -> Icons.Filled.Recycling
}
