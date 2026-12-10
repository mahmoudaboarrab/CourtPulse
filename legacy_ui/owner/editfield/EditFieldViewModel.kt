package com.courtpulse.app.owner.editfield

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.repository.OwnerFieldRepository
import com.courtpulse.app.data.repository.StorageRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.courtpulse.app.util.DateTimeUtils
import com.courtpulse.app.data.model.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * شاشة: Edit Field Data (owner/edit/)
 * تعديل بيانات ملعب موجود (بدون تغيير ownerId أو status - محمي داخل OwnerFieldRepository.updateField).
 */
data class EditFieldFormState(
    val field: Field? = null,
    // إصلاح: السعر بقى نص مستقل — قبل كده الحقل كان مربوط بـ Double.toString() فمكنش ينفع تمسحه
    // وتكتب رقم جديد (أي قيمة مش رقم كانت بتترفض وترجع القيمة القديمة).
    val priceText: String = "",
    val newImages: List<Uri> = emptyList(),
    val validationError: String? = null
)

@HiltViewModel
class EditFieldViewModel @Inject constructor(
    private val fieldRepository: OwnerFieldRepository,
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val _loadState = MutableStateFlow<UiState<Field>>(UiState.Loading)
    val loadState: StateFlow<UiState<Field>> = _loadState

    private val _formState = MutableStateFlow(EditFieldFormState())
    val formState: StateFlow<EditFieldFormState> = _formState

    private val _saveState = MutableStateFlow<UiState<Unit>>(UiState.Empty)
    val saveState: StateFlow<UiState<Unit>> = _saveState

    private var loadedFieldId: String? = null

    fun loadField(fieldId: String) {
        // إصلاح: ماتعيدش التحميل (وتمسح تعديلات المستخدم) لو الشاشة اتعملها recomposition/rotation.
        if (loadedFieldId == fieldId && _formState.value.field != null) return
        viewModelScope.launch {
            _loadState.value = UiState.Loading
            try {
                val field = fieldRepository.getField(fieldId)
                if (field == null) {
                    _loadState.value = UiState.Error("الملعب غير موجود")
                } else {
                    loadedFieldId = fieldId
                    _loadState.value = UiState.Success(field)
                    _formState.value = EditFieldFormState(
                        field = field,
                        priceText = formatPrice(field.pricePerHour)
                    )
                }
            } catch (e: Exception) {
                _loadState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }

    fun onFieldEdited(update: (Field) -> Field) {
        val current = _formState.value.field ?: return
        _formState.value = _formState.value.copy(field = update(current), validationError = null)
    }

    fun onPriceChanged(value: String) {
        _formState.value = _formState.value.copy(priceText = value, validationError = null)
    }

    fun onNewImagesSelected(uris: List<Uri>) {
        _formState.value = _formState.value.copy(
            newImages = (_formState.value.newImages + uris).distinct()
        )
    }

    fun save() {
        if (_saveState.value is UiState.Loading) return // منع الحفظ/الرفع المزدوج
        val state = _formState.value
        val field = state.field
        if (field == null) {
            _saveState.value = UiState.Error("لا توجد بيانات ملعب للحفظ")
            return
        }
        val price = state.priceText.trim().toDoubleOrNull()
        val error = when {
            field.name.isBlank() -> "اسم الملعب مطلوب"
            field.address.isBlank() -> "العنوان مطلوب"
            price == null || price <= 0.0 -> "سعر الساعة غير صحيح"
            else -> validateWorkingHours(field.workingHoursStart, field.workingHoursEnd)
        }
        if (error != null) {
            _formState.value = state.copy(validationError = error)
            return
        }

        viewModelScope.launch {
            _saveState.value = UiState.Loading
            try {
                val newImageUrls = if (state.newImages.isNotEmpty()) {
                    storageRepository.uploadFieldImages(field.id, state.newImages)
                } else {
                    emptyList()
                }
                val updatedImages = field.images + newImageUrls

                fieldRepository.updateField(
                    field.id,
                    mapOf(
                        "name" to field.name.trim(),
                        "address" to field.address.trim(),
                        "phone" to field.phone.trim(),
                        "description" to field.description.trim(),
                        "surfaceType" to field.surfaceType.trim(),
                        "location" to (field.location?.let { GeoPoint(it.latitude, it.longitude) }),
                        "workingHoursStart" to field.workingHoursStart.trim(),
                        "workingHoursEnd" to field.workingHoursEnd.trim(),
                        "pricePerHour" to price!!,
                        "amenities" to field.amenities,
                        "images" to updatedImages
                    )
                )
                // إصلاح: الصور الجديدة بتتصفّر بعد الرفع، وإلا أي حفظ تاني كان بيرفعها ويضيفها مرة تانية.
                _formState.value = _formState.value.copy(
                    field = field.copy(images = updatedImages, pricePerHour = price),
                    newImages = emptyList()
                )
                _saveState.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _saveState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }

    private fun formatPrice(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

/** تحقق موحّد لساعات العمل (HH:mm، والنهاية ممكن 24:00، والنهاية بعد البداية). */
internal fun validateWorkingHours(start: String, end: String): String? {
    val s = start.trim()
    val e = end.trim()
    if (s.isEmpty() || e.isEmpty()) return "ساعات العمل مطلوبة"
    if (!DateTimeUtils.isValidTime(s, allowEndOfDay = false)) return "بداية ساعات العمل لازم تكون بصيغة HH:mm"
    if (!DateTimeUtils.isValidTime(e)) return "نهاية ساعات العمل لازم تكون بصيغة HH:mm أو 24:00"
    if (DateTimeUtils.minutesOfDay(e) <= DateTimeUtils.minutesOfDay(s)) return "نهاية ساعات العمل لازم تكون بعد البداية"
    return null
}
