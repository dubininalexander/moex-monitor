package com.moexmonitor.app.live

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Live JVM tests against the public MOEX ISS API.
 *
 * These tests intentionally call the real API to document and verify the
 * lookup flow used by the app:
 * ISIN -> /iss/securities.json?q= -> SECID/BOARDID/market -> market data.
 */
class MoexIssApiLiveTest {

    @Test
    fun searchAndLoadQuote_forSberShare_byIsin() {
        val security = findSecurityByIsin("RU0009029540")

        assertEquals("SBER", security.secid)
        assertEquals("shares", security.market)
        assertEquals("TQBR", security.boardId)
        assertEquals("stock_shares", security.group)

        val response = loadSecuritySnapshot(security)
        val securityRow = firstRow(response, "securities")
        val marketDataRow = firstRow(response, "marketdata")

        assertEquals("SBER", requireString(securityRow, "SECID"))
        assertEquals("RU0009029540", requireString(securityRow, "ISIN"))

        val currentPrice = firstPositiveNumber(marketDataRow, "LAST", "MARKETPRICE2", "LCURRENTPRICE")
            ?: firstPositiveNumber(securityRow, "PREVPRICE")

        assertNotNull("Expected a positive share price from marketdata or fallback PREVPRICE", currentPrice)
        assertTrue("Expected positive share price", currentPrice!! > 0.0)
        assertNotNull("Expected OPEN for SBER market data", numberOrNull(marketDataRow, "OPEN"))
        assertNotNull("Expected LOW for SBER market data", numberOrNull(marketDataRow, "LOW"))
        assertNotNull("Expected HIGH for SBER market data", numberOrNull(marketDataRow, "HIGH"))
    }

    @Test
    fun searchAndLoadQuote_forOfzBond_byIsin() {
        val security = findSecurityByIsin("RU000A108EH4")

        assertEquals("SU26248RMFS3", security.secid)
        assertEquals("bonds", security.market)
        assertEquals("TQOB", security.boardId)
        assertEquals("stock_bonds", security.group)
        assertEquals("ofz_bond", security.type)

        val response = loadSecuritySnapshot(security)
        val securityRow = firstRow(response, "securities")
        val marketDataRow = firstRow(response, "marketdata")
        val yieldsRow = firstRow(response, "marketdata_yields")

        assertEquals("RU000A108EH4", requireString(securityRow, "ISIN"))
        assertFalse("Expected NEXTCOUPON for OFZ bond", requireString(securityRow, "NEXTCOUPON").isBlank())
        assertFalse("Expected MATDATE for OFZ bond", requireString(securityRow, "MATDATE").isBlank())

        val lastOrWeightedPrice = firstPositiveNumber(marketDataRow, "LAST", "WAPRICE")
        assertNotNull("Expected positive bond price", lastOrWeightedPrice)
        assertTrue("Expected positive bond price", lastOrWeightedPrice!! > 0.0)

        val effectiveYield = firstPositiveNumber(yieldsRow, "EFFECTIVEYIELD")
        assertNotNull("Expected EFFECTIVEYIELD for OFZ bond", effectiveYield)
        assertTrue("Expected positive EFFECTIVEYIELD", effectiveYield!! > 0.0)
    }

    @Test
    fun searchAndLoadQuote_forCorporateBond_byIsin() {
        val security = findSecurityByIsin("RU000A10DS74")

        assertEquals("RU000A10DS74", security.secid)
        assertEquals("bonds", security.market)
        assertEquals("TQCB", security.boardId)
        assertEquals("stock_bonds", security.group)
        assertEquals("exchange_bond", security.type)

        val response = loadSecuritySnapshot(security)
        val securityRow = firstRow(response, "securities")
        val marketDataRow = firstRow(response, "marketdata")
        val yieldsRow = firstRow(response, "marketdata_yields")

        assertEquals("RU000A10DS74", requireString(securityRow, "ISIN"))
        assertFalse("Expected NEXTCOUPON for exchange bond", requireString(securityRow, "NEXTCOUPON").isBlank())
        assertFalse("Expected MATDATE for exchange bond", requireString(securityRow, "MATDATE").isBlank())

        val price = firstPositiveNumber(marketDataRow, "LAST", "WAPRICE", "PREVPRICE")
            ?: firstPositiveNumber(securityRow, "PREVPRICE")
        assertNotNull("Expected positive price for exchange bond", price)
        assertTrue("Expected positive price for exchange bond", price!! > 0.0)

        val effectiveYield = firstPositiveNumber(yieldsRow, "EFFECTIVEYIELD")
        assertNotNull("Expected EFFECTIVEYIELD for exchange bond", effectiveYield)
        assertTrue("Expected positive EFFECTIVEYIELD for exchange bond", effectiveYield!! > 0.0)
    }

