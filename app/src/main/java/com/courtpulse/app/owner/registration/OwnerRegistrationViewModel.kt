package com.courtpulse.app.owner.registration

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.repository.OwnerFieldRepository
import com.courtpulse.app.data.repository.StorageRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * شاشة: Owner Registration Form (owner/registration/)
 * مسؤول عن: اسم الملعب، العنوان، الهاتف، الوصف، نوع الأرضية، الموقع، ساعات العمل،
 * السعر، الصور (رفع لـ Storage)، والتحقق من البيانات قبل الحفظ.
 * الحفظ النهائي يربط الملعب بـ ownerId الحالي ويضبط status = pending إلزاميًا (داخل Repository).
 */
data class OwnerRegistrationFormState(
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val description: String = "",
    val surfaceType: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val workingHoursStart: String = "",
    val workingHoursEnd: String = "",
    val pricePerHour: String = "",
    val selectedImages: List<Uri> = emptyList(),
    val validationError: String? = null
)

@HiltViewModel
class OwnerRegistrationViewModel @Inject constructor(
    private val fieldRepository: OwnerFieldRepository,
    private val storageRepository: StorageRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _formState = MutableStateFlow(OwnerRegistrationFormState())
    val formState: StateFlow<OwnerRegistrationFormState> = _formState

    private val _submitState = MutableStateFlow<UiState<String>>(UiState.Empty)
    val submitState: StateFlow<UiState<String>> = _submitState

    fun onFieldChanged(update: (OwnerRegistrationFormState) -> OwnerRegistrationFormState) {
        _formState.value = update(_formState.value).copy(validationError = null)
    }

    fun onImagesSelected(uris: List<Uri>) {
        _formState.value = _formState.value.copy(selectedImages = _formState.value.selectedImages + uris)
    }

    /** حذف صورة قبل الحفظ (قبل الرفع لـ Storage أصلًا). */
    fun onImageRemoved(uri: Uri) {
        _formState.value = _formState.value.copy(
            selectedImages = _formState.value.selectedImages.filterNot { it == uri }
        )
    }

    fun submit() {
        val state = _formState.value
        val validationError = validate(state)
        if (validationError != null) {
            _formState.value = state.copy(validationError = validationError)
            return
        }

        val ownerId = auth.currentUser?.uid
        if (ownerId == null) {
            _submitState.value = UiState.Error("يجب تسجيل الدخول أولًا")
            return
        }

        viewModelScope.launch {
            _submitState.value = UiState.Loading
            try {
                val fieldId = java.util.UUID.randomUUID().toString()
                val imageUrls = if (state.selectedImages.isNotEmpty()) {
                    storageRepository.uploadFieldImages(fieldId, state.selectedImages)
                } else {
                    emptyList()
                }

                val field = Field(
                    ownerId = ownerId,
                    name = state.name.trim(),
                    address = state.address.trim(),
                    description = state.description.trim(),
                    surfaceType = state.surfaceType,
                    location = if (state.latitude != null && state.longitude != null) {
                        GeoPoint(state.latitude, state.longitude)
                    } else null,
                    workingHoursStart = state.workingHoursStart,
                    workingHoursEnd = state.workingHoursEnd,
                    pricePerHour = state.pricePerHour.toDoubleOrNull() ?: 0.0,
                    images = imageUrls
                )

                val createdId = fieldRepository.createField(field)
                _submitState.value = UiState.Success(createdId)
            } catch (e: Exception) {
                _submitState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }

    private fun validate(state: OwnerRegistrationFormState): String? {
        if (state.name.isBlank()) return "اسم الملعب مطلوب"
        if (state.address.isBlank()) return "العنوان مطلوب"
        if (state.phone.isBlank()) return "رقم الهاتف مطلوب"
        if (state.surfaceType.isBlank()) return "نوع الأرضية مطلوب"
        if (state.workingHoursStart.isBlank() || state.workingHoursEnd.isBlank()) {
            return "ساعات العمل مطلوبة"
        }
        val price = state.pricePerHour.toDoubleOrNull()
        if (price == null || price <= 0.0) return "سعر الساعة غير صحيح"
        return null
    }
}
