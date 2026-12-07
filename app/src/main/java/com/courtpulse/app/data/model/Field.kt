package com.courtpulse.app.data.model

import com.google.firebase.firestore.GeoPoint

/**
 * بيانات الملعب — Collection: fields
 * Shared Model بين Owner Module و Player Module. أي تعديل في العقد يحتاج اتفاق الفريق.
 */
data class Field(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val address: String = "",
    val description: String = "",
    val surfaceType: String = "",
    val location: GeoPoint? = null,
    val workingHoursStart: String = "",   // HH:mm
    val workingHoursEnd: String = "",     // HH:mm (قد تصل إلى "24:00")
    val pricePerHour: Double = 0.0,
    val images: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),

    // القيم المعتمدة: pending | approved | rejected
    val status: String = FieldStatus.PENDING,

    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** قيم حالة الملعب المعتمدة بالمواصفات — لا تُضاف قيم جديدة دون اتفاق الفريق. */
object FieldStatus {
    const val PENDING = "pending"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}
