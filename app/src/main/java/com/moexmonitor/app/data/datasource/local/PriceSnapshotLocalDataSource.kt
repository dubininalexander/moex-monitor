package com.moexmonitor.app.data.datasource.local

import com.moexmonitor.app.data.db.dao.PriceSnapshotDao
import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceSnapshotLocalDataSource @Inject constructor(private val priceSnapshotDao: PriceSnapshotDao) {
    suspend fun insertNewPriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity) {
        withContext(Dispatchers.IO){priceSnapshotDao.insertNewPriceSnapshot(priceSnapshotEntity)}
    }

    suspend fun updatePriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity) {
        withContext(Dispatchers.IO){priceSnapshotDao.updatePriceSnapshot(priceSnapshotEntity)}
    }

    suspend fun getPriceSnapshot(securityId: Long): PriceSnapshotEntity? {
        return withContext(Dispatchers.IO){priceSnapshotDao.getPriceSnapshot(securityId)}
    }

    suspend fun getAllPriceSnapshots(): List<PriceSnapshotEntity> {
        return withContext(Dispatchers.IO){priceSnapshotDao.getAllPriceSnapshots()}
    }

    fun observeAllPriceSnapshots(): Flow<List<PriceSnapshotEntity>> {
        return priceSnapshotDao.observeAllPriceSnapshots()
    }

    suspend fun deletePriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity) {
        withContext(Dispatchers.IO){priceSnapshotDao.deletePriceSnapshot(priceSnapshotEntity)}
    }
}

