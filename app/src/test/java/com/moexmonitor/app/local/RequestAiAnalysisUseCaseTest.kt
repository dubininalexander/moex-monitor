package com.moexmonitor.app.local

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.domain.repository.GigaChatRepository
import com.moexmonitor.app.domain.usecase.RequestAiAnalysisUseCase
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestAiAnalysisUseCaseTest {
    @Test
    fun invoke_returnsAiAnalysisResult_andBuildsPromptFromSecurity() = runBlocking {
        val repository = FakeGigaChatRepository(AppResult.Success("  Умеренно позитивная динамика.  "))
        val useCase = RequestAiAnalysisUseCase(repository)

        val result = useCase(testSecurity())

        when (result) {
            is AppResult.Success -> {
                assertEquals("Умеренно позитивная динамика.", result.data.text)
                assertTrue(result.data.createdAt > 0)
            }
            is AppResult.Error -> error("Expected success, got ${result.message}")
        }

        val prompt = repository.lastQuestion.orEmpty()
        assertTrue(prompt.contains("RU0009029540"))
        assertTrue(prompt.contains("SBER"))
        assertTrue(prompt.contains("Сбербанк"))
        assertTrue(prompt.contains("Изменение за день, %: 1.42"))
    }

    @Test
    fun invoke_returnsError_whenAiResponseIsBlank() = runBlocking {
        val useCase = RequestAiAnalysisUseCase(
            FakeGigaChatRepository(AppResult.Success("   ")),
        )

        val result = useCase(testSecurity())

        when (result) {
            is AppResult.Success -> error("Expected error for blank AI response")
            is AppResult.Error -> assertEquals("GigaChat вернул пустой ответ", result.message)
        }
    }

    @Test
    fun invoke_propagatesRepositoryError() = runBlocking {
        val expectedMessage = "Ошибка запроса к GigaChat"
        val useCase = RequestAiAnalysisUseCase(
            FakeGigaChatRepository(AppResult.Error(expectedMessage)),
        )

        val result = useCase(testSecurity())

        when (result) {
            is AppResult.Success -> error("Expected error result")
            is AppResult.Error -> assertEquals(expectedMessage, result.message)
        }
    }

    private fun testSecurity(): SavedSecurity {
        val now = System.currentTimeMillis()
        return SavedSecurity(
            isin = "RU0009029540",
            secid = "SBER",
            shortName = "Сбер",
            fullName = "Сбербанк",
            type = SavedSecurityType.Share,
            group = "stock_shares",
            market = "shares",
            primaryBoardId = "TQBR",
            marketPriceBoardId = "TQBR",
            effectiveBoardId = "TQBR",
            addedAt = now,
            lastResolvedAt = now,
            lastPrice = 321.84,
            openPrice = 318.40,
            lowPrice = 317.90,
            highPrice = 323.10,
            changePercent = 1.42,
            volumeToday = 1_250_000,
            yield = null,
            effectiveYield = null,
            couponValue = null,
            nextCouponDate = null,
            accruedInterest = null,
            maturityDate = null,
            lastPriceUpdatedAt = now,
        )
    }

    private class FakeGigaChatRepository(
        private val result: AppResult<String>,
    ) : GigaChatRepository {
        var lastQuestion: String? = null
            private set

        override suspend fun askGigaChat(userQuestion: String): AppResult<String> {
            lastQuestion = userQuestion
            return result
        }
    }
}

