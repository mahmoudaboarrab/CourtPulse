package com.courtpulse.app.owner.common

/**
 * حالة عامة لواجهات Owner (Loading / Success / Error / Empty).
 * موجودة داخل owner.common لتبقى خاصة بمسؤوليتي ولا تتعارض مع أي Base Component مشترك مستقبلي.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
    data object Empty : UiState<Nothing>
}
