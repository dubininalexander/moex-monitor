package com.moexmonitor.app.data.api.moex.mapper

import com.google.gson.JsonParser
import com.moexmonitor.app.data.api.moex.dto.RawCandlesResponse
import okhttp3.ResponseBody

object RawCandlesResponseMapper {
    fun bodyResponseToRaw(response: ResponseBody): RawCandlesResponse {
        val responseText = response.string()

        require(responseText.isNotBlank()) { "MOEX candles response body is empty" }

        val root = JsonParser.parseString(responseText).asJsonObject
        require(root.has("candles")) { "MOEX response does not contain 'candles' block" }

        val candles = root.getAsJsonObject("candles")
        require(candles.has("columns")) { "MOEX candles block does not contain 'columns'" }
        require(candles.has("data")) { "MOEX candles block does not contain 'data'" }

        val columns = candles.getAsJsonArray("columns").map { it.asString }
        val data = candles.getAsJsonArray("data").map { row ->
            row.asJsonArray.map { cell ->
                when {
                    cell.isJsonNull -> null
                    cell.asJsonPrimitive.isString -> cell.asString
                    cell.asJsonPrimitive.isBoolean -> cell.asBoolean
                    cell.asJsonPrimitive.isNumber -> cell.asNumber
                    else -> cell.toString()
                }
            }
        }

        return RawCandlesResponse(
            columns = columns,
            data = data,
        )
    }
}

