package com.vidsave.downloader

import com.vidsave.downloader.data.network.MediaResolver
import com.vidsave.downloader.domain.AppError
import com.vidsave.downloader.domain.Platform
import com.vidsave.downloader.domain.ResolveResult
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MediaResolverTest {

    private lateinit var server: MockWebServer
    private lateinit var resolver: MediaResolver

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        resolver = MediaResolver(OkHttpClient())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `instagram url returns transparent restriction error without bypassing auth`() = runTest {
        val result = resolver.resolve("https://www.instagram.com/reel/TestReelId/")
        assertTrue(result is ResolveResult.Failure)
        val err = (result as ResolveResult.Failure).error
        assertTrue(err is AppError.RestrictedDownload)
        assertEquals(Platform.INSTAGRAM_REELS, (err as AppError.RestrictedDownload).platform)
    }

    @Test
    fun `rejects invalid urls cleanly`() = runTest {
        val result = resolver.resolve("not a valid url")
        assertTrue(result is ResolveResult.Failure)
        assertTrue((result as ResolveResult.Failure).error is AppError.InvalidUrl)
    }

    @Test
    fun `blocks private mock server loopback host by default for SSRF protection`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).addHeader("Content-Type", "video/mp4"))
        val localUrl = server.url("/sample.mp4").toString()
        val result = resolver.resolve(localUrl)
        assertTrue(result is ResolveResult.Failure)
        assertTrue((result as ResolveResult.Failure).error is AppError.InvalidUrl)
    }
}
