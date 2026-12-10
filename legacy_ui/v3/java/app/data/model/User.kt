package com.courtpulse.app.data.model

/** بيانات المستخدم — Shared Model، وبنفس الأسماء في REST API. */
data class User(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    // player | owner | admin
    val roles: List<String> = emptyList(),
    val fcmToken: String? = null,

    // عدد مرات غياب اللاعب. بيتعدّل من السيرفر بس (تسجيل غياب من المالك / حل نزاع من الأدمن).
    val noShowCount: Int = 0,

    val createdAt: Long = 0L
)

object UserRole {
    const val PLAYER = "player"
    const val OWNER = "owner"
    const val ADMIN = "admin"
}

fun User.isOwnerRole(): Boolean = roles.contains(UserRole.OWNER)
fun User.isAdminRole(): Boolean = roles.contains(UserRole.ADMIN)
