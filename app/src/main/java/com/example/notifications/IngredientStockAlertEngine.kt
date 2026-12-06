package com.example.notifications

import com.example.data.DailyMenuItem
import com.example.data.InventoryCategory
import com.example.data.InventoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StockAlertSeverity(val label: String, val priorityRank: Int) {
    CRITICAL_OUT("OUT OF STOCK", 2),
    LOW_WARNING("LOW STOCK", 1)
}

data class LowStockIngredientAlert(
    val id: String,
    val inventoryItem: InventoryItem,
    val severity: StockAlertSeverity,
    val affectedDishNames: List<String>,
    val affectedMenuItems: List<DailyMenuItem>,
    val recommendedRestockQty: Double,
    val acknowledged: Boolean,
    val signatureKey: String
) {
    val headline: String
        get() = when (severity) {
            StockAlertSeverity.CRITICAL_OUT -> "Out of Stock: ${inventoryItem.name}"
            StockAlertSeverity.LOW_WARNING -> "Low Stock: ${inventoryItem.name}"
        }

    val summaryBody: String
        get() {
            val qtyStr = String.format(Locale.US, "%.1f", inventoryItem.quantity)
            val thresholdStr = String.format(Locale.US, "%.1f", inventoryItem.reorderThreshold)
            val dishPart = if (affectedDishNames.isNotEmpty()) {
                "Impacts: ${affectedDishNames.take(3).joinToString(", ")}"
            } else {
                "Kitchen pantry SKU (${inventoryItem.sku})"
            }
            return "$qtyStr ${inventoryItem.unit} left (threshold: $thresholdStr ${inventoryItem.unit}) • $dishPart"
        }
}

data class AlertActivityEntry(
    val id: String,
    val timestampLabel: String,
    val title: String,
    val detail: String,
    val severity: StockAlertSeverity,
    val systemNotificationSent: Boolean
)

/**
 * Evaluates Firestore kitchen inventory SKUs against low-stock thresholds,
 * resolves specific affected dishes, and calculates recipe consumption on order fire.
 */
object IngredientStockAlertEngine {

    private val ingredientKeywordMap: Map<String, List<String>> = mapOf(
        "millet" to listOf("millet", "phulka", "thali", "bajra", "jowar", "roti"),
        "jowar" to listOf("millet", "phulka", "thali", "roti"),
        "saffron" to listOf("biryani", "dum", "festive", "royal", "pulao", "kheer"),
        "spice" to listOf("biryani", "curry", "tadka", "masala", "thali"),
        "paneer" to listOf("paneer", "khichdi", "tikka", "butter", "makhani", "palak"),
        "dal" to listOf("dal", "tadka", "khichdi", "thali", "sambar"),
        "ghee" to listOf("tadka", "khichdi", "thali", "biryani", "paratha", "roti"),
        "fish" to listOf("fish", "maach", "coastal", "pondicherry", "curry"),
        "coconut" to listOf("pondicherry", "coastal", "appam", "fish", "curry"),
        "rice" to listOf("biryani", "khichdi", "bhaat", "rice", "pulao"),
        "basmati" to listOf("biryani", "pulao", "rice", "dum"),
        "mustard" to listOf("maach", "bengali", "fish", "tadka"),
        "tiffin" to listOf("thali", "tiffin", "khichdi", "meal"),
        "bagasse" to listOf("biryani", "curry", "bowl", "meal")
    )

