package com.moexmonitor.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity

@Dao
interface SavedSecurityDao {
    @Query("SELECT * FROM security_entities")
    fun getAllStocks(): List<SavedSecurityEntity>

    @Query("SELECT * FROM security_entities WHERE isin = :isin")
    fun getSecurityByIsin(isin: String): SavedSecurityEntity

    @Query("SELECT * FROM security_entities WHERE id = :id")
    fun getSecurityById(id: Long): SavedSecurityEntity

    @Insert
    fun insertNewSecurity(security: SavedSecurityEntity)

    @Update
    fun updateSecurity(security: SavedSecurityEntity)

    @Delete
    fun deleteSecurity(security: SavedSecurityEntity)

    @Query("SELECT COUNT(*) FROM security_entities")
    fun getSecuritiesCount(): Long
}