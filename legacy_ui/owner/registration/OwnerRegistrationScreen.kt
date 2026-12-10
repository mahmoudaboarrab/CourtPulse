@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.courtpulse.app.owner.registration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
 * شاشة: Owner Registration Form (1 من 6 شاشات Owner).
 * المسار المقترح بالمواصفات: owner/registration/
 * عند نجاح الحفظ، الملعب يُحفظ بحالة pending (داخل ViewModel/Repository) ولا يملك المالك
 * صلاحية اعتماده بنفسه — [onRegistered] فقط للتنقل بعد النجاح.
 */
@Composable
fun OwnerRegistrationScreen(
    onRegistered: () -> Unit,
    viewModel: OwnerRegistrationViewModel = hiltViewModel()
) {
    val formState by viewModel.formState.collectAsState()
    val submitState by viewModel.submitState.collectAsState()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> viewModel.onImagesSelected(uris) }

    LaunchedEffect(submitState) {
        if (submitState is UiState.Success) onRegistered()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("تسجيل ملعب جديد") }) }) { padding ->
        when (submitState) {
            is UiState.Loading -> OwnerLoadingIndicator(modifier = Modifier.padding(padding))
            // إصلاح: الخطأ كان بيستبدل الفورم كله من غير أي زرار رجوع — المستخدم يتحبس في شاشة الخطأ.
            is UiState.Error -> OwnerErrorState(
                message = (submitState as UiState.Error).message,
                onRetry = viewModel::dismissError,
                modifier = Modifier.padding(padding)
            )
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OwnerFormField(
                        value = formState.name,
                        label = "اسم الملعب",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(name = value) } }
                    )
                    OwnerFormField(
                        value = formState.address,
                        label = "العنوان",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(address = value) } }
                    )
                    OwnerFormField(
                        value = formState.phone,
                        label = "رقم الهاتف",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(phone = value) } }
                    )
                    OwnerFormField(
                        value = formState.description,
                        label = "وصف الملعب",
                        singleLine = false,
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(description = value) } }
                    )
                    OwnerFormField(
                        value = formState.surfaceType,
                        label = "نوع الأرضية",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(surfaceType = value) } }
                    )
                    OwnerFormField(
                        value = formState.workingHoursStart,
                        label = "بداية ساعات العمل (HH:mm)",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(workingHoursStart = value) } }
                    )
                    OwnerFormField(
                        value = formState.workingHoursEnd,
                        label = "نهاية ساعات العمل (HH:mm أو 24:00)",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(workingHoursEnd = value) } }
                    )
                    OwnerFormField(
                        value = formState.pricePerHour,
                        label = "سعر الساعة",
                        onValueChange = { value -> viewModel.onFieldChanged { it.copy(pricePerHour = value) } }
                    )

                    OutlinedButton(onClick = { imagePicker.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    ) }) {
                        Text("إضافة صور الملعب")
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(formState.selectedImages) { uri ->
                            OutlinedButton(onClick = { viewModel.onImageRemoved(uri) }) {
                                Text("حذف صورة")
                            }
                        }
                    }

                    formState.validationError?.let { error ->
                        Text(text = error, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                    }

                    Button(onClick = viewModel::submit, modifier = Modifier.fillMaxWidth()) {
                        Text("حفظ وإرسال للمراجعة")
                    }
                }
            }
        }
    }
}
