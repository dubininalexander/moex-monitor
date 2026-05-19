package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.BondResponse
import com.moexmonitor.app.data.api.moex.dto.RawCurrentSecurityResponse

object RawToCurrentBondMapper {

    fun rawToCurrentBond(raw: RawCurrentSecurityResponse): BondResponse {
        val securities = firstRow(raw.securitiesColumns, raw.securitiesData, "securities")
        val marketData = firstRow(raw.marketDataColumns, raw.marketData, "marketdata")
        val marketDataYields = firstOptionalRow(raw.marketDataYieldsColumns, raw.marketDataYields)

        return BondResponse(
            secid = requireString(securities, "SECID"),
            boardId = requireString(securities, "BOARDID"),
            shortName = requireString(securities, "SHORTNAME"),
            fullName = requireString(securities, "SECNAME"),
            isin = requireString(securities, "ISIN"),
            open = asDouble(marketData["OPEN"]),
            low = asDouble(marketData["LOW"]),
            high = asDouble(marketData["HIGH"]),
            last = firstNonNullDouble(marketData, "LAST", "WAPRICE") ?: asDouble(securities["PREVPRICE"]),
            lastChangePercent = asDouble(marketData["LASTCHANGEPRCNT"]),
            volumeToday = firstNonNullDouble(marketData, "VOLTODAY", "VOLUME"),
            couponValue = asDouble(securities["COUPONVALUE"]),
            nextCoupon = asString(securities["NEXTCOUPON"]),
            accruedInterest = asDouble(securities["ACCRUEDINT"]),
            maturityDate = asString(securities["MATDATE"]),
            yield = firstNonNullDouble(marketData, "YIELD", "YIELDATWAPRICE"),
            effectiveYield = marketDataYields?.let { asDouble(it["EFFECTIVEYIELD"]) },
            updateTime = marketDataYields?.let { asString(it["SYSTIME"]) }
                ?: asString(marketData["SYSTIME"])
                ?: asString(marketData["UPDATETIME"]),
        )
    }

    private fun firstRow(columns: List<String>, rows: List<List<Any?>>, blockName: String): Map<String, Any?> {
        require(rows.isNotEmpty()) { "MOEX $blockName block does not contain rows" }
        val row = rows.first()
        require(row.size == columns.size) { "MOEX $blockName row size does not match columns size" }
        return columns.zip(row).toMap()
    }

    private fun firstOptionalRow(columns: List<String>?, rows: List<List<Any?>>?): Map<String, Any?>? {
        if (columns == null || rows.isNullOrEmpty()) return null
        val row = rows.first()
        require(row.size == columns.size) { "MOEX marketdata_yields row size does not match columns size" }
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

