package com.moexmonitor.app.data.api.moex.dto

data class ShareResponse(
    val secid: String,
    val boardId: String,
    val shortName: String,
    val fullName: String,
    val isin: String,
    val open: Double?,
    val low: Double?,
    val high: Double?,
    val last: Double?,
    val lastChangePercent: Double?,
    val volumeToday: Double?,
    val updateTime: String?,
)

