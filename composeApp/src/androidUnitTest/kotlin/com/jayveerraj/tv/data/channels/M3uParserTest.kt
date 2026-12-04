package com.jayveerraj.tv.data.channels

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class M3uParserTest {

    private val hindi = """
        #EXTM3U
        #EXTINF:-1 tvg-id="AajTak.in@SD" tvg-logo="https://logo/aajtak.png" group-title="News",Aaj Tak (720p)
        https://cdn/aajtak-720.m3u8
        #EXTINF:-1 tvg-id="AajTak.in@SD" tvg-logo="https://logo/aajtak.png" group-title="News",Aaj Tak (1080p)
        https://cdn/aajtak-1080.m3u8
        #EXTINF:-1 tvg-id="AajTak.in@SD" group-title="News",Aaj Tak (2160p)
        http://plain/aajtak-2160.m3u8
        #EXTINF:-1 tvg-id="ZeeAction.in@SD" group-title="Movies",Zee Action (480p)
        http://1.2.3.4/zee-action.m3u8
        #EXTINF:-1 tvg-id="DDGirnar.in@SD" http-user-agent="Mozilla/5.0 (Windows NT 10.0; Win64; x64)" group-title="General;Culture",DD Girnar (576p)
        #EXTVLCOPT:http-user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64)
        #EXTVLCOPT:http-referrer=https://example.in/
        https://fta/girnar.m3u8
        #EXTINF:-1 tvg-id="ForeignNews.us@SD" group-title="News",Foreign News (1080p)
        https://cdn/foreign.m3u8
        #EXTINF:-1 tvg-id="" group-title="Undefined",No Id (480p) [Not 24/7]
        https://cdn/noid.m3u8
    """.trimIndent()

    private val english = """
        #EXTM3U
        #EXTINF:-1 tvg-id="AajTak.in@SD" group-title="News",Aaj Tak (720p)
        https://cdn/aajtak-720.m3u8
        #EXTINF:-1 tvg-id="TimesNow.in@SD" group-title="Undefined",Times Now (720p) [Geo-blocked]
        https://cdn/timesnow.m3u8
    """.trimIndent()

    @Test
    fun keepsOnlyIndianChannelsAndMergesLanguages() {
        val channels = parseIptvOrgPlaylists(listOf("Hindi" to hindi, "English" to english))

        assertEquals(listOf("Aaj Tak", "DD Girnar", "Times Now"), channels.map { it.name })
        assertEquals("Hindi, English", channels.first { it.id == "AajTak.in@SD" }.language)
        assertEquals("English", channels.first { it.id == "TimesNow.in@SD" }.language)
    }

    @Test
    fun usesBestHttpsStreamKeepsTheNextAsBackupAndNoWebLogo() {
        val aajTak = parseIptvOrgPlaylists(listOf("Hindi" to hindi)).first { it.id == "AajTak.in@SD" }

        assertEquals("https://cdn/aajtak-1080.m3u8", aajTak.streamUrl)
        assertEquals("https://cdn/aajtak-720.m3u8", aajTak.backupUrl)
        assertNull(aajTak.logoPath)
    }

    @Test
    fun readsStreamHeadersAndFirstCategory() {
        val channels = parseIptvOrgPlaylists(listOf("Hindi" to hindi, "English" to english))
        val girnar = channels.first { it.id == "DDGirnar.in@SD" }

        assertEquals("Mozilla/5.0 (Windows NT 10.0; Win64; x64)", girnar.userAgent)
        assertEquals("https://example.in/", girnar.referrer)
        assertEquals("General", girnar.category)
        assertNull(girnar.backupUrl)
        assertEquals(OTHER_CATEGORY, channels.first { it.id == "TimesNow.in@SD" }.category)
    }
}
