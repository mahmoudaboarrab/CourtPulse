package com.courtpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {

    @Test fun acceptsGoogleMapsLinks() {
        listOf(
            "https://maps.app.goo.gl/AbC123xyz",
            "https://goo.gl/maps/AbC123",
            "https://www.google.com/maps/place/Cairo/@30.04,31.23,15z",
            "https://maps.google.com/?q=30.78,31.00",
            "google.com.eg/maps?q=30.78,31.00",
            "  https://www.google.com/maps/@30.04,31.23,15z  ",
        ).forEach { assertTrue(it, isGoogleMapsLink(it)) }
    }

    @Test fun rejectsOtherLinks() {
        listOf(
            "", "maps", "https://example.com/maps/x", "https://www.google.com/search?q=cairo",
            "https://maps.app.goo.gl/", "https://evil.com/?u=maps.google.com/x", "https://google.com.evil.io/maps/x",
            "https://www.google.com/maps",
        ).forEach { assertFalse(it, isGoogleMapsLink(it)) }
    }

    @Test fun egyptianMobiles() {
        assertEquals("01012345678", normalizeEgyptianMobile("01012345678"))
        assertEquals("01112345678", normalizeEgyptianMobile("+201112345678"))
        assertEquals("01212345678", normalizeEgyptianMobile("00201212345678"))
        assertEquals("01512345678", normalizeEgyptianMobile("015 1234-5678"))
        listOf("", "0101234567", "010123456789", "01312345678", "0221234567", "+966512345678", "abc")
            .forEach { assertNull(it, normalizeEgyptianMobile(it)) }
    }

    @Test fun readsCoordinatesFromLinks() {
        assertEquals(30.78 to 31.0, parseLatLng("https://maps.google.com/?q=30.78,31.00"))
        assertEquals(30.78 to 31.0, parseLatLng("30.78, 31.00"))
        // Short links carry no coordinates: the repository follows them first.
        assertNull(parseLatLng("https://maps.app.goo.gl/AbC123xyz"))
    }

    @Test fun hoursAreShownWithTwoDigits() {
        assertEquals("08:00", hourText(8))
        assertEquals("23:00", hourText(23))
    }

    @Test fun latestClosingHourIsElevenPm() {
        assertEquals(23, maxCloseHour(8))
        assertEquals(23, maxCloseHour(22))
    }
}
