package com.courtpulse.app.data.model

/** إحداثيات الملعب (بديل com.google.firebase.firestore.GeoPoint). في JSON: {"latitude": .., "longitude": ..}. */
data class GeoPoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
