package com.moexmonitor.app.domain.usecase

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject

class RefreshAllSecuritiesUseCase @Inject constructor(
    private val securityRepository: SecurityRepository
) {

    suspend operator fun invoke(): AppResult<List<AppResult<SavedSecurity>>> {
        return securityRepository.refreshAllSecurities()
    }
}
