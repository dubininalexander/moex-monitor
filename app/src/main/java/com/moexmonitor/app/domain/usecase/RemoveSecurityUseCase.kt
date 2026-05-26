package com.moexmonitor.app.domain.usecase

import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject

class RemoveSecurityUseCase @Inject constructor(
    private val securityRepository: SecurityRepository
) {

    suspend operator fun invoke(isin: String): AppResult<Int> {
        return securityRepository.removeSecurity(isin)
    }
}
