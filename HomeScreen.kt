package com.vidsave.downloader.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vidsave.downloader.domain.AppError
import com.vidsave.downloader.domain.AppThemeMode
import com.vidsave.downloader.ui.Formatters
import com.vidsave.downloader.ui.HomeUiState
import com.vidsave.downloader.ui.components.GlassBadge
import com.vidsave.downloader.ui.components.GlassCard
import com.vidsave.downloader.ui.components.GlassChip
import com.vidsave.downloader.ui.theme.LocalGlassPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    themeMode: AppThemeMode,
    onToggleTheme: () -> Unit,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onAnalyze: () -> Unit,
    onSelectStream: (String) -> Unit,
    onStartDownload: () -> Unit,
    onOpenActiveDownloads: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimalist Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "VidSave",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Universal Video Downloader",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            GlassCard(
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(0.dp)
            ) {
                IconButton(onClick = onToggleTheme) {
                    Icon(
                        imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle Theme",
                        tint = palette.textPrimary
                    )
                }
            }
        }

        // Large Glass URL Input Card (inspired by reference image 1 search bar + image 2 glass panel)
        GlassCard(elevated = true) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Paste authorized video link",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    state.detectedPlatform?.let { platform ->
                        GlassBadge(text = platform.badge)
                    }
                }

                // Minimalist input box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.canvasBackground.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.urlInput.isEmpty()) {
                            Text(
                                text = "https://example.com/video.mp4",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted
                            )
                        }
                        BasicTextField(
                            value = state.urlInput,
                            onValueChange = onUrlChange,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                            singleLine = true,
                            cursorBrush = SolidColor(palette.textPrimary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onAnalyze() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.urlInput.isNotEmpty()) {
                        IconButton(
                            onClick = onClearUrl,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear URL",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Paste Link + Analyze buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = clipboard.getText()?.text
                            if (!text.isNullOrBlank()) {
                                onUrlChange(text.trim())
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Paste Link", color = palette.textPrimary)
                    }

                    Button(
                        onClick = onAnalyze,
                        enabled = !state.isResolving && state.urlInput.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.accentOn
                        ),
                        modifier = Modifier.weight(1.25f),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        if (state.isResolving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.accentOn
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (state.isResolving) "Checking…" else "Fetch Video")
                    }
                }
            }
        }

        // Success Banner when enqueued
        AnimatedVisibility(visible = state.statusBanner != null, enter = fadeIn(), exit = fadeOut()) {
            state.statusBanner?.let { banner ->
                GlassCard(onClick = onOpenActiveDownloads) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.success
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Tap to view Active Downloads",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Error or Platform Restriction Card
        AnimatedVisibility(visible = state.error != null, enter = fadeIn(), exit = fadeOut()) {
            state.error?.let { err ->
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (err is AppError.RestrictedDownload) palette.warning else palette.error
                            )
                            Text(
                                text = err.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }

                        if (err is AppError.RestrictedDownload && (!err.previewTitle.isNullOrBlank() || !err.previewThumbnail.isNullOrBlank())) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!err.previewThumbnail.isNullOrBlank()) {
                                    AsyncImage(
                                        model = err.previewThumbnail,
                                        contentDescription = "Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Column {
                                    GlassBadge(text = err.platform.badge, accentColor = palette.warning)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    err.previewTitle?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = err.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Resolved Video Preview + Real Quality Selector
        AnimatedVisibility(visible = state.resolvedMedia != null, enter = fadeIn(), exit = fadeOut()) {
            state.resolvedMedia?.let { media ->
                val selectedOption = media.streams.firstOrNull { it.id == state.selectedStreamId }
                    ?: media.streams.firstOrNull()

                GlassCard(elevated = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.canvasBackground.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!media.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = media.thumbnailUrl,
                                        contentDescription = media.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GlassBadge(text = media.platform.badge)
                                    if (media.durationMs > 0L) {
                                        GlassBadge(text = Formatters.formatDuration(media.durationMs))
                                    }
                                }
                                Text(
                                    text = media.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = "Available formats (native streams only)",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            media.streams.forEach { option ->
                                GlassChip(
                                    label = option.resolutionLabel,
                                    trailingText = Formatters.formatBytes(option.estimatedSizeBytes),
                                    selected = option.id == selectedOption?.id,
                                    onClick = { onSelectStream(option.id) }
                                )
                            }
                        }

                        Button(
                            onClick = onStartDownload,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.accentOn
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val sizeLabel = selectedOption?.let { Formatters.formatBytes(it.estimatedSizeBytes) } ?: ""
                            Text("Download ${selectedOption?.format?.extension?.uppercase() ?: ""} • $sizeLabel")
                        }
                    }
                }
            }
        }

        // Minimalist Supported Sources & Local-First Info Card
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Authorized Local Processing",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "Supports direct MP4 links, open HTML5 public video pages, and local on-device M4A audio extraction. Respects DRM and platform download controls with zero ads, zero login, and zero tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassBadge(text = "MP4")
                    GlassBadge(text = "M4A")
                    GlassBadge(text = "360p – 4K")
                    GlassBadge(text = "LOCAL ONLY")
                    GlassBadge(text = "NO ADS")
                }
            }
        }

        Spacer(modifier = Modifier.height(92.dp))
    }
}
