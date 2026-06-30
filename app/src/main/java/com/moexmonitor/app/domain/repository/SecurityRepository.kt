package com.moexmonitor.app.domain.repository

import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.flow.Flow

interface SecurityRepository {
    suspend fun addSecurityByIsin(isin: String): AppResult<Long>

    suspend fun getSavedSecurities(): AppResult<List<SavedSecurity>>

    fun observeSavedSecurities(): Flow<List<SavedSecurity>>

    suspend fun getSavedSecurityByIsin(isin: String): AppResult<SavedSecurity>

    suspend fun removeSecurity(isin: String): AppResult<Int>

    suspend fun refreshSecurity(isin: String): AppResult<SavedSecurity>

    suspend fun getSecurityPriceChart(
        security: SavedSecurity,
        days: Int = 30,
    ): AppResult<List<PriceCandle>>

    suspend fun refreshAllSecurities(): AppResult<List<AppResult<SavedSecurity>>>

    suspend fun getSecuritiesCount() : AppResult<Long>
}