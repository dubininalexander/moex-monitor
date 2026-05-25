package com.moexmonitor.app.data.repository.mapper

import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity

object ShareResponseResultToSavedSecurityEntityMapper {
    private const val DEFAULT_SHARE_TYPE = "share"
    private const val DEFAULT_SHARE_GROUP = "stock_shares"
    private const val DEFAULT_SHARE_MARKET = "shares"

    fun map(result: StockResponseResult.ShareResponseResult): SavedSecurityEntity {
        val share = result.shareResponse
        val now = System.currentTimeMillis()

        return SavedSecurityEntity(
            isin = share.isin,
            secid = share.secid,
            shortName = share.shortName,
            fullName = share.fullName,
            type = DEFAULT_SHARE_TYPE,
            group = DEFAULT_SHARE_GROUP,
            market = DEFAULT_SHARE_MARKET,
            primaryBoardId = share.boardId,
            marketPriceBoardId = share.boardId,
            effectiveBoardId = share.boardId,
            addedAt = now,
            lastResolvedAt = now,
        )
    }

    fun mapToPriceSnapshotEntity(
        securityId: Long,
        result: StockResponseResult.ShareResponseResult,
    ): PriceSnapshotEntity {
        val share = result.shareResponse

        return PriceSnapshotEntity(
            securityId = securityId,
            lastPrice = share.last,
            openPrice = share.open,
            lowPrice = share.low,
            highPrice = share.high,
            changePercent = share.lastChangePercent,
            volumeToday = share.volumeToday?.toLong(),
            yield = null,
            effectiveYield = null,
            couponValue = null,
            nextCouponDate = null,
            accruedInterest = null,
            maturityDate = null,
            updatedAt = System.currentTimeMillis(),
        )
    }
}

