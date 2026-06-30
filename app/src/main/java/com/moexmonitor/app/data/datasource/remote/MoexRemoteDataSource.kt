package com.moexmonitor.app.data.datasource.remote

import com.moexmonitor.app.data.api.moex.MoexApiInterface
import com.moexmonitor.app.data.api.moex.dto.BondResponse
import com.moexmonitor.app.data.api.moex.dto.ShareResponse
import com.moexmonitor.app.data.api.moex.dto.Market
import com.moexmonitor.app.data.api.moex.dto.SecurityResponse
import com.moexmonitor.app.data.api.moex.mapper.RawCandlesResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.BestSecurityCandidateMapper
import com.moexmonitor.app.data.api.moex.mapper.RawCurrentSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentBondMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToPriceCandlesMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentShareMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToSearchSecurityMapper
import com.moexmonitor.app.data.api.moex.mapper.SearchSecurityCandidateResolver
import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

enum class StockType { SHARE, BOND }

sealed interface StockResponseResult {
    data class ShareResponseResult(val shareResponse: ShareResponse) : StockResponseResult
    data class BondResponseResult(val bondResponse: BondResponse) : StockResponseResult
}

@Singleton
class MoexRemoteDataSource @Inject constructor(
    private val apiService: MoexApiInterface
){

    suspend fun getStockInfoByIsin(isin: String): AppResult<StockResponseResult> {
        return withContext(Dispatchers.IO) {
            when (val resolved = resolveSecurityByIsin(isin)) {
                is AppResult.Error -> resolved
                is AppResult.Success -> {
                    val security = resolved.data
                    getStockInfoByMarketAndIds(
                        market = security.market,
                        boardId = security.effectiveBoardId,
                        secId = security.secid,
                        requestLabel = "ISIN $isin",
                    )
                }
            }
        }
    }

    suspend fun getStockInfoByBoardIdAndSecId(
        market: Market,
        boardId: String,
        secId: String,
    ): AppResult<StockResponseResult> {
        return withContext(Dispatchers.IO) {
            getStockInfoByMarketAndIds(
                market = market,
                boardId = boardId,
                secId = secId,
                requestLabel = "market=$market, boardId=$boardId, secId=$secId",
            )
        }
    }

    suspend fun getPriceCandles(
        market: Market,
        boardId: String,
        secId: String,
        from: String,
        till: String,
        interval: Int = 24,
    ): AppResult<List<PriceCandle>> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val response = apiService.getPriceCandles(
                    market = market.name.lowercase(),
                    boardId = boardId,
                    secId = secId,
                    from = from,
                    till = till,
                    interval = interval,
                )
                require(response.isSuccessful) { "MOEX candles request failed with code ${response.code()}" }

                val body = requireNotNull(response.body()) { "MOEX candles response body is null" }
                val raw = RawCandlesResponseMapper.bodyResponseToRaw(body)
                AppResult.Success(RawToPriceCandlesMapper.rawToPriceCandles(raw))
            }.getOrElse { error ->
                AppResult.Error(
                    "Failed to load price candles for market=$market, boardId=$boardId, secId=$secId",
                    error,
                )
            }
        }
    }

    private suspend fun getStockTypeByIsin(isin: String): AppResult<StockType> {
        return withContext(Dispatchers.IO) {
            when (val resolved = resolveSecurityByIsin(isin)) {
                is AppResult.Error -> resolved
                is AppResult.Success -> {
                    when (resolved.data.market) {
                        Market.SHARES -> AppResult.Success(StockType.SHARE)
                        Market.BONDS -> AppResult.Success(StockType.BOND)
                    }
                }
            }
        }
    }

    private suspend fun getBondInfo(isin: String): AppResult<BondResponse> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val security = requireResolvedSecurity(isin)
                require(security.market == Market.BONDS) { "Security with ISIN $isin is not a bond" }

                val response = apiService.getCurrentBondInfo(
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
    }

    private suspend fun getShareInfo(isin: String): AppResult<ShareResponse> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val security = requireResolvedSecurity(isin)
                require(security.market == Market.SHARES) { "Security with ISIN $isin is not a share" }

                val response = apiService.getCurrentShareInfo(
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
    }

    private suspend fun getStockInfoByMarketAndIds(
        market: Market,
        boardId: String,
        secId: String,
        requestLabel: String,
    ): AppResult<StockResponseResult> {
        return when (market) {
            Market.SHARES -> {
                runCatching {
                    val response = apiService.getCurrentShareInfo(
                        boardId = boardId,
                        secId = secId,
                    )
                    require(response.isSuccessful) { "MOEX current share request failed with code ${response.code()}" }

                    val body = requireNotNull(response.body()) { "MOEX current share response body is null" }
                    val raw = RawCurrentSecurityResponseMapper.bodyResponseToRaw(body)
                    AppResult.Success<StockResponseResult>(
                        StockResponseResult.ShareResponseResult(
                            RawToCurrentShareMapper.rawToCurrentShare(raw),
                        ),
                    )
                }.getOrElse { error ->
                    AppResult.Error("Failed to load current share info for $requestLabel", error)
                }
            }

            Market.BONDS -> {
                runCatching {
                    val response = apiService.getCurrentBondInfo(
                        boardId = boardId,
                        secId = secId,
                    )
                    require(response.isSuccessful) { "MOEX current bond request failed with code ${response.code()}" }

                    val body = requireNotNull(response.body()) { "MOEX current bond response body is null" }
                    val raw = RawCurrentSecurityResponseMapper.bodyResponseToRaw(body)
                    AppResult.Success<StockResponseResult>(
                        StockResponseResult.BondResponseResult(
                            RawToCurrentBondMapper.rawToCurrentBond(raw),
                        ),
                    )
                }.getOrElse { error ->
                    AppResult.Error("Failed to load current bond info for $requestLabel", error)
                }
            }
        }
    }

    private suspend fun resolveSecurityByIsin(isin: String): AppResult<SecurityResponse> {
        return runCatching {
            val response = apiService.getBaseInfoByIsin(isin = isin)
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