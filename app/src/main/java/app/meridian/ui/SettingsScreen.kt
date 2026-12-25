package app.meridian.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.meridian.UiState
import app.meridian.ThemeMode

@Composable
fun SettingsScreen(
    state: UiState,
    onThemeMode: (ThemeMode) -> Unit,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)
        Text("Theme", style = MaterialTheme.typography.titleMedium)
        ThemeMode.values().forEach { mode ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = state.themeMode == mode, onClick = { onThemeMode(mode) })
                Text(mode.name, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Button(
            onClick = onCheckForUpdates,
            enabled = !state.updateChecking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (state.updateChecking) "Checking for updates" else "Check for updates",
                style = MaterialTheme.typography.labelLarge
            )
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back", style = MaterialTheme.typography.labelLarge)
        }
    }
}
