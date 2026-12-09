package com.courtpulse.app.player.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.FieldImagePlaceholder
import com.courtpulse.app.player.components.PlayerCard
import com.courtpulse.app.player.components.PlayerChip
import com.courtpulse.app.player.components.PlayerCircleIconButton
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerOutlinedButton
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerSectionTitle
import com.courtpulse.app.player.components.PlayerStatusBadge
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.RatingLabel
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.formatEgp
import com.courtpulse.app.ui.components.RemoteImage

/**
 * شاشة Player 5 من 11: تفاصيل الملعب (التصميم: 5._court_details.html).
 * TODO(Backend): جلب Field + Slots اليوم من Firestore، وعرض Field.images بـ Coil بدل الـ Placeholder.
 */
@Composable
fun PlayerFieldDetailsScreen(
    fieldId: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    onOpenMaps: () -> Unit,
    onChooseSlot: () -> Unit
) {
    val field = remember(fieldId) { MockPlayerData.field(fieldId) }
    val todaySlots = remember(fieldId) {
        MockPlayerData.slotsFor(MockPlayerData.days.first().id).filter { it.isAvailable }.take(4)
    }
    var photoIndex by rememberSaveable(fieldId) { mutableIntStateOf(0) }
    val photos = field.imageUrls
    val photosCount = photos.size.takeIf { it > 0 } ?: field.photosCount.coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Box {
                // معرض الصور: الضغط بيعرض الصورة اللي بعدها، ولو الصورة فشلت بيظهر الـ Placeholder.
                RemoteImage(
                    url = photos.getOrNull(photoIndex),
                    contentDescription = "${field.name} - صورة ${photoIndex + 1}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clickable { photoIndex = (photoIndex + 1) % photosCount },
                    fallback = {
                        FieldImagePlaceholder(
                            modifier = Modifier.fillMaxSize(),
                            label = "اضغط لعرض الصورة التالية"
                        )
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PlayerCircleIconButton(icon = PlayerIcons.ArrowBack, contentDescription = "رجوع", onClick = onBack)
                    PlayerCircleIconButton(
                        icon = if (isFavorite) PlayerIcons.Favorite else PlayerIcons.FavoriteBorder,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                        onClick = onToggleFavorite,
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else Color.White
                    )
                }
                PlayerStatusBadge(
                    text = "${photoIndex + 1} / $photosCount",
                    contentColor = Color.White,
                    containerColor = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = field.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = field.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        RatingLabel(rating = field.rating)
                        Text(
                            text = "${field.reviewsCount} تقييم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (field.description.isNotBlank()) {
                    Text(
                        text = field.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PlayerOutlinedButton(
                    text = "فتح في Google Maps",
                    onClick = onOpenMaps,
                    icon = PlayerIcons.LocationOn
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PlayerSectionTitle(text = "المرافق ونوع الأرضية")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerStatusBadge(
                        text = field.surfaceType,
                        icon = PlayerIcons.SportsSoccer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        containerColor = PlayerColors.PrimarySoft
                    )
                    PlayerStatusBadge(text = field.format, icon = PlayerIcons.Person)
                    field.amenities.forEach { amenity ->
                        PlayerStatusBadge(text = amenity, icon = PlayerIcons.Check)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerSectionTitle(text = "المواعيد المتاحة اليوم", modifier = Modifier.weight(1f))
                    Text(
                        text = "${formatEgp(field.pricePerHour)} / ساعة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (todaySlots.isEmpty()) {
                    Text(
                        text = "مفيش مواعيد متاحة النهارده",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        todaySlots.forEach { slot ->
                            PlayerChip(text = slot.startTime, selected = false, onClick = onChooseSlot)
                        }
                    }
                }

                PlayerCard(
                    containerColor = PlayerColors.WarningSoft,
                    borderColor = PlayerColors.Warning.copy(alpha = 0.4f)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(imageVector = PlayerIcons.Info, contentDescription = null, tint = PlayerColors.Warning)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = "سياسة الإلغاء", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "إلغاء مجاني حتى 4 ساعات قبل الموعد، بعد كده يُحتسب No-show وتُطبق قاعدة الـ 3 مخالفات.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PlayerColors.SurfaceLow)
                .navigationBarsPadding()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "سعر الساعة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatEgp(field.pricePerHour),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            PlayerPrimaryButton(
                text = "اختيار الموعد",
                onClick = onChooseSlot,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerFieldDetailsScreenPreview() {
    PlayerTheme {
        PlayerFieldDetailsScreen(
            fieldId = "field_arena_alpha",
            isFavorite = true,
            onToggleFavorite = {},
            onBack = {},
            onOpenMaps = {},
            onChooseSlot = {}
        )
    }
}
