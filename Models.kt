package com.vidsave.downloader.domain

enum class Platform(val displayName: String, val badge: String) {
    YOUTUBE_SHORTS("YouTube Shorts", "YT SHORTS"),
    YOUTUBE("YouTube", "YOUTUBE"),
    INSTAGRAM_REELS("Instagram Reels", "IG REELS"),
    INSTAGRAM_POST("Instagram Video", "INSTAGRAM"),
    DIRECT_MEDIA("Direct MP4 / Media", "DIRECT"),
    PUBLIC_WEB("Public Video Source", "WEB"),
    UNSUPPORTED("Unsupported Source", "UNKNOWN")
}

enum class VideoResolution(val label: String, val badge: String, val heightPx: Int) {
    R_360P("360p", "360p", 360),
    R_480P("480p", "480p", 480),
    R_720P("720p HD", "720p", 720),
    R_1080P("1080p Full HD", "1080p", 1080),
    R_1440P("1440p QHD", "1440p", 1440),
    R_4K("4K Ultra HD", "4K", 2160);

    companion object {
        fun fromHeight(height: Int): VideoResolution? = when {
            height <= 0 -> null
            height <= 360 -> R_360P
            height <= 480 -> R_480P
            height <= 720 -> R_720P
            height <= 1080 -> R_1080P
            height <= 1440 -> R_1440P
            else -> R_4K
        }
    }
}

enum class MediaFormat(val label: String, val extension: String, val mimeType: String) {
    MP4("MP4 Video", "mp4", "video/mp4"),
    M4A("M4A Audio", "m4a", "audio/mp4"),
    MP3("MP3 Audio", "mp3", "audio/mpeg")
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    EXTRACTING_AUDIO,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class LibrarySortOrder(val label: String) {
    DATE_DESC("Date"),
    SIZE_DESC("Size"),
    PLATFORM("Platform"),
    DURATION_DESC("Duration")
}

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

data class MediaStreamOption(
    val id: String,
    val streamUrl: String,
    val resolution: VideoResolution?,
    val resolutionLabel: String,
    val format: MediaFormat,
    val estimatedSizeBytes: Long,
    val isAudioOnly: Boolean = false,
    val extractAudioLocally: Boolean = false
)

data class ResolvedMedia(
    val originalUrl: String,
    val platform: Platform,
    val title: String,
    val thumbnailUrl: String?,
    val durationMs: Long,
    val streams: List<MediaStreamOption>
)

sealed class AppError(val title: String, val message: String) {
    class InvalidUrl(detail: String = "Enter a valid HTTPS video URL.") :
        AppError("Invalid URL", detail)

    class UnsupportedPlatform(detail: String = "This link does not point to a supported public video source.") :
        AppError("Unsupported Platform", detail)

    class RestrictedDownload(
        val platform: Platform,
        val previewTitle: String? = null,
        val previewThumbnail: String? = null,
        detail: String
    ) : AppError("Download Not Permitted", detail)

    class UnavailableVideo(detail: String = "The video could not be found or is no longer publicly accessible (HTTP 404/410).") :
        AppError("Video Unavailable", detail)

    class ConnectivityError(detail: String = "Unable to reach the server. Check your internet connection and try again.") :
        AppError("Connection Problem", detail)

    class InsufficientStorage(detail: String = "Not enough free storage space on your device to save this file.") :
        AppError("Insufficient Storage", detail)

    class InterruptedDownload(detail: String = "The download was interrupted before completion. Tap Retry or Resume.") :
        AppError("Download Interrupted", detail)

    class UnsupportedFormat(detail: String = "The remote file is not an authorized MP4/audio media stream or was blocked for safety.") :
        AppError("Unsupported Format", detail)
}

sealed class ResolveResult {
    data class Success(val media: ResolvedMedia) : ResolveResult()
    data class Failure(val error: AppError) : ResolveResult()
}
