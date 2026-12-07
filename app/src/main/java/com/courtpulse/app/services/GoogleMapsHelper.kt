package com.courtpulse.app.services

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * فتح موقع الملعب على Google Maps. يستخدمها أبو عرب في Field Details و My Bookings.
 */
object GoogleMapsHelper {

    private const val MAPS_PACKAGE = "com.google.android.apps.maps"

    /**
     * يحاول فتح الموقع بتطبيق Google Maps عبر geo: URI (Deep Link)،
     * ولو غير متاح يفتح نفس الرابط في المتصفح كبديل مناسب.
     */
    fun openLocation(context: Context, latitude: Double, longitude: Double, label: String = "") {
        val encodedLabel = Uri.encode(label)
        val geoUri = "geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)".toUri()
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            `package` = MAPS_PACKAGE
        }
        try {
            context.startActivity(mapIntent)
        } catch (e: ActivityNotFoundException) {
            openInBrowserFallback(context, latitude, longitude)
        }
    }

    private fun openInBrowserFallback(context: Context, latitude: Double, longitude: Double) {
        val browserUri =
            "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude".toUri()
        val browserIntent = Intent(Intent.ACTION_VIEW, browserUri)
        try {
            context.startActivity(browserIntent)
        } catch (e: ActivityNotFoundException) {
            // لا يوجد أي تطبيق قادر على فتح الرابط (حالة نادرة جدًا) — نتجاهل بأمان دون Crash.
        }
    }
}
