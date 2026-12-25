package app.meridian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.meridian.BuildConfig
import app.meridian.UiState
import app.meridian.ui.components.MeridianGlyph
import app.meridian.ui.components.MeridianGlyphKind
import app.meridian.ui.glass.GlassButton
import app.meridian.ui.glass.GlassCard
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType

@Composable
fun SettingsScreen(
    state: UiState,
    onVoiceMuted: (Boolean) -> Unit,
    onBlobEnabled: (Boolean) -> Unit,
    onSaveName: (String) -> Unit,
    onPreviewBlob: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    val c = LocalMeridianColors.current
    var nameInput by remember(state.userName) { mutableStateOf(state.userName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(
            start = Dimens.screenPadding,
            end = Dimens.screenPadding,
            top = 12.dp,
            bottom = Dimens.navBarHeight + 36.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MeridianType.title, color = c.text1)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Voice greeting, backups, and app updates.",
                    style = MeridianType.secondary,
                    color = c.text2
                )
            }
        }

        // Voice assistant settings
        item {
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MeridianGlyph(MeridianGlyphKind.WAVE, tint = c.accentBright, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Voice greeting", style = MeridianType.section, color = c.text1)
                }
                Spacer(Modifier.height(14.dp))

                SettingToggleRow(
                    title = "Mute voice",
                    subtitle = "Keep the animated blob and subtitles without speaking aloud.",
                    checked = state.voiceMuted,
                    onCheckedChange = onVoiceMuted
                )
                Spacer(Modifier.height(14.dp))
                SettingToggleRow(
                    title = "Startup voice blob",
                    subtitle = "Show the fluid greeting screen on a fresh launch.",
                    checked = state.blobEnabled,
                    onCheckedChange = onBlobEnabled
                )
                Spacer(Modifier.height(16.dp))
                Text("How should Meridian address you?", style = MeridianType.label, color = c.text2)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(32) },
                        singleLine = true,
                        textStyle = MeridianType.body.copy(color = c.text1),
                        cursorBrush = SolidColor(c.accentBright),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(Dimens.pill))
                                    .background(Color(0x66060C18))
                                    .border(1.dp, c.glassRimStart, RoundedCornerShape(Dimens.pill))
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                if (nameInput.isEmpty()) {
                                    Text("Boss", style = MeridianType.body, color = c.text3)
                                }
                                inner()
                            }
                        }
                    )
                    GlassButton(
                        label = "Save",
                        prominent = nameInput.trim() != state.userName,
                        onClick = { onSaveName(nameInput) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                GlassButton(
                    label = "Preview greeting",
                    onClick = onPreviewBlob,
                    modifier = Modifier.fillMaxWidth(),
                    leading = { MeridianGlyph(MeridianGlyphKind.WAVE, tint = c.accentBright, size = 16.dp) }
                )
            }
        }

        // Backup export & import
        item {
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Text("Backup", style = MeridianType.section, color = c.text1)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${state.events.size} ${if (state.events.size == 1) "event" else "events"} saved on this device. Export as JSON or merge a backup file.",
                    style = MeridianType.secondary,
                    color = c.text2
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassButton(
                        label = "Export",
                        onClick = onExport,
                        modifier = Modifier.weight(1f),
                        leading = { MeridianGlyph(MeridianGlyphKind.UPLOAD, tint = c.text1, size = 16.dp) }
                    )
                    GlassButton(
                        label = "Import",
                        onClick = onImport,
                        modifier = Modifier.weight(1f),
                        leading = { MeridianGlyph(MeridianGlyphKind.DOWNLOAD, tint = c.text1, size = 16.dp) }
                    )
                }
            }
        }

        // Updates
        item {
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Updates", style = MeridianType.section, color = c.text1)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Meridian ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                            style = MeridianType.secondary,
                            color = c.text2
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                state.updateAvailable?.let { update ->
                    Text(
                        text = "Version ${update.versionName} is ready to install.",
                        style = MeridianType.emphasis,
                        color = c.ok
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        label = if (state.updateDownloading) "Downloading ${update.versionName}..." else "Install ${update.versionName}",
                        onClick = onInstallUpdate,
                        enabled = !state.updateDownloading,
                        prominent = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                }
                GlassButton(
                    label = if (state.updateChecking) "Checking..." else "Check for updates",
                    onClick = onCheckForUpdates,
                    enabled = !state.updateChecking,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // About & privacy
        item {
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Text("Private by design", style = MeridianType.section, color = c.text1)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "No accounts, no cloud sync, no analytics. Events, reminders, and settings stay strictly on your device.",
                    style = MeridianType.secondary,
                    color = c.text2
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = LocalMeridianColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MeridianType.emphasis, color = c.text1)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MeridianType.caption, color = c.text2)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = c.accent,
                checkedBorderColor = c.accentBright,
                uncheckedThumbColor = c.text2,
                uncheckedTrackColor = Color(0xFF1A253B),
                uncheckedBorderColor = c.glassRimStart
            )
        )
    }
}
