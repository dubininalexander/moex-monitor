package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.util.convertMillisToDateString
import java.util.Locale

@Composable
fun WatchlistItemsList(
    list: List<SavedSecurity>,
    toolbarUiState: WatchlistToolbarUiState,
    onSecurityClick: ((String) -> Unit)? = null,
    onRemove: ((String) -> Unit)? = null,
) {
    val shares = list.filter { it.type == SavedSecurityType.Share }
    val bonds = list.filter { it.type == SavedSecurityType.Bond }
    val otherItems = list.filter {
        it.type != SavedSecurityType.Share && it.type != SavedSecurityType.Bond
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            when (toolbarUiState.group) {
                WatchlistGroup.NONE -> {
                    watchlistSecurityItems(
                        items = list,
                        viewType = toolbarUiState.viewType,
                        onSecurityClick = onSecurityClick,
                        onRemove = onRemove
                    )
                }

                WatchlistGroup.TYPE -> {
                    watchlistSection(
                        title = "Акции",
                        subtitle = "Долевые инструменты",
                        items = shares,
                        style = WatchlistSectionStyle.SHARES,
                        viewType = toolbarUiState.viewType,
                        onSecurityClick = onSecurityClick,
                        onRemove = onRemove
                    )
                    watchlistSection(
                        title = "Облигации",
                        subtitle = "Долговые инструменты",
                        items = bonds,
                        style = WatchlistSectionStyle.BONDS,
                        viewType = toolbarUiState.viewType,
                        onSecurityClick = onSecurityClick,
                        onRemove = onRemove,
                        topPadding = if (shares.isNotEmpty()) 4.dp else 0.dp
                    )
                    watchlistSection(
                        title = "Прочее",
                        subtitle = "Прочие инструменты",
                        items = otherItems,
                        style = WatchlistSectionStyle.OTHER,
                        viewType = toolbarUiState.viewType,
                        onSecurityClick = onSecurityClick,
                        onRemove = onRemove,
                        topPadding = if (shares.isNotEmpty() || bonds.isNotEmpty()) 4.dp else 0.dp
                    )
                }
            }

        }
    }
}

private fun LazyListScope.watchlistSection(
    title: String,
    subtitle: String,
    items: List<SavedSecurity>,
    style: WatchlistSectionStyle,
    viewType: WatchlistViewType,
    onSecurityClick: ((String) -> Unit)?,
    onRemove: ((String) -> Unit)?,
    topPadding: Dp = 0.dp,
) {
    if (items.isEmpty()) return

    item(key = "section_header_$title") {
        WatchlistSectionHeader(
            title = title,
            subtitle = subtitle,
            count = items.size,
            style = style,
            modifier = Modifier.padding(top = topPadding)
        )
    }

    watchlistSecurityItems(
        items = items,
        viewType = viewType,
        onSecurityClick = onSecurityClick,
        onRemove = onRemove
    )
}

private fun LazyListScope.watchlistSecurityItems(
    items: List<SavedSecurity>,
    viewType: WatchlistViewType,
    onSecurityClick: ((String) -> Unit)?,
    onRemove: ((String) -> Unit)?,
) {
    items(
        items = items,
        key = { it.isin }
    ) { item ->
        WatchlistSecurityRow(
            item = item,
            viewType = viewType,
            onSecurityClick = onSecurityClick,
            onRemove = onRemove
        )
    }
}

@Composable
private fun WatchlistSecurityRow(
    item: SavedSecurity,
    viewType: WatchlistViewType,
    onSecurityClick: ((String) -> Unit)?,
    onRemove: ((String) -> Unit)?,
) {
    WatchlistItemCardWithSwipe(
        fullName = item.fullName,
        details = item.isin,
        price = item.lastPrice?.let { price ->
            String.format(Locale.US, "%.2f", price)
        },
        changePercent = item.changePercent,
        updateTime = item.lastPriceUpdatedAt?.let { time ->
            convertMillisToDateString(time)
        },
        onClick = {
            onSecurityClick?.invoke(item.isin)
        },
        onRemove = {
            onRemove?.invoke(item.isin)
        },
        viewType = viewType
    )
}

@Composable
private fun WatchlistSectionHeader(
    title: String,
    subtitle: String,
    count: Int,
    style: WatchlistSectionStyle,
    modifier: Modifier = Modifier,
) {
    val (countColor, countContentColor) = when (style) {
        WatchlistSectionStyle.SHARES -> {
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }
        WatchlistSectionStyle.BONDS -> {
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        }
        WatchlistSectionStyle.OTHER -> {
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 2.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                color = countColor,
                contentColor = countContentColor,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = count.toString(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private enum class WatchlistSectionStyle {
    SHARES,
    BONDS,
    OTHER,
}



@Preview
@Composable
fun PreviewListGrouped() {
    WatchlistItemsList(
        list = listOf(
                getTestSavedSecurityItem("RUblablaIsin", "Сбер бла бла", SavedSecurityType.Share),
             getTestSavedSecurityItem("MTS", "MTS бла бла", SavedSecurityType.Share),
                getTestSavedSecurityItem("RU ofz isin", "ОФЗ бла бла", SavedSecurityType.Bond),
            ),
        toolbarUiState = WatchlistToolbarUiState(group = WatchlistGroup.TYPE),
    )
}

@Preview
@Composable
fun PreviewListNonGrouped() {
    WatchlistItemsList(
        list = listOf(
            getTestSavedSecurityItem("RUblablaIsin", "Сбер бла бла", SavedSecurityType.Share),
            getTestSavedSecurityItem("RU ofz isin", "ОФЗ бла бла", SavedSecurityType.Bond),
        ),
        toolbarUiState = WatchlistToolbarUiState(group = WatchlistGroup.NONE),
    )
}

private fun getTestSavedSecurityItem(isin: String, fullName: String, type: SavedSecurityType): SavedSecurity {
    val lastUpdated = System.currentTimeMillis()

    return SavedSecurity(
        isin = isin,
        secid = "RUblablaIsin",
        shortName = "Full name 1",
        fullName = fullName,
        type = type,
        group = "stock_shares",
        market = "shares",
        primaryBoardId = "TQBR",
        marketPriceBoardId = "TQBR",
        effectiveBoardId = "TQBR",
        addedAt = lastUpdated,
        lastResolvedAt = lastUpdated,
        lastPrice = 100.23,
        openPrice = null,
        lowPrice = null,
        highPrice = null,
        changePercent = null,
        volumeToday = null,
        yield = null,
        effectiveYield = null,
        couponValue = null,
        nextCouponDate = null,
        accruedInterest = null,
        maturityDate = null,
        lastPriceUpdatedAt = lastUpdated,
    )
}