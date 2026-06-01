package com.moexmonitor.app.ui.screen.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.size

@Composable
fun AddSecurityScreenContent(
    innerPadding: PaddingValues,
    uiState: AddScreenUiSate,
    onIsinChange: (String) -> Unit,
    onSaveClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AddSecurityHeader()
            AddSecurityFormCard(
                uiState = uiState,
                onIsinChange = onIsinChange,
                onSaveClick = onSaveClick
            )
        }
    }
}

@Composable
private fun AddSecurityHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Add security",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Enter an ISIN to add a stock or bond from MOEX to your watchlist.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AddSecurityFormCard(
    uiState: AddScreenUiSate,
    onIsinChange: (String) -> Unit,
    onSaveClick: () -> Unit,
) {
    val isSaveEnabled = uiState.enteredIsin.isNotBlank() && !uiState.isSaving

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Security details",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = uiState.enteredIsin,
                onValueChange = onIsinChange,
                label = { Text("ISIN") },
                placeholder = { Text("RU000A108EH4") },
                singleLine = true,
                isError = uiState.errorMessage != null,
                supportingText = {
                    val supportingMessage = uiState.errorMessage ?: "Example: RU000A108EH4"
                    Text(text = supportingMessage)
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (isSaveEnabled) {
                            onSaveClick()
                        }
                    }
                )
            )

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                enabled = isSaveEnabled,
                onClick = onSaveClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surface,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                }

                Text(text = if (uiState.isSaving) "Saving..." else "Save ISIN")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddSecurityScreenContentPreview() {
    AddSecurityScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = AddScreenUiSate(
            enteredIsin = "RU000A108EH4",
            errorMessage = null,
            isSaving = false
        ),
        onIsinChange = {},
        onSaveClick = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun AddSecurityScreenContentErrorPreview() {
    AddSecurityScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = AddScreenUiSate(
            enteredIsin = "",
            errorMessage = "Enter ISIN before saving",
            isSaving = false
        ),
        onIsinChange = {},
        onSaveClick = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun AddSecurityScreenContentSavingPreview() {
    AddSecurityScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = AddScreenUiSate(
            enteredIsin = "RU000A108EH4",
            errorMessage = null,
            isSaving = true
        ),
        onIsinChange = {},
        onSaveClick = {}
    )
}


