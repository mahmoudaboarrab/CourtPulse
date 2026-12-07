package com.courtpulse.app.data.repository

import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.FieldStatus
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Collection: fields
 * مسؤول عن كل عمليات Field الخاصة بـ Owner: إنشاء، تعديل، ومتابعة ملاعبه فقط.
 * لا يسمح بتغيير status إلى approved من هنا — هذا قرار خارج صلاحية المالك (قسم 2 و11 بالمواصفات).
 */
@Singleton
class OwnerFieldRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    private companion object {
        const val COLLECTION = "fields"
    }

    private val fieldsRef get() = firestore.collection(COLLECTION)

    /** متابعة لحظية لكل ملاعب المالك الحالي فقط (ownerId = uid الحالي). */
    fun observeOwnerFields(ownerId: String): Flow<List<Field>> =
        fieldsRef.whereEqualTo("ownerId", ownerId)
            .asFlow()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toObject(Field::class.java) } }

    suspend fun getField(fieldId: String): Field? =
        fieldsRef.document(fieldId).get().await().toObject(Field::class.java)

    /**
     * ينشئ ملعبًا جديدًا بحالة pending دائمًا، ويربطه بـ ownerId.
     * لا تُمرَّر status من الـ Caller كي لا يتمكن المالك من اعتماد ملعبه بنفسه.
     */
    suspend fun createField(field: Field): String {
        val docRef = fieldsRef.document()
        val now = System.currentTimeMillis()
        val toSave = field.copy(
            id = docRef.id,
            status = FieldStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )
        docRef.set(toSave).await()
        return docRef.id
    }

    /**
     * يحدّث بيانات ملعب موجود. لا يغيّر ownerId أو status مهما كانت القيم الممرَّرة في [updates]
     * (حماية مزدوجة على مستوى الكود، إضافة إلى ما يجب فرضه فعليًا في Firestore Rules).
     */
    suspend fun updateField(fieldId: String, updates: Map<String, Any?>) {
        val safeUpdates = updates.toMutableMap().apply {
            remove("ownerId")
            remove("status")
            remove("id")
            put("updatedAt", System.currentTimeMillis())
        }
        if (safeUpdates.isEmpty()) return
        fieldsRef.document(fieldId).update(safeUpdates).await()
    }
}
