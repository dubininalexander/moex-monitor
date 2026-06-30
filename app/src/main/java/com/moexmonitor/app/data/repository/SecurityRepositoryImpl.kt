package com.moexmonitor.app.data.repository

import android.util.Log
import com.moexmonitor.app.data.api.moex.dto.Market
import com.moexmonitor.app.data.datasource.local.PriceSnapshotLocalDataSource
import com.moexmonitor.app.data.datasource.local.SecuritiesLocalDataSource
import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity
import com.moexmonitor.app.data.repository.mapper.BondResponseResultToSavedSecurityEntityMapper
import com.moexmonitor.app.data.repository.mapper.SavedSecurityEntityToSavedSecurityMapper
import com.moexmonitor.app.data.repository.mapper.ShareResponseResultToSavedSecurityEntityMapper
import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityRepositoryImpl @Inject constructor(
    private val moexRemoteDataSource: MoexRemoteDataSource,
    private val securitiesLocalDataSource: SecuritiesLocalDataSource,
    private val priceSnapshotLocalDataSource: PriceSnapshotLocalDataSource,
) : SecurityRepository {

    override suspend fun addSecurityByIsin(isin: String): AppResult<Long> {
        return try {
            val savedStocksCount = securitiesLocalDataSource.getSecuritiesCount()
            if (savedStocksCount >= 50) {
                return AppResult.Error("Number of securities reached limit, 50 items")
            }

            val existingSecurity = securitiesLocalDataSource.getSecurityByIsin(isin)
            if (existingSecurity != null) {
                return AppResult.Error("Security with same isin already exist")
            }

            when (val securityResult = moexRemoteDataSource.getStockInfoByIsin(isin)) {
                is AppResult.Error -> {
                    return AppResult.Error(
                        message = securityResult.message,
                        cause = securityResult.cause,
                    )
                }

                is AppResult.Success -> {
                    when (val result = securityResult.data) {
                        is StockResponseResult.ShareResponseResult -> handleShareAdd(result)
                        is StockResponseResult.BondResponseResult -> handleBondAdd(result)
                    }
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            AppResult.Error("Failed to add security by ISIN $isin", error)
        }
    }

    override suspend fun getSavedSecurities(): AppResult<List<SavedSecurity>> {
        try {
            val entities = securitiesLocalDataSource.getAllStocks()
            val savedSecurities = entities.map { entity ->
                val lastPriceSnapshot = priceSnapshotLocalDataSource.getPriceSnapshot(entity.id)
                SavedSecurityEntityToSavedSecurityMapper.map(entity, lastPriceSnapshot)
            }

            return AppResult.Success(savedSecurities)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            return AppResult.Error("Failed to get saved securitiesn", error)
        }
    }

    override fun observeSavedSecurities(): Flow<List<SavedSecurity>> {
        val secFlow = securitiesLocalDataSource.observeAllStocks()
        val priceFlow = priceSnapshotLocalDataSource.observeAllPriceSnapshots()

        return secFlow.combine(priceFlow) { secItems, priceItems ->
            val latestSnapshotsBySecurityId = priceItems
                .groupBy { it.securityId }
                .mapValues { (_, snapshots) ->
                    snapshots.maxByOrNull { it.updatedAt }
                }

            secItems.map { entity ->
                val lastPriceSnapshot = latestSnapshotsBySecurityId[entity.id]
                SavedSecurityEntityToSavedSecurityMapper.map(entity, lastPriceSnapshot)
            }
        }.flowOn(Dispatchers.Default)
    }

    override suspend fun getSavedSecurityByIsin(isin: String): AppResult<SavedSecurity> {
        try {
            val sec = securitiesLocalDataSource.getSecurityByIsin(isin)
            if (sec == null) return AppResult.Error("There is no saved sec with isin: $isin")

            val price = priceSnapshotLocalDataSource.getPriceSnapshot(sec.id)
            return AppResult.Success(SavedSecurityEntityToSavedSecurityMapper.map(sec, price))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            return AppResult.Error("Failed to get security by isin:$isin", error)
        }
    }

    override suspend fun removeSecurity(isin: String): AppResult<Int> {
        try {
            val count = securitiesLocalDataSource.deleteSecurityByIsin(isin)
            return if (count == 0) {
                AppResult.Error("Security with isin: $isin not found")
            } else {
                AppResult.Success(count)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            return AppResult.Error("Failed to remove security by isin:$isin", error)
        }
    }

    override suspend fun refreshSecurity(isin: String): AppResult<SavedSecurity> {
        try {
            val sec = securitiesLocalDataSource.getSecurityByIsin(isin)
            if (sec == null) return AppResult.Error("Security with isin: $isin not added")

            val market = sec.market.toMoexMarketOrError() ?: return AppResult.Error(
                "Unsupported market value '${sec.market}' for saved security with isin: $isin",
            )

            when (
                val newValue = moexRemoteDataSource.getStockInfoByBoardIdAndSecId(
                    market,
                    sec.effectiveBoardId,
                    sec.secid,
                )
            ) {
                is AppResult.Success -> {
                    return when (val result = newValue.data) {
                        is StockResponseResult.ShareResponseResult -> {
                            handleShareRefresh(sec, result)
                        }

                        is StockResponseResult.BondResponseResult -> {
                            handleBondRefresh(sec, result)
                        }
                    }
                }

                is AppResult.Error -> {
                    return AppResult.Error(
                        message = newValue.message,
                        cause = newValue.cause,
                    )
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            return AppResult.Error("Failed to refresh security with isin:$isin", error)
        }
    }

    override suspend fun getSecurityPriceChart(
        security: SavedSecurity,
        days: Int,
    ): AppResult<List<PriceCandle>> {
        return try {
            require(days > 0) { "Days for price chart must be greater than zero" }

            val market = security.market.toMoexMarketOrError()
                ?: return AppResult.Error(
                    "Unsupported market value '${security.market}' for saved security with isin: ${security.isin}",
                )

            val till = LocalDate.now()
            val from = till.minusDays(days.toLong() - 1)

            moexRemoteDataSource.getPriceCandles(
                market = market,
                boardId = security.effectiveBoardId,
                secId = security.secid,
                from = from.format(DateTimeFormatter.ISO_LOCAL_DATE),
                till = till.format(DateTimeFormatter.ISO_LOCAL_DATE),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            AppResult.Error("Failed to load price chart for security with isin:${security.isin}", error)
        }
    }

    override suspend fun refreshAllSecurities(): AppResult<List<AppResult<SavedSecurity>>> {
        return when (val list = getSavedSecurities()) {
            is AppResult.Error -> {
                AppResult.Error(list.message, list.cause)
            }

            is AppResult.Success -> {
                val refreshedSecurities = list.data.map {
                    refreshSecurity(it.isin)
                }
                AppResult.Success(refreshedSecurities)
            }
        }
    }

    override suspend fun getSecuritiesCount(): AppResult<Long> {
        return AppResult.Success(securitiesLocalDataSource.getSecuritiesCount())
    }

    private suspend fun handleShareRefresh(
        savedSecurityEntity: SavedSecurityEntity,
        shareResult: StockResponseResult.ShareResponseResult,
    ): AppResult<SavedSecurity> {
        val existingSnapshot =
            priceSnapshotLocalDataSource.getPriceSnapshot(savedSecurityEntity.id)
        val newSnapshot = ShareResponseResultToSavedSecurityEntityMapper.mapToPriceSnapshotEntity(
            securityId = savedSecurityEntity.id,
            result = shareResult,
        )

        if (existingSnapshot == null) {
            priceSnapshotLocalDataSource.insertNewPriceSnapshot(newSnapshot)
        } else {
            priceSnapshotLocalDataSource.updatePriceSnapshot(
                newSnapshot.copy(id = existingSnapshot.id)
            )
        }

        val latestSnapshot =
            priceSnapshotLocalDataSource.getPriceSnapshot(savedSecurityEntity.id) ?: newSnapshot

        return AppResult.Success(
            SavedSecurityEntityToSavedSecurityMapper.map(savedSecurityEntity, latestSnapshot),
        )
    }

    private suspend fun handleBondRefresh(
        savedSecurityEntity: SavedSecurityEntity,
        bondResult: StockResponseResult.BondResponseResult,
    ): AppResult<SavedSecurity> {
        val existingSnapshot =
            priceSnapshotLocalDataSource.getPriceSnapshot(savedSecurityEntity.id)
        val newSnapshot = BondResponseResultToSavedSecurityEntityMapper.mapToPriceSnapshotEntity(
            securityId = savedSecurityEntity.id,
            result = bondResult,
        )

        if (existingSnapshot == null) {
            priceSnapshotLocalDataSource.insertNewPriceSnapshot(newSnapshot)
        } else {
            priceSnapshotLocalDataSource.updatePriceSnapshot(
                newSnapshot.copy(id = existingSnapshot.id)
            )
        }

        val latestSnapshot =
            priceSnapshotLocalDataSource.getPriceSnapshot(savedSecurityEntity.id) ?: newSnapshot

        return AppResult.Success(
            SavedSecurityEntityToSavedSecurityMapper.map(savedSecurityEntity, latestSnapshot),
        )
    }

    private suspend fun handleShareAdd(
        shareResult: StockResponseResult.ShareResponseResult,
    ): AppResult<Long> {
        val addItem = ShareResponseResultToSavedSecurityEntityMapper.map(shareResult)
        val newSecId = securitiesLocalDataSource.insertNewSecurity(addItem)
        if (newSecId <= 0) {
            return AppResult.Error("Failed to insert security into local database")
        }

        try {
            val priceItem = ShareResponseResultToSavedSecurityEntityMapper.mapToPriceSnapshotEntity(
                securityId = newSecId,
                result = shareResult,
            )
            priceSnapshotLocalDataSource.insertNewPriceSnapshot(priceItem)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Log.w(
                TAG,
                "Security was saved, but initial share snapshot was not saved for ISIN ${shareResult.shareResponse.isin}",
                error,
            )
        }

        return AppResult.Success(newSecId)
    }

    private suspend fun handleBondAdd(
        bondResult: StockResponseResult.BondResponseResult,
    ): AppResult<Long> {
        val addItem = BondResponseResultToSavedSecurityEntityMapper.map(bondResult)
        val newSecId = securitiesLocalDataSource.insertNewSecurity(addItem)
        if (newSecId <= 0) {
            return AppResult.Error("Failed to insert security into local database")
        }

        try {
            val priceItem = BondResponseResultToSavedSecurityEntityMapper.mapToPriceSnapshotEntity(
                securityId = newSecId,
                result = bondResult,
            )
            priceSnapshotLocalDataSource.insertNewPriceSnapshot(priceItem)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Log.w(
                TAG,
                "Security was saved, but initial bond snapshot was not saved for ISIN ${bondResult.bondResponse.isin}",
                error,
            )
        }

        return AppResult.Success(newSecId)
    }

    private companion object {
        const val TAG = "SecurityRepositoryImpl"
    }

    private fun String.toMoexMarketOrError(): Market? {
        return when (lowercase()) {
            "shares" -> Market.SHARES
            "bonds" -> Market.BONDS
            else -> null
        }
    }
}