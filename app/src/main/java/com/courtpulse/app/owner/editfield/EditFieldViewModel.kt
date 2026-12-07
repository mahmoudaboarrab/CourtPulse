package com.courtpulse.app.owner.editfield

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.repository.OwnerFieldRepository
import com.courtpulse.app.data.repository.StorageRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.google.firebase.firestore.GeoPoint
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

    fun loadField(fieldId: String) {
        viewModelScope.launch {
            _loadState.value = UiState.Loading
            try {
                val field = fieldRepository.getField(fieldId)
                if (field == null) {
                    _loadState.value = UiState.Error("الملعب غير موجود")
                } else {
                    _loadState.value = UiState.Success(field)
                    _formState.value = EditFieldFormState(field = field)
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

    fun onNewImagesSelected(uris: List<Uri>) {
        _formState.value = _formState.value.copy(newImages = _formState.value.newImages + uris)
    }

    fun save() {
        val state = _formState.value
        val field = state.field
        if (field == null) {
            _saveState.value = UiState.Error("لا توجد بيانات ملعب للحفظ")
            return
        }
        if (field.name.isBlank()) {
            _formState.value = state.copy(validationError = "اسم الملعب مطلوب")
            return
        }
        if (field.address.isBlank()) {
            _formState.value = state.copy(validationError = "العنوان مطلوب")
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
                        "name" to field.name,
                        "address" to field.address,
                        "description" to field.description,
                        "surfaceType" to field.surfaceType,
                        "location" to (field.location?.let { GeoPoint(it.latitude, it.longitude) }),
                        "workingHoursStart" to field.workingHoursStart,
                        "workingHoursEnd" to field.workingHoursEnd,
                        "pricePerHour" to field.pricePerHour,
                        "amenities" to field.amenities,
                        "images" to updatedImages
                    )
                )
                _saveState.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _saveState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }
}
