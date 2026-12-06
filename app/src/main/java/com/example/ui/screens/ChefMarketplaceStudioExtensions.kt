package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DiningReservation
import com.example.data.KitchenOrder
import com.example.data.KitchenPartner
import com.example.data.KitchenReview
import com.example.data.ReservationStatus
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CobaltDispatch
import com.example.ui.theme.EmberSaffron
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun KdsRejectOrderDialog(
    order: KitchenOrder,
    onDismiss: () -> Unit,
    onConfirmReject: (String) -> Unit
) {
    val reasons = listOf(
        "Key ingredient out of stock",
        "Kitchen at peak capacity",
        "Closing kitchen prep early",
        "Steel tiffin / packaging unavailable"
    )
    var selectedReason by remember(order.id) { mutableStateOf(reasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject Order #${order.orderNumber}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Rejecting cancels the order and triggers an instant customer refund. Select a reason:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReject(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = ChiliCrimson),
                modifier = Modifier.testTag("confirm_reject_order_${order.id}")
            ) {
                Text("Reject & Refund")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Order") }
        }
    )
}

@Composable
fun SponsoredAdBiddingCard(
    kitchen: KitchenPartner,
    isBusy: Boolean,
    onSaveSponsoredAd: (KitchenPartner, Boolean, Long) -> Unit
) {
    var active by remember(kitchen.id, kitchen.sponsoredActive) { mutableStateOf(kitchen.sponsoredActive) }
    var selectedBidCents by remember(kitchen.id, kitchen.sponsoredBidCents) {
        mutableLongStateOf(if (kitchen.sponsoredBidCents > 0L) kitchen.sponsoredBidCents else 10000L)
    }
    val bidTiers = listOf(
        5000L to "₹50/day",
        10000L to "₹100/day",
        20000L to "₹200/day",
        35000L to "₹350/day"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sponsored_ad_bidding_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (active) BrassAmber else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = BrassAmber)
                    Column {
                        Text(
                            text = "Sponsored Search Boost",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bid for #1 PROMOTED placement in Pune customer discovery",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    modifier = Modifier.testTag("sponsored_ad_toggle")
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bidTiers) { (paise, label) ->
                    FilterChip(
                        selected = selectedBidCents == paise,
                        onClick = { selectedBidCents = paise },
                        label = { Text(label, fontFamily = MonoFontFamily) },
                        modifier = Modifier.testTag("ad_bid_${paise / 100}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (active) "LIVE BID • ₹${selectedBidCents / 100}/DAY" else "BOOST PAUSED",
                    accent = if (active) BrassAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onSaveSponsoredAd(kitchen, active, if (active) selectedBidCents else 0L) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberSaffron),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("save_sponsored_ad_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Ad Bid", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ChefCustomerReviewsCard(
    kitchen: KitchenPartner,
    reviews: List<KitchenReview>
) {
    val kitchenReviews = remember(kitchen.id, reviews) {
        reviews.filter { it.kitchenId == kitchen.id }
    }
    val avgRating = remember(kitchen.rating, kitchenReviews) {
        if (kitchenReviews.isNotEmpty()) kitchenReviews.map { it.rating.toDouble() }.average()
        else kitchen.rating
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chef_reviews_management_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f))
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = BrassAmber)
                    Column {
                        Text(
                            text = "Customer Reviews & Ratings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${kitchenReviews.size} live verified reviews for ${kitchen.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = "★ ${String.format(Locale.US, "%.1f", avgRating)}",
                    accent = BrassAmber
                )
            }

            if (kitchenReviews.isEmpty()) {
                Text(
                    text = "No diner reviews submitted yet. Verified customer feedback will appear here in real time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                kitchenReviews.take(3).forEachIndexed { index, review ->
                    if (index > 0) HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = review.reviewerName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "★ ${review.rating}/5 • Taste ${review.tasteRating} • Hygiene ${review.hygieneRating}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = BrassAmber
                            )
                        }
                        if (review.comment.isNotBlank()) {
                            Text(
                                text = review.comment,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChefDiningReservationsCard(
    reservations: List<DiningReservation>,
    isBusy: Boolean,
    onUpdateStatus: (DiningReservation, ReservationStatus) -> Unit
) {
    if (reservations.isEmpty()) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chef_dining_reservations_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltDispatch.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.EventSeat, contentDescription = null, tint = CobaltDispatch)
                Text(
                    text = "Chef's Table Reservations (${reservations.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            reservations.take(5).forEachIndexed { idx, res ->
                if (idx > 0) HorizontalDivider()
                val accent = when (res.statusEnum) {
                    ReservationStatus.CONFIRMED -> HerbEmerald
                    ReservationStatus.SEATED -> CobaltDispatch
                    ReservationStatus.CANCELLED -> ChiliCrimson
                    ReservationStatus.REQUESTED -> BrassAmber
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${res.guestName} • ${res.guestCount} guests",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${res.reservationDate} • ${res.timeSlot}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = res.statusEnum.label, accent = accent)
                    }
                    if (res.specialRequest.isNotBlank()) {
                        Text(
                            text = "Note: ${res.specialRequest}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmberSaffron
                        )
                    }
                    if (res.statusEnum == ReservationStatus.REQUESTED || res.statusEnum == ReservationStatus.CONFIRMED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (res.statusEnum == ReservationStatus.REQUESTED) {
                                Button(
                                    onClick = { onUpdateStatus(res, ReservationStatus.CONFIRMED) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = HerbEmerald),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Confirm Table", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Button(
                                    onClick = { onUpdateStatus(res, ReservationStatus.SEATED) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = CobaltDispatch),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Mark Seated", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(res, ReservationStatus.CANCELLED) },
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Decline", style = MaterialTheme.typography.labelSmall, color = ChiliCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
