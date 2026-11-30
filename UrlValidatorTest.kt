package com.vidsave.downloader

import com.vidsave.downloader.domain.Platform
import com.vidsave.downloader.domain.UrlValidator
import com.vidsave.downloader.domain.VideoResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun `validates direct mp4 url and detects platform`() {
        val uri = UrlValidator.validate("https://cdn.example.org/videos/sample_1080p.mp4").getOrThrow()
        assertEquals(Platform.DIRECT_MEDIA, UrlValidator.detectPlatform(uri))
    }

    @Test
    fun `detects youtube long-form and shorts`() {
        val longUri = UrlValidator.validate("https://www.youtube.com/watch?v=dQw4w9WgXcQ").getOrThrow()
        val shortUri = UrlValidator.validate("https://youtube.com/shorts/abc123XYZ").getOrThrow()
        assertEquals(Platform.YOUTUBE, UrlValidator.detectPlatform(longUri))
        assertEquals(Platform.YOUTUBE_SHORTS, UrlValidator.detectPlatform(shortUri))
    }

    @Test
    fun `detects instagram reels and video posts`() {
        val reelUri = UrlValidator.validate("https://www.instagram.com/reel/Cx123456/").getOrThrow()
        val postUri = UrlValidator.validate("https://www.instagram.com/p/Cx987654/").getOrThrow()
        assertEquals(Platform.INSTAGRAM_REELS, UrlValidator.detectPlatform(reelUri))
        assertEquals(Platform.INSTAGRAM_POST, UrlValidator.detectPlatform(postUri))
    }

    @Test
    fun `blocks malicious executable extensions and local network SSRF`() {
        assertTrue(UrlValidator.validate("https://example.org/malware.apk").isFailure)
        assertTrue(UrlValidator.validate("https://example.org/payload.exe").isFailure)
        assertTrue(UrlValidator.validate("http://127.0.0.1/video.mp4").isFailure)
        assertTrue(UrlValidator.validate("http://192.168.1.10/video.mp4").isFailure)
        assertTrue(UrlValidator.validate("javascript:alert(1)").isFailure)
    }

    @Test
    fun `extracts url from shared social text`() {
        val shared = "Check out this clip! https://cdn.example.org/demo.mp4 — shared via Android"
        assertEquals("https://cdn.example.org/demo.mp4", UrlValidator.extractUrlFromSharedText(shared))
        assertNull(UrlValidator.extractUrlFromSharedText("No links here"))
    }

    @Test
    fun `maps video heights to exact resolutions without upscaling`() {
        assertEquals(VideoResolution.R_360P, VideoResolution.fromHeight(360))
        assertEquals(VideoResolution.R_720P, VideoResolution.fromHeight(720))
        assertEquals(VideoResolution.R_1080P, VideoResolution.fromHeight(1080))
        assertEquals(VideoResolution.R_1440P, VideoResolution.fromHeight(1440))
        assertEquals(VideoResolution.R_4K, VideoResolution.fromHeight(2160))
        assertNull(VideoResolution.fromHeight(0))
    }
}
