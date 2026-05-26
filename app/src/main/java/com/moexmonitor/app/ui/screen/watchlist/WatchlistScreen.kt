package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun WatchlistScreen(
    onClickAddIsin: () -> Unit = {}
) {
    Button(onClick = { onClickAddIsin() }) {Text(text = "Add new ISIN") }


}