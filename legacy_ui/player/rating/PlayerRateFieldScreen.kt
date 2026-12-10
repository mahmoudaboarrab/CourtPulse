package com.courtpulse.app.player.rating

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerTextField
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerBookingUi

private const val MAX_STARS = 5
private const val MAX_COMMENT_LENGTH = 300

/**
 * شاشة Player 9 من 11: تقييم الملعب (التصميم: 9._rate_court.html).
 * TODO(Backend): حفظ التقييم في Firestore — مفيش Collection للتقييمات في العقد المشترك حاليًا،
 * محتاج اتفاق الفريق (مثلًا: reviews/{bookingId}) قبل الربط.
 */
@Composable
fun PlayerRateFieldScreen(
    bookingId: String,
    onClose: () -> Unit,
    onSubmit: (rating: Int, comment: String) -> Unit,
    bookingUi: PlayerBookingUi? = null
) {
    val booking = remember(bookingId, bookingUi) { bookingUi ?: MockPlayerData.booking(bookingId) }
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        PlayerTopBar(
            title = "تقييم الملعب",
            subtitle = "${booking.fieldName} • ${booking.dateLabel}",
            actions = {
                IconButton(onClick = onClose) {
                    Icon(imageVector = PlayerIcons.Close, contentDescription = "إغلاق")
                }
            }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "كيف كانت تجربتك في الملعب؟",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..MAX_STARS).forEach { star ->
                    val filled = star <= rating
                    Icon(
                        imageVector = if (filled) PlayerIcons.Star else PlayerIcons.StarBorder,
                        contentDescription = "$star نجوم",
                        tint = if (filled) PlayerColors.Warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { rating = star }
                            .padding(4.dp)
                    )
                }
            }
            Text(
                text = ratingLabel(rating),
                style = MaterialTheme.typography.bodyMedium,
                color = if (rating == 0) MaterialTheme.colorScheme.onSurfaceVariant else PlayerColors.Warning
            )
            PlayerTextField(
                value = comment,
                onValueChange = { comment = it.take(MAX_COMMENT_LENGTH) },
                label = "تعليقك (اختياري)",
                placeholder = "اكتب رأيك في الأرضية، الإضاءة، والتعامل...",
                singleLine = false,
                minLines = 4,
                supportingText = "${comment.length} / $MAX_COMMENT_LENGTH",
                modifier = Modifier.fillMaxWidth()
            )
        }
        PlayerPrimaryButton(
            text = "إرسال التقييم",
            onClick = { onSubmit(rating, comment.trim()) },
            enabled = rating > 0,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(16.dp)
        )
    }
}

private fun ratingLabel(rating: Int): String = when (rating) {
    1 -> "سيئ"
    2 -> "مقبول"
    3 -> "كويس"
    4 -> "جميل جدًا"
    5 -> "ممتاز!"
    else -> "اضغط على النجوم للتقييم"
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerRateFieldScreenPreview() {
    PlayerTheme {
        PlayerRateFieldScreen(bookingId = "b3", onClose = {}, onSubmit = { _, _ -> })
    }
}
