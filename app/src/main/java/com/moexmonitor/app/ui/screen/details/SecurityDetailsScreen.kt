package com.moexmonitor.app.ui.screen.details

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moexmonitor.app.BuildConfig
import com.moexmonitor.app.domain.models.AiAnalysisResult
import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.util.convertMillisToDateString
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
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
            onChartPeriodSelected = { viewModel.onAction(SecurityDetailsUiAction.ChartPeriodSelected(it)) },
            onChartZoomInClick = { viewModel.onAction(SecurityDetailsUiAction.ChartZoomInClicked) },
            onChartZoomOutClick = { viewModel.onAction(SecurityDetailsUiAction.ChartZoomOutClicked) },
            onChartZoomResetClick = { viewModel.onAction(SecurityDetailsUiAction.ChartZoomResetClicked) },
            onChartPanLeftClick = { viewModel.onAction(SecurityDetailsUiAction.ChartPanLeftClicked) },
            onChartPanRightClick = { viewModel.onAction(SecurityDetailsUiAction.ChartPanRightClicked) },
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
    onChartPeriodSelected: (SecurityChartPeriod) -> Unit,
    onChartZoomInClick: () -> Unit,
    onChartZoomOutClick: () -> Unit,
    onChartZoomResetClick: () -> Unit,
    onChartPanLeftClick: () -> Unit,
    onChartPanRightClick: () -> Unit,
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
                    priceChart = uiState.priceChart,
                    isChartLoading = uiState.isChartLoading,
                    chartErrorMessage = uiState.chartErrorMessage,
                    selectedChartPeriod = uiState.selectedChartPeriod,
                    chartZoomLevel = uiState.chartZoomLevel,
                    chartPanOffset = uiState.chartPanOffset,
                    aiAnalysisResult = uiState.aiAnalysisResult,
                    aiErrorMessage = uiState.aiErrorMessage,
                    isRefreshing = uiState.isRefreshing,
                    isAiAnalyzing = uiState.isAiAnalyzing,
                    onRefreshClick = onRefreshClick,
                    onAnalyzeWithAiClick = onAnalyzeWithAiClick,
                    onChartPeriodSelected = onChartPeriodSelected,
                    onChartZoomInClick = onChartZoomInClick,
                    onChartZoomOutClick = onChartZoomOutClick,
                    onChartZoomResetClick = onChartZoomResetClick,
                    onChartPanLeftClick = onChartPanLeftClick,
                    onChartPanRightClick = onChartPanRightClick,
                )
            }
        }
    }
}

