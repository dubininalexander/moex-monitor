package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.RawSecurityResponse
import com.google.gson.JsonParser
import okhttp3.ResponseBody

object RawSecurityResponseMapper {
    fun bodyResponseToRaw(response: ResponseBody): RawSecurityResponse {
        val responseText = response.string()

        require(responseText.isNotBlank()) { "MOEX response body is empty" }

        val root = JsonParser.parseString(responseText).asJsonObject
        require(root.has("securities")) { "MOEX response does not contain 'securities' block" }

        val securities = root.getAsJsonObject("securities")
        require(securities.has("columns")) { "MOEX securities block does not contain 'columns'" }
        require(securities.has("data")) { "MOEX securities block does not contain 'data'" }

        val col = securities.getAsJsonArray("columns").map { it.asString }
        val data = securities.getAsJsonArray("data").map { row ->
            row.asJsonArray.map { cell ->
                if (cell.isJsonNull) null
                else if (cell.asJsonPrimitive.isString) cell.asString
                else if (cell.asJsonPrimitive.isBoolean) cell.asBoolean
                else if (cell.asJsonPrimitive.isNumber) cell.asNumber
                else cell.asString
            }
        }

        return RawSecurityResponse(
            columns = col,
            data = data,
        )
    }
}