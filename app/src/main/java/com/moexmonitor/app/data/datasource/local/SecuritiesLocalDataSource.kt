package com.moexmonitor.app.data.datasource.local

import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity

class SecuritiesLocalDataSource(val savedSecurityDao: SavedSecurityDao) {
    suspend fun getAllStocks(): List<SavedSecurityEntity> {
        return savedSecurityDao.getAllStocks()
    }

    suspend fun getSecurityByIsin(isin: String): SavedSecurityEntity {
        return savedSecurityDao.getSecurityByIsin(isin)
    }

    suspend fun getSecurityById(id: Long): SavedSecurityEntity {
        return savedSecurityDao.getSecurityById(id)
    }

    suspend fun insertNewSecurity(security: SavedSecurityEntity) {
        savedSecurityDao.insertNewSecurity(security)
    }

    suspend fun updateSecurity(security: SavedSecurityEntity) {
        savedSecurityDao.updateSecurity(security)
    }

    suspend fun deleteSecurity(security: SavedSecurityEntity) {
        savedSecurityDao.deleteSecurity(security)
    }

    suspend fun getSecuritiesCount(): Long {
        return savedSecurityDao.getSecuritiesCount()
    }
}