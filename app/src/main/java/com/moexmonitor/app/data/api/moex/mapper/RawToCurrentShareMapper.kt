package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.ShareResponse
import com.moexmonitor.app.data.api.moex.dto.RawCurrentSecurityResponse

object RawToCurrentShareMapper {

    fun rawToCurrentShare(raw: RawCurrentSecurityResponse): ShareResponse {
        val securities = firstRow(raw.securitiesColumns, raw.securitiesData, "securities")
        val marketData = firstRow(raw.marketDataColumns, raw.marketData, "marketdata")

        return ShareResponse(
            secid = requireString(securities, "SECID"),
            boardId = requireString(securities, "BOARDID"),
            shortName = requireString(securities, "SHORTNAME"),
            fullName = requireString(securities, "SECNAME"),
            isin = requireString(securities, "ISIN"),
            open = asDouble(marketData["OPEN"]),
            low = asDouble(marketData["LOW"]),
            high = asDouble(marketData["HIGH"]),
            last = firstNonNullDouble(marketData, "LAST", "MARKETPRICE2", "LCURRENTPRICE")
                ?: asDouble(securities["PREVPRICE"]),
            lastChangePercent = asDouble(marketData["LASTCHANGEPRCNT"]),
            volumeToday = asDouble(marketData["VOLTODAY"]),
            updateTime = asString(marketData["SYSTIME"]) ?: asString(marketData["UPDATETIME"]),
        )
    }

    private fun firstRow(columns: List<String>, rows: List<List<Any?>>, blockName: String): Map<String, Any?> {
        require(rows.isNotEmpty()) { "MOEX $blockName block does not contain rows" }
        val row = rows.first()
        require(row.size == columns.size) { "MOEX $blockName row size does not match columns size" }
        return columns.zip(row).toMap()
    }

    private fun requireString(row: Map<String, Any?>, key: String): String {
        return asString(row[key]) ?: error("Expected non-null string for key '$key'")
    }

    private fun asString(value: Any?): String? = value?.toString()

    private fun asDouble(value: Any?): Double? = when (value) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull()
        else -> null
    }

    private fun firstNonNullDouble(row: Map<String, Any?>, vararg keys: String): Double? =
        keys.firstNotNullOfOrNull { key -> asDouble(row[key]) }
}

