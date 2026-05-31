package com.moexmonitor.app.domain.usecase

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSavedSecuritiesUseCase @Inject constructor(
    private val securityRepository: SecurityRepository
) {
    operator fun invoke(): Flow<List<SavedSecurity>> {
        return securityRepository.observeSavedSecurities()
    }
}