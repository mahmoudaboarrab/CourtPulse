package com.courtpulse.app.player.navigation

import android.net.Uri
import com.courtpulse.app.player.components.PlayerTab

/**
 * مسارات شاشات Player + مدخل Owner Module + شاشة الأدمن.
 * القيم بتتعمل لها Uri.encode؛ Navigation بيعمل decode تلقائي وهو بيقرا الـ arguments.
 */
object PlayerRoutes {

    const val ARG_FIELD_ID = "fieldId"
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
    const val BOOKING_SUCCESS = "player/success/{$ARG_BOOKING_ID}"
    const val RATE_FIELD = "player/rate/{$ARG_BOOKING_ID}"
    const val OWNER_MODULE = "player/owner"
    // Owner Dashboard مباشرة بعد دخول حساب صاحب ملعب.
    const val OWNER_HOME = "player/owner/home"
    const val ADMIN = "admin/home"

    fun fieldDetails(fieldId: String): String = "player/field/${Uri.encode(fieldId)}"

    fun slotSelection(fieldId: String): String = "player/slots/${Uri.encode(fieldId)}"

    fun bookingSuccess(bookingId: String): String = "player/success/${Uri.encode(bookingId)}"

    fun rateField(bookingId: String): String = "player/rate/${Uri.encode(bookingId)}"

    fun tabRoute(tab: PlayerTab): String = when (tab) {
        PlayerTab.Home -> HOME
        PlayerTab.Bookings -> BOOKINGS
        PlayerTab.Favorites -> FAVORITES
        PlayerTab.Profile -> PROFILE
    }
}
