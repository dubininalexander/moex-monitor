package com.moexmonitor.app.data.api.moex.mapper

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.moexmonitor.app.data.api.moex.dto.RawCurrentSecurityResponse
import okhttp3.ResponseBody

object RawCurrentSecurityResponseMapper {

    fun bodyResponseToRaw(response: ResponseBody): RawCurrentSecurityResponse {
        val responseText = response.string()

        require(responseText.isNotBlank()) { "MOEX current security response body is empty" }

        val root = JsonParser.parseString(responseText).asJsonObject
        val securitiesBlock = requireNotNullBlock(root, "securities")
        val marketDataBlock = requireNotNullBlock(root, "marketdata")
        val marketDataYieldsBlock = optionalBlock(root, "marketdata_yields")

        val securities = parseTableBlock(securitiesBlock, "securities")
        val marketData = parseTableBlock(marketDataBlock, "marketdata")
        val marketDataYields = marketDataYieldsBlock?.let {
            parseTableBlock(it, "marketdata_yields")
        }

        return RawCurrentSecurityResponse(
            securitiesColumns = securities.first,
            securitiesData = securities.second,
            marketDataColumns = marketData.first,
            marketData = marketData.second,
            marketDataYieldsColumns = marketDataYields?.first,
            marketDataYields = marketDataYields?.second,
        )
    }

    private fun requireNotNullBlock(root: JsonObject, name: String): JsonObject {
        require(root.has(name)) { "MOEX response does not contain '$name' block" }
        return root.getAsJsonObject(name)
    }

    private fun optionalBlock(root: JsonObject, name: String): JsonObject? =
        if (root.has(name) && root.get(name).isJsonObject) root.getAsJsonObject(name) else null

    private fun parseTableBlock(block: JsonObject, blockName: String): Pair<List<String>, List<List<Any?>>> {
        require(block.has("columns")) { "MOEX $blockName block does not contain 'columns'" }
        require(block.has("data")) { "MOEX $blockName block does not contain 'data'" }

        val columns = block.getAsJsonArray("columns").map { it.asString }
        val data = block.getAsJsonArray("data").map { row ->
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

        return columns to data
    }
}

