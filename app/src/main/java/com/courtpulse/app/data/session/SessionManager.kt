package com.courtpulse.app.data.session

import android.content.Context
import androidx.core.content.edit
import com.courtpulse.app.data.model.User
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** الجلسة الحالية: المستخدم + الـ token + الدور النشط (player | owner | admin). محفوظة في SharedPreferences. */
data class Session(
    val user: User,
    val token: String,
    val activeRole: String
)

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context,
    private val gson: Gson
) {
    private val prefs = context.getSharedPreferences("courtpulse_session", Context.MODE_PRIVATE)

    private val _session = MutableStateFlow(load())
    val session: StateFlow<Session?> = _session

    val currentUserId: String? get() = _session.value?.user?.uid
    val token: String? get() = _session.value?.token
    val activeRole: String? get() = _session.value?.activeRole

    fun save(session: Session) {
        prefs.edit { putString(KEY, gson.toJson(session)) }
        _session.value = session
    }

    fun clear() {
        prefs.edit { remove(KEY) }
        _session.value = null
    }

    private fun load(): Session? = runCatching {
        prefs.getString(KEY, null)?.let { gson.fromJson(it, Session::class.java) }
    }.getOrNull()

    private companion object {
        const val KEY = "session_json"
    }
}
