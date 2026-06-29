package com.moexmonitor.app.ui.screen.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moexmonitor.app.domain.models.AiAnalysisResult
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.util.convertMillisToDateString
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityDetailsScreen(
    onBackClick: () -> Unit,
    viewModel: SecurityDetailsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collectLatest { effect ->
            when (effect) {
                is SecurityDetailsUiEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.security?.shortName ?: "Детали бумаги",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                )
            )
        }
    ) { contentPadding ->
        SecurityDetailsContent(
            modifier = Modifier.padding(contentPadding),
            uiState = uiState,
            onRetryClick = { viewModel.onAction(SecurityDetailsUiAction.RetryClicked) },
            onRefreshClick = { viewModel.onAction(SecurityDetailsUiAction.RefreshClicked) },
            onAnalyzeWithAiClick = { viewModel.onAction(SecurityDetailsUiAction.AnalyzeWithAiClicked) },
        )
    }
}

@Composable
private fun SecurityDetailsContent(
    modifier: Modifier = Modifier,
    uiState: SecurityDetailsUiState,
    onRetryClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onAnalyzeWithAiClick: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.security == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = uiState.contentErrorMessage ?: "Не удалось загрузить данные по бумаге",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Button(onClick = onRetryClick) {
                            Text("Повторить")
                        }
                    }
                }
            }

            else -> {
                SecurityDetailsLoadedState(
                    security = uiState.security,
                    contentErrorMessage = uiState.contentErrorMessage,
                    aiAnalysisResult = uiState.aiAnalysisResult,
                    aiErrorMessage = uiState.aiErrorMessage,
                    isRefreshing = uiState.isRefreshing,
                    isAiAnalyzing = uiState.isAiAnalyzing,
                    onRefreshClick = onRefreshClick,
                    onAnalyzeWithAiClick = onAnalyzeWithAiClick,
                )
            }
        }
    }
}

