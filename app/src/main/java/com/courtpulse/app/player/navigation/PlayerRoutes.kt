package com.courtpulse.app.player.navigation

import android.net.Uri
import com.courtpulse.app.player.components.PlayerTab

/**
 * مسارات شاشات Player (11 شاشة) + مدخل Owner Module من البروفايل.
 * القيم بتتعمل لها Uri.encode لأن slot ids فيها ":" (مثال: 2026-12-09_17:00)؛
 * Navigation بيعمل decode تلقائي وهو بيقرا الـ arguments.
 */
object PlayerRoutes {

    const val ARG_FIELD_ID = "fieldId"
    const val ARG_DAY_ID = "dayId"
    const val ARG_SLOT_IDS = "slotIds"
    const val ARG_BOOKING_ID = "bookingId"

    const val SPLASH = "player/splash"
    const val LOGIN = "player/login"
    const val TERMS_ACCEPT = "player/terms/accept"
    const val TERMS_READ = "player/terms/read"
    const val HOME = "player/home"
    const val BOOKINGS = "player/bookings"
    const val FAVORITES = "player/favorites"
    const val PROFILE = "player/profile"
    const val FIELD_DETAILS = "player/field/{$ARG_FIELD_ID}"
    const val SLOT_SELECTION = "player/slots/{$ARG_FIELD_ID}"
    const val BOOKING_SUCCESS = "player/success/{$ARG_FIELD_ID}/{$ARG_DAY_ID}/{$ARG_SLOT_IDS}"
    const val RATE_FIELD = "player/rate/{$ARG_BOOKING_ID}"
    const val OWNER_MODULE = "player/owner"
    // Owner Dashboard مباشرة بعد دخول حساب صاحب ملعب (حساب الاختبار owner.test في Debug).
    const val OWNER_HOME = "player/owner/home"

    private const val SLOT_SEPARATOR = ","

    fun fieldDetails(fieldId: String): String = "player/field/${Uri.encode(fieldId)}"

    fun slotSelection(fieldId: String): String = "player/slots/${Uri.encode(fieldId)}"

    fun bookingSuccess(fieldId: String, dayId: String, slotIds: List<String>): String =
        "player/success/${Uri.encode(fieldId)}/${Uri.encode(dayId)}/" +
            Uri.encode(slotIds.joinToString(SLOT_SEPARATOR))

    fun rateField(bookingId: String): String = "player/rate/${Uri.encode(bookingId)}"

    fun parseSlotIds(raw: String): List<String> =
        raw.split(SLOT_SEPARATOR).filter { it.isNotBlank() }

    fun tabRoute(tab: PlayerTab): String = when (tab) {
        PlayerTab.Home -> HOME
        PlayerTab.Bookings -> BOOKINGS
        PlayerTab.Favorites -> FAVORITES
        PlayerTab.Profile -> PROFILE
    }
}
