package com.courtpulse.app.ui.common

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.R
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.hourText
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

// ───────────────────────────── Composition locals ─────────────────────────────

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }
val LocalSnackbar = staticCompositionLocalOf<SnackbarHostState> { error("SnackbarHostState not provided") }

/** The current time (epoch ms), refreshed every 30 s by AppViewModel. */
val LocalNow = compositionLocalOf { System.currentTimeMillis() }

// ───────────────────────────── One-shot UI events ─────────────────────────────

sealed interface UiMessage {
    data class Text(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiMessage
    data class Error(val code: ErrorCode) : UiMessage
}

/** Screen data that comes from the backend. [Failed] keeps the reason so the retry card can say what went wrong. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Failed(val code: ErrorCode) : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
}

@StringRes
fun ErrorCode.messageRes(): Int = when (this) {
    ErrorCode.NETWORK -> R.string.err_network
    ErrorCode.SERVER_ERROR -> R.string.err_server
    ErrorCode.UNEXPECTED_RESPONSE -> R.string.err_unexpected
    ErrorCode.UNKNOWN -> R.string.err_unknown
    ErrorCode.UNAUTHORIZED -> R.string.err_unauthorized
    ErrorCode.NOT_SIGNED_IN -> R.string.err_not_signed_in
    ErrorCode.ACCOUNT_DISABLED -> R.string.err_account_disabled
    ErrorCode.FORBIDDEN -> R.string.err_forbidden
    ErrorCode.NOT_FOUND -> R.string.err_not_found
    ErrorCode.VALIDATION -> R.string.err_validation
    ErrorCode.TOO_MANY_REQUESTS -> R.string.err_too_many_requests
    ErrorCode.INVALID_STATE -> R.string.err_invalid_state
    ErrorCode.SLOT_TAKEN -> R.string.err_slot_taken
    ErrorCode.SLOT_CLOSED -> R.string.err_slot_closed
    ErrorCode.SLOT_PAST -> R.string.err_slot_past
    ErrorCode.TOO_MANY_PENDING -> R.string.err_too_many_pending
    ErrorCode.BOOKING_CANNOT_BE_CANCELLED -> R.string.err_cancel_not_allowed
    ErrorCode.BOOKING_ALREADY_STARTED -> R.string.err_booking_started
    ErrorCode.COURT_HAS_UPCOMING_BOOKINGS -> R.string.err_court_has_bookings
    ErrorCode.PHOTOS_LIMIT -> R.string.apply_err_photos
    ErrorCode.PHOTO_TOO_LARGE -> R.string.err_photo_too_large
    ErrorCode.INVALID_MAPS_LINK -> R.string.err_invalid_maps_link
    ErrorCode.INVALID_PHONE -> R.string.err_invalid_phone
    ErrorCode.PHONE_ALREADY_EXISTS -> R.string.err_phone_exists
    ErrorCode.WEAK_PASSWORD -> R.string.err_weak_password
    ErrorCode.PASSWORDS_DONT_MATCH -> R.string.err_passwords_mismatch
    ErrorCode.INVALID_CREDENTIALS -> R.string.err_invalid_credentials
    ErrorCode.NAME_REQUIRED -> R.string.err_name_required
}

/** Base ViewModel: runs one action at a time, turns [CpException]s into snackbar messages. */
abstract class CpViewModel : ViewModel() {
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _busy = MutableStateFlow<String?>(null)
    /** Tag of the running action (null = idle). */
    val busy: StateFlow<String?> = _busy.asStateFlow()

    protected fun message(m: UiMessage) {
        _messages.tryEmit(m)
    }

    protected fun toast(@StringRes id: Int, vararg args: Any) = message(UiMessage.Text(id, args.toList()))

    protected fun action(
        tag: String = "main",
        onError: (ErrorCode) -> Unit = {},
        silentErrors: Set<ErrorCode> = emptySet(),
        block: suspend () -> Unit,
    ) {
        if (_busy.value != null) return
        _busy.value = tag
        viewModelScope.launch {
            try {
                block()
            } catch (e: CpException) {
                if (e.code !in silentErrors) message(UiMessage.Error(e.code))
                onError(e.code)
            } finally {
                _busy.value = null
            }
        }
    }

