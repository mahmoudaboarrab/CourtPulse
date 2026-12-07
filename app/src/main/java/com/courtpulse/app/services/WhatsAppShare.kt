package com.courtpulse.app.services

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * مشاركة تفاصيل الحجز على واتساب. يستخدمها أبو عرب في Booking Success و My Bookings.
 * لا تعتمد على تفاصيل داخلية؛ استدعِ [shareBookingDetails] فقط.
 */
object WhatsAppShare {

    private const val WHATSAPP_PACKAGE = "com.whatsapp"

    /**
     * يبني رسالة الحجز ويحاول فتحها في واتساب مباشرة.
     * لو واتساب غير مثبت، أو فشل فتح الـ Intent لأي سبب، يرجع [ShareResult.NotAvailable]
     * بدل الـ Crash، ليقرر الـ Caller (شاشة الـ Player) طريقة العرض المناسبة (Snackbar مثلاً).
     */
    fun shareBookingDetails(
        context: Context,
        fieldName: String,
        bookingCode: String,
        date: String,
        startTime: String,
        phoneNumber: String? = null
    ): ShareResult {
        val message = buildMessage(fieldName, bookingCode, date, startTime)
        return try {
            val intent = buildWhatsAppIntent(message, phoneNumber)
            context.startActivity(intent)
            ShareResult.Opened
        } catch (e: ActivityNotFoundException) {
            ShareResult.NotAvailable
        } catch (e: Exception) {
            ShareResult.NotAvailable
        }
    }

    private fun buildMessage(
        fieldName: String,
        bookingCode: String,
        date: String,
        startTime: String
    ): String = buildString {
        append("حجز ملعب: $fieldName\n")
        append("التاريخ: $date\n")
        append("الوقت: $startTime\n")
        append("كود الحجز: $bookingCode")
    }

    private fun buildWhatsAppIntent(message: String, phoneNumber: String?): Intent {
        return if (phoneNumber.isNullOrBlank()) {
            Intent(Intent.ACTION_SEND).apply {
                `package` = WHATSAPP_PACKAGE
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
        } else {
            val uri: Uri = "https://wa.me/$phoneNumber?text=${Uri.encode(message)}".toUri()
            Intent(Intent.ACTION_VIEW, uri).apply {
                `package` = WHATSAPP_PACKAGE
            }
        }
    }

    sealed interface ShareResult {
        data object Opened : ShareResult
        data object NotAvailable : ShareResult
    }
}
