package com.moexmonitor.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.moexmonitor.app.data.db.entity.PriceSnapshotEntity


@Dao
interface PriceSnapshotDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNewPriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity)

    @Update
    suspend fun updatePriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity)

    @Query(
        "SELECT * FROM price_snapshot " +
                "WHERE security_id = :securityId " +
                "ORDER BY updated_at DESC " +
                "LIMIT 1"
    )
    suspend fun getPriceSnapshot(securityId: Long): PriceSnapshotEntity?

    @Query(value = "SELECT * FROM price_snapshot")
    suspend fun getAllPriceSnapshots(): List<PriceSnapshotEntity>

    @Delete
    suspend fun deletePriceSnapshot(priceSnapshotEntity: PriceSnapshotEntity)
}