package com.courtpulse.app.data.repository

import android.net.Uri
import javax.inject.Inject
import javax.inject.Singleton

/**
 * صور الملاعب. Firebase Storage اتشال.
 * دلوقتي (Fake): بيرجّع روابط الصور المحلية (content://) زي ما هي — كفاية لاختبار الفورم والعرض.
 * TODO(Laravel): رفع multipart على endpoint زي POST /owner/courts/{id}/images وإرجاع الروابط.
 */
@Singleton
class StorageRepository @Inject constructor() {

    @Suppress("UNUSED_PARAMETER", "RedundantSuspendModifier")
    suspend fun uploadFieldImages(fieldId: String, imageUris: List<Uri>): List<String> =
        imageUris.map { it.toString() }
}
