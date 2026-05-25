package com.moexmonitor.app.domain.repository

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.util.result.AppResult

interface SecurityRepository {
    suspend fun addSecurityByIsin(isin: String): AppResult<Long>

    suspend fun getSavedSecurities(): AppResult<List<SavedSecurity>>

    suspend fun getSavedSecurityByIsin(isin: String): AppResult<SavedSecurity>

    suspend fun removeSecurity(isin: String): AppResult<Int>

    suspend fun refreshSecurity(isin: String): AppResult<SavedSecurity>

    suspend fun refreshAllSecurities(): AppResult<List<AppResult<SavedSecurity>>>
}