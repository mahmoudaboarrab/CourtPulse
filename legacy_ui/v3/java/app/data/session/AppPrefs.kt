package com.courtpulse.app.data.session

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** إعدادات محلية: اللغة (عربي افتراضي + إنجليزي). */
@Singleton
class AppPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("courtpulse_prefs", Context.MODE_PRIVATE)
    private val _isArabic = MutableStateFlow(prefs.getBoolean(KEY_AR, true))
    val isArabic: StateFlow<Boolean> = _isArabic

    fun setArabic(value: Boolean) {
        prefs.edit { putBoolean(KEY_AR, value) }
        _isArabic.value = value
    }

    /** نص حسب اللغة الحالية (للإشعارات والرسائل اللي برا الـ Compose). */
    fun t(ar: String, en: String): String = if (_isArabic.value) ar else en

    private companion object {
        const val KEY_AR = "lang_ar"
    }
}
