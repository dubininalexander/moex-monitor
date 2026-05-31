package com.moexmonitor.app.data.datasource.local

import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecuritiesLocalDataSource @Inject constructor(private val savedSecurityDao: SavedSecurityDao) {
    suspend fun getAllStocks(): List<SavedSecurityEntity> {
        return withContext(Dispatchers.IO){savedSecurityDao.getAllStocks()}
    }

    fun observeAllStocks(): Flow<List<SavedSecurityEntity>> {
        return savedSecurityDao.observeAllStocks()
    }

    suspend fun getSecurityByIsin(isin: String): SavedSecurityEntity? {
        return withContext(Dispatchers.IO){savedSecurityDao.getSecurityByIsin(isin)}
    }

    suspend fun getSecurityById(id: Long): SavedSecurityEntity? {
        return withContext(Dispatchers.IO){savedSecurityDao.getSecurityById(id)}
    }

    suspend fun insertNewSecurity(security: SavedSecurityEntity): Long {
        return withContext(Dispatchers.IO){savedSecurityDao.insertNewSecurity(security)}
    }

    suspend fun updateSecurity(security: SavedSecurityEntity) {
        withContext(Dispatchers.IO){savedSecurityDao.updateSecurity(security)}
    }

    suspend fun deleteSecurity(security: SavedSecurityEntity) : Int {
        return withContext(Dispatchers.IO){savedSecurityDao.deleteSecurity(security)}
    }

    suspend fun deleteSecurityByIsin(isin: String) : Int {
        return withContext(Dispatchers.IO){savedSecurityDao.deleteSecurityByIsin(isin)}
    }

    suspend fun getSecuritiesCount(): Long {
        return withContext(Dispatchers.IO){ savedSecurityDao.getSecuritiesCount()}
    }
}