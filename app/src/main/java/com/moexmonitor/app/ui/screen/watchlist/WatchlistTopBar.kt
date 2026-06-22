package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistTopBar(
    smartRefreshSessionStatus: SmartRefreshSessionStatus? = null,
    onFilterClick: () -> Unit,
    onAddNewMenuClick: (() -> Unit)? = null,
    onRefreshMenuClick: (() -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }


    TopAppBar(
        title = {
            Text(
                text = "Список наблюдения",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        actions = {
            OutlinedButton(
                onClick = onFilterClick,
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = "Открыть фильтры",
                )
            }

            Box {
                OutlinedButton(
                    onClick = { menuExpanded = true  },
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Открыть меню",
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Добавить ISIN") },
                        onClick = {
                            menuExpanded = false
                            onAddNewMenuClick?.invoke()
                        }
                    )
                    DropdownMenuItem(
                        enabled = if(smartRefreshSessionStatus is SmartRefreshSessionStatus.Started || smartRefreshSessionStatus is SmartRefreshSessionStatus.InProgress) false else true ,
                        text = { Text("Обновить") },
                        onClick = {
                            menuExpanded = false
                            onRefreshMenuClick?.invoke()
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

