package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WatchlistToolbar(
    state: WatchlistToolbarUiState,
    onFilterSelected: ((WatchlistSelectFilter) -> Unit),
    ) {
    val chipScrollState = rememberScrollState()
    val segmentScrollState = rememberScrollState()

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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = "",
                onValueChange = { },
                label = { Text("Name or ISIN", fontSize = 11.sp) },
                placeholder = { Text("RU000A108EH4", fontSize = 11.sp) },
                singleLine = true,
                isError = false,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { },
                ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(chipScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    label = "All",
                    selected = if(state.selectedFilter == WatchlistSelectFilter.ALL) true else false,
                    onClick = {onFilterSelected(WatchlistSelectFilter.ALL)})
                FilterChip(
                    label = "Shares",
                    selected = if(state.selectedFilter == WatchlistSelectFilter.SHARES) true else false,
                    onClick = {onFilterSelected(WatchlistSelectFilter.SHARES)})
                FilterChip(
                    label = "Bonds",
                    selected = if(state.selectedFilter == WatchlistSelectFilter.BONDS) true else false,
                    onClick = {onFilterSelected(WatchlistSelectFilter.BONDS)})
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(segmentScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SegmentButton(label = "Sort: Name", selected = true)
                SegmentButton(label = "Sort: Change", selected = false)
                SegmentButton(label = "Group: Type", selected = true)
                SegmentButton(label = "Detailed", selected = false)
                SegmentButton(label = "Compact", selected = true)
            }
        }
    }
}





@Preview
@Composable
fun PreviewToolbar() {
    WatchlistToolbar(state = WatchlistToolbarUiState(WatchlistSelectFilter.ALL),
        onFilterSelected = {})
}