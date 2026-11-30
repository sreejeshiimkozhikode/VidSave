package com.vidsave.downloader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vidsave.downloader.domain.AppThemeMode
import com.vidsave.downloader.ui.MainViewModel
import com.vidsave.downloader.ui.components.GlassBackgroundCanvas
import com.vidsave.downloader.ui.components.GlassCard
import com.vidsave.downloader.ui.screens.ActiveDownloadsScreen
import com.vidsave.downloader.ui.screens.HomeScreen
import com.vidsave.downloader.ui.screens.LibraryScreen
import com.vidsave.downloader.ui.screens.PlayerScreen
import com.vidsave.downloader.ui.screens.SettingsScreen
import com.vidsave.downloader.ui.theme.LocalGlassPalette
import com.vidsave.downloader.ui.theme.VidSaveTheme

private enum class NavDestination(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    ACTIVE("active", "Downloads", Icons.Rounded.Download),
    LIBRARY("library", "Library", Icons.Rounded.VideoLibrary),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as VidSaveApplication
        MainViewModel.Factory(app.downloadRepository, app.settingsRepository, app.mediaResolver)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Granted or denied gracefully; downloads still function */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleShareIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val homeState by viewModel.homeState.collectAsStateWithLifecycle()
            val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
            val libraryDownloads by viewModel.libraryDownloads.collectAsStateWithLifecycle()
            val librarySearch by viewModel.librarySearch.collectAsStateWithLifecycle()
            val librarySort by viewModel.librarySort.collectAsStateWithLifecycle()
            val playingEntity by viewModel.playingEntity.collectAsStateWithLifecycle()

            VidSaveTheme(themeMode = settings.themeMode) {
                VidSaveAppRoot(
                    viewModel = viewModel,
                    themeMode = settings.themeMode,
                    homeState = homeState,
                    activeCount = activeDownloads.size,
                    activeDownloads = activeDownloads,
                    libraryDownloads = libraryDownloads,
                    librarySearch = librarySearch,
                    librarySort = librarySort,
                    playingEntity = playingEntity,
                    settings = settings
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            viewModel.onSharedTextReceived(sharedText)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun VidSaveAppRoot(
    viewModel: MainViewModel,
    themeMode: AppThemeMode,
    homeState: com.vidsave.downloader.ui.HomeUiState,
    activeCount: Int,
    activeDownloads: List<com.vidsave.downloader.data.local.DownloadEntity>,
    libraryDownloads: List<com.vidsave.downloader.data.local.DownloadEntity>,
    librarySearch: String,
    librarySort: com.vidsave.downloader.domain.LibrarySortOrder,
    playingEntity: com.vidsave.downloader.data.local.DownloadEntity?,
    settings: com.vidsave.downloader.data.local.UserSettings
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: NavDestination.HOME.route
    val palette = LocalGlassPalette.current

    GlassBackgroundCanvas {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            NavHost(
                navController = navController,
                startDestination = NavDestination.HOME.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(NavDestination.HOME.route) {
                    HomeScreen(
                        state = homeState,
                        themeMode = themeMode,
                        onToggleTheme = {
                            val next = if (palette.isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                            viewModel.setThemeMode(next)
                        },
                        onUrlChange = viewModel::onUrlChanged,
                        onClearUrl = viewModel::clearUrl,
                        onAnalyze = viewModel::analyzeCurrentUrl,
                        onSelectStream = viewModel::selectStream,
                        onStartDownload = viewModel::startSelectedDownload,
                        onOpenActiveDownloads = {
                            navController.navigate(NavDestination.ACTIVE.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(NavDestination.ACTIVE.route) {
                    ActiveDownloadsScreen(
                        downloads = activeDownloads,
                        onPause = viewModel::pauseDownload,
                        onResumeOrRetry = viewModel::resumeOrRetryDownload,
                        onCancel = viewModel::cancelDownload,
                        onClearFailed = viewModel::clearFailedDownloads
                    )
                }

                composable(NavDestination.LIBRARY.route) {
                    LibraryScreen(
                        items = libraryDownloads,
                        searchQuery = librarySearch,
                        sortOrder = librarySort,
                        onSearchChange = viewModel::updateLibrarySearch,
                        onSortChange = viewModel::updateLibrarySort,
                        onPlay = viewModel::openPlayer,
                        onRename = viewModel::renameCompleted,
                        onDelete = viewModel::deleteCompleted
                    )
                }

                composable(NavDestination.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        onThemeChange = viewModel::setThemeMode,
                        onWifiOnlyChange = viewModel::setWifiOnly,
                        onMaxConcurrentChange = viewModel::setMaxConcurrent,
                        onAudioFormatChange = viewModel::setPreferredAudio
                    )
                }
            }

            // Floating Frosted Glass Bottom Navigation Bar
            GlassCard(
                elevated = true,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val tint = if (selected) palette.textPrimary else palette.textMuted

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            IconButton(
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(NavDestination.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                if (dest == NavDestination.ACTIVE && activeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = palette.accent, contentColor = palette.accentOn) {
                                                Text(activeCount.toString())
                                            }
                                        }
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.label, tint = tint)
                                    }
                                } else {
                                    Icon(dest.icon, contentDescription = dest.label, tint = tint)
                                }
                            }
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint
                            )
                        }
                    }
                }
            }

            // Integrated Offline Media3 Player Overlay
            AnimatedVisibility(
                visible = playingEntity != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                playingEntity?.let { entity ->
                    PlayerScreen(
                        entity = entity,
                        onClose = viewModel::closePlayer
                    )
                }
            }
        }
    }
}
