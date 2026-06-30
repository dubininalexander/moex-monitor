package com.moexmonitor.app.data.api.moex.dto

data class RawCandlesResponse(
    val columns: List<String>,
    val data: List<List<Any?>>,
)

