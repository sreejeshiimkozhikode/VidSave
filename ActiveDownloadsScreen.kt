package com.vidsave.downloader.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vidsave.downloader.data.local.DownloadEntity
import com.vidsave.downloader.domain.DownloadStatus
import com.vidsave.downloader.ui.Formatters
import com.vidsave.downloader.ui.components.GlassBadge
import com.vidsave.downloader.ui.components.GlassCard
import com.vidsave.downloader.ui.theme.LocalGlassPalette

@Composable
fun ActiveDownloadsScreen(
    downloads: List<DownloadEntity>,
    onPause: (DownloadEntity) -> Unit,
    onResumeOrRetry: (DownloadEntity) -> Unit,
    onCancel: (DownloadEntity) -> Unit,
    onClearFailed: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val hasFailed = downloads.any { it.statusEnum() == DownloadStatus.FAILED }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Active Downloads",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "${downloads.size} task(s) in queue",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (hasFailed) {
                TextButton(onClick = onClearFailed) {
                    Text("Clear Failed", color = palette.textSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (downloads.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                GlassCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No active downloads",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Paste an authorized video URL on Home to begin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 104.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    val status = item.statusEnum()
                    GlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        GlassBadge(text = item.resolutionLabel)
                                        GlassBadge(text = item.formatEnum().extension.uppercase())
                                        GlassBadge(
                                            text = status.name.replace('_', ' '),
                                            accentColor = when (status) {
                                                DownloadStatus.FAILED -> palette.error
                                                DownloadStatus.PAUSED -> palette.warning
                                                else -> null
                                            }
                                        )
                                    }
                                }

                                Row {
                                    when (status) {
                                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                            IconButton(onClick = { onPause(item) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Pause,
                                                    contentDescription = "Pause",
                                                    tint = palette.textPrimary
                                                )
                                            }
                                        }
                                        DownloadStatus.PAUSED -> {
                                            IconButton(onClick = { onResumeOrRetry(item) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Resume",
                                                    tint = palette.textPrimary
                                                )
                                            }
                                        }
                                        DownloadStatus.FAILED -> {
                                            IconButton(onClick = { onResumeOrRetry(item) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = "Retry",
                                                    tint = palette.textPrimary
                                                )
                                            }
                                        }
                                        else -> Unit
                                    }
                                    IconButton(onClick = { onCancel(item) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cancel,
                                            contentDescription = "Cancel",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (status == DownloadStatus.FAILED) palette.error else palette.accent,
                                trackColor = palette.divider
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${Formatters.formatBytes(item.downloadedBytes)} / ${Formatters.formatBytes(item.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = "${item.progress}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }

                            if (!item.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = item.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
