package com.moexmonitor.app.live

import com.moexmonitor.app.data.api.moex.mapper.RawCandlesResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToPriceCandlesMapper
import com.moexmonitor.app.testing.MoexTestApiFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceCandlesLiveTest {
    private val apiService = MoexTestApiFactory.apiService

    @Test
    fun loadPriceCandles_returnsDailyCandles_forSber() = runBlocking {
        val response = apiService.getPriceCandles(
            market = "shares",
            boardId = "TQBR",
            secId = "SBER",
            from = "2026-05-12",
            till = "2026-05-18",
        )

        assertTrue("Expected successful candles response, got ${response.code()}", response.isSuccessful)
        val body = requireNotNull(response.body()) { "MOEX candles response body is null" }
        val raw = RawCandlesResponseMapper.bodyResponseToRaw(body)
        val candles = RawToPriceCandlesMapper.rawToPriceCandles(raw)

        assertFalse(candles.isEmpty())
        assertNotNull(candles.first().close)
        assertFalse(candles.first().begin.isBlank())
    }
}

