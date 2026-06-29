package com.moexmonitor.app.data.api.gigachat

import com.moexmonitor.app.BuildConfig
import com.google.gson.Gson
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

class GigaChatInterfaceImpl @Inject constructor(
    private val gigaChatApiService: GigaChatApiService,
) : GigaChatInterface {
    private val gson = Gson()

    override suspend fun fetchAccessToken(): AppResult<String> = withContext(Dispatchers.IO) {
        val authHeader = BuildConfig.GIGACHAT_AUTH_KEY.takeIf { it.isNotBlank() }
            ?: return@withContext AppResult.Error(
                "Не задан ключ авторизации GigaChat. Добавьте gigachatAuthKey в Gradle properties, local.properties или переменную окружения GIGACHAT_AUTH_KEY.",
            )

        try {
            val response = gigaChatApiService.fetchAccessToken(
                authorization = authHeader,
                requestUid = UUID.randomUUID().toString(),
            )

            if (!response.isSuccessful) {
                val errorMessage = buildHttpErrorMessage(
                    baseMessage = "Ошибка авторизации GigaChat",
                    statusCode = response.code(),
                    errorBody = response.errorBody()?.string(),
                )
                return@withContext AppResult.Error(
                    errorMessage,
                    GigaChatHttpException(response.code(), errorMessage),
                )
            }

            val token = response.body()?.accessToken?.takeIf { it.isNotBlank() }
                ?: return@withContext AppResult.Error("Сервис авторизации не вернул access token")

            AppResult.Success(token)
        } catch (error: CancellationException) {
            throw error
        } catch (error: IOException) {
            AppResult.Error("Сетевая ошибка при получении access token GigaChat", error)
        } catch (error: Throwable) {
            AppResult.Error("Не удалось получить access token GigaChat", error)
        }
    }

    override suspend fun askGigaChat(
        userQuestion: String,
        token: String
    ): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val response = gigaChatApiService.askGigaChat(
                authorization = "Bearer $token",
                request = GigaChatChatCompletionRequestDto(
                    model = "GigaChat",
                    messages = listOf(
                        GigaChatMessageDto(
                            role = "system",
                            content = "Ты — полезный финансовый ассистент. Дай короткий и аккуратный обзор инструмента, опираясь только на достоверные сведения. Если уверенных данных недостаточно, прямо скажи об этом.",
                        ),
                        GigaChatMessageDto(
                            role = "user",
                            content = userQuestion,
                        ),
                    ),
                    temperature = 0.2,
                ),
            )

            if (!response.isSuccessful) {
                val errorMessage = buildHttpErrorMessage(
                    baseMessage = "Ошибка запроса к GigaChat",
                    statusCode = response.code(),
                    errorBody = response.errorBody()?.string(),
                )
                return@withContext AppResult.Error(
                    errorMessage,
                    GigaChatHttpException(response.code(), errorMessage),
                )
            }

            val answer = response.body()
                ?.choices
                ?.firstOrNull()
                ?.message
                ?.content
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: return@withContext AppResult.Error("Не удалось прочитать ответ GigaChat")

            AppResult.Success(answer)
        } catch (error: CancellationException) {
            throw error
        } catch (error: IOException) {
            AppResult.Error("Сетевая ошибка при запросе к GigaChat", error)
        } catch (error: Throwable) {
            AppResult.Error("Не удалось выполнить запрос к GigaChat", error)
        }
    }

    private fun buildHttpErrorMessage(
        baseMessage: String,
        statusCode: Int,
        errorBody: String?,
    ): String {
        val details = parseErrorBodyMessage(errorBody)
        return if (details.isNullOrBlank()) {
            "$baseMessage: $statusCode"
        } else {
            "$baseMessage: $statusCode ($details)"
        }
    }

    private fun parseErrorBodyMessage(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null

        return runCatching {
            gson.fromJson(errorBody, GigaChatErrorResponseDto::class.java)
                ?.bestMessage()
        }.getOrNull()
    }
}