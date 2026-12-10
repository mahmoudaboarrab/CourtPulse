package com.courtpulse.app.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.FieldStatus
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.util.DateTimeUtils
import java.time.LocalDate
import java.util.Locale
import java.time.format.TextStyle as JTextStyle

val OkGreen = Color(0xFF00E676)
val WarnAmber = Color(0xFFFFB300)
val ErrRed = Color(0xFFFF5252)
val Muted = Color(0xFF94A3B8)
private val AR: Locale = Locale.forLanguageTag("ar")

object Labels {
    fun bookingStatus(s: String) = when (s) {
        BookingStatus.CONFIRMED -> "مؤكد"
        BookingStatus.COMPLETED -> "مكتمل"
        BookingStatus.NO_SHOW -> "غياب"
        BookingStatus.DISPUTED -> "نزاع مفتوح"
        BookingStatus.CANCELLED -> "ملغي"
        else -> s
    }

    fun fieldStatus(s: String) = when (s) {
        FieldStatus.PENDING -> "قيد المراجعة"
        FieldStatus.APPROVED -> "معتمد"
        FieldStatus.REJECTED -> "مرفوض"
        else -> s
    }

    fun role(r: String?) = when (r) {
        UserRole.OWNER -> "صاحب ملعب"
        UserRole.ADMIN -> "أدمن"
        else -> "لاعب"
    }

    fun money(v: Double): String = String.format(Locale.US, "%,.0f ج.م", v)

    fun hours(h: Double): String =
        if (h % 1.0 == 0.0) h.toInt().toString() else String.format(Locale.US, "%.1f", h)
}

fun bookingStatusColor(s: String) = when (s) {
    BookingStatus.CONFIRMED -> OkGreen
    BookingStatus.COMPLETED -> Muted
    BookingStatus.DISPUTED -> WarnAmber
    else -> ErrRed
}

fun fieldStatusColor(s: String) = when (s) {
    FieldStatus.APPROVED -> OkGreen
    FieldStatus.PENDING -> WarnAmber
    else -> ErrRed
}

fun Booking.hasStarted(): Boolean = runCatching { DateTimeUtils.isInPast(date, startTime) }.getOrDefault(false)
fun Booking.canCancel(): Boolean = status == BookingStatus.CONFIRMED && !hasStarted()
fun Booking.canDispute(): Boolean = disputeResolution == null && status != BookingStatus.DISPUTED &&
    (status == BookingStatus.NO_SHOW || status == BookingStatus.COMPLETED || (status == BookingStatus.CONFIRMED && hasStarted()))
fun Booking.canMarkNoShow(): Boolean = status == BookingStatus.CONFIRMED && hasStarted() && !playerArrived

fun nextSevenDays(): List<LocalDate> {
    val today = DateTimeUtils.todayCairo()
    return (0..6).map { today.plusDays(it.toLong()) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    vm: AppViewModel,
    title: String,
    onBack: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val session by vm.sessionFlow.collectAsState()
    val me by vm.me.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val name = me?.name ?: session?.user?.name.orEmpty()
                        Text(
                            "$name • ${Labels.role(session?.activeRole)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("back")) {
                            Icon(PlayerIcons.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { vm.logout() }, modifier = Modifier.testTag("logout")) {
                        Icon(PlayerIcons.Logout, contentDescription = "تبديل الحساب")
                    }
                }
            )
        },
        bottomBar = bottomBar
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            MessageBanner(vm.message, vm.messageIsError) { vm.clearMessage() }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

@Composable
fun MessageBanner(text: String?, isError: Boolean, onDismiss: () -> Unit) {
    if (text == null) return
    val c = if (isError) ErrRed else OkGreen
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(c.copy(alpha = 0.15f))
            .border(1.dp, c, shape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("message"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = c, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(PlayerIcons.Close, contentDescription = "إغلاق", tint = c)
        }
    }
}

@Composable
fun StatusBadge(text: String, color: Color) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun DateChips(dates: List<LocalDate>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        dates.forEachIndexed { i, d ->
            val key = DateTimeUtils.formatDate(d)
            val sel = key == selected
            val fg = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Column(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { onSelect(key) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("date_$i"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (i == 0) "النهارده" else d.dayOfWeek.getDisplayName(JTextStyle.SHORT, AR),
                    color = fg,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    String.format(Locale.US, "%02d/%02d", d.dayOfMonth, d.monthValue),
                    color = fg,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun BookingCard(b: Booking, showPlayer: Boolean, actions: @Composable RowScope.() -> Unit = {}) {
    Card(
        Modifier.fillMaxWidth().testTag("booking_${b.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    b.fieldName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(Labels.bookingStatus(b.status), bookingStatusColor(b.status))
            }
            Text("${b.date} • ${b.startTime} - ${b.endTime}", style = MaterialTheme.typography.bodyMedium)
            Text("الكود: ${b.bookingCode} • ${Labels.money(b.amount)}", style = MaterialTheme.typography.bodyMedium, color = Muted)
            if (showPlayer) Text("اللاعب: ${b.playerName}", style = MaterialTheme.typography.bodySmall, color = Muted)
            b.disputeReason?.let { Text("سبب النزاع: $it", style = MaterialTheme.typography.bodySmall, color = WarnAmber) }
            b.disputeResolution?.let { Text("قرار الأدمن: $it", style = MaterialTheme.typography.bodySmall, color = OkGreen) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@Composable
fun EmptyText(text: String) {
    Text(text, color = Muted, modifier = Modifier.fillMaxWidth().padding(24.dp), style = MaterialTheme.typography.bodyMedium)
}
