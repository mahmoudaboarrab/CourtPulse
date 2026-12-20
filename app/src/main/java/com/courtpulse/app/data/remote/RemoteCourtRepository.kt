package com.courtpulse.app.data.remote

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.Slot
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Stops a runaway loop if the server ever reports an absurd number of pages. */
private const val MAX_PAGES = 20

/**
 * Reads every page of a Laravel paginated list (`{"data": [...], "meta": {"current_page", "last_page"}}`).
 * Shared by the court, booking and owner repositories.
 */
internal suspend fun <T> fetchAllPages(load: suspend (page: Int) -> ApiPage<T>): List<T> {
    val all = ArrayList<T>()
    var page = 1
    while (page <= MAX_PAGES) {
        val result = load(page)
        all += result.data
        val last = result.meta?.lastPage ?: 1
        if (page >= last) break
        page++
    }
    return all
}

/** Public court browsing: GET fields, fields/{id}, fields/{id}/slots (no login needed on the server). */
@Singleton
class RemoteCourtRepository @Inject constructor(
    private val api: ApiService,
    private val errors: ApiErrors,
) : CourtRepository {

    override suspend fun courts(query: String?, areaId: Long?): List<Court> = errors.call {
        val q = query?.trim()?.takeIf { it.isNotEmpty() }
        fetchAllPages { page -> api.fields(query = q, areaId = areaId, page = page) }
            .map { it.toDomain() }
    }

    override suspend fun court(courtId: Long): Court = errors.call {
        (api.field(courtId).data ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)).toDomain()
    }

    override suspend fun slots(courtId: Long, date: LocalDate): List<Slot> = errors.call {
        val data = api.slots(courtId, date.toString()).data ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
        data.slots.map { it.toDomain(courtId, date) }
    }
}
