package com.moexmonitor.app.domain.models

data class PriceCandle(
    val open: Double?,
    val close: Double?,
    val high: Double?,
    val low: Double?,
    val value: Double?,
    val volume: Long?,
    val begin: String,
    val end: String,
)

