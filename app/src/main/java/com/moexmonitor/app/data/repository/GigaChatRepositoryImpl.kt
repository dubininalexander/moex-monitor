package com.moexmonitor.app.data.repository

import com.moexmonitor.app.data.api.gigachat.GigaChatHttpException
import com.moexmonitor.app.data.datasource.remote.GigaChatDataSource
import com.moexmonitor.app.domain.repository.GigaChatRepository
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GigaChatRepositoryImpl @Inject constructor(
    private val gigaChatDataSource: GigaChatDataSource,
) : GigaChatRepository {
    private var accessToken: String? = null

    override suspend fun askGigaChat(
        userQuestion: String,
    ): AppResult<String> {
        return when (val tokenResult = getAccessToken()) {
            is AppResult.Error -> tokenResult
            is AppResult.Success -> requestAnswer(
                userQuestion = userQuestion,
                token = tokenResult.data,
                allowTokenRefresh = true,
            )
        }
    }

    private suspend fun getAccessToken(forceRefresh: Boolean = false): AppResult<String> {
        if (!forceRefresh) {
            accessToken?.takeIf { it.isNotBlank() }?.let { cachedToken ->
                return AppResult.Success(cachedToken)
            }
        }

        return when (val result = gigaChatDataSource.fetchAccessToken()) {
            is AppResult.Error -> {
                accessToken = null
                result
            }
            is AppResult.Success -> {
                val token = result.data.takeIf { it.isNotBlank() }
                    ?: return AppResult.Error("Сервис GigaChat вернул пустой access token")

                accessToken = token
                AppResult.Success(token)
            }
        }
    }

    private suspend fun requestAnswer(
        userQuestion: String,
        token: String,
        allowTokenRefresh: Boolean,
    ): AppResult<String> {
        return when (val answer = gigaChatDataSource.askGigaChat(userQuestion, token)) {
            is AppResult.Success -> answer
            is AppResult.Error -> {
                val shouldRefreshToken = allowTokenRefresh &&
                    (answer.cause as? GigaChatHttpException)?.statusCode == 401
                if (!shouldRefreshToken) {
                    return answer
                }

                accessToken = null
                when (val refreshedToken = getAccessToken(forceRefresh = true)) {
                    is AppResult.Error -> refreshedToken
                    is AppResult.Success -> requestAnswer(
                        userQuestion = userQuestion,
                        token = refreshedToken.data,
                        allowTokenRefresh = false,
                    )
                }
            }
        }
    }
}