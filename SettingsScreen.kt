package com.vidsave.downloader.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vidsave.downloader.data.local.UserSettings
import com.vidsave.downloader.data.storage.MediaStoreSaver
import com.vidsave.downloader.domain.AppThemeMode
import com.vidsave.downloader.domain.MediaFormat
import com.vidsave.downloader.ui.Formatters
import com.vidsave.downloader.ui.components.GlassCard
import com.vidsave.downloader.ui.components.GlassChip
import com.vidsave.downloader.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onThemeChange: (AppThemeMode) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onMaxConcurrentChange: (Int) -> Unit,
    onAudioFormatChange: (MediaFormat) -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val availableBytes = remember { MediaStoreSaver.getAvailableStorageBytes(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )

        // Appearance
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        GlassChip(
                            label = mode.label,
                            selected = settings.themeMode == mode,
                            onClick = { onThemeChange(mode) }
                        )
                    }
                }
            }
        }

        // Download Behavior
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wi-Fi only",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Pause mobile data usage for large video files",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.wifiOnly,
                        onCheckedChange = onWifiOnlyChange
                    )
                }

                HorizontalDivider(color = palette.divider)

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Simultaneous downloads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${settings.maxConcurrentDownloads}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }
                    Slider(
                        value = settings.maxConcurrentDownloads.toFloat(),
                        onValueChange = { onMaxConcurrentChange(it.roundToInt()) },
                        valueRange = 1f..4f,
                        steps = 2
                    )
                }

                HorizontalDivider(color = palette.divider)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Audio extraction format",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassChip(
                            label = "M4A (Native AAC)",
                            selected = settings.preferredAudioFormat == MediaFormat.M4A,
                            onClick = { onAudioFormatChange(MediaFormat.M4A) }
                        )
                    }
                }
            }
        }

        // Storage & Gallery
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Storage & Gallery",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Videos: Movies/VidSave (visible in Phone Gallery)",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Audio: Music/VidSave",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Available device storage: ${Formatters.formatBytes(availableBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }
        }

        // Privacy & Transparency
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Privacy & Open Source",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "VidSave is 100% free with zero advertisements, zero subscriptions, zero analytics, and zero login prompts. All download history is stored strictly locally on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(92.dp))
    }
}
