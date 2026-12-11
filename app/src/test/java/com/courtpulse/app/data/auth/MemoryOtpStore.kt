package com.courtpulse.app.data.auth

import com.courtpulse.app.domain.OtpPurpose

/** In-memory [OtpStore] for tests; sharing one instance between managers simulates an app restart. */
class MemoryOtpStore : OtpStore {
    val rows = mutableMapOf<Pair<String, OtpPurpose>, OtpRecord>()

    override suspend fun get(email: String, purpose: OtpPurpose): OtpRecord? = rows[email to purpose]

    override suspend fun put(record: OtpRecord) {
        rows[record.email to record.purpose] = record
    }

    override suspend fun delete(email: String, purpose: OtpPurpose) {
        rows.remove(email to purpose)
    }

    override suspend fun deleteExpired(now: Long) {
        rows.values.removeAll { it.expiresAt <= now }
    }
}
