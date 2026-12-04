package com.jayveerraj.tv.data.channels

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChannelParserTest {

    private fun channel(id: String, language: String, streamUrl: String = "https://example.com/$id.m3u8") =
        """{"id":"$id","name":"Channel $id","language":"$language","category":"News","streamUrl":"$streamUrl"}"""

    private fun document(vararg channels: String) = """{"channels":[${channels.joinToString(",")}]}"""

    @Test
    fun bundledChannelListIsFullyValid() {
        val text = File("src/commonMain/composeResources/files/channels.json").readText()
        val channels = assertNotNull(parseChannels(text), "channels.json could not be parsed")
        val entries = Regex("\"id\"\\s*:").findAll(text).count()
        assertEquals(entries, channels.size, "Every entry in channels.json must be a valid channel")
        assertFalse(text.contains("http://"), "channels.json must only use https links")
        val logos = Regex("\"logoUrl\"\\s*:").findAll(text).count()
        assertEquals(logos, channels.count { it.logoPath != null }, "Every logo must be a bundled logos/ file")
        channels.mapNotNull { it.logoPath }.forEach { path ->
            assertTrue(File("src/commonMain/composeResources/files/$path").isFile, "Missing logo file $path")
        }
    }

    @Test
    fun keepsOnlySupportedLanguagesWithValidStreams() {
        val channels = parseChannels(
            document(
                channel("guj", "Gujarati"),
                channel("hin-eng", "Hindi, English"),
                channel("tam", "Tamil"),
                channel("bad-url", "Hindi", streamUrl = "ftp://example.com/stream"),
                channel("plain-http", "Hindi", streamUrl = "http://example.com/stream.m3u8"),
                channel("guj", "Gujarati"),
            )
        )

        assertEquals(listOf("guj", "hin-eng"), channels?.map { it.id })
    }

    @Test
    fun dropsHttpBackupsAndLogosThatAreNotBundled() {
        val logos = listOf("https://cdn.example/logo.png", "logos/../secret.png", "logos/ok.webp")
        val channels = assertNotNull(
            parseChannels(
                document(
                    *logos.mapIndexed { index, logo ->
                        """{"id":"c$index","name":"C","language":"Hindi","streamUrl":"https://a/x.m3u8",""" +
                            """"backupUrl":"http://b/y.m3u8","logoUrl":"$logo"}"""
                    }.toTypedArray()
                )
            )
        )

        assertEquals(listOf(null, null, "logos/ok.webp"), channels.map { it.logoPath })
        assertTrue(channels.all { it.backupUrl == null })
    }

    @Test
    fun encodedChannelsParseBackUnchanged() {
        val original = assertNotNull(
            parseChannels(
                """{"channels":[{"id":"a.in@SD","name":"A","language":"Hindi","category":"Movies",""" +
                    """"official":true,"streamUrl":"https://a/x.m3u8","backupUrl":"https://b/y.m3u8",""" +
                    """"logoUrl":"logos/a.webp","userAgent":"UA","referrer":"https://ref/"}]}"""
            )
        )

        assertEquals(original, parseChannels(encodeChannels(original)))
    }

    @Test
    fun rejectsUnusableDocuments() {
        assertNull(parseChannels("not json"))
        assertNull(parseChannels(document()))
        assertNull(parseChannels(document(channel("tam", "Tamil"))))
    }
}
