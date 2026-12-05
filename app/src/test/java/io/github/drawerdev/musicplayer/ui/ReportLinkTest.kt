package io.github.drawerdev.musicplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportLinkTest {
    @Test
    fun plainValues() {
        val url = ReportLink.build("Sony", "SO-02J", "7.0", "1.0.0-beta.2")
        assertEquals(
            ReportLink.FORM_URL + "?usp=pp_url&entry.1378793795=Sony%20SO-02J" +
                "&entry.257651516=7.0&entry.720732538=1.0.0-beta.2&entry.1539768578=Mataoto",
            url
        )
    }

    @Test
    fun japaneseSpaceAndSlashAreEncoded() {
        val url = ReportLink.build("ソニー", "A/B 100+", "5.1", "1.0.0-beta.2")
        assertTrue(url, url.contains("entry.1378793795=%E3%82%BD%E3%83%8B%E3%83%BC%20A%2FB%20100%2B"))
        assertFalse(url.substringAfter("?").contains(' '))
    }

    @Test
    fun appNameMatchesTheFormChoice() {
        // フォームのプルダウンの選択肢と 1 文字でも違うと、事前入力が効かない
        val url = ReportLink.build("a", "b", "c", "d")
        assertFalse(url, url.contains("&="))
        assertTrue(url, url.endsWith("&entry.1539768578=Mataoto"))
    }
}