@Composable
private fun SecurityDetailsLoadedState(
    security: SavedSecurity,
    contentErrorMessage: String?,
    priceChart: List<PriceCandle>,
    isChartLoading: Boolean,
    chartErrorMessage: String?,
    selectedChartPeriod: SecurityChartPeriod,
    chartZoomLevel: Int,
    chartPanOffset: Int,
    aiAnalysisResult: AiAnalysisResult?,
    aiErrorMessage: String?,
    isRefreshing: Boolean,
    isAiAnalyzing: Boolean,
    onRefreshClick: () -> Unit,
    onAnalyzeWithAiClick: () -> Unit,
    onChartPeriodSelected: (SecurityChartPeriod) -> Unit,
    onChartZoomInClick: () -> Unit,
    onChartZoomOutClick: () -> Unit,
    onChartZoomResetClick: () -> Unit,
    onChartPanLeftClick: () -> Unit,
    onChartPanRightClick: () -> Unit,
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
            PriceChartCard(
                candles = priceChart,
                isLoading = isChartLoading,
                errorMessage = chartErrorMessage,
                selectedPeriod = selectedChartPeriod,
                chartZoomLevel = chartZoomLevel,
                chartPanOffset = chartPanOffset,
                onPeriodSelected = onChartPeriodSelected,
                onZoomInClick = onChartZoomInClick,
                onZoomOutClick = onChartZoomOutClick,
                onZoomResetClick = onChartZoomResetClick,
                onPanLeftClick = onChartPanLeftClick,
                onPanRightClick = onChartPanRightClick,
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
private fun PriceChartCard(
    candles: List<PriceCandle>,
    isLoading: Boolean,
    errorMessage: String?,
    selectedPeriod: SecurityChartPeriod,
    chartZoomLevel: Int,
    chartPanOffset: Int,
    onPeriodSelected: (SecurityChartPeriod) -> Unit,
    onZoomInClick: () -> Unit,
    onZoomOutClick: () -> Unit,
    onZoomResetClick: () -> Unit,
    onPanLeftClick: () -> Unit,
    onPanRightClick: () -> Unit,
) {
    val viewport = remember(candles, chartZoomLevel, chartPanOffset) {
        PriceChartViewport.fromCandles(
            candles = candles,
            zoomLevel = chartZoomLevel,
            panOffset = chartPanOffset,
        )
    }

    val (statusLabel, statusContainerColor, statusContentColor) = when {
        isLoading && viewport != null -> Triple(
            "Обновляем",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        isLoading -> Triple(
            "Загрузка",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        viewport != null -> Triple(
            "Готов",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        !errorMessage.isNullOrBlank() -> Triple(
            "Ошибка",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
        else -> Triple(
            "Нет данных",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "График цены",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusBadge(
                    text = statusLabel,
                    containerColor = statusContainerColor,
                    contentColor = statusContentColor,
                )
            }

            Text(
                text = "Источник: MOEX candles API · интервал 1 день · zoom ${chartZoomLevel + 1}x",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecurityChartPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { onPeriodSelected(period) },
                        label = { Text(period.label) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onPanLeftClick, enabled = viewport != null && viewport.panOffset < viewport.maxPanOffset) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Сдвиг влево")
                    }
                    IconButton(onClick = onPanRightClick, enabled = viewport != null && viewport.panOffset > 0) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Сдвиг вправо")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onZoomOutClick, enabled = chartZoomLevel > 0) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = onZoomResetClick, enabled = chartZoomLevel > 0 || chartPanOffset > 0) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Сбросить zoom")
                    }
                    IconButton(onClick = onZoomInClick, enabled = chartZoomLevel < 3 && candles.size > 7) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in")
                    }
                }
            }

            if (viewport == null && isLoading) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = "Загружаем дневные свечи для графика...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            viewport?.let { chart ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeadlineMetric(
                        title = "Последнее закрытие",
                        value = chart.latestClose.asChartPrice(),
                        modifier = Modifier.weight(1f),
                    )
                    HeadlineMetric(
                        title = "Тренд",
                        value = chart.changePercent.asPercent(),
                        valueColor = changeColor(chart.changePercent),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (isLoading) {
                    Text(
                        text = "Обновляем график, текущие точки уже доступны ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                CandlestickPriceChart(
                    viewport = chart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = chart.firstLabel.formatChartDateLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Показано ${chart.visiblePoints} из ${chart.totalPoints}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = chart.lastLabel.formatChartDateLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Мин: ${chart.minPrice.asChartPrice()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Макс: ${chart.maxPrice.asChartPrice()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                InlineMessageCard(
                    message = errorMessage,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            if (viewport == null && !isLoading && errorMessage.isNullOrBlank()) {
                Text(
                    text = "MOEX не вернул свечи для выбранного периода.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CandlestickPriceChart(
    viewport: PriceChartViewport,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bullishCandleColor = MaterialTheme.colorScheme.primary
    val bearishCandleColor = MaterialTheme.colorScheme.error

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .height(200.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                viewport.priceLevels.forEach { level ->
                    Text(
                        text = level.asChartPrice(),
                        style = MaterialTheme.typography.labelSmall,
                        color = axisTextColor,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val points = viewport.points
                    if (points.isEmpty()) return@Canvas

                    val horizontalPadding = size.width * 0.02f
                    val verticalPadding = size.height * 0.08f
                    val chartWidth = (size.width - horizontalPadding * 2).coerceAtLeast(1f)
                    val chartHeight = (size.height - verticalPadding * 2).coerceAtLeast(1f)
                    val slotWidth = chartWidth / points.size.coerceAtLeast(1)
                    val candleBodyWidth = (slotWidth * 0.55f).coerceAtLeast(4.dp.toPx())
                    val range = (viewport.maxPrice - viewport.minPrice).takeIf { it > 0.0 } ?: 1.0

                    viewport.priceLevels.forEach { level ->
                        val y = priceToY(level, viewport.minPrice, range, chartHeight, verticalPadding, size.height)
                        drawLine(
                            color = gridColor,
                            start = Offset(horizontalPadding, y),
                            end = Offset(size.width - horizontalPadding, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    viewport.xAxisTicks.forEach { tick ->
                        val x = horizontalPadding + slotWidth * tick.visibleIndex + slotWidth / 2f
                        drawLine(
                            color = gridColor,
                            start = Offset(x, verticalPadding),
                            end = Offset(x, size.height - verticalPadding),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    points.forEachIndexed { index, point ->
                        val centerX = horizontalPadding + slotWidth * index + slotWidth / 2f
                        val highY = priceToY(point.high, viewport.minPrice, range, chartHeight, verticalPadding, size.height)
                        val lowY = priceToY(point.low, viewport.minPrice, range, chartHeight, verticalPadding, size.height)
                        val openY = priceToY(point.open, viewport.minPrice, range, chartHeight, verticalPadding, size.height)
                        val closeY = priceToY(point.close, viewport.minPrice, range, chartHeight, verticalPadding, size.height)
                        val candleColor = if (point.close >= point.open) {
                            bullishCandleColor
                        } else {
                            bearishCandleColor
                        }

                        drawLine(
                            color = candleColor,
                            start = Offset(centerX, highY),
                            end = Offset(centerX, lowY),
                            strokeWidth = 1.5.dp.toPx(),
                        )

                        val bodyTop = minOf(openY, closeY)
                        val bodyBottom = maxOf(openY, closeY)
                        val bodyHeight = (bodyBottom - bodyTop).coerceAtLeast(2.dp.toPx())

                        drawRect(
                            color = candleColor,
                            topLeft = Offset(centerX - candleBodyWidth / 2f, bodyTop),
                            size = androidx.compose.ui.geometry.Size(candleBodyWidth, bodyHeight),
                            style = Fill,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    viewport.xAxisTicks.forEach { tick ->
                        Text(
                            text = tick.label.formatChartDateLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = axisTextColor,
                        )
                    }
                }
            }
        }
    }
}

private fun priceToY(
    price: Double,
    minPrice: Double,
    range: Double,
    chartHeight: Float,
    verticalPadding: Float,
    canvasHeight: Float,
): Float {
    val ratio = ((price - minPrice) / range).toFloat()
    return canvasHeight - verticalPadding - ratio * chartHeight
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
    if(BuildConfig.GIGACHAT_AUTH_KEY.isNullOrBlank()) return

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

private fun Double?.asChartPrice(): String = this?.let {
    String.format(Locale.US, "%.2f", it)
} ?: "—"

private fun Long?.asWholeNumber(): String = this?.let {
    String.format(Locale.US, "%,d", it)
} ?: "—"

private fun Long.asDateTime(): String = convertMillisToDateString(this)

private fun Long?.asDateTime(): String = this?.let(::convertMillisToDateString) ?: "—"

private fun String?.orDash(): String = this?.takeIf { it.isNotBlank() } ?: "—"

private fun String?.formatChartDateLabel(): String {
    val rawValue = this?.take(10).orEmpty()
    if (rawValue.isBlank()) return "—"

    return try {
        LocalDate.parse(rawValue).format(DateTimeFormatter.ofPattern("dd.MM"))
    } catch (_: DateTimeParseException) {
        rawValue
    }
}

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
            priceChart = listOf(
                PriceCandle(320.10, 321.84, 323.10, 319.80, 0.0, 1_250_000, "2026-06-20 00:00:00", "2026-06-20 23:59:59"),
                PriceCandle(321.84, 319.30, 322.20, 318.70, 0.0, 1_180_000, "2026-06-23 00:00:00", "2026-06-23 23:59:59"),
                PriceCandle(319.30, 323.45, 324.20, 318.90, 0.0, 1_340_000, "2026-06-24 00:00:00", "2026-06-24 23:59:59"),
                PriceCandle(323.45, 322.50, 324.00, 321.60, 0.0, 1_090_000, "2026-06-25 00:00:00", "2026-06-25 23:59:59"),
                PriceCandle(322.50, 325.10, 326.20, 322.00, 0.0, 1_420_000, "2026-06-26 00:00:00", "2026-06-26 23:59:59"),
            ),
            aiAnalysisResult = AiAnalysisResult(
                text = "Бумага демонстрирует умеренный рост на повышенном интересе участников рынка. Для уверенного вывода стоит дополнительно проверить новостной фон и секторную динамику.",
                createdAt = System.currentTimeMillis(),
            ),
        ),
        onRetryClick = {},
        onRefreshClick = {},
        onAnalyzeWithAiClick = {},
        onChartPeriodSelected = {},
        onChartZoomInClick = {},
        onChartZoomOutClick = {},
        onChartZoomResetClick = {},
        onChartPanLeftClick = {},
        onChartPanRightClick = {},
    )
}