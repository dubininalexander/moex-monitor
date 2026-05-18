package com.moexmonitor.app.data.api.moex.dto

enum class Market {
    SHARES,
    BONDS,
}

data class SecurityResponse(
    val secid: String,
    val shortName: String,
    val fullName: String,
    val isin: String,
    val type: String,
    val group: String,
    val primaryBoardId: String?,
    val marketPriceBoardId: String?,
    val effectiveBoardId: String,
    val market: Market,
)
