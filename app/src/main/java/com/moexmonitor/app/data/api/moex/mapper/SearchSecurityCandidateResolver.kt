package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.SearchSecurityCandidate

object SearchSecurityCandidateResolver {
    fun findBestCandidate(isin: String, list: List<SearchSecurityCandidate>): SearchSecurityCandidate? {
        return list
            .filter { it.isin == isin }
            .filter { it.isTraded == 1 }
            .filter { it.group == "stock_shares" || it.group == "stock_bonds" }
            .filter { it.primaryBoardId?.isNotEmpty() == true || it.marketPriceBoardId?.isNotEmpty() == true }
            .getOrNull(0)
    }
}