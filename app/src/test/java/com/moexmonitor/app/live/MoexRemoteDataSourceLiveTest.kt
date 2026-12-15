package com.moexmonitor.app.live

import com.moexmonitor.app.data.api.moex.dto.Market
import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.testing.MoexTestApiFactory
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class MoexRemoteDataSourceLiveTest {
    private val dataSource = MoexRemoteDataSource(MoexTestApiFactory.apiService)

    @Test
    fun getStockInfoByIsin_returnsShareResult_forShareIsin() = runBlocking {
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
    }

    @Test
    fun getStockInfoByIsin_returnsBondResult_forBondIsin() = runBlocking {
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
    }

    @Test
    fun getStockInfoByBoardIdAndSecId_returnsShareResult_forShareBoardAndSecid() = runBlocking {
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
    }

    @Test
    fun getStockInfoByBoardIdAndSecId_returnsBondResult_forBondBoardAndSecid() = runBlocking {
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
    }

    @Test
    fun getStockInfoByIsin_returnsBondResult_forCorporateBondIsin() = runBlocking {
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
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> requireSuccess(result: AppResult<T>): T {
        if (result is AppResult.Error) {
            throw AssertionError(result.message)
        }

        return (result as AppResult.Success<T>).data
    }
}

