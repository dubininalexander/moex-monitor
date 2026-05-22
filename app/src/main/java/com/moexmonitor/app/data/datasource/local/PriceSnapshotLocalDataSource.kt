package com.moexmonitor.app.data.datasource.local

import com.moexmonitor.app.data.db.dao.PriceSnapshotDao
import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity

class PriceSnapshotLocalDataSource(private val priceSnapshotDao: PriceSnapshotDao) {
    suspend fun insertNewPriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity) {
        priceSnapshotDao.insertNewPriceSnapshot(priceSnapshotEntity)
    }

    suspend fun updatePriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity) {
        priceSnapshotDao.updatePriceSnapshot(priceSnapshotEntity)
    }

    suspend fun getPriceSnapshot(securityId: Long): PriceSnapshotEntity? {
        return priceSnapshotDao.getPriceSnapshot(securityId)
    }

    suspend fun getAllPriceSnapshots(): List<PriceSnapshotEntity> {
        return priceSnapshotDao.getAllPriceSnapshots()
    }

    suspend fun deletePriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity) {
        priceSnapshotDao.deletePriceSnapshot(priceSnapshotEntity)
    }
}

