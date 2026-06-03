package com.moexmonitor.app.domain.usecase

import android.util.Log
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import javax.inject.Inject


sealed interface SmartRefreshSessionStatus {
    data class Started(val totalCount: Long) : SmartRefreshSessionStatus
    data class InProgress(
        val totalCount: Long,
        val completedCount: Long,
        val failedCount: Long,
        val successCount: Long
    ) : SmartRefreshSessionStatus

    data class Finished(val totalCount: Long, val failedCount: Long, val successCount: Long) :
        SmartRefreshSessionStatus

    data class Failed(val message: String) : SmartRefreshSessionStatus
}

class SmartRefreshSecuritiesUseCases @Inject constructor(
    private val securityRepository: SecurityRepository,

    ) {


    operator fun invoke(): Flow<SmartRefreshSessionStatus> = channelFlow {
        supervisorScope {
            var totalCount = 0L
            var completedCount = 0L
            var failedCount = 0L
            var successCount = 0L

            when (val listResult = securityRepository.getSavedSecurities()) {
                is AppResult.Error -> {
                    send(SmartRefreshSessionStatus.Failed("Failed to get list of sec"))
                }

                is AppResult.Success -> {
                    val list = listResult.data
                    totalCount = list.size.toLong()
                    send(
                        SmartRefreshSessionStatus.Started(
                            totalCount = totalCount,
                        )
                    )

                    val progressChannel = Channel<Boolean>()

                    val progressConsumer = launch {
                        for (result in progressChannel) {
                            if (result) {
                                successCount++
                            } else {
                                failedCount++
                            }
                            completedCount++
                            send(
                                SmartRefreshSessionStatus.InProgress(
                                    totalCount = totalCount,
                                    completedCount = completedCount,
                                    failedCount = failedCount,
                                    successCount = successCount
                                )
                            )
                        }

                        send(
                            SmartRefreshSessionStatus.Finished(
                                totalCount = totalCount,
                                failedCount = failedCount,
                                successCount = successCount
                            )
                        )
                    }

                    val listDeferred = mutableListOf<Deferred<AppResult<SavedSecurity>>>()
                    var dd : Long = 1000
                    for (item in list) {
                        val def = async {
                            var res: AppResult<SavedSecurity>
                            try {
                                //delay(dd)
                                Log.e("mmm","Start refresh: ${item.isin}")
                                res = securityRepository.refreshSecurity(item.isin)
                                progressChannel.send(if (res is AppResult.Success) true else false)
                            } catch (c: CancellationException) {
                                Log.e("mmm","CancellationException during async")
                                throw c
                            } catch (ex: Throwable) {
                                Log.e("mmm","Throwable during async")
                                res = AppResult.Error(ex.message ?: "Throwable", ex)
                                progressChannel.send(false)
                            }
                            return@async res

                        }
                        dd += 1000
                        listDeferred.add(def)
                    }

                    listDeferred.awaitAll()

                    progressChannel.close()
                    progressConsumer.join()
                }
            }
        }
    }
}