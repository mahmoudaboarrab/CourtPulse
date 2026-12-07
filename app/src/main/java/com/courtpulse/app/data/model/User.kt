package com.courtpulse.app.data.model

/**
 * بيانات المستخدم — Collection: users
 * Shared Model بين Owner Module و Player Module. أي تعديل في العقد يحتاج اتفاق الفريق (محمود وأبو عرب).
 */
data class User(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val roles: List<String> = emptyList(),
    val fcmToken: String? = null,

    // عدد مرات غياب اللاعب عن حجوزاته.
    // لا تُعدَّل هذه القيمة مباشرة من واجهة الـ Owner؛ التحديث فقط من خلال
    // OwnerBookingRepository ضمن Firestore Transaction، والحماية الفعلية يجب
    // أن تُفرض لاحقًا عبر Firestore Security Rules (بند مراجعة - قسم 11 بالمواصفات).
    val noShowCount: Int = 0,

    val createdAt: Long = 0L
)

/** دالة مساعدة وليست جزءًا من العقد المخزّن في Firestore. */
fun User.isOwnerRole(): Boolean = roles.contains("owner")
