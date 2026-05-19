package com.moexmonitor.app.data.datasource.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class MoexRemoteDataSourceLiveTest {

    @Test
    fun getStockTypeByIsin_returnsShare_forShareIsin() = runBlocking {
        val result = MoexRemoteDataSource.getStockTypeByIsin("RU0009029540")

        when (result) {
            is com.moexmonitor.app.util.result.AppResult.Success -> assertEquals(StockType.SHARE, result.data)
            is com.moexmonitor.app.util.result.AppResult.Error -> fail(result.message)
        }
    }

    @Test
    fun getStockTypeByIsin_returnsBond_forBondIsins() = runBlocking {
        val ofzResult = MoexRemoteDataSource.getStockTypeByIsin("RU000A108EH4")
        val corporateBondResult = MoexRemoteDataSource.getStockTypeByIsin("RU000A10DS74")

        when (ofzResult) {
            is com.moexmonitor.app.util.result.AppResult.Success -> assertEquals(StockType.BOND, ofzResult.data)
            is com.moexmonitor.app.util.result.AppResult.Error -> fail(ofzResult.message)
        }

        when (corporateBondResult) {
            is com.moexmonitor.app.util.result.AppResult.Success -> assertEquals(StockType.BOND, corporateBondResult.data)
            is com.moexmonitor.app.util.result.AppResult.Error -> fail(corporateBondResult.message)
        }
    }

    @Test
    fun getShareInfo_returnsMappedShareInfo() = runBlocking {
        val result = MoexRemoteDataSource.getShareInfo("RU0009029540")

        when (result) {
            is com.moexmonitor.app.util.result.AppResult.Success -> {
                assertEquals("SBER", result.data.secid)
                assertEquals("RU0009029540", result.data.isin)
            }

            is com.moexmonitor.app.util.result.AppResult.Error -> fail(result.message)
        }
    }

    @Test
    fun getBondInfo_returnsMappedBondInfo_forOfz() = runBlocking {
        val result = MoexRemoteDataSource.getBondInfo("RU000A108EH4")

        when (result) {
            is com.moexmonitor.app.util.result.AppResult.Success -> {
                assertEquals("SU26248RMFS3", result.data.secid)
                assertEquals("RU000A108EH4", result.data.isin)
            }

            is com.moexmonitor.app.util.result.AppResult.Error -> fail(result.message)
        }
    }

    @Test
    fun getBondInfo_returnsMappedBondInfo_forCorporateBond() = runBlocking {
        val result = MoexRemoteDataSource.getBondInfo("RU000A10DS74")

        when (result) {
            is com.moexmonitor.app.util.result.AppResult.Success -> {
                assertEquals("RU000A10DS74", result.data.secid)
                assertEquals("RU000A10DS74", result.data.isin)
            }

            is com.moexmonitor.app.util.result.AppResult.Error -> fail(result.message)
        }
    }
}

