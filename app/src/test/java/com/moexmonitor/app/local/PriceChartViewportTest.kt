package com.moexmonitor.app.local

import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.ui.screen.details.PriceChartViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceChartViewportTest {
    @Test
    fun fromCandles_buildsViewportWithPriceLevelsAndChange() {
        val viewport = PriceChartViewport.fromCandles(
            candles = sampleCandles(count = 10),
            zoomLevel = 0,
            panOffset = 0,
        )

        assertNotNull(viewport)
        viewport ?: return

        assertEquals(10, viewport.points.size)
        assertEquals(4, viewport.priceLevels.size)
        assertEquals(4, viewport.xAxisTicks.size)
        assertEquals("2026-06-01 00:00:00", viewport.firstLabel)
        assertEquals("2026-06-10 00:00:00", viewport.lastLabel)
        assertTrue(viewport.maxPrice > viewport.minPrice)
        assertTrue(viewport.changePercent != null)
    }

    @Test
    fun fromCandles_appliesZoomAndPanOffset() {
        val viewport = PriceChartViewport.fromCandles(
            candles = sampleCandles(count = 20),
            zoomLevel = 2,
            panOffset = 3,
        )

        assertNotNull(viewport)
        viewport ?: return

        assertTrue(viewport.visiblePoints < viewport.totalPoints)
        assertEquals(3, viewport.panOffset)
        assertEquals(viewport.totalPoints - viewport.visiblePoints, viewport.maxPanOffset)
        assertTrue(viewport.firstLabel < viewport.lastLabel)
    }

    @Test
    fun fromCandles_handlesMissingHighLowByUsingOpenClose() {
        val viewport = PriceChartViewport.fromCandles(
            candles = listOf(
                PriceCandle(
                    open = 100.0,
                    close = 101.0,
                    high = null,
                    low = null,
                    value = null,
                    volume = null,
                    begin = "2026-06-01 00:00:00",
                    end = "2026-06-01 23:59:59",
                ),
            ),
            zoomLevel = 0,
            panOffset = 0,
        )

        assertNotNull(viewport)
        viewport ?: return

        assertEquals(101.0, viewport.points.first().high, 0.0)
        assertEquals(100.0, viewport.points.first().low, 0.0)
    }

    private fun sampleCandles(count: Int): List<PriceCandle> {
        return List(count) { index ->
            val day = index + 1
            val open = 100.0 + index
            val close = open + if (index % 2 == 0) 1.5 else -0.8
            PriceCandle(
                open = open,
                close = close,
                high = maxOf(open, close) + 1.0,
                low = minOf(open, close) - 1.0,
                value = null,
                volume = null,
                begin = "2026-06-${day.toString().padStart(2, '0')} 00:00:00",
                end = "2026-06-${day.toString().padStart(2, '0')} 23:59:59",
            )
        }
    }
}

