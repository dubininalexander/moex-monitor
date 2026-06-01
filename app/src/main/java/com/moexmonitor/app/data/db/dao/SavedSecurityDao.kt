package com.moexmonitor.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedSecurityDao {
    @Query("SELECT * FROM security_entities")
    suspend fun getAllStocks(): List<SavedSecurityEntity>

    @Query("SELECT * FROM security_entities")
    fun observeAllStocks(): Flow<List<SavedSecurityEntity>>

    @Query("SELECT * FROM security_entities WHERE isin = :isin")
    suspend fun getSecurityByIsin(isin: String): SavedSecurityEntity?

    @Query("SELECT * FROM security_entities WHERE id = :id")
    suspend fun getSecurityById(id: Long): SavedSecurityEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewSecurity(security: SavedSecurityEntity): Long

    @Update
    suspend fun updateSecurity(security: SavedSecurityEntity)

    @Delete
    suspend fun deleteSecurity(security: SavedSecurityEntity) : Int

    @Query("DELETE FROM security_entities WHERE isin = :isin")
    suspend fun deleteSecurityByIsin(isin: String) : Int

    @Query("SELECT COUNT(*) FROM security_entities")
    suspend fun getSecuritiesCount(): Long
}