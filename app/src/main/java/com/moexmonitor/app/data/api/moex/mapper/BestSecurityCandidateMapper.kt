package com.moexmonitor.app.data.api.moex.mapper

import com.moexmonitor.app.data.api.moex.dto.Market
import com.moexmonitor.app.data.api.moex.dto.SearchSecurityCandidate
import com.moexmonitor.app.data.api.moex.dto.SecurityResponse

object BestSecurityCandidateMapper {

    fun bestSecurityCandidateToSecurityResponse(candidate: SearchSecurityCandidate): SecurityResponse {
        return SecurityResponse(
            candidate.secid!!,
            candidate.shortname!!,
            candidate.name!!,
            candidate.isin!!,
            candidate.type!!,
            candidate.group!!,
            candidate.primaryBoardId,
            candidate.marketPriceBoardId,
            candidate.marketPriceBoardId ?: candidate.primaryBoardId!!,
            if (candidate.group == "stock_shares") Market.SHARES else Market.BONDS,
        )
    }
}