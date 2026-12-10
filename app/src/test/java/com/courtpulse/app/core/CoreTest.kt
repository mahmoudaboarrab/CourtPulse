package com.courtpulse.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CoreTest {

    @Test
    fun appLanguage_fromKnownTags() {
        assertEquals(AppLanguage.AR, AppLanguage.from("ar"))
        assertEquals(AppLanguage.EN, AppLanguage.from("en"))
    }

    @Test
    fun appLanguage_defaultsToArabic() {
        assertEquals(AppLanguage.AR, AppLanguage.from(null))
        assertEquals(AppLanguage.AR, AppLanguage.from("fr"))
        assertEquals(AppLanguage.AR, AppLanguage.from(""))
    }

    @Test
    fun appLanguage_toggled() {
        assertEquals(AppLanguage.EN, AppLanguage.AR.toggled())
        assertEquals(AppLanguage.AR, AppLanguage.EN.toggled())
    }

    @Test
    fun arabicLocale_usesEgyptWithLatinDigits() {
        val locale = AppLanguage.AR.locale
        assertEquals("ar", locale.language)
        assertEquals("EG", locale.country)
        assertEquals("latn", locale.getUnicodeLocaleType("nu"))
    }

    @Test
    fun englishLocale() {
        assertEquals("en", AppLanguage.EN.locale.language)
    }

    @Test
    fun cpException_carriesCodeAndMessage() {
        val e = CpException(ErrorCode.SLOT_TAKEN)
        assertEquals(ErrorCode.SLOT_TAKEN, e.code)
        assertEquals("SLOT_TAKEN", e.message)
    }
}
