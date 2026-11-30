package com.vidsave.downloader

import com.vidsave.downloader.ui.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `formats bytes accurately`() {
        assertEquals("Size unknown", Formatters.formatBytes(-1L))
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("1.0 KB", Formatters.formatBytes(1024L))
        assertEquals("2.5 MB", Formatters.formatBytes((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun `formats durations accurately`() {
        assertEquals("--:--", Formatters.formatDuration(0L))
        assertEquals("01:05", Formatters.formatDuration(65_000L))
        assertEquals("1:01:05", Formatters.formatDuration(3_665_000L))
    }
}
