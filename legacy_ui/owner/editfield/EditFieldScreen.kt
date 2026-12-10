@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.courtpulse.app.owner.editfield

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.courtpulse.app.owner.common.OwnerErrorState
import com.courtpulse.app.owner.common.OwnerFormField
import com.courtpulse.app.owner.common.OwnerLoadingIndicator
import com.courtpulse.app.owner.common.UiState

/**
 * شاشة: Edit Field Data (5 من 6 شاشات Owner). المسار المقترح: owner/edit/
 *
 * تعديل بيانات ملعب موجود: الاسم، الوصف، العنوان، نوع الأرضية، ساعات العمل، السعر،
 * والصور الجديدة. ownerId وstatus محميان بالكامل داخل OwnerFieldRepository.updateField
 * (لا تُمرَّر من هنا). تصميم مؤقت بـ Material3 الافتراضي — ينتظر صور Stitch.
 *
 * onBack: زر الرجوع في TopAppBar فقط (أُضيف ضمن خطوة Navigation)، يُستدعى من NavHost
 * (navController.popBackStack())، لا علاقة له بمنطق الحفظ أو onSaved.
 */
@Composable
fun EditFieldScreen(
    fieldId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: EditFieldViewModel = hiltViewModel()
) {
    val loadState by viewModel.loadState.collectAsState()
    val formState by viewModel.formState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> viewModel.onNewImagesSelected(uris) }

    LaunchedEffect(fieldId) {
        viewModel.loadField(fieldId)
    }

    LaunchedEffect(saveState) {
        if (saveState is UiState.Success) onSaved()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تعديل بيانات الملعب") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("‹", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            )
        }
    ) { padding ->
        when (val current = loadState) {
            is UiState.Loading -> OwnerLoadingIndicator(modifier = Modifier.padding(padding))
            is UiState.Error -> OwnerErrorState(message = current.message, modifier = Modifier.padding(padding))
            else -> {
                val field = formState.field
                if (field == null) {
                    OwnerLoadingIndicator(modifier = Modifier.padding(padding))
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OwnerFormField(
                            value = field.name,
                            label = "اسم الملعب",
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(name = value) } }
                        )
                        OwnerFormField(
                            value = field.address,
                            label = "العنوان",
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(address = value) } }
                        )
                        OwnerFormField(
                            value = field.phone,
                            label = "رقم الهاتف",
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(phone = value) } }
                        )
                        OwnerFormField(
                            value = field.description,
                            label = "الوصف",
                            singleLine = false,
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(description = value) } }
                        )
                        OwnerFormField(
                            value = field.surfaceType,
                            label = "نوع الأرضية",
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(surfaceType = value) } }
                        )
                        OwnerFormField(
                            value = field.workingHoursStart,
                            label = "بداية ساعات العمل (HH:mm)",
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(workingHoursStart = value) } }
                        )
                        OwnerFormField(
                            value = field.workingHoursEnd,
                            label = "نهاية ساعات العمل (HH:mm أو 24:00)",
                            onValueChange = { value -> viewModel.onFieldEdited { it.copy(workingHoursEnd = value) } }
                        )
                        OwnerFormField(
                            value = formState.priceText,
                            label = "سعر الساعة",
                            onValueChange = viewModel::onPriceChanged
                        )

                        OutlinedButton(onClick = {
                            imagePicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }) {
                            Text("إضافة صور جديدة (${formState.newImages.size})")
                        }

                        formState.validationError?.let { error ->
                            Text(text = error, color = MaterialTheme.colorScheme.error)
                        }

                        if (saveState is UiState.Error) {
                            Text(
                                text = (saveState as UiState.Error).message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = viewModel::save,
                            enabled = saveState !is UiState.Loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (saveState is UiState.Loading) "جاري الحفظ..." else "حفظ التعديلات")
                        }
                    }
                }
            }
        }
    }
}
