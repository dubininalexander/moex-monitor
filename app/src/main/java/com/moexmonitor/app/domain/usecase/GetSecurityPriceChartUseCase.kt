package com.moexmonitor.app.domain.usecase

import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject

class GetSecurityPriceChartUseCase @Inject constructor(
    private val securityRepository: SecurityRepository,
) {
    suspend operator fun invoke(
        security: SavedSecurity,
        days: Int = DEFAULT_CHART_DAYS,
    ): AppResult<List<PriceCandle>> {
        return securityRepository.getSecurityPriceChart(security, days)
    }

    private companion object {
        const val DEFAULT_CHART_DAYS = 30
    }
}