    private fun findSecurityByIsin(isin: String): SearchResult {
        val encodedIsin = URLEncoder.encode(isin, StandardCharsets.UTF_8)
        val json = getJson("$baseUrl/securities.json?q=$encodedIsin&iss.meta=off")
        val rows = tableRows(json.getJSONObject("securities"))

        assertFalse("Expected search results for ISIN $isin", rows.isEmpty())

        val exactMatches = rows.filter { row ->
            row["isin"] == isin && row["group"] in supportedGroups
        }
        assertFalse("Expected at least one exact match for ISIN $isin", exactMatches.isEmpty())

        val best = exactMatches.firstOrNull { row ->
            row["is_traded"] == 1 && !preferredBoardId(row).isNullOrBlank()
        } ?: exactMatches.firstOrNull { row -> !preferredBoardId(row).isNullOrBlank() }
        ?: error("No tradable MOEX security with board id found for ISIN $isin")

        val group = requireString(best, "group")
        return SearchResult(
            isin = requireString(best, "isin"),
            secid = requireString(best, "secid"),
            boardId = preferredBoardId(best) ?: error("Board id is missing for ISIN $isin"),
            market = marketByGroup[group] ?: error("Unsupported MOEX group: $group"),
            group = group,
            type = requireString(best, "type")
        )
    }

    private fun loadSecuritySnapshot(security: SearchResult): JSONObject {
        val blocks = if (security.market == "bonds") {
            "securities,marketdata,marketdata_yields"
        } else {
            "securities,marketdata"
        }
        val url = "$baseUrl/engines/stock/markets/${security.market}/boards/${security.boardId}/securities/${security.secid}.json?iss.meta=off&iss.only=$blocks"
        val json = getJson(url)

        assertFalse("Expected securities block for ${security.secid}", tableRows(json.getJSONObject("securities")).isEmpty())
        assertFalse("Expected marketdata block for ${security.secid}", tableRows(json.getJSONObject("marketdata")).isEmpty())
        if (security.market == "bonds") {
            assertFalse("Expected marketdata_yields block for ${security.secid}", tableRows(json.getJSONObject("marketdata_yields")).isEmpty())
        }
        return json
    }

    private fun firstRow(json: JSONObject, blockName: String): Map<String, Any?> {
        val rows = tableRows(json.getJSONObject(blockName))
        assertFalse("Expected non-empty block $blockName", rows.isEmpty())
        return rows.first()
    }

    private fun tableRows(block: JSONObject): List<Map<String, Any?>> {
        val columns = block.getJSONArray("columns")
        val data = block.getJSONArray("data")
        return List(data.length()) { rowIndex ->
            val row = data.getJSONArray(rowIndex)
            buildMap(columns.length()) {
                for (columnIndex in 0 until columns.length()) {
                    put(columns.getString(columnIndex), valueAt(row, columnIndex))
                }
            }
        }
    }

    private fun valueAt(row: org.json.JSONArray, index: Int): Any? =
        if (row.isNull(index)) null else row.get(index)

    private fun preferredBoardId(row: Map<String, Any?>): String? =
        (row["marketprice_boardid"] as? String)?.takeIf { it.isNotBlank() }
            ?: (row["primary_boardid"] as? String)?.takeIf { it.isNotBlank() }

    private fun requireString(row: Map<String, Any?>, key: String): String =
        row[key] as? String ?: error("Expected string value for $key, got ${row[key]}")

    private fun numberOrNull(row: Map<String, Any?>, key: String): Double? = when (val value = row[key]) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull()
        else -> null
    }

    private fun firstPositiveNumber(row: Map<String, Any?>, vararg keys: String): Double? =
        keys.asSequence()
            .mapNotNull { key -> numberOrNull(row, key) }
            .firstOrNull { value -> value > 0.0 }

    private data class SearchResult(
        val isin: String,
        val secid: String,
        val boardId: String,
        val market: String,
        val group: String,
        val type: String
    )

    private fun getJson(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/json")

        return connection.inputStream.bufferedReader().use { reader ->
            JSONObject(reader.readText())
        }.also {
            connection.disconnect()
        }
    }

    private companion object {
        const val baseUrl = "https://iss.moex.com/iss"

        val supportedGroups = setOf("stock_shares", "stock_bonds")
        val marketByGroup = mapOf(
            "stock_shares" to "shares",
            "stock_bonds" to "bonds"
        )
    }
}

