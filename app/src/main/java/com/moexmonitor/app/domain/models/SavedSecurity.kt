package com.moexmonitor.app.domain.models

sealed interface SavedSecurityType {
    object Share : SavedSecurityType
    object Bond : SavedSecurityType
    data class Unknown(val type: String) : SavedSecurityType
}

data class SavedSecurity(
    val id: Long = 0,
    val isin: String,
    val secid: String,
    val shortName: String,
    val fullName: String,
    val type: SavedSecurityType,
    val group: String,
    val market: String,
    val primaryBoardId: String?,
    val marketPriceBoardId: String?,
    val effectiveBoardId: String,
    val addedAt: Long,
    val lastResolvedAt: Long,
    val lastPrice: Double?,
    val openPrice: Double?,
    val lowPrice: Double?,
    val highPrice: Double?,
    val changePercent: Double?,
    val volumeToday: Long?,
    val yield: Double?,
    val effectiveYield: Double?,
    val couponValue: Double?,
    val nextCouponDate: String?,
    val accruedInterest: Double?,
    val maturityDate: String?,
    val lastPriceUpdatedAt: Long?,
)