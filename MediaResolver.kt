package com.vidsave.downloader.data.network

import android.media.MediaMetadataRetriever
import com.vidsave.downloader.domain.AppError
import com.vidsave.downloader.domain.MediaFormat
import com.vidsave.downloader.domain.MediaStreamOption
import com.vidsave.downloader.domain.Platform
import com.vidsave.downloader.domain.ResolveResult
import com.vidsave.downloader.domain.ResolvedMedia
import com.vidsave.downloader.domain.UrlValidator
import com.vidsave.downloader.domain.VideoResolution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Resolves metadata and authorized downloadable streams locally on-device.
 * Respects DRM, authentication, and platform download restrictions without bypassing them.
 */
class MediaResolver(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {

    companion object {
        private const val USER_AGENT = "VidSave/1.0 (Android; Authorized Media Downloader)"
        private val ALLOWED_VIDEO_MIMES = setOf("video/mp4", "video/webm", "video/quicktime", "video/x-m4v")
        private val ALLOWED_AUDIO_MIMES = setOf("audio/mp4", "audio/mpeg", "audio/aac", "audio/x-m4a")
        private const val MAX_HTML_BYTES = 1_500_000L
    }

    suspend fun resolve(rawUrl: String): ResolveResult = withContext(Dispatchers.IO) {
        val uriResult = UrlValidator.validate(rawUrl)
        val uri = uriResult.getOrElse { err ->
            return@withContext ResolveResult.Failure(AppError.InvalidUrl(err.message ?: "Invalid URL."))
        }

        val platform = UrlValidator.detectPlatform(uri)
        return@withContext when (platform) {
            Platform.YOUTUBE, Platform.YOUTUBE_SHORTS -> resolveYouTubeCompliant(uri, platform)
            Platform.INSTAGRAM_REELS, Platform.INSTAGRAM_POST -> resolveInstagramCompliant(uri, platform)
            Platform.DIRECT_MEDIA -> resolveDirectMedia(uri.toString(), platform, explicitTitle = null, thumbnailUrl = null)
            Platform.PUBLIC_WEB -> resolvePublicWebPage(uri)
            Platform.UNSUPPORTED -> ResolveResult.Failure(AppError.UnsupportedPlatform())
        }
    }

    /**
     * Fetches public YouTube oEmbed metadata for preview and transparently informs the user
     * that direct stream downloading is restricted by YouTube Terms of Service / access controls.
     */
    private fun resolveYouTubeCompliant(uri: URI, platform: Platform): ResolveResult {
        var previewTitle: String? = null
        var previewThumbnail: String? = null

        try {
            val encoded = URLEncoder.encode(uri.toString(), "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    previewTitle = json.optString("title").takeIf { it.isNotBlank() }
                    previewThumbnail = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
                } else if (resp.code == 404 || resp.code == 400) {
                    return ResolveResult.Failure(AppError.UnavailableVideo())
                }
            }
        } catch (_: IOException) {
            return ResolveResult.Failure(AppError.ConnectivityError())
        } catch (_: Exception) {
            // Continue to restriction message even if oEmbed metadata is unavailable
        }

        return ResolveResult.Failure(
            AppError.RestrictedDownload(
                platform = platform,
                previewTitle = previewTitle,
                previewThumbnail = previewThumbnail,
                detail = "${platform.displayName} does not permit third-party direct stream downloads under its platform terms and access controls. VidSave does not bypass DRM, signatures, or download restrictions. To save videos offline, use a direct MP4 link or an authorized open-media source."
            )
        )
    }

    /**
     * Inspects public Instagram link availability without bypassing login/authentication
     * or platform download controls.
     */
    private fun resolveInstagramCompliant(uri: URI, platform: Platform): ResolveResult {
        return ResolveResult.Failure(
            AppError.RestrictedDownload(
                platform = platform,
                previewTitle = null,
                previewThumbnail = null,
                detail = "${platform.displayName} requires authentication and restricts direct third-party downloading. VidSave never asks for login credentials and does not bypass platform restrictions. Use an authorized direct MP4 URL or an openly downloadable public video link."
            )
        )
    }

    /**
     * Inspects a public web page for openly published HTML5 <video> or OpenGraph og:video MP4 URLs
     * (e.g., Wikimedia Commons, Internet Archive, self-hosted public videos).
     */
    private fun resolvePublicWebPage(uri: URI): ResolveResult {
        val request = Request.Builder()
            .url(uri.toString())
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    401, 403, 451 -> return ResolveResult.Failure(
                        AppError.RestrictedDownload(
                            platform = Platform.PUBLIC_WEB,
                            detail = "This source returned HTTP ${response.code} (access restricted). VidSave will not bypass authentication or download controls."
                        )
                    )
                    404, 410 -> return ResolveResult.Failure(AppError.UnavailableVideo())
                }
                if (!response.isSuccessful) {
                    return ResolveResult.Failure(
                        AppError.ConnectivityError("Server responded with HTTP ${response.code}.")
                    )
                }

                val contentType = response.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
                if (contentType in ALLOWED_VIDEO_MIMES || contentType in ALLOWED_AUDIO_MIMES) {
                    return resolveDirectMedia(uri.toString(), Platform.DIRECT_MEDIA, null, null)
                }

                if (!contentType.contains("html")) {
                    return ResolveResult.Failure(AppError.UnsupportedFormat())
                }

                val html = response.body?.source()?.let { source ->
                    source.request(MAX_HTML_BYTES)
                    source.buffer.clone().readUtf8(minOf(source.buffer.size, MAX_HTML_BYTES))
                }.orEmpty()

                val title = extractMetaContent(html, "og:title")
                    ?: Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(html)?.groupValues?.getOrNull(1)?.trim()
                val thumbnail = extractMetaContent(html, "og:image")
                val videoUrl = extractMetaContent(html, "og:video:secure_url")
                    ?: extractMetaContent(html, "og:video:url")
                    ?: extractMetaContent(html, "og:video")
                    ?: extractHtml5VideoSrc(html, uri)

                if (videoUrl.isNullOrBlank()) {
                    return ResolveResult.Failure(
                        AppError.UnsupportedPlatform(
                            "No openly downloadable MP4 video stream was found on this page. The site may use DRM or protected streaming."
                        )
                    )
                }

                resolveDirectMedia(videoUrl, Platform.PUBLIC_WEB, title, thumbnail)
            }
        } catch (_: IOException) {
            ResolveResult.Failure(AppError.ConnectivityError())
        }
    }

    /**
     * Resolves an authorized direct MP4/audio URL using HEAD (with Range fallback)
     * and native MediaMetadataRetriever to inspect real resolution and duration.
     */
    internal fun resolveDirectMedia(
        mediaUrl: String,
        platform: Platform,
        explicitTitle: String?,
        thumbnailUrl: String?
    ): ResolveResult {
        val validUri = UrlValidator.validate(mediaUrl).getOrElse {
            return ResolveResult.Failure(AppError.InvalidUrl(it.message ?: "Invalid media URL."))
        }

        val headReq = Request.Builder()
            .url(validUri.toString())
            .header("User-Agent", USER_AGENT)
            .head()
            .build()

        var contentType = ""
        var contentLength = -1L

        try {
            client.newCall(headReq).execute().use { resp ->
                when (resp.code) {
                    401, 403, 451 -> return ResolveResult.Failure(
                        AppError.RestrictedDownload(
                            platform = platform,
                            detail = "Server denied access (HTTP ${resp.code}). This file is not authorized for public download."
                        )
                    )
                    404, 410 -> return ResolveResult.Failure(AppError.UnavailableVideo())
                }
                if (resp.isSuccessful) {
                    contentType = resp.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
                    contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                }
            }
        } catch (_: IOException) {
            return ResolveResult.Failure(AppError.ConnectivityError())
        }

        // Some servers reject HEAD (405); fallback to 1-byte Range GET
        if (contentType.isBlank()) {
            val rangeReq = Request.Builder()
                .url(validUri.toString())
                .header("User-Agent", USER_AGENT)
                .header("Range", "bytes=0-0")
                .get()
                .build()
            try {
                client.newCall(rangeReq).execute().use { resp ->
                    if (resp.code == 401 || resp.code == 403) {
                        return ResolveResult.Failure(
                            AppError.RestrictedDownload(
                                platform = platform,
                                detail = "Access denied (HTTP ${resp.code})."
                            )
                        )
                    }
                    if (resp.code == 404 || resp.code == 410) {
                        return ResolveResult.Failure(AppError.UnavailableVideo())
                    }
                    if (!resp.isSuccessful && resp.code != 206) {
                        return ResolveResult.Failure(AppError.ConnectivityError("Server returned HTTP ${resp.code}."))
                    }
                    contentType = resp.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
                    val contentRange = resp.header("Content-Range")
                    contentLength = contentRange?.substringAfterLast('/')?.toLongOrNull()
                        ?: resp.header("Content-Length")?.toLongOrNull()
                        ?: -1L
                }
            } catch (_: IOException) {
                return ResolveResult.Failure(AppError.ConnectivityError())
            }
        }

        val isVideo = contentType in ALLOWED_VIDEO_MIMES ||
            (contentType == "application/octet-stream" && UrlValidator.extractPathExtension(validUri.path) == "mp4")
        val isAudio = contentType in ALLOWED_AUDIO_MIMES

        if (!isVideo && !isAudio) {
            return ResolveResult.Failure(
                AppError.UnsupportedFormat("Detected MIME type '$contentType' is not a supported MP4/audio video stream.")
            )
        }

        // Inspect real native height & duration when Android MediaMetadataRetriever is available
        var detectedHeight = 0
        var durationMs = 0L
        if (isVideo) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(validUri.toString(), mapOf("User-Agent" to USER_AGENT))
                    detectedHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                } finally {
                    retriever.release()
                }
            }
        }

        val fallbackTitle = validUri.path
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.')
            ?.replace('_', ' ')
            ?.replace('-', ' ')
            ?.takeIf { it.isNotBlank() }
            ?: "Authorized Video"
        val cleanTitle = UrlValidator.sanitizeFileName(explicitTitle ?: fallbackTitle)

        val options = mutableListOf<MediaStreamOption>()
        if (isVideo) {
            val realRes = VideoResolution.fromHeight(detectedHeight)
            val resLabel = realRes?.label ?: "Original MP4"
            options += MediaStreamOption(
                id = "video_original",
                streamUrl = validUri.toString(),
                resolution = realRes,
                resolutionLabel = resLabel,
                format = MediaFormat.MP4,
                estimatedSizeBytes = contentLength,
                isAudioOnly = false,
                extractAudioLocally = false
            )
            // Offer local on-device M4A audio extraction (estimated ~12% of video size when duration unknown)
            val estAudioBytes = when {
                durationMs > 0L -> (durationMs / 1000L) * 16_000L // ~128 kbps AAC
                contentLength > 0L -> (contentLength * 0.12).toLong()
                else -> -1L
            }
            options += MediaStreamOption(
                id = "audio_m4a_extract",
                streamUrl = validUri.toString(),
                resolution = null,
                resolutionLabel = "Audio Only (M4A)",
                format = MediaFormat.M4A,
                estimatedSizeBytes = estAudioBytes,
                isAudioOnly = true,
                extractAudioLocally = true
            )
        } else {
            val audioFormat = if (contentType == "audio/mpeg") MediaFormat.MP3 else MediaFormat.M4A
            options += MediaStreamOption(
                id = "audio_direct",
                streamUrl = validUri.toString(),
                resolution = null,
                resolutionLabel = "Audio (${audioFormat.extension.uppercase(Locale.US)})",
                format = audioFormat,
                estimatedSizeBytes = contentLength,
                isAudioOnly = true,
                extractAudioLocally = false
            )
        }

        return ResolveResult.Success(
            ResolvedMedia(
                originalUrl = validUri.toString(),
                platform = platform,
                title = cleanTitle,
                thumbnailUrl = thumbnailUrl,
                durationMs = durationMs,
                streams = options
            )
        )
    }

    private fun extractMetaContent(html: String, propertyName: String): String? {
        val pattern = Regex(
            """<meta[^>]+(?:property|name)=["']$propertyName["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val reversePattern = Regex(
            """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$propertyName["']""",
            RegexOption.IGNORE_CASE
        )
        return (pattern.find(html) ?: reversePattern.find(html))?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractHtml5VideoSrc(html: String, baseUri: URI): String? {
        val pattern = Regex(
            """<(?:video|source)[^>]+src=["']([^"']+\.mp4(?:\?[^"']*)?)["']""",
            RegexOption.IGNORE_CASE
        )
        val raw = pattern.find(html)?.groupValues?.getOrNull(1)?.trim() ?: return null
        return runCatching { baseUri.resolve(raw).toString() }.getOrNull()
    }
}
