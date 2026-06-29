package com.moexmonitor.app.domain.usecase

import com.moexmonitor.app.domain.models.AiAnalysisResult
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.domain.repository.GigaChatRepository
import com.moexmonitor.app.util.result.AppResult
import javax.inject.Inject

class RequestAiAnalysisUseCase @Inject constructor(
    private val gigaChatRepository: GigaChatRepository,
) {

    suspend operator fun invoke(security: SavedSecurity): AppResult<AiAnalysisResult> {
        return when (val result = gigaChatRepository.askGigaChat(buildPrompt(security))) {
            is AppResult.Error -> AppResult.Error(result.message, result.cause)
            is AppResult.Success -> {
                val analysisText = result.data.trim()
                if (analysisText.isBlank()) {
                    AppResult.Error("GigaChat вернул пустой ответ")
                } else {
                    AppResult.Success(
                        AiAnalysisResult(
                            text = analysisText,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
            }
        }
    }

    private fun buildPrompt(security: SavedSecurity): String {
        return buildString {
            appendLine("Сделай краткий анализ бумаги не более чем в 3 предложениях.")
            appendLine("Если данных недостаточно или вывод неочевиден, прямо скажи об этом.")
            appendLine("Не используй категоричные инвестиционные рекомендации.")
            appendLine()
            appendLine("Данные инструмента:")
            appendLine("- ISIN: ${security.isin}")
            appendLine("- Тикер: ${security.secid}")
            appendLine("- Название: ${security.fullName}")
            appendLine("- Тип: ${security.type.asPromptLabel()}")
            appendLine("- Рынок: ${security.market}")
            appendLine("- Последняя цена: ${security.lastPrice ?: "нет данных"}")
            appendLine("- Изменение за день, %: ${security.changePercent ?: "нет данных"}")
            appendLine("- Объём за день: ${security.volumeToday ?: "нет данных"}")
        }
    }

    private fun SavedSecurityType.asPromptLabel(): String = when (this) {
        SavedSecurityType.Share -> "акция"
        SavedSecurityType.Bond -> "облигация"
        is SavedSecurityType.Unknown -> "неизвестный тип ($type)"
    }
}
