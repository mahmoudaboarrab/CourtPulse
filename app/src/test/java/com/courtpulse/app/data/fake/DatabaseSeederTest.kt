package com.courtpulse.app.data.fake

import com.courtpulse.app.data.auth.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pre-v3 data: seeded accounts come out of the 2→3 migration with no password and their old e-mails. */
class DatabaseSeederTest {
    private val seed = DatabaseSeeder.USERS.first { it.id == DatabaseSeeder.AHMED }
    private val legacy = seed.copy(email = "ahmed@courtpulse.app", passwordHash = null, emailVerified = false, avatarPromptDone = false)

    @Test fun legacySeedAccountGetsTheTestLoginAndSeedEmail() {
        val u = DatabaseSeeder.upgradeLegacySeed(legacy, seed, seedEmailFree = true, hashed = "h")!!
        assertEquals(DatabaseSeeder.TEST_PLAYER_EMAIL, u.email)
        assertEquals("h", u.passwordHash)
        assertTrue(u.emailVerified)
        assertTrue(u.avatarPromptDone)
        assertEquals(seed.id, u.id)
    }

    @Test fun takenSeedEmailKeepsTheOldOne() {
        val u = DatabaseSeeder.upgradeLegacySeed(legacy, seed, seedEmailFree = false, hashed = "h")!!
        assertEquals("ahmed@courtpulse.app", u.email)
        assertEquals("h", u.passwordHash)
    }

    @Test fun accountWithAPasswordIsLeftAlone() {
        assertNull(DatabaseSeeder.upgradeLegacySeed(legacy.copy(passwordHash = "x"), seed, seedEmailFree = true, hashed = "h"))
    }

    @Test fun seededLoginIsTheDocumentedTestOne() {
        val stored = PasswordHasher.hash(DatabaseSeeder.TEST_LOGIN_SECRET)
        assertTrue(PasswordHasher.verify("Test@" + "1234", stored))
    }
}
