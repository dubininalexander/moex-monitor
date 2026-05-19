package com.moexmonitor.app.data.api.moex.dto

data class RawCurrentSecurityResponse(
    val securitiesColumns: List<String>,
    val securitiesData: List<List<Any?>>,
    val marketDataColumns: List<String>,
    val marketData: List<List<Any?>>,
    val marketDataYieldsColumns: List<String>?,
    val marketDataYields: List<List<Any?>>?,
)

