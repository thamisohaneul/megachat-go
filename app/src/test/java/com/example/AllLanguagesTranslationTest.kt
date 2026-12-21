package com.example

import com.example.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllLanguagesTranslationTest {

    @Test
    fun `all 76 WhatsApp languages have complete non-blank localized strings`() {
        assertEquals(76, AppLanguage.ALL_LANGUAGES.size)

        val en = AppLanguage.ENGLISH_STRINGS
        for (lang in AppLanguage.ALL_LANGUAGES) {
            val s = lang.localizedStrings
            assertTrue("Blank settingsTitle for ${lang.code}", s.settingsTitle.isNotBlank())
            assertTrue("Blank appLanguageTitle for ${lang.code}", s.appLanguageTitle.isNotBlank())
            assertTrue("Blank chatsTab for ${lang.code}", s.chatsTab.isNotBlank())
            assertTrue("Blank updatesTab for ${lang.code}", s.updatesTab.isNotBlank())
            assertTrue("Blank channelsTab for ${lang.code}", s.channelsTab.isNotBlank())
            assertTrue("Blank peepsTab for ${lang.code}", s.peepsTab.isNotBlank())
            assertTrue("Blank profileTab for ${lang.code}", s.profileTab.isNotBlank())
            assertTrue("Blank accountSubtitle for ${lang.code}", s.accountSubtitle.isNotBlank())
            assertTrue("Blank logoutConfirmMessage for ${lang.code}", s.logoutConfirmMessage.isNotBlank())
            assertTrue("Blank saveLabel for ${lang.code}", s.saveLabel.isNotBlank())
            assertTrue("Blank sendLabel for ${lang.code}", s.sendLabel.isNotBlank())
            assertTrue("Blank allLabel for ${lang.code}", s.allLabel.isNotBlank())
            assertTrue("Blank unreadLabel for ${lang.code}", s.unreadLabel.isNotBlank())
            assertTrue(
                "languageChangedMessage blank for ${lang.code}",
                s.languageChangedMessage(lang.nativeName).isNotBlank()
            )

            if (lang.code != "en") {
                assertNotEquals(
                    "Non-English language ${lang.code} (${lang.englishName}) still uses English appLanguageTitle",
                    en.appLanguageTitle,
                    s.appLanguageTitle
                )
            }
        }
    }

    @Test
    fun `fromCodeOrName resolves legacy aliases and regional variants accurately`() {
        assertEquals("zh-CN", AppLanguage.fromCodeOrName("zh").code)
        assertEquals("zh-CN", AppLanguage.fromCodeOrName("zh-Hans").code)
        assertEquals("zh-TW", AppLanguage.fromCodeOrName("zh-Hant").code)
        assertEquals("zh-TW", AppLanguage.fromCodeOrName("zh-HK").code)
        assertEquals("he", AppLanguage.fromCodeOrName("iw").code)
        assertEquals("id", AppLanguage.fromCodeOrName("in").code)
        assertEquals("yi", AppLanguage.fromCodeOrName("ji").code)
        assertEquals("no", AppLanguage.fromCodeOrName("nb").code)
        assertEquals("fr", AppLanguage.fromCodeOrName("fr-CA").code)
        assertEquals("tn", AppLanguage.fromCodeOrName("Setswana").code)
    }
}
