package com.courtpulse.app.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * امتدادات مشتركة لتحويل Firestore Listeners إلى Flow، بدل تكرار نفس منطق
 * callbackFlow في كل Repository على حدة.
 * ملاحظة: يُستخدم "callbackFlow" (الاسم الصحيح في Kotlin Coroutines هو callbackFlow
 * من kotlinx.coroutines.flow).
 */

/** يحوّل متابعة Query (مثل بحث حسب ownerId) إلى Flow يصدر نتيجة جديدة كل تحديث. */
fun Query.asFlow(): Flow<QuerySnapshot> = callbackFlow {
    val registration: ListenerRegistration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        if (snapshot != null) {
            trySend(snapshot)
        }
    }
    awaitClose { registration.remove() }
}

/** يحوّل متابعة DocumentReference إلى Flow (مفيد لمتابعة حجز واحد لحظيًا مثلاً). */
fun com.google.firebase.firestore.DocumentReference.asFlow(): Flow<DocumentSnapshot> =
    callbackFlow {
        val registration: ListenerRegistration = addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot)
            }
        }
        awaitClose { registration.remove() }
    }

/** يحوّل استثناءات Firestore الشائعة إلى رسائل مفهومة بالعربي لعرضها في Error State. */
fun Throwable.toOwnerErrorMessage(): String {
    val firestoreException = this as? FirebaseFirestoreException
    return when (firestoreException?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "لا توجد صلاحية للوصول إلى هذه البيانات"
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "تعذر الاتصال بالخادم، تحقق من الإنترنت وحاول مرة أخرى"
        else -> message ?: "حدث خطأ غير متوقع"
    }
}
