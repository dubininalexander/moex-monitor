package com.moexmonitor.app.local

import com.moexmonitor.app.data.api.moex.mapper.RawCandlesResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToPriceCandlesMapper
import com.moexmonitor.app.testing.MoexMockWebServerTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceCandlesApiTest : MoexMockWebServerTest() {

    @Test
    fun loadPriceCandles_mapsDailyCandles_forSber() = runBlocking {
        enqueueFixture("candles_share_sber.json")

        val response = apiService.getPriceCandles(
            market = "shares",
            boardId = "TQBR",
            secId = "SBER",
            from = "2026-05-12",
            till = "2026-05-18",
        )

        assertTrue("Expected successful candles response, got ${response.code()}", response.isSuccessful)
        val body = requireNotNull(response.body()) { "MOEX candles response body is null" }
        val candles = RawToPriceCandlesMapper.rawToPriceCandles(
            RawCandlesResponseMapper.bodyResponseToRaw(body),
        )

        assertEquals(7, candles.size)
        assertFalse(candles.isEmpty())
        assertEquals("2026-05-12 00:00:00", candles.first().begin)
        assertNotNull(candles.first().close)
        assertEquals(326.95, candles.first().close ?: Double.NaN, 0.0)
        assertEquals(
            "/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER/candles.json" +
                "?from=2026-05-12&till=2026-05-18&interval=24&iss.meta=off",
            takeRequestPath(),
        )
    }
}
