package com.courtpulse.app.domain

import com.courtpulse.app.core.AppLanguage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The user-editable data file (Documents/CourtPulse/courtpulse_data.json). This is the app's own local file
 * format (not a backend API). Only SAFE fields are imported back: the language and the favourite courts.
 * Bookings, prices, earnings, strikes and the account are never read from it, so editing the file can't fake them.
 * A missing key (null) means "leave this setting as it is".
 */
@Serializable
data class UserDataFile(
    val app: String? = APP,
    val format: Int? = FORMAT,
    /** "ar" or "en". */
    val language: String? = null,
    val favoriteCourtIds: List<Long>? = null,
    /** Plain-text help for whoever edits the file by hand; ignored on import. */
    val help: String? = null,
) {
    /** Same settings, whatever the help text or the order of the ids. */
    fun sameSettings(other: UserDataFile?): Boolean =
        other != null && language == other.language && favoriteCourtIds?.toSet() == other.favoriteCourtIds?.toSet()

    companion object {
        const val APP = "CourtPulse"
        const val FORMAT = 1
    }
}

enum class CorruptReason { EMPTY, TOO_BIG, NOT_JSON, NOT_OURS, NEWER_FORMAT, TOO_MANY_IDS }

sealed interface DecodeResult {
    data class Ok(val data: UserDataFile) : DecodeResult
    data class Corrupt(val reason: CorruptReason) : DecodeResult
}

/** What an edited file changes in the app. [ignoredIds] = court numbers that don't exist (left out). */
data class ImportPlan(
    val language: AppLanguage?,
    val add: Set<Long>,
    val remove: Set<Long>,
    val ignoredIds: Set<Long>,
) {
    val isEmpty: Boolean get() = language == null && add.isEmpty() && remove.isEmpty()
}

object UserDataCodec {
    /** A hand-edited settings file is tiny; anything bigger is not ours (and is never loaded whole). */
    const val MAX_BYTES = 64 * 1024
    const val MAX_FAVORITES = 500

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(data: UserDataFile): String = json.encodeToString(UserDataFile.serializer(), data) + "\n"

    /** Never throws: any bad edit becomes [DecodeResult.Corrupt]. */
    fun decode(text: String?): DecodeResult {
        if (text.isNullOrBlank()) return DecodeResult.Corrupt(CorruptReason.EMPTY)
        if (text.length > MAX_BYTES) return DecodeResult.Corrupt(CorruptReason.TOO_BIG)
        val data = try {
            json.decodeFromString(UserDataFile.serializer(), text.removePrefix("﻿"))
        } catch (_: Exception) {
            return DecodeResult.Corrupt(CorruptReason.NOT_JSON)
        }
        val format = data.format
        return when {
            data.app != UserDataFile.APP || format == null || format < 1 -> DecodeResult.Corrupt(CorruptReason.NOT_OURS)
            format > UserDataFile.FORMAT -> DecodeResult.Corrupt(CorruptReason.NEWER_FORMAT)
            (data.favoriteCourtIds?.size ?: 0) > MAX_FAVORITES -> DecodeResult.Corrupt(CorruptReason.TOO_MANY_IDS)
            else -> DecodeResult.Ok(data)
        }
    }

    /** The file content for the app's current settings. */
    fun snapshot(language: AppLanguage, favorites: Set<Long>, help: String?): UserDataFile =
        UserDataFile(language = language.tag, favoriteCourtIds = favorites.sorted(), help = help)

    /**
     * What to apply from an edited file. Unknown languages are ignored; unknown court ids are ignored and
     * reported; a missing key changes nothing.
     */
    fun plan(file: UserDataFile, currentLanguage: AppLanguage, currentFavorites: Set<Long>, knownCourtIds: Set<Long>): ImportPlan {
        val tag = file.language?.trim()?.lowercase()
        val language = AppLanguage.entries.firstOrNull { it.tag == tag }?.takeIf { it != currentLanguage }
        val wanted = file.favoriteCourtIds?.toSet() ?: return ImportPlan(language, emptySet(), emptySet(), emptySet())
        val valid = wanted.filterTo(mutableSetOf()) { it in knownCourtIds }
        return ImportPlan(language, valid - currentFavorites, currentFavorites - valid, wanted - valid)
    }
}
