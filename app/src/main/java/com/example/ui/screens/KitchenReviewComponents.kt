package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.DailyMenuItem
import com.example.data.KitchenPartner
import com.example.data.KitchenReview
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Locale

data class KitchenRatingStats(
    val averageRating: Double,
    val reviewCount: Int,
    val hasCustomerReviews: Boolean,
    val starCounts: Map<Int, Int>,
    val avgTaste: Double,
    val avgHygiene: Double,
    val avgPackaging: Double
)

fun computeKitchenRatingStats(
    kitchen: KitchenPartner,
    reviews: List<KitchenReview>
): KitchenRatingStats {
    if (reviews.isEmpty()) {
        return KitchenRatingStats(
            averageRating = kitchen.rating.coerceIn(0.0, 5.0),
            reviewCount = kitchen.reviewCount.toInt().coerceAtLeast(0),
            hasCustomerReviews = false,
            starCounts = (1..5).associateWith { 0 },
            avgTaste = kitchen.rating.coerceIn(0.0, 5.0),
            avgHygiene = kitchen.rating.coerceIn(0.0, 5.0),
            avgPackaging = kitchen.rating.coerceIn(0.0, 5.0)
        )
    }
    val avg = reviews.map { it.rating.toDouble() }.average()
    val counts = (1..5).associateWith { star -> reviews.count { it.rating.toInt() == star } }
    return KitchenRatingStats(
        averageRating = avg,
        reviewCount = reviews.size,
        hasCustomerReviews = true,
        starCounts = counts,
        avgTaste = reviews.map { it.tasteRating.toDouble() }.average(),
        avgHygiene = reviews.map { it.hygieneRating.toDouble() }.average(),
        avgPackaging = reviews.map { it.packagingRating.toDouble() }.average()
    )
}

private val REVIEW_HIGHLIGHT_TAGS = listOf(
    "Ghar Ka Swaad",
    "Clean Steel Tiffin",
    "Fresh Spices",
    "Generous Portion",
    "Low Oil & Healthy",
    "On-Time Prep",
    "Honest Price",
    "Strictly Jain"
)

private fun ratingMoodLabel(stars: Int): String = when (stars) {
    1 -> "Needs Improvement"
    2 -> "Below Expectations"
    3 -> "Good Home Meal"
    4 -> "Delicious & Fresh!"
    else -> "Maa Ke Haath Jaisa! (5★)"
}

