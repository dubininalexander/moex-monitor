package com.moexmonitor.app.local

import com.moexmonitor.app.data.api.moex.dto.RawCandlesResponse
import com.moexmonitor.app.data.api.moex.mapper.RawToPriceCandlesMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RawToPriceCandlesMapperTest {
    @Test
    fun rawToPriceCandles_mapsAndSortsValidRows() {
        val raw = RawCandlesResponse(
            columns = listOf("open", "close", "high", "low", "value", "volume", "begin", "end"),
            data = listOf(
                listOf(101.0, 103.5, 104.0, 100.5, 1_500_000.0, 15_000, "2026-06-11 00:00:00", "2026-06-11 23:59:59"),
                listOf(null, null, null, null, 0.0, 0, "2026-06-10 00:00:00", "2026-06-10 23:59:59"),
                listOf(99.0, 101.0, 101.2, 98.7, 1_000_000.0, 11_000, "2026-06-10 00:00:00", "2026-06-10 23:59:59"),
            ),
        )

        val result = RawToPriceCandlesMapper.rawToPriceCandles(raw)

        assertEquals(2, result.size)
        assertEquals("2026-06-10 00:00:00", result.first().begin)
        assertEquals(99.0, result.first().open)
        assertEquals(11_000L, result.first().volume)
        assertEquals("2026-06-11 00:00:00", result.last().begin)
        assertEquals(103.5, result.last().close)
    }

    @Test
    fun rawToPriceCandles_usesBeginAsFallbackWhenEndIsMissing() {
        val raw = RawCandlesResponse(
            columns = listOf("open", "close", "high", "low", "value", "volume", "begin", "end"),
            data = listOf(
                listOf(250.0, 252.0, 253.0, 249.5, 2_400_000.0, 24_000, "2026-06-12 00:00:00", null),
            ),
        )

        val result = RawToPriceCandlesMapper.rawToPriceCandles(raw)

        assertEquals(1, result.size)
        assertEquals("2026-06-12 00:00:00", result.first().end)
    }

    @Test
    fun rawToPriceCandles_returnsEmptyList_whenRowsDoNotContainPrices() {
        val raw = RawCandlesResponse(
            columns = listOf("open", "close", "high", "low", "value", "volume", "begin", "end"),
            data = listOf(
                listOf(null, null, null, null, null, null, "2026-06-12 00:00:00", "2026-06-12 23:59:59"),
                listOf(1.0, 2.0, 3.0, 0.5, 10.0, 100.0, null, "2026-06-13 23:59:59"),
            ),
        )

        val result = RawToPriceCandlesMapper.rawToPriceCandles(raw)

        assertTrue(result.isEmpty())
        assertNull(result.firstOrNull())
    }
}