    /** Loads screen data: Loading → Ready(value) or Failed(code). Call again for the retry button. */
    protected fun <T> load(into: MutableStateFlow<Load<T>>, block: suspend () -> T): Job =
        viewModelScope.launch {
            into.value = Load.Loading
            into.value = try {
                Load.Ready(block())
            } catch (e: CpException) {
                Load.Failed(e.code)
            }
        }
}

@Composable
fun CollectMessages(vm: CpViewModel) {
    val snackbar = LocalSnackbar.current
    val resources = LocalResources.current
    LaunchedEffect(vm, resources) {
        vm.messages.collect { m ->
            val text = when (m) {
                is UiMessage.Text -> resources.getString(m.id, *m.args.toTypedArray())
                is UiMessage.Error -> resources.getString(m.code.messageRes())
            }
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(text)
            }
        }
    }
}

// ───────────────────────────── Labels ─────────────────────────────

@Composable
fun priceLabel(price: Int): String = stringResource(R.string.price_egp, price)

/** The area name comes from the server (Arabic). */
fun areaLabel(area: Area): String = area.name

/** "المعادي" (the backend has no court format). */
fun courtSubtitle(court: Court): String = areaLabel(court.area)

/** "16:00 – 23:00", null when the court was loaded without its working hours. */
fun Court.hoursRange(): String? = hours?.let { hourText(it.openHour) + " – " + hourText(it.closeHour) }

@Composable
fun workingHoursLabel(court: Court): String? =
    court.hoursRange()?.let { stringResource(R.string.working_hours_daily, it) }

/** Same cancellation policy for every court: free until the match starts (server rule). */
@Composable
fun cancellationPolicyLabel(): String = stringResource(R.string.policy_cancel_body_court)

/** "الإثنين 07 ديسمبر • 21:00 – 22:00" */
@Composable
fun bookingWhen(b: Booking): String {
    val lang = LocalAppLanguage.current
    return TimeUtils.fullDay(b.date, lang) + " • " + b.timeRange
}

@Composable
fun bookingShareText(b: Booking): String {
    val lang = LocalAppLanguage.current
    return stringResource(
        R.string.share_booking_text,
        b.court.name,
        TimeUtils.fullDay(b.date, lang),
        b.timeRange,
        b.court.address.orEmpty(),
        stringResource(R.string.price_egp, b.price),
    )
}

// ───────────────────────────── Intents ─────────────────────────────

fun mapsUrl(lat: Double, lng: Double): String =
    String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", lat, lng)

/** A booking only carries the court address, not its coordinates, so the map opens a search for that address. */
fun mapsSearchUrl(query: String): String = "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query)

object Intents {
    private fun Context.launch(intent: Intent): Boolean = try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    fun openMaps(context: Context, lat: Double, lng: Double) =
        context.launch(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl(lat, lng))))

    fun openMapsSearch(context: Context, query: String) =
        context.launch(Intent(Intent.ACTION_VIEW, Uri.parse(mapsSearchUrl(query))))

    fun shareWhatsApp(context: Context, text: String): Boolean {
        val uri = Uri.parse("https://wa.me/?text=" + Uri.encode(text))
        return context.launch(Intent(Intent.ACTION_VIEW, uri)) ||
            context.launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
    }

    /** Opens the dialer with [phone] typed in (the user still has to press call). */
    fun dial(context: Context, phone: String) =
        context.launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))

    fun copy(context: Context, label: String, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun email(context: Context, address: String, subject: String) =
        context.launch(
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")).putExtra(Intent.EXTRA_SUBJECT, subject),
        )
}

// ───────────────────────────── Dialogs & sheets ─────────────────────────────

/** Bottom-sheet modal as in the HTML (surface-container, rounded-t-xl, handle, scrim). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CpBottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = CpColors.SurfaceContainer,
        contentColor = CpColors.OnSurface,
        scrimColor = CpColors.Scrim.copy(alpha = 0.7f),
        shape = CpShapes.sheet,
        dragHandle = {
            Box(
                Modifier.padding(top = CpSpacing.md).width(48.dp).height(6.dp).clip(CpShapes.full).background(CpColors.Outline),
            )
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            content = content,
        )
    }
}

@Composable
fun CpDialog(
    title: String,
    onDismiss: () -> Unit,
    body: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(CpShapes.xl).background(CpColors.SurfaceContainer)
                .border(1.dp, CpColors.Outline, CpShapes.xl).padding(CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(title, style = CpTheme.type.headlineMd, color = CpColors.OnSurface)
            if (body != null) Text(body, style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
            content()
        }
    }
}