@Composable
fun KitchenRatingSummaryCard(
    kitchen: KitchenPartner,
    stats: KitchenRatingStats,
    onWriteReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("kitchen_rating_summary_${kitchen.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            BrassAmber.copy(alpha = 0.14f),
                            EmberSaffron.copy(alpha = 0.06f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Big Average Score Column
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", stats.averageRating),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = BrassAmber
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        val filledStars = kotlin.math.round(stats.averageRating).toInt().coerceIn(0, 5)
                        for (star in 1..5) {
                            Icon(
                                imageVector = if (star <= filledStars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                                tint = BrassAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = if (stats.reviewCount == 1) "1 review" else "${stats.reviewCount} reviews",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 5-Star Distribution Bars
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (star in 5 downTo 1) {
                        val count = stats.starCounts[star] ?: 0
                        val fraction = if (stats.reviewCount > 0) count.toFloat() / stats.reviewCount.toFloat() else 0f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${star}★",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(22.dp)
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (star >= 4) HerbEmerald else if (star == 3) BrassAmber else ChiliCrimson,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(18.dp)
                            )
                        }
                    }
                }
            }

            if (stats.hasCustomerReviews) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubMetricPill("Taste", stats.avgTaste, EmberSaffron, Modifier.weight(1f))
                    SubMetricPill("Hygiene", stats.avgHygiene, HerbEmerald, Modifier.weight(1f))
                    SubMetricPill("Packaging", stats.avgPackaging, CobaltDispatch, Modifier.weight(1f))
                }
            }

            Button(
                onClick = onWriteReviewClick,
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("write_kitchen_review_button_${kitchen.id}")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Write a Review for ${kitchen.chefName.ifBlank { "This Kitchen" }}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SubMetricPill(
    label: String,
    value: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "${String.format(Locale.US, "%.1f", value)}★",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KitchenReviewItemCard(
    review: KitchenReview,
    canDelete: Boolean,
    onDeleteReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(review.createdAt) {
        val d = review.createdAt?.toDate()
        if (d != null) SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(d) else "Just now"
    }
    val initial = review.reviewerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    val ratingAccent = when {
        review.rating >= 4L -> HerbEmerald
        review.rating == 3L -> BrassAmber
        else -> ChiliCrimson
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("kitchen_review_card_${review.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = EmberSaffron.copy(alpha = 0.18f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmberSaffron
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = review.reviewerName.ifBlank { "ApniRasoi Diner" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (review.verifiedOrder) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified Diner",
                                    tint = HerbEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = if (review.verifiedOrder) "Verified Diner • $dateLabel" else "Neighbor Review • $dateLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = "${review.rating}.0 ★", accent = ratingAccent)
                    if (canDelete) {
                        IconButton(
                            onClick = onDeleteReview,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_kitchen_review_${review.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete review",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (review.dishOrdered.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = EmberSaffron,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Tried: ${review.dishOrdered}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmberSaffron,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (review.comment.isNotBlank()) {
                Text(
                    text = "\"${review.comment}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (review.tagList.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    review.tagList.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Taste ${review.tasteRating}★ • Hygiene ${review.hygieneRating}★ • Packaging ${review.packagingRating}★",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WriteKitchenReviewDialog(
    kitchen: KitchenPartner,
    kitchenDishes: List<DailyMenuItem>,
    defaultReviewerName: String,
    isVerifiedDiner: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitReview: (
        reviewerName: String,
        rating: Int,
        tasteRating: Int,
        hygieneRating: Int,
        packagingRating: Int,
        comment: String,
        highlightTags: List<String>,
        dishOrdered: String
    ) -> Unit
) {
    var reviewerName by remember(defaultReviewerName) {
        mutableStateOf(defaultReviewerName.ifBlank { "Pune Neighbor" })
    }
    var overallRating by remember { mutableIntStateOf(5) }
    var tasteRating by remember { mutableIntStateOf(5) }
    var hygieneRating by remember { mutableIntStateOf(5) }
    var packagingRating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(setOf("Ghar Ka Swaad")) }
    var selectedDish by remember { mutableStateOf(kitchenDishes.firstOrNull()?.name ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = chefPortraitRes(kitchen)),
                    contentDescription = kitchen.chefName,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                )
                Column {
                    Text("Rate Kitchen Partner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = kitchen.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberSaffron,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Overall 1-5 Star Selector
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrassAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Tap a star for overall experience",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (star in 1..5) {
                                IconButton(
                                    onClick = {
                                        overallRating = star
                                        tasteRating = star
                                        hygieneRating = star
                                        packagingRating = star
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("kitchen_review_star_$star")
                                ) {
                                    Icon(
                                        imageVector = if (star <= overallRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Rate $star stars",
                                        tint = if (star <= overallRating) BrassAmber else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = ratingMoodLabel(overallRating),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmberSaffron
                        )
                    }
                }

                // Detailed Sub-Ratings
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactStarRatingRow("Taste & Authenticity", tasteRating) { tasteRating = it }
                    CompactStarRatingRow("Kitchen Hygiene", hygieneRating) { hygieneRating = it }
                    CompactStarRatingRow("Steel Tiffin / Packaging", packagingRating) { packagingRating = it }
                }

                HorizontalDivider()

                // Highlight Praise Chips
                Text(
                    text = "What stood out?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    REVIEW_HIGHLIGHT_TAGS.forEach { tag ->
                        val active = tag in selectedTags
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedTags = if (active) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Optional Dish Selector
                if (kitchenDishes.isNotEmpty()) {
                    Text(
                        text = "Dish you tried (optional)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        kitchenDishes.take(5).forEach { dish ->
                            val isChosen = selectedDish == dish.name
                            FilterChip(
                                selected = isChosen,
                                onClick = { selectedDish = if (isChosen) "" else dish.name },
                                label = { Text(dish.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reviewerName,
                    onValueChange = {
                        reviewerName = it.take(60)
                        validationError = null
                    },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kitchen_review_name_input")
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        comment = it.take(400)
                        validationError = null
                    },
                    label = { Text("Share your feedback (${comment.length}/400)") },
                    placeholder = { Text("How was the taste, portion, warmth, and packaging?") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kitchen_review_comment_input")
                )

                if (isVerifiedDiner) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = HerbEmerald, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Will be marked as Verified Diner based on your order history.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerbEmerald
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChiliCrimson,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val cleanName = reviewerName.trim()
                    val cleanComment = comment.trim()
                    when {
                        cleanName.isEmpty() -> validationError = "Please enter your name."
                        cleanComment.length < 4 -> validationError = "Please add a short feedback note (at least 4 characters)."
                        else -> onSubmitReview(
                            cleanName,
                            overallRating,
                            tasteRating,
                            hygieneRating,
                            packagingRating,
                            cleanComment,
                            selectedTags.toList(),
                            selectedDish
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                modifier = Modifier.testTag("submit_kitchen_review_button")
            ) {
                Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isBusy) "Saving..." else "Post Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CompactStarRatingRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (star in 1..5) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onChange(star) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (star <= value) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "$label $star stars",
                        tint = if (star <= value) BrassAmber else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
