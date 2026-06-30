package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.RawCandlesResponse
import com.moexmonitor.app.domain.models.PriceCandle

object RawToPriceCandlesMapper {
    fun rawToPriceCandles(raw: RawCandlesResponse): List<PriceCandle> {
        return raw.data.mapNotNull { row ->
            val rowMap = raw.columns.zip(row).toMap()
            val begin = (rowMap["begin"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val end = (rowMap["end"] as? String)?.takeIf { it.isNotBlank() } ?: begin

            val open = rowMap["open"].asDoubleOrNull()
            val close = rowMap["close"].asDoubleOrNull()
            val high = rowMap["high"].asDoubleOrNull()
            val low = rowMap["low"].asDoubleOrNull()
            val value = rowMap["value"].asDoubleOrNull()
            val volume = rowMap["volume"].asLongOrNull()

            if (listOf(open, close, high, low).all { it == null }) {
                return@mapNotNull null
            }

            PriceCandle(
                open = open,
                close = close,
                high = high,
                low = low,
                value = value,
                volume = volume,
                begin = begin,
                end = end,
            )
        }.sortedBy { it.begin }
    }

    private fun Any?.asDoubleOrNull(): Double? = when (this) {
        is Number -> toDouble()
        is String -> toDoubleOrNull()
        else -> null
    }

    private fun Any?.asLongOrNull(): Long? = when (this) {
        is Number -> toLong()
        is String -> toLongOrNull()
        else -> null
    }
}

