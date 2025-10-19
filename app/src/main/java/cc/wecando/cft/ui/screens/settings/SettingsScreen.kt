package cc.wecando.cft.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import cc.wecando.cft.ui.components.SettingsGroup
import cc.wecando.cft.ui.components.SettingsItem
import cc.wecando.cft.viewmodel.SettingsViewModel
import cc.wecando.cft.viewmodel.SettingsViewModelFactory

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel
) {
    val theme by viewModel.theme.collectAsState()
    val defaultMaxLatency by viewModel.defaultMaxLatency.collectAsState()
    val defaultTakeCount by viewModel.defaultTakeCount.collectAsState()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLatencyDialog by remember { mutableStateOf(false) }
    var showTakeCountDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = theme,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { viewModel.updateTheme(it) }
        )
    }

    if (showLatencyDialog) {
        NumberEditDialog(
            title = "Set Default Max Latency",
            initialValue = defaultMaxLatency.toString(),
            onDismiss = { showLatencyDialog = false },
            onConfirm = { newValue ->
                newValue.toIntOrNull()?.let { viewModel.updateDefaultMaxLatency(it) }
            }
        )
    }

    if (showTakeCountDialog) {
        NumberEditDialog(
            title = "Set Default Take Count",
            initialValue = defaultTakeCount.toString(),
            onDismiss = { showTakeCountDialog = false },
            onConfirm = { newValue ->
                newValue.toIntOrNull()?.let { viewModel.updateDefaultTakeCount(it) }
            }
        )
    }

    LazyColumn {
        item {
            SettingsGroup(title = "General") {
                SettingsItem(
                    title = "Theme",
                    subtitle = theme,
                    onClick = { showThemeDialog = true }
                )
            }
        }
        item {
            SettingsGroup(title = "Default Test Values") {
                SettingsItem(
                    title = "Default Max Latency (ms)",
                    subtitle = defaultMaxLatency.toString(),
                    onClick = { showLatencyDialog = true }
                )
                SettingsItem(
                    title = "Default Take Count",
                    subtitle = defaultTakeCount.toString(),
                    onClick = { showTakeCountDialog = true }
                )
            }
        }
    }
}

@Composable
private fun ThemeSelectionDialog(
    currentTheme: String,
    onDismiss: () -> Unit,
    onThemeSelected: (String) -> Unit
) {
    val themes = listOf("SYSTEM", "LIGHT", "DARK")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Theme") },
        text = {
            Column {
                themes.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (theme == currentTheme),
                                onClick = { onThemeSelected(theme); onDismiss() }
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (theme == currentTheme),
                            onClick = null // Recommended for accessibility with selectable parent
                        )
                        Text(
                            text = theme,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun NumberEditDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(text)
                    onDismiss()
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
