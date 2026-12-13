package com.courtpulse.app.domain

import com.courtpulse.app.core.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserDataCodecTest {
    private fun corrupt(text: String?): CorruptReason? = (UserDataCodec.decode(text) as? DecodeResult.Corrupt)?.reason

    private fun ok(text: String): UserDataFile = (UserDataCodec.decode(text) as DecodeResult.Ok).data

    @Test fun roundTrip() {
        val file = UserDataCodec.snapshot(AppLanguage.EN, setOf(3, 1, 2), "help")
        val back = ok(UserDataCodec.encode(file))
        assertEquals("en", back.language)
        assertEquals(listOf(1L, 2L, 3L), back.favoriteCourtIds)
        assertTrue(back.sameSettings(file))
    }

    @Test fun badEditsNeverThrow() {
        assertEquals(CorruptReason.EMPTY, corrupt(null))
        assertEquals(CorruptReason.EMPTY, corrupt("   "))
        assertEquals(CorruptReason.NOT_JSON, corrupt("{ language: "))
        assertEquals(CorruptReason.NOT_JSON, corrupt("[1,2,3]"))
        assertEquals(CorruptReason.NOT_JSON, corrupt("{\"app\":\"CourtPulse\",\"format\":1,\"favoriteCourtIds\":\"x\"}"))
        assertEquals(CorruptReason.TOO_BIG, corrupt("x".repeat(UserDataCodec.MAX_BYTES + 1)))
    }

    @Test fun foreignOrNewerFilesAreRejected() {
        assertEquals(CorruptReason.NOT_OURS, corrupt("{\"app\":\"Other\",\"format\":1}"))
        assertEquals(CorruptReason.NOT_OURS, corrupt("{\"app\":\"CourtPulse\",\"format\":null}"))
        assertEquals(CorruptReason.NEWER_FORMAT, corrupt("{\"app\":\"CourtPulse\",\"format\":2}"))
    }

    @Test fun tooManyIdsRejected() {
        val ids = (1..UserDataCodec.MAX_FAVORITES + 1).joinToString(",")
        assertEquals(CorruptReason.TOO_MANY_IDS, corrupt("{\"app\":\"CourtPulse\",\"format\":1,\"favoriteCourtIds\":[$ids]}"))
    }

    @Test fun bomAndUnknownKeysAccepted() {
        val data = ok("﻿{\"app\":\"CourtPulse\",\"format\":1,\"language\":\"ar\",\"price\":0,\"bookings\":[]}")
        assertEquals("ar", data.language)
        assertNull(data.favoriteCourtIds)
    }

    @Test fun planAppliesOnlySafeFields() {
        val file = UserDataFile(language = " EN ", favoriteCourtIds = listOf(1, 2, 99))
        val plan = UserDataCodec.plan(file, AppLanguage.AR, currentFavorites = setOf(2, 3), knownCourtIds = setOf(1, 2, 3))
        assertEquals(AppLanguage.EN, plan.language)
        assertEquals(setOf(1L), plan.add)
        assertEquals(setOf(3L), plan.remove)
        assertEquals(setOf(99L), plan.ignoredIds)
    }

    @Test fun missingKeysChangeNothing() {
        val plan = UserDataCodec.plan(UserDataFile(), AppLanguage.AR, setOf(1, 2), setOf(1, 2, 3))
        assertTrue(plan.isEmpty)
    }

    @Test fun unknownOrSameLanguageIgnored() {
        assertNull(UserDataCodec.plan(UserDataFile(language = "fr"), AppLanguage.AR, emptySet(), emptySet()).language)
        assertNull(UserDataCodec.plan(UserDataFile(language = "ar"), AppLanguage.AR, emptySet(), emptySet()).language)
    }

    @Test fun emptyListClearsFavorites() {
        val plan = UserDataCodec.plan(UserDataFile(favoriteCourtIds = emptyList()), AppLanguage.AR, setOf(1, 2), setOf(1, 2))
        assertEquals(setOf(1L, 2L), plan.remove)
        assertTrue(plan.add.isEmpty())
    }
}
