package com.moexmonitor.app.local

import com.moexmonitor.app.data.api.moex.dto.Market
import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.testing.MoexMockWebServerTest
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MoexRemoteDataSourceTest : MoexMockWebServerTest() {
    private val dataSource get() = MoexRemoteDataSource(apiService)

    @Test
    fun getStockInfoByIsin_returnsShareResult_forShareIsin() = runBlocking {
        enqueueFixture("securities_share_sber.json")
        enqueueFixture("current_share_sber.json")

        val result = requireSuccess(
            dataSource.getStockInfoByIsin("RU0009029540"),
        )

        when (result) {
            is StockResponseResult.ShareResponseResult -> {
                assertEquals("SBER", result.shareResponse.secid)
                assertEquals("RU0009029540", result.shareResponse.isin)
            }

            is StockResponseResult.BondResponseResult -> fail("Expected ShareResponseResult")
        }

        assertEquals(
            "/iss/securities.json?q=RU0009029540&iss.meta=off",
            takeRequestPath(),
        )
        assertEquals(
            "/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun getStockInfoByIsin_returnsBondResult_forBondIsin() = runBlocking {
        enqueueFixture("securities_bond_ofz.json")
        enqueueFixture("current_bond_ofz.json")

        val result = requireSuccess(
            dataSource.getStockInfoByIsin("RU000A108EH4"),
        )

        when (result) {
            is StockResponseResult.BondResponseResult -> {
                assertEquals("SU26248RMFS3", result.bondResponse.secid)
                assertEquals("RU000A108EH4", result.bondResponse.isin)
            }

            is StockResponseResult.ShareResponseResult -> fail("Expected BondResponseResult")
        }

        assertEquals(
            "/iss/securities.json?q=RU000A108EH4&iss.meta=off",
            takeRequestPath(),
        )
        assertEquals(
            "/iss/engines/stock/markets/bonds/boards/TQOB/securities/SU26248RMFS3.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun getStockInfoByBoardIdAndSecId_returnsShareResult_forShareBoardAndSecid() = runBlocking {
        enqueueFixture("current_share_sber.json")

        val result = requireSuccess(
            dataSource.getStockInfoByBoardIdAndSecId(
                market = Market.SHARES,
                boardId = "TQBR",
                secId = "SBER",
            ),
        )

        when (result) {
            is StockResponseResult.ShareResponseResult -> {
                assertEquals("SBER", result.shareResponse.secid)
                assertEquals("RU0009029540", result.shareResponse.isin)
            }

            is StockResponseResult.BondResponseResult -> fail("Expected ShareResponseResult")
        }

        assertEquals(
            "/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun getStockInfoByBoardIdAndSecId_returnsBondResult_forBondBoardAndSecid() = runBlocking {
        enqueueFixture("current_bond_ofz.json")

        val result = requireSuccess(
            dataSource.getStockInfoByBoardIdAndSecId(
                market = Market.BONDS,
                boardId = "TQOB",
                secId = "SU26248RMFS3",
            ),
        )

        when (result) {
            is StockResponseResult.BondResponseResult -> {
                assertEquals("SU26248RMFS3", result.bondResponse.secid)
                assertEquals("RU000A108EH4", result.bondResponse.isin)
            }

            is StockResponseResult.ShareResponseResult -> fail("Expected BondResponseResult")
        }

        assertEquals(
            "/iss/engines/stock/markets/bonds/boards/TQOB/securities/SU26248RMFS3.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun getStockInfoByIsin_returnsBondResult_forCorporateBondIsin() = runBlocking {
        enqueueFixture("securities_bond_corporate.json")
        enqueueFixture("current_bond_corporate.json")

        val result = requireSuccess(
            dataSource.getStockInfoByIsin("RU000A10DS74"),
        )

        when (result) {
            is StockResponseResult.BondResponseResult -> {
                assertEquals("RU000A10DS74", result.bondResponse.secid)
                assertEquals("RU000A10DS74", result.bondResponse.isin)
            }

            is StockResponseResult.ShareResponseResult -> fail("Expected BondResponseResult")
        }

        assertEquals(
            "/iss/securities.json?q=RU000A10DS74&iss.meta=off",
            takeRequestPath(),
        )
        assertEquals(
            "/iss/engines/stock/markets/bonds/boards/TQCB/securities/RU000A10DS74.json?iss.meta=off",
            takeRequestPath(),
        )
    }

    @Test
    fun getStockInfoByIsin_returnsError_whenSearchRequestFails() = runBlocking {
        enqueueJson("""{"error":"internal"}""", responseCode = 500)

        val result = dataSource.getStockInfoByIsin("RU0009029540")

        when (result) {
            is AppResult.Error -> assertTrue(result.message.contains("RU0009029540"))
            is AppResult.Success -> fail("Expected AppResult.Error")
        }

        assertEquals(
            "/iss/securities.json?q=RU0009029540&iss.meta=off",
            takeRequestPath(),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> requireSuccess(result: AppResult<T>): T {
        if (result is AppResult.Error) {
            throw AssertionError(result.message)
        }

        return (result as AppResult.Success<T>).data
    }
}