    fun resolveAffectedDishes(
        item: InventoryItem,
        menuItems: List<DailyMenuItem>
    ): Pair<List<String>, List<DailyMenuItem>> {
        val explicitNames = item.linkedDishList
        val matchedMenu = mutableListOf<DailyMenuItem>()
        val resolvedNames = linkedSetOf<String>()

        // 1. Explicitly linked dish names saved on the InventoryItem
        explicitNames.forEach { explicit ->
            resolvedNames.add(explicit)
            menuItems.firstOrNull {
                it.name.equals(explicit, ignoreCase = true) ||
                    it.name.contains(explicit, ignoreCase = true)
            }?.let { if (it !in matchedMenu) matchedMenu.add(it) }
        }

        // 2. Smart recipe keyword inference from ingredient name -> specific menu dishes
        val ingLower = item.name.lowercase()
        val matchedTokens = ingredientKeywordMap.entries
            .filter { (key, _) -> ingLower.contains(key) }
            .flatMap { it.value }
            .toSet()

        if (matchedTokens.isNotEmpty()) {
            menuItems.forEach { dish ->
                val dishText = "${dish.name} ${dish.description} ${dish.category}".lowercase()
                if (matchedTokens.any { token -> dishText.contains(token) }) {
                    resolvedNames.add(dish.name)
                    if (dish !in matchedMenu) matchedMenu.add(dish)
                }
            }
        }

        // 3. Fallback direct word overlap between ingredient name & dish title/description
        if (resolvedNames.isEmpty() && item.categoryEnum != InventoryCategory.PACKAGING) {
            val significantWords = ingLower
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 4 && it !in setOf("organic", "fresh", "whole", "pure", "pack", "packs") }
            menuItems.forEach { dish ->
                val dishText = "${dish.name} ${dish.description}".lowercase()
                if (significantWords.any { word -> dishText.contains(word) }) {
                    resolvedNames.add(dish.name)
                    if (dish !in matchedMenu) matchedMenu.add(dish)
                }
            }
        }

        return resolvedNames.toList() to matchedMenu
    }

    fun evaluateAlerts(
        inventory: List<InventoryItem>,
        menuItems: List<DailyMenuItem>,
        acknowledgedSignatures: Set<String>
    ): List<LowStockIngredientAlert> {
        return inventory
            .filter { it.alertsEnabled && (it.isOutOfStock || it.isLowStock) }
            .map { item ->
                val severity = if (item.isOutOfStock) {
                    StockAlertSeverity.CRITICAL_OUT
                } else {
                    StockAlertSeverity.LOW_WARNING
                }
                val (dishNames, matchedDishes) = resolveAffectedDishes(item, menuItems)
                val recommendedRestock = (item.parLevel - item.quantity).coerceAtLeast(1.0)
                val signature = "${item.id}:${severity.name}"
                LowStockIngredientAlert(
                    id = item.id,
                    inventoryItem = item,
                    severity = severity,
                    affectedDishNames = dishNames,
                    affectedMenuItems = matchedDishes,
                    recommendedRestockQty = recommendedRestock,
                    acknowledged = signature in acknowledgedSignatures,
                    signatureKey = signature
                )
            }
            .sortedWith(
                compareByDescending<LowStockIngredientAlert> { it.severity.priorityRank }
                    .thenBy { it.acknowledged }
                    .thenBy { it.inventoryItem.stockRatio }
            )
    }

    /**
     * Computes ingredient consumption when an order is placed or accepted on KDS,
     * returning pairs of (InventoryItem, amountToDeduct).
     */
    fun computeOrderIngredientDeductions(
        orderItemsSummary: String,
        itemCount: Int,
        inventory: List<InventoryItem>,
        menuItems: List<DailyMenuItem>
    ): List<Pair<InventoryItem, Double>> {
        val summaryLower = orderItemsSummary.lowercase()
        val multiplier = itemCount.coerceIn(1, 10).toDouble()
        val deductions = mutableListOf<Pair<InventoryItem, Double>>()

        inventory.forEach { sku ->
            if (sku.quantity <= 0.0) return@forEach
            val (affectedNames, _) = resolveAffectedDishes(sku, menuItems)
            val directDishMatch = affectedNames.any { dishName ->
                val tokens = dishName.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }
                summaryLower.contains(dishName.lowercase()) ||
                    (tokens.size >= 2 && tokens.take(3).count { summaryLower.contains(it) } >= 2)
            }
            val directIngredientMatch = sku.name.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 4 && it !in setOf("organic", "fresh", "whole", "sanitized", "compostable") }
                .any { summaryLower.contains(it) }

            if (directDishMatch || directIngredientMatch) {
                val perOrderUnit = when (sku.categoryEnum) {
                    InventoryCategory.PACKAGING -> 1.0 * multiplier
                    InventoryCategory.SAUCES -> 0.5 * multiplier
                    else -> 0.5 * multiplier
                }
                deductions.add(sku to perOrderUnit.coerceAtLeast(0.5))
            }
        }
        return deductions
    }

    fun currentTimeLabel(): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
    }
}
