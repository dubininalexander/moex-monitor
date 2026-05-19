package com.moexmonitor.app.data.datasource.remote

import com.moexmonitor.app.data.api.moex.MoexApi
import com.moexmonitor.app.data.api.moex.dto.BondResponse
import com.moexmonitor.app.data.api.moex.dto.ShareResponse
import com.moexmonitor.app.data.api.moex.dto.Market
import com.moexmonitor.app.data.api.moex.dto.SecurityResponse
import com.moexmonitor.app.data.api.moex.mapper.BestSecurityCandidateMapper
import com.moexmonitor.app.data.api.moex.mapper.RawCurrentSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentBondMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentShareMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToSearchSecurityMapper
import com.moexmonitor.app.data.api.moex.mapper.SearchSecurityCandidateResolver
import com.moexmonitor.app.util.result.AppResult

enum class StockType { SHARE, BOND }

object MoexRemoteDataSource {

    suspend fun getStockTypeByIsin(isin: String): AppResult<StockType> {
        return when (val resolved = resolveSecurityByIsin(isin)) {
            is AppResult.Error -> resolved
            is AppResult.Success -> {
                when (resolved.data.market) {
                    Market.SHARES -> AppResult.Success(StockType.SHARE)
                    Market.BONDS -> AppResult.Success(StockType.BOND)
                }
            }
        }
    }

    suspend fun getBondInfo(isin: String): AppResult<BondResponse> {
        return runCatching {
            val security = requireResolvedSecurity(isin)
            require(security.market == Market.BONDS) { "Security with ISIN $isin is not a bond" }

            val response = MoexApi.apiService.getCurrentBondInfo(
                boardId = security.effectiveBoardId,
                secId = security.secid,
            )
            require(response.isSuccessful) { "MOEX current bond request failed with code ${response.code()}" }

            val body = requireNotNull(response.body()) { "MOEX current bond response body is null" }
            val raw = RawCurrentSecurityResponseMapper.bodyResponseToRaw(body)

            AppResult.Success(RawToCurrentBondMapper.rawToCurrentBond(raw))
        }.getOrElse { error ->
            AppResult.Error("Failed to load current bond info for ISIN $isin", error)
        }
    }

    suspend fun getShareInfo(isin: String): AppResult<ShareResponse> {
        return runCatching {
            val security = requireResolvedSecurity(isin)
            require(security.market == Market.SHARES) { "Security with ISIN $isin is not a share" }

            val response = MoexApi.apiService.getCurrentShareInfo(
                boardId = security.effectiveBoardId,
                secId = security.secid,
            )
            require(response.isSuccessful) { "MOEX current share request failed with code ${response.code()}" }

            val body = requireNotNull(response.body()) { "MOEX current share response body is null" }
            val raw = RawCurrentSecurityResponseMapper.bodyResponseToRaw(body)

            AppResult.Success(RawToCurrentShareMapper.rawToCurrentShare(raw))
        }.getOrElse { error ->
            AppResult.Error("Failed to load current share info for ISIN $isin", error)
        }
    }

    private suspend fun resolveSecurityByIsin(isin: String): AppResult<SecurityResponse> {
        return runCatching {
            val response = MoexApi.apiService.getBaseInfoByIsin(isin = isin)
            require(response.isSuccessful) { "MOEX search request failed with code ${response.code()}" }

            val body = requireNotNull(response.body()) { "MOEX search response body is null" }
            val raw = RawSecurityResponseMapper.bodyResponseToRaw(body)
            val searchCandidates = RawToSearchSecurityMapper.rawToSearch(raw)
            val bestCandidate = requireNotNull(SearchSecurityCandidateResolver.findBestCandidate(isin, searchCandidates)) {
                "Best candidate is not found for ISIN $isin"
            }

            AppResult.Success(BestSecurityCandidateMapper.bestSecurityCandidateToSecurityResponse(bestCandidate))
        }.getOrElse { error ->
            AppResult.Error("Failed to resolve security by ISIN $isin", error)
        }
    }

    private suspend fun requireResolvedSecurity(isin: String): SecurityResponse {
        return when (val resolved = resolveSecurityByIsin(isin)) {
            is AppResult.Success -> resolved.data
            is AppResult.Error -> throw IllegalStateException(resolved.message, resolved.cause)
        }
    }
}