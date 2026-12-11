package com.courtpulse.app.data.auth

import com.courtpulse.app.data.db.OtpDao
import com.courtpulse.app.data.db.OtpEntity
import com.courtpulse.app.domain.OtpPurpose

/** One saved e-mail code. [code] is blank once it was burned by too many wrong attempts. */
data class OtpRecord(
    val email: String,
    val purpose: OtpPurpose,
    val code: String,
    val issuedAt: Long,
    val expiresAt: Long,
    val failedAttempts: Int = 0,
)

/**
 * Where [OtpManager] keeps its codes, so a code survives the app being closed between
 * "send code" and "confirm" (Room in the app, a plain map in unit tests).
 */
interface OtpStore {
    suspend fun get(email: String, purpose: OtpPurpose): OtpRecord?
    suspend fun put(record: OtpRecord)
    suspend fun delete(email: String, purpose: OtpPurpose)
    suspend fun deleteExpired(now: Long)
}

/** Room-backed [OtpStore] (table otp_codes). */
class RoomOtpStore(private val dao: OtpDao) : OtpStore {
    override suspend fun get(email: String, purpose: OtpPurpose): OtpRecord? =
        dao.get(email, purpose.name)?.let { row ->
            OtpRecord(row.email, purpose, row.code, row.issuedAt, row.expiresAt, row.failedAttempts)
        }

    override suspend fun put(record: OtpRecord) {
        dao.upsert(
            OtpEntity(
                email = record.email, purpose = record.purpose.name, code = record.code,
                issuedAt = record.issuedAt, expiresAt = record.expiresAt, failedAttempts = record.failedAttempts,
            ),
        )
    }

    override suspend fun delete(email: String, purpose: OtpPurpose) {
        dao.delete(email, purpose.name)
    }

    override suspend fun deleteExpired(now: Long) {
        dao.deleteExpired(now)
    }
}
