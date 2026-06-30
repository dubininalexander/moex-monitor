package com.moexmonitor.app.ui.screen.details

import androidx.compose.runtime.Immutable
import com.moexmonitor.app.domain.models.PriceCandle

@Immutable
data class PriceChartUiPoint(
    val open: Double,
    val close: Double,
    val high: Double,
    val low: Double,
    val begin: String,
)

@Immutable
data class PriceChartXAxisTick(
    val visibleIndex: Int,
    val label: String,
)

@Immutable
data class PriceChartViewport(
    val points: List<PriceChartUiPoint>,
    val minPrice: Double,
    val maxPrice: Double,
    val latestClose: Double,
    val changePercent: Double?,
    val firstLabel: String,
    val lastLabel: String,
    val priceLevels: List<Double>,
    val xAxisTicks: List<PriceChartXAxisTick>,
    val totalPoints: Int,
    val visiblePoints: Int,
    val panOffset: Int,
    val maxPanOffset: Int,
) {
    companion object {
        fun fromCandles(
            candles: List<PriceCandle>,
            zoomLevel: Int,
            panOffset: Int,
        ): PriceChartViewport? {
            val mapped = candles.mapNotNull { candle ->
                val open = candle.open ?: candle.close ?: candle.high ?: candle.low ?: return@mapNotNull null
                val close = candle.close ?: candle.open ?: candle.high ?: candle.low ?: return@mapNotNull null
                val high = candle.high ?: maxOf(open, close)
                val low = candle.low ?: minOf(open, close)

                PriceChartUiPoint(
                    open = open,
                    close = close,
                    high = maxOf(high, open, close),
                    low = minOf(low, open, close),
                    begin = candle.begin,
                )
            }

            if (mapped.isEmpty()) return null

            val visibleCount = visibleCount(mapped.size, zoomLevel)
            val maxPanOffset = (mapped.size - visibleCount).coerceAtLeast(0)
            val clampedPan = panOffset.coerceIn(0, maxPanOffset)
            val startIndex = (mapped.size - visibleCount - clampedPan).coerceAtLeast(0)
            val endIndex = (startIndex + visibleCount).coerceAtMost(mapped.size)
            val visible = mapped.subList(startIndex, endIndex)
            if (visible.isEmpty()) return null

            val minPrice = visible.minOf { it.low }
            val maxPrice = visible.maxOf { it.high }
            val range = maxPrice - minPrice
            val normalizedRange = if (range == 0.0) {
                (maxPrice.takeIf { it > 0.0 } ?: 1.0) * 0.02
            } else {
                range
            }
            val paddedMin = minPrice - normalizedRange * 0.05
            val paddedMax = maxPrice + normalizedRange * 0.05
            val effectiveRange = paddedMax - paddedMin
            val levels = List(4) { index ->
                paddedMax - effectiveRange * index / 3.0
            }

            val firstClose = visible.first().close
            val latestClose = visible.last().close
            val changePercent = if (firstClose != 0.0) {
                ((latestClose - firstClose) / firstClose) * 100.0
            } else {
                null
            }

            val tickIndices = buildList {
                add(0)
                add((visible.lastIndex * 0.33f).toInt())
                add((visible.lastIndex * 0.66f).toInt())
                add(visible.lastIndex)
            }.distinct().sorted()

            val xAxisTicks = tickIndices.map { index ->
                PriceChartXAxisTick(
                    visibleIndex = index,
                    label = visible[index].begin,
                )
            }

            return PriceChartViewport(
                points = visible,
                minPrice = paddedMin,
                maxPrice = paddedMax,
                latestClose = latestClose,
                changePercent = changePercent,
                firstLabel = visible.first().begin,
                lastLabel = visible.last().begin,
                priceLevels = levels,
                xAxisTicks = xAxisTicks,
                totalPoints = mapped.size,
                visiblePoints = visible.size,
                panOffset = clampedPan,
                maxPanOffset = maxPanOffset,
            )
        }

        private fun visibleCount(total: Int, zoomLevel: Int): Int {
            if (total <= 0) return 0
            val minVisible = 7
            return when (zoomLevel) {
                0 -> total
                1 -> (total * 0.7f).toInt().coerceIn(minVisible, total)
                2 -> (total * 0.5f).toInt().coerceIn(minVisible, total)
                else -> (total * 0.35f).toInt().coerceIn(minVisible, total)
            }
        }
    }
}