@Composable
private fun SecurityDetailsLoadedState(
    security: SavedSecurity,
    contentErrorMessage: String?,
    aiAnalysisResult: AiAnalysisResult?,
    aiErrorMessage: String?,
    isRefreshing: Boolean,
    isAiAnalyzing: Boolean,
    onRefreshClick: () -> Unit,
    onAnalyzeWithAiClick: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SecurityHeadlineCard(
                security = security,
                isRefreshing = isRefreshing,
                onRefreshClick = onRefreshClick,
            )
        }

        if (!contentErrorMessage.isNullOrBlank()) {
            item {
                MessageCard(
                    title = "Ошибка обновления",
                    message = contentErrorMessage,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        item {
            SecurityActionsCard(
                hasAiAnalysis = aiAnalysisResult != null,
                isAiAnalyzing = isAiAnalyzing,
                onAnalyzeWithAiClick = onAnalyzeWithAiClick,
            )
        }

        item {
            SecurityInfoSection(
                title = "Основная информация",
                rows = listOf(
                    "ISIN" to security.isin,
                    "SECID" to security.secid,
                    "Короткое имя" to security.shortName,
                    "Полное имя" to security.fullName,
                    "Тип" to typeLabel(security.type),
                    "Рынок" to security.market,
                    "Группа" to security.group,
                    "Основная доска" to security.primaryBoardId.orDash(),
                    "Доска цены" to security.marketPriceBoardId.orDash(),
                    "Эффективная доска" to security.effectiveBoardId,
                ),
            )
        }

        item {
            SecurityInfoSection(
                title = "Рыночные данные",
                rows = listOf(
                    "Последняя цена" to security.lastPrice.asPrice(),
                    "Изменение" to security.changePercent.asPercent(),
                    "Цена открытия" to security.openPrice.asPrice(),
                    "Минимум" to security.lowPrice.asPrice(),
                    "Максимум" to security.highPrice.asPrice(),
                    "Объём за день" to security.volumeToday.asWholeNumber(),
                    "Последнее обновление цены" to security.lastPriceUpdatedAt.asDateTime(),
                ),
            )
        }

        item {
            SecurityInfoSection(
                title = "Временные метки",
                rows = listOf(
                    "Добавлена в список" to security.addedAt.asDateTime(),
                    "Последнее разрешение данных" to security.lastResolvedAt.asDateTime(),
                ),
            )
        }

        if (security.type is SavedSecurityType.Bond) {
            item {
                SecurityInfoSection(
                    title = "Облигационные параметры",
                    rows = listOf(
                        "Доходность" to security.yield.asPercent(),
                        "Эффективная доходность" to security.effectiveYield.asPercent(),
                        "Купон" to security.couponValue.asPrice(),
                        "Следующий купон" to security.nextCouponDate.orDash(),
                        "НКД" to security.accruedInterest.asPrice(),
                        "Погашение" to security.maturityDate.orDash(),
                    ),
                )
            }
        }

        item {
            AiAnalysisCard(
                aiAnalysisResult = aiAnalysisResult,
                aiErrorMessage = aiErrorMessage,
                isAiAnalyzing = isAiAnalyzing,
            )
        }
    }
}

@Composable
private fun SecurityHeadlineCard(
    security: SavedSecurity,
    isRefreshing: Boolean,
    onRefreshClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = security.fullName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${typeLabel(security.type)} · ${security.secid} · ${security.isin}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Рынок ${security.market} · доска ${security.effectiveBoardId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FilledTonalButton(
                    onClick = onRefreshClick,
                    enabled = !isRefreshing,
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(18.dp),
                        )
                    }
                    Text(if (isRefreshing) "Обновляем..." else "Обновить")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeadlineMetric(
                    title = "Цена",
                    value = security.lastPrice.asPrice(),
                    modifier = Modifier.weight(1f),
                )
                HeadlineMetric(
                    title = "Изменение",
                    value = security.changePercent.asPercent(),
                    valueColor = changeColor(security.changePercent),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeadlineMetric(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SecurityActionsCard(
    hasAiAnalysis: Boolean,
    isAiAnalyzing: Boolean,
    onAnalyzeWithAiClick: () -> Unit,
) {
    val description = if (hasAiAnalysis) {
        "Можно перезапустить анализ и получить обновлённый краткий вывод по текущим данным бумаги."
    } else {
        "Кнопка запускает анализ бумаги по текущим доступным данным и показывает текстовый вывод прямо на этом экране."
    }

    val buttonText = when {
        isAiAnalyzing -> "AI анализирует..."
        hasAiAnalysis -> "Обновить AI-анализ"
        else -> "Запустить AI-анализ"
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "AI-анализ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAnalyzeWithAiClick,
                enabled = !isAiAnalyzing,
            ) {
                if (isAiAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                }
                Text(buttonText)
            }
        }
    }
}

@Composable
private fun SecurityInfoSection(
    title: String,
    rows: List<Pair<String, String>>,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            rows.forEachIndexed { index, (label, value) ->
                DetailRow(label = label, value = value)
                if (index != rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun AiAnalysisCard(
    aiAnalysisResult: AiAnalysisResult?,
    aiErrorMessage: String?,
    isAiAnalyzing: Boolean,
) {
    val message = when {
        aiAnalysisResult != null -> aiAnalysisResult.text
        isAiAnalyzing -> "AI формирует анализ по текущим данным бумаги..."
        else -> "Анализ пока не запускался. Нажмите кнопку выше, чтобы получить вывод по бумаге."
    }

    val (statusLabel, statusContainerColor, statusContentColor) = when {
        isAiAnalyzing -> Triple(
            "В процессе",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        aiAnalysisResult != null -> Triple(
            "Готов",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        !aiErrorMessage.isNullOrBlank() -> Triple(
            "Ошибка",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
        else -> Triple(
            "Не запускался",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Результат AI-анализа",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusBadge(
                    text = statusLabel,
                    containerColor = statusContainerColor,
                    contentColor = statusContentColor,
                )
            }

            if (isAiAnalyzing) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = if (aiAnalysisResult == null) {
                            "AI формирует первую версию анализа..."
                        } else {
                            "AI обновляет анализ, предыдущий результат сохранён ниже."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            aiAnalysisResult?.let {
                Text(
                    text = "Сформирован: ${convertMillisToDateString(it.createdAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!aiErrorMessage.isNullOrBlank()) {
                InlineMessageCard(
                    message = aiErrorMessage,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            SelectionContainer {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun InlineMessageCard(
    message: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(
            text = message,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun MessageCard(
    title: String,
    message: String,
    color: Color,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun typeLabel(type: SavedSecurityType): String = when (type) {
    SavedSecurityType.Share -> "Акция"
    SavedSecurityType.Bond -> "Облигация"
    is SavedSecurityType.Unknown -> "Неизвестный тип (${type.type})"
}

private fun Double?.asPrice(): String = this?.let {
    String.format(Locale.US, "%.2f ₽", it)
} ?: "—"

private fun Double?.asPercent(): String = this?.let {
    val sign = if (it > 0) "+" else if (it < 0) "-" else ""
    String.format(Locale.US, "%s%.2f%%", sign, abs(it))
} ?: "—"

private fun Long?.asWholeNumber(): String = this?.let {
    String.format(Locale.US, "%,d", it)
} ?: "—"

private fun Long.asDateTime(): String = convertMillisToDateString(this)

private fun Long?.asDateTime(): String = this?.let(::convertMillisToDateString) ?: "—"

private fun String?.orDash(): String = this?.takeIf { it.isNotBlank() } ?: "—"

@Composable
private fun changeColor(changePercent: Double?): Color {
    return when {
        changePercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
        changePercent < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
}

@Preview
@Composable
private fun SecurityDetailsLoadedPreview() {
    SecurityDetailsContent(
        uiState = SecurityDetailsUiState(
            isin = "RU0009029540",
            isLoading = false,
            security = SavedSecurity(
                id = 1,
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
                addedAt = System.currentTimeMillis(),
                lastResolvedAt = System.currentTimeMillis(),
                lastPrice = 321.84,
                openPrice = 318.40,
                lowPrice = 317.90,
                highPrice = 323.10,
                changePercent = 1.42,
                volumeToday = 1250000,
                yield = null,
                effectiveYield = null,
                couponValue = null,
                nextCouponDate = null,
                accruedInterest = null,
                maturityDate = null,
                lastPriceUpdatedAt = System.currentTimeMillis(),
            ),
            aiAnalysisResult = AiAnalysisResult(
                text = "Бумага демонстрирует умеренный рост на повышенном интересе участников рынка. Для уверенного вывода стоит дополнительно проверить новостной фон и секторную динамику.",
                createdAt = System.currentTimeMillis(),
            ),
        ),
        onRetryClick = {},
        onRefreshClick = {},
        onAnalyzeWithAiClick = {},
    )
}