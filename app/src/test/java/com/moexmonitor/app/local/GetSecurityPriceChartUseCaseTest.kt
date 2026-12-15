package com.moexmonitor.app.local

import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.domain.usecase.GetSecurityPriceChartUseCase
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GetSecurityPriceChartUseCaseTest {
    @Test
    fun invoke_requestsDefaultThirtyDayChart_fromRepository() = runBlocking {
        val security = testSecurity()
        val expectedCandles = listOf(
            PriceCandle(100.0, 101.0, 102.0, 99.5, 1_000_000.0, 10_000L, "2026-06-01 00:00:00", "2026-06-01 23:59:59"),
        )
        val repository = FakeSecurityRepository(AppResult.Success(expectedCandles))
        val useCase = GetSecurityPriceChartUseCase(repository)

        val result = useCase(security)

        assertEquals(security, repository.lastSecurity)
        assertEquals(30, repository.lastDays)
        assertEquals(AppResult.Success(expectedCandles), result)
    }

    private fun testSecurity(): SavedSecurity {
        val now = System.currentTimeMillis()
        return SavedSecurity(
            isin = "RU0009029540",
            secid = "SBER",
            shortName = "Сбер",
            fullName = "Сбербанк",
            type = SavedSecurityType.Share,
            group = "stock_shares",
            market = "shares",
            primaryBoardId = "TQBR",
            marketPriceBoardId = "TQBR",
            effectiveBoardId = "TQBR",
            addedAt = now,
            lastResolvedAt = now,
            lastPrice = 321.84,
            openPrice = 318.40,
            lowPrice = 317.90,
            highPrice = 323.10,
            changePercent = 1.42,
            volumeToday = 1_250_000,
            yield = null,
            effectiveYield = null,
            couponValue = null,
            nextCouponDate = null,
            accruedInterest = null,
            maturityDate = null,
            lastPriceUpdatedAt = now,
        )
    }

    private class FakeSecurityRepository(
        private val result: AppResult<List<PriceCandle>>,
    ) : SecurityRepository {
        var lastSecurity: SavedSecurity? = null
            private set
        var lastDays: Int? = null
            private set

        override suspend fun addSecurityByIsin(isin: String): AppResult<Long> = error("Not used")
        override suspend fun getSavedSecurities(): AppResult<List<SavedSecurity>> = error("Not used")
        override fun observeSavedSecurities(): Flow<List<SavedSecurity>> = emptyFlow()
        override suspend fun getSavedSecurityByIsin(isin: String): AppResult<SavedSecurity> = error("Not used")
        override suspend fun removeSecurity(isin: String): AppResult<Int> = error("Not used")
        override suspend fun refreshSecurity(isin: String): AppResult<SavedSecurity> = error("Not used")
        override suspend fun getSecurityPriceChart(
            security: SavedSecurity,
            days: Int,
        ): AppResult<List<PriceCandle>> {
            lastSecurity = security
            lastDays = days
            return result
        }
        override suspend fun refreshAllSecurities(): AppResult<List<AppResult<SavedSecurity>>> = error("Not used")
        override suspend fun getSecuritiesCount(): AppResult<Long> = error("Not used")
    }
}

