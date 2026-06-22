package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs

@Composable
fun WatchlistItemCard(
    fullName: String,
    details: String,
    price: String?,
    changePercent: Double? = null,
    updateTime: String?,
    onClick: (() -> Unit)? = null,
    viewType: WatchlistViewType = WatchlistViewType.COMPACT
) {
    val cardModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    } else {
        Modifier.fillMaxWidth()
    }

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        when (viewType) {
            WatchlistViewType.COMPACT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = price ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = updateTime ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            WatchlistViewType.DETAILED -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildMetaLine(details = details, updateTime = updateTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildPriceLabel(price),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildChangeLabel(changePercent),
                            style = MaterialTheme.typography.bodyMedium,
                            color = changeColor(changePercent),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun buildMetaLine(details: String, updateTime: String?): String {
    val parts = mutableListOf<String>()
    parts.add(details)
    if (!updateTime.isNullOrBlank()) parts.add("обновлено $updateTime")
    return parts.joinToString(separator = " · ")
}

private fun buildPriceLabel(price: String?): String {
    return if (price.isNullOrBlank()) "—" else "$price ₽"
}

private fun buildChangeLabel(changePercent: Double?): String {
    if (changePercent == null) return "—"
    val sign = if (changePercent >= 0) "+" else "-"
    return String.format(Locale.US, "%s%.2f%%", sign, abs(changePercent))
}

@Composable
private fun changeColor(changePercent: Double?): Color {
    return when {
        changePercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
        changePercent < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
fun WatchlistItemCardWithSwipe(fullName: String,
                               details: String,
                               price: String?,
                               changePercent: Double? = null,
                               updateTime: String?,
                               modifier: Modifier = Modifier,
                               onClick: (() -> Unit)? = null,
                               onRemove: (() -> Unit)? = null,
                               viewType: WatchlistViewType = WatchlistViewType.COMPACT
) {
    val swipeToDismissBoxState = rememberSwipeToDismissBoxState(
        initialValue = SwipeToDismissBoxValue.Settled)

    LaunchedEffect(key1 = swipeToDismissBoxState.currentValue) {
        if(swipeToDismissBoxState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onRemove?.invoke()
        }
    }

    SwipeToDismissBox(
        state = swipeToDismissBoxState,
        modifier = modifier.fillMaxWidth(),
        backgroundContent = {
            when (swipeToDismissBoxState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> {

                }
                SwipeToDismissBoxValue.EndToStart -> {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove item",
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Red)
                            .wrapContentSize(Alignment.CenterEnd)
                            .padding(12.dp),
                        tint = Color.White
                    )
                }
                SwipeToDismissBoxValue.Settled -> {}
            }
        }
    ) {
        WatchlistItemCard(
            fullName = fullName,
            details = details,
            price = price,
            changePercent = changePercent,
            updateTime = updateTime,
            onClick = onClick,
            viewType = viewType
        )
    }
}

@Preview
@Composable
fun WatchlistItemCardPreview() {
    WatchlistItemCard(
        fullName = "Сбербанк",
        details = "RU0009029540",
        price = "321.84",
        changePercent = 1.42,
        updateTime = "14:52"
    )
}

@Preview
@Composable
fun WatchlistItemCardDetailedPreview() {
    WatchlistItemCard(
        fullName = "Лукойл",
        details = "RU0009024277",
        price = "7431.00",
        changePercent = -0.31,
        updateTime = "14:49",
        viewType = WatchlistViewType.DETAILED
    )
}