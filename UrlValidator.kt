package com.vidsave.downloader.domain

import java.net.URI
import java.util.Locale

object UrlValidator {

    private val DIRECT_MEDIA_EXTENSIONS = setOf("mp4", "m4v", "webm", "mov", "m4a", "mp3")
    private val DANGEROUS_EXTENSIONS = setOf(
        "apk", "exe", "msi", "bat", "cmd", "sh", "dex", "jar", "zip", "rar", "7z", "scr", "js", "vbs"
    )
    private val URL_EXTRACT_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

    /**
     * Extracts the first HTTP/HTTPS URL from shared text (e.g. Share sheet from another app).
     */
    fun extractUrlFromSharedText(sharedText: String?): String? {
        if (sharedText.isNullOrBlank()) return null
        return URL_EXTRACT_REGEX.find(sharedText.trim())?.value?.trimEnd('.', ',', ')', ']')
    }

    /**
     * Validates URL syntax, scheme, host safety (blocks loopback/private SSRF hosts),
     * and rejects obviously malicious file extensions.
     */
    fun validate(rawUrl: String): Result<URI> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 2048) {
            return Result.failure(IllegalArgumentException("Please enter a valid video URL."))
        }

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return Result.failure(IllegalArgumentException("The URL format is invalid. Check for typos or spaces."))
        }

        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "https" && scheme != "http") {
            return Result.failure(IllegalArgumentException("Only HTTP and HTTPS video links are supported."))
        }

        val host = uri.host?.lowercase(Locale.US)
            ?: return Result.failure(IllegalArgumentException("The URL is missing a valid domain name."))

        if (isPrivateOrLocalHost(host)) {
            return Result.failure(IllegalArgumentException("Local or private network addresses are blocked for security."))
        }

        val extension = extractPathExtension(uri.path)
        if (extension != null && extension in DANGEROUS_EXTENSIONS) {
            return Result.failure(IllegalArgumentException("Downloading .$extension files is blocked for your safety."))
        }

        return Result.success(uri)
    }

    fun detectPlatform(uri: URI): Platform {
        val host = (uri.host ?: "").lowercase(Locale.US).removePrefix("www.").removePrefix("m.")
        val path = (uri.path ?: "").lowercase(Locale.US)

        return when {
            host == "youtube.com" || host == "youtu.be" || host == "music.youtube.com" -> {
                if (path.startsWith("/shorts/")) Platform.YOUTUBE_SHORTS else Platform.YOUTUBE
            }
            host == "instagram.com" || host == "instagr.am" -> {
                if (path.startsWith("/reel/") || path.startsWith("/reels/")) {
                    Platform.INSTAGRAM_REELS
                } else {
                    Platform.INSTAGRAM_POST
                }
            }
            extractPathExtension(path) in DIRECT_MEDIA_EXTENSIONS -> Platform.DIRECT_MEDIA
            else -> Platform.PUBLIC_WEB
        }
    }

    fun extractPathExtension(path: String?): String? {
        if (path.isNullOrBlank()) return null
        val lastSegment = path.substringAfterLast('/')
        val dotIndex = lastSegment.lastIndexOf('.')
        if (dotIndex == -1 || dotIndex == lastSegment.lastIndex) return null
        return lastSegment.substring(dotIndex + 1).lowercase(Locale.US)
    }

    fun sanitizeFileName(rawName: String, fallback: String = "VidSave_Video"): String {
        val cleaned = rawName
            .replace(Regex("""[\/:*?"<>|
	]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(80)
        return if (cleaned.isBlank()) fallback else cleaned
    }

    private fun isPrivateOrLocalHost(host: String): Boolean {
        if (host == "localhost" || host == "0.0.0.0" || host == "::1" || host.endsWith(".local")) {
            return true
        }
        val ipv4Parts = host.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            return a == 10 ||
                a == 127 ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168)
        }
        return false
    }
}
