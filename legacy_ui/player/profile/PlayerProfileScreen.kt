package com.courtpulse.app.player.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerBottomBar
import com.courtpulse.app.player.components.PlayerCard
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerStatusBadge
import com.courtpulse.app.player.components.PlayerTab
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerProfileUi
import com.courtpulse.app.ui.components.RemoteImage

private const val MAX_NO_SHOW_STRIKES = 3

/**
 * شاشة Player 11 من 11: البروفايل (التصميم: 11._player_profile.html).
 * "سجل ملعبك" بيرجّع callback بس — التنقل لـ Owner Registration مسؤولية الـ Shared Navigation (مش هنا).
 * TODO(Backend): جلب User الحالي (name / email / noShowCount) من Firestore، وتسجيل الخروج عبر FirebaseAuth.signOut.
 */
@Composable
fun PlayerProfileScreen(
    isArabic: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenTerms: () -> Unit,
    onRegisterField: () -> Unit,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    onTabSelected: (PlayerTab) -> Unit,
    profile: PlayerProfileUi = MockPlayerData.profile
) {
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(title = "بروفايل")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PlayerCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RemoteImage(
                        url = profile.avatarUrl,
                        contentDescription = "صورة البروفايل",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(PlayerColors.PrimarySoft),
                        fallback = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = profile.name.take(1),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = profile.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onEditProfile) {
                        Icon(imageVector = PlayerIcons.Edit, contentDescription = "تعديل البيانات")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "مخالفات عدم الحضور",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val strikes = profile.noShowCount.coerceIn(0, MAX_NO_SHOW_STRIKES)
                    PlayerStatusBadge(
                        text = "$strikes/$MAX_NO_SHOW_STRIKES",
                        icon = PlayerIcons.Warning,
                        contentColor = if (strikes == 0) MaterialTheme.colorScheme.primary else PlayerColors.Warning,
                        containerColor = if (strikes == 0) PlayerColors.PrimarySoft else PlayerColors.WarningSoft
                    )
                }
            }

            PlayerCard(
                containerColor = PlayerColors.PrimarySoft,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = PlayerIcons.SportsSoccer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "سجل ملعبك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "أضف ملعبك واستقبل حجوزات اللاعبين مباشرة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                PlayerPrimaryButton(text = "ابدأ الآن", onClick = onRegisterField)
            }

            PlayerCard(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsRow(
                    icon = PlayerIcons.Language,
                    title = "اللغة",
                    value = if (isArabic) "عربي / EN" else "EN / عربي",
                    onClick = onToggleLanguage
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = PlayerIcons.Description,
                    title = "الشروط وسياسة الإلغاء",
                    onClick = onOpenTerms
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = PlayerIcons.Logout,
                    title = "تسجيل خروج",
                    tint = MaterialTheme.colorScheme.error,
                    showChevron = false,
                    onClick = { confirmLogout = true }
                )
            }
        }
        PlayerBottomBar(selected = PlayerTab.Profile, onTabSelected = onTabSelected)
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(text = "تسجيل خروج") },
            text = { Text(text = "متأكد إنك عايز تسجل خروج؟") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    onLogout()
                }) { Text(text = "تسجيل خروج", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text(text = "إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    value: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
        if (value != null) {
            Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (showChevron) {
            Icon(
                imageVector = PlayerIcons.ChevronForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerProfileScreenPreview() {
    PlayerTheme {
        PlayerProfileScreen(
            isArabic = true,
            onToggleLanguage = {},
            onOpenTerms = {},
            onRegisterField = {},
            onEditProfile = {},
            onLogout = {},
            onTabSelected = {}
        )
    }
}
