package com.moexmonitor.app.data.repository.mapper

import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity

object BondResponseResultToSavedSecurityEntityMapper {
    private const val DEFAULT_BOND_TYPE = "bond"
    private const val DEFAULT_BOND_GROUP = "stock_bonds"
    private const val DEFAULT_BOND_MARKET = "bonds"

    fun map(result: StockResponseResult.BondResponseResult): SavedSecurityEntity {
        val bond = result.bondResponse
        val now = System.currentTimeMillis()

        return SavedSecurityEntity(
            isin = bond.isin,
            secid = bond.secid,
            shortName = bond.shortName,
            fullName = bond.fullName,
            type = DEFAULT_BOND_TYPE,
            group = DEFAULT_BOND_GROUP,
            market = DEFAULT_BOND_MARKET,
            primaryBoardId = bond.boardId,
            marketPriceBoardId = bond.boardId,
            effectiveBoardId = bond.boardId,
            addedAt = now,
            lastResolvedAt = now,
        )
    }

    fun mapToPriceSnapshotEntity(
        securityId: Long,
        result: StockResponseResult.BondResponseResult,
    ): PriceSnapshotEntity {
        val bond = result.bondResponse

        return PriceSnapshotEntity(
            securityId = securityId,
            lastPrice = bond.last,
            openPrice = bond.open,
            lowPrice = bond.low,
            highPrice = bond.high,
            changePercent = bond.lastChangePercent,
            volumeToday = bond.volumeToday?.toLong(),
            yield = bond.yield,
            effectiveYield = bond.effectiveYield,
            couponValue = bond.couponValue,
            nextCouponDate = bond.nextCoupon,
            accruedInterest = bond.accruedInterest,
            maturityDate = bond.maturityDate,
            updatedAt = System.currentTimeMillis(),
        )
    }
}

