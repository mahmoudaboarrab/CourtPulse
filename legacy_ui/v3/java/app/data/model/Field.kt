package com.courtpulse.app.data.model

/**
 * بيانات الملعب (Court) — نفس أسماء الحقول (camelCase) هي اللي بيرجعها/بيستقبلها REST API.
 * Shared Model بين Owner Module و Player Module و Admin.
 */
data class Field(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val address: String = "",
    // المنطقة (للفلترة في شاشة اللاعب). لو فاضية بتتاخد من أول جزء في العنوان.
    val area: String = "",
    // رقم تواصل الملعب.
    val phone: String = "",
    val description: String = "",
    val surfaceType: String = "",
    // مثال: "5 ضد 5"
    val format: String = "",
    val location: GeoPoint? = null,
    val workingHoursStart: String = "",   // HH:mm
    val workingHoursEnd: String = "",     // HH:mm (قد تصل إلى "24:00")
    val pricePerHour: Double = 0.0,
    val images: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rating: Double = 0.0,
    val reviewsCount: Int = 0,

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
