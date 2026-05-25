package com.moexmonitor.app.data.repository.mapper

import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity
import com.moexmonitor.app.domain.models.SavedSecurity

object SavedSecurityEntityToSavedSecurityMapper {
    fun map(entity: SavedSecurityEntity, snapshot: PriceSnapshotEntity?): SavedSecurity {
        return SavedSecurity(
            id = entity.id,
            isin = entity.isin,
            secid = entity.secid,
            shortName = entity.shortName,
            fullName = entity.fullName,
            type = entity.type,
            group = entity.group,
            market = entity.market,
            primaryBoardId = entity.primaryBoardId,
            marketPriceBoardId = entity.marketPriceBoardId,
            effectiveBoardId = entity.effectiveBoardId,
            addedAt = entity.addedAt,
            lastResolvedAt = entity.lastResolvedAt,
            lastPrice = snapshot?.lastPrice,
            openPrice = snapshot?.openPrice,
            lowPrice = snapshot?.lowPrice,
            highPrice = snapshot?.highPrice,
            changePercent = snapshot?.changePercent,
            volumeToday = snapshot?.volumeToday,
            yield = snapshot?.yield,
            effectiveYield = snapshot?.effectiveYield,
            couponValue = snapshot?.couponValue,
            nextCouponDate = snapshot?.nextCouponDate,
            accruedInterest = snapshot?.accruedInterest,
            maturityDate = snapshot?.maturityDate,
            lastPriceUpdatedAt = snapshot?.updatedAt,
        )
    }
}

