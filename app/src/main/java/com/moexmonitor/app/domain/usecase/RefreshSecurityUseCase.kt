package com.moexmonitor.app.domain.usecase

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject

class RefreshSecurityUseCase @Inject constructor(
    private val securityRepository: SecurityRepository
) {

    suspend operator fun invoke(isin: String): AppResult<SavedSecurity> {
        return securityRepository.refreshSecurity(isin)
    }
}
