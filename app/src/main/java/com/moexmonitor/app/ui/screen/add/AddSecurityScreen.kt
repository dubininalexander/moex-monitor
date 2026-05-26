package com.moexmonitor.app.ui.screen.add

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable


@Composable
fun AddSecurityScreen(onClickSaveIsin: () -> Unit = {}) {
    Button(onClick = { onClickSaveIsin() }) {Text(text = "Save new ISIN") }


}