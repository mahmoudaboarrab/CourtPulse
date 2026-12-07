package com.courtpulse.app.data.repository

import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.util.DateTimeUtils
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Collection: slots
 * Document ID = {fieldId}_{date}_{startTime} (DateTimeUtils.buildSlotId)
 * مسؤول عن إنشاء، فتح، إغلاق، ومتابعة Slots لملعب معيّن. لا يسمح بتكرار Slot
 * لنفس (fieldId, date, startTime) لأن الـ Document ID نفسه فريد بالتصميم.
 */
@Singleton
class SlotRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    private companion object {
        const val COLLECTION = "slots"
    }

    private val slotsRef get() = firestore.collection(COLLECTION)

    /** متابعة لحظية لكل Slots ملعب معيّن في تاريخ محدد. */
    fun observeSlots(fieldId: String, date: String): Flow<List<Slot>> =
        slotsRef.whereEqualTo("fieldId", fieldId)
            .whereEqualTo("date", date)
            .asFlow()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toObject(Slot::class.java) } }

    /**
     * ينشئ Slot جديد بحالة open. يعتمد على Document ID الثابت لمنع التكرار تلقائيًا:
     * لو الـ Slot موجود بالفعل، set() هيحدّثه مش هيكرره (Document ID واحد لكل تركيبة).
     * نتحقق أولًا أنه غير موجود لتفادي استبدال Slot محجوز بالخطأ.
     */
    suspend fun createSlot(fieldId: String, date: String, startTime: String, endTime: String) {
        val slotId = DateTimeUtils.buildSlotId(fieldId, date, startTime)
        val docRef = slotsRef.document(slotId)
        val existing = docRef.get().await()
        require(!existing.exists()) { "هذا الـ Slot موجود بالفعل: $slotId" }

        val now = System.currentTimeMillis()
        docRef.set(
            Slot(
                id = slotId,
                fieldId = fieldId,
                date = date,
                startTime = startTime,
                endTime = endTime,
                status = SlotStatus.OPEN,
                createdAt = now,
                updatedAt = now
            )
        ).await()
    }

    /** يفتح Slot (من closed إلى open). لا يسمح بفتح Slot محجوز حاليًا. */
    suspend fun openSlot(slotId: String) {
        updateSlotStatusSafely(slotId, SlotStatus.OPEN)
    }

    /**
     * يغلق Slot. يرمي استثناء لو الـ Slot محجوز (booked) لمنع تضارب مع حجز قائم فعليًا،
     * بدل إغلاقه بصمت وترك اللاعب بحجز بلا Slot فعلي.
     */
    suspend fun closeSlot(slotId: String) {
        val docRef = slotsRef.document(slotId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val slot = snapshot.toObject(Slot::class.java)
                ?: throw IllegalStateException("الـ Slot غير موجود: $slotId")
            require(slot.status != SlotStatus.BOOKED) {
                "لا يمكن إغلاق Slot محجوز حاليًا، سيؤدي لتعارض مع الحجز القائم"
            }
            transaction.update(
                docRef,
                mapOf(
                    "status" to SlotStatus.CLOSED,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
        }.await()
    }

    private suspend fun updateSlotStatusSafely(slotId: String, newStatus: String) {
        val docRef = slotsRef.document(slotId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val slot = snapshot.toObject(Slot::class.java)
                ?: throw IllegalStateException("الـ Slot غير موجود: $slotId")
            require(slot.status != SlotStatus.BOOKED) {
                "لا يمكن تغيير حالة Slot محجوز حاليًا"
            }
            transaction.update(
                docRef,
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
        }.await()
    }
}
