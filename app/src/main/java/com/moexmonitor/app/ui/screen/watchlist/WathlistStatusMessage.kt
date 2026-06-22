package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus

@Composable
fun WatchlistStatusMessage(smartRefreshSessionState: SmartRefreshSessionState) {
    if (smartRefreshSessionState.smartRefreshStatusMessage != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Умное обновление",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Text(
                        text = smartRefreshSessionState.smartRefreshStatusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    StaticProgressLabel(smartRefreshSessionState.smartRefreshSessionStatus)
                }
            }
        }
    }
}

@Composable
fun StaticProgressLabel(smartRefreshSessionStatus: SmartRefreshSessionStatus?) {
    when (smartRefreshSessionStatus) {
        is SmartRefreshSessionStatus.InProgress -> {
            val percentage =
                (smartRefreshSessionStatus.completedCount.toDouble() / smartRefreshSessionStatus.totalCount.toDouble() * 100.0).toInt()

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.large,
            ) {
                Text(
                    text = "$percentage%",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        else -> Unit
    }
}

@Preview
@Composable
fun PreviewStatusMessage() {
    WatchlistStatusMessage(
        SmartRefreshSessionState(
            SmartRefreshSessionStatus.InProgress(10, 3, 0, 3),
            "В процессе: 3 / 10",
        ),
    )
}