package com.courtpulse.app.data.repository

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * رفع صور الملاعب إلى Firebase Storage وإرجاع Download URLs.
 * مسار التخزين: fields/{fieldId}/{uuid}.jpg لتفادي تعارض الأسماء ولتنظيم ملفات كل ملعب معًا.
 */
@Singleton
class StorageRepository @Inject constructor(
    private val storage: FirebaseStorage
) {

    /**
     * يرفع صورة واحدة ويرجع رابط التحميل النهائي.
     * يرمي استثناء عند فشل الرفع (مشكلة شبكة أو صلاحيات) — على الـ Caller (ViewModel)
     * عرض Error State المناسب، دون افتراض نجاح العملية.
     */
    suspend fun uploadFieldImage(fieldId: String, imageUri: Uri): String {
        val fileName = "${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child("fields/$fieldId/$fileName")
        ref.putFile(imageUri).await()
        return ref.downloadUrl.await().toString()
    }

    /** يرفع مجموعة صور بالتتابع ويرجع روابطها. لو فشلت صورة، يوقف ويرمي الاستثناء فورًا. */
    suspend fun uploadFieldImages(fieldId: String, imageUris: List<Uri>): List<String> =
        imageUris.map { uploadFieldImage(fieldId, it) }

    /** يحذف صورة من Storage بناءً على رابط التحميل الكامل (يُستخدم عند حذف صورة قبل الحفظ النهائي لاحقًا إن لزم). */
    suspend fun deleteFieldImage(downloadUrl: String) {
        storage.getReferenceFromUrl(downloadUrl).delete().await()
    }
}
