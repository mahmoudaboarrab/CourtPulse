package com.courtpulse.app.data.repository

import java.io.IOException

/** نفس شكل أخطاء الـ API: {"message": "...", "code": "..."}. السيرفر بيرجّع الرسالة بلغة Accept-Language. */
class ApiException(
    override val message: String,
    val code: String = "error",
    val httpStatus: Int = 0,
    /** نسخة إنجليزي (الـ Fake بيملاها؛ الـ Remote بيعتمد على Accept-Language). */
    val messageEn: String? = null
) : Exception(message)

fun Throwable.toUserMessage(english: Boolean = false): String = when (this) {
    is ApiException -> if (english) messageEn ?: message else message
    is IOException -> if (english) "Can't reach the server. Check your connection." else "تعذر الاتصال بالسيرفر. اتأكد من الإنترنت."
    else -> message ?: if (english) "Unexpected error" else "حدث خطأ غير متوقع"
}
