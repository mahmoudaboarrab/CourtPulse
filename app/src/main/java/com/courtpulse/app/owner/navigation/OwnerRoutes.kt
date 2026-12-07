package com.courtpulse.app.owner.navigation

/**
 * مسارات (Routes) شاشات Owner الست فقط — لا علاقة لها بمسارات Player Module.
 * كل route اسمه ثابت لتفادي الأخطاء الإملائية عند استخدامه في OwnerNavHost.
 *
 * MANAGE_SLOTS و EDIT_FIELD يحتاجان قيمًا فعلية (fieldId، وinitialDate لـ Manage Slots)
 * تُمرَّر فقط إذا كانت متاحة فعليًا عند نقطة التنقل. استخدم الدوال create* أدناه
 * لبناء المسار الفعلي بدل تجميع النص يدويًا في أي مكان آخر.
 */
object OwnerRoutes {

    const val REGISTRATION = "owner/registration"
    const val DASHBOARD = "owner/dashboard"
    const val BOOKINGS = "owner/bookings"
    const val NO_SHOW = "owner/noshow"

    const val ARG_FIELD_ID = "fieldId"
    const val ARG_INITIAL_DATE = "initialDate"

    const val MANAGE_SLOTS = "owner/slots/{$ARG_FIELD_ID}/{$ARG_INITIAL_DATE}"
    const val EDIT_FIELD = "owner/edit/{$ARG_FIELD_ID}"

    fun manageSlots(fieldId: String, initialDate: String): String =
        "owner/slots/$fieldId/$initialDate"

    fun editField(fieldId: String): String =
        "owner/edit/$fieldId"
}
