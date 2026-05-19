package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.RawSecurityResponse
import com.moexmonitor.app.data.api.moex.dto.SearchSecurityCandidate

object RawToSearchSecurityMapper {
    fun rawToSearch(rawSecurityResponse: RawSecurityResponse): List<SearchSecurityCandidate> {
        val result = mutableListOf<SearchSecurityCandidate>()

        for (d in rawSecurityResponse.data) {
            val map = SearchSecurityCandidate(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
            )

            val size = d.size
            if (size != rawSecurityResponse.columns.size) {
                throw RuntimeException("Data size is not equal column size")
            }

            for (index in 0 until size) {
                val colName = rawSecurityResponse.columns[index]
                val value = d[index]

                when (colName) {
                    "secid" -> map.secid = value.toString()
                    "shortname" -> map.shortname = value.toString()
                    "name" -> map.name = value.toString()
                    "isin" -> map.isin = value.toString()
                    "is_traded" -> map.isTraded = (value as? Number)?.toInt()
                    "type" -> map.type = value.toString()
                    "group" -> map.group = value.toString()
                    "primary_boardid" -> map.primaryBoardId = value.toString()
                    "marketprice_boardid" -> map.marketPriceBoardId = value.toString()
                    else -> Unit
                }
            }

            result.add(map)
        }

        return result
    }
}