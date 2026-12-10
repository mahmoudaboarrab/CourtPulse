package com.courtpulse.app.player.navigation

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.admin.AdminScreen
import com.courtpulse.app.data.fake.FakeAccounts
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.owner.navigation.OwnerNavHost
import com.courtpulse.app.owner.navigation.OwnerRoutes
import com.courtpulse.app.player.PlayerViewModel
import com.courtpulse.app.player.auth.PlayerLoginScreen
import com.courtpulse.app.player.booking.PlayerBookingSuccessScreen
import com.courtpulse.app.player.booking.PlayerSlotSelectionScreen
import com.courtpulse.app.player.bookings.PlayerMyBookingsScreen
import com.courtpulse.app.player.components.PlayerTab
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.details.PlayerFieldDetailsScreen
import com.courtpulse.app.player.favorites.PlayerFavoritesScreen
import com.courtpulse.app.player.home.PlayerHomeScreen
import com.courtpulse.app.player.model.PlayerProfileUi
import com.courtpulse.app.player.profile.PlayerProfileScreen
import com.courtpulse.app.player.rating.PlayerRateFieldScreen
import com.courtpulse.app.player.splash.PlayerSplashScreen
import com.courtpulse.app.player.terms.PlayerTermsScreen
import com.courtpulse.app.util.DateTimeUtils

/**
 * NavHost للتطبيق كله: Player + Owner (OwnerNavHost) + Admin.
 * البيانات من PlayerViewModel (Backend: Fake أو Remote حسب BuildConfig.USE_FAKE_BACKEND).
 * المفضلة والتقييمات لسه محلية (مش في عقد الـ API).
 */
@Composable
fun PlayerNavHost(
    navController: NavHostController = rememberNavController(),
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    // اتجاه التطبيق الأصلي، عشان شاشات Owner تفضل بنفس شكلها (PlayerTheme بيفرض RTL).
    val appLayoutDirection = LocalLayoutDirection.current

    val fields by viewModel.fields.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val lastBooking by viewModel.lastBooking.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { showToast(context, it) }
    }

    var isArabic by rememberSaveable { mutableStateOf(true) }
    var favoriteIds by rememberSaveable { mutableStateOf(hashSetOf<String>() as Set<String>) }
    var ratedBookingIds by rememberSaveable { mutableStateOf(hashSetOf<String>() as Set<String>) }

    val toggleFavorite: (String) -> Unit = { fieldId ->
        favoriteIds = if (fieldId in favoriteIds) favoriteIds - fieldId else favoriteIds + fieldId
    }
    val onTabSelected: (PlayerTab) -> Unit = { tab ->
        navController.navigate(PlayerRoutes.tabRoute(tab)) {
            popUpTo(PlayerRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val goToRoleHome: (String) -> Unit = { role ->
        val destination = when (role) {
            UserRole.OWNER -> PlayerRoutes.OWNER_HOME
            UserRole.ADMIN -> PlayerRoutes.ADMIN
            else -> PlayerRoutes.HOME
        }
        navController.navigate(destination) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
    val logoutToLogin: () -> Unit = {
        viewModel.logout()
        navController.navigate(PlayerRoutes.LOGIN) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
    val openField: (String) -> Unit = { fieldId -> navController.navigate(PlayerRoutes.fieldDetails(fieldId)) }
    val bookField: (String) -> Unit = { fieldId -> navController.navigate(PlayerRoutes.slotSelection(fieldId)) }
    val openFieldOnMaps: (String) -> Unit = { fieldId ->
        fields.firstOrNull { it.id == fieldId }?.let { openMapsSearch(context, "${it.name} ${it.address}") }
    }

    PlayerTheme {
        NavHost(
            navController = navController,
            startDestination = PlayerRoutes.SPLASH
        ) {
            composable(PlayerRoutes.SPLASH) {
                PlayerSplashScreen(
                    isArabic = isArabic,
                    onToggleLanguage = { isArabic = !isArabic },
                    onStart = {
                        // لو فيه جلسة محفوظة، يدخل على طول حسب الدور.
                        val session = viewModel.sessionState.value
                        if (session != null) goToRoleHome(session.activeRole) else navController.navigate(PlayerRoutes.LOGIN)
                    }
                )
            }

            composable(PlayerRoutes.LOGIN) {
                PlayerLoginScreen(
                    onBack = { navController.popBackStack() },
                    onLoggedIn = goToRoleHome,
                    sendOtp = viewModel::sendOtp,
                    verifyOtp = viewModel::verifyOtp,
                    quickAccounts = if (BuildConfig.DEBUG && viewModel.isFakeBackend) FakeAccounts.all else emptyList(),
                    otpHint = if (viewModel.isFakeBackend) "الكود التجريبي: ${FakeAccounts.FAKE_OTP}" else null,
                    onResetData = if (viewModel.isFakeBackend) viewModel::resetFakeData else null
                )
            }

            composable(PlayerRoutes.TERMS_ACCEPT) {
                PlayerTermsScreen(
                    onBack = { navController.popBackStack() },
                    onAccept = {
                        navController.navigate(PlayerRoutes.HOME) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    showAccept = true
                )
            }

            composable(PlayerRoutes.TERMS_READ) {
                PlayerTermsScreen(
                    onBack = { navController.popBackStack() },
                    onAccept = { navController.popBackStack() },
                    showAccept = false
                )
            }

            composable(PlayerRoutes.HOME) {
                PlayerHomeScreen(
                    favoriteIds = favoriteIds,
                    onToggleFavorite = toggleFavorite,
                    onFieldClick = openField,
                    onBookField = bookField,
                    onTabSelected = onTabSelected,
                    fields = fields
                )
            }

            composable(PlayerRoutes.BOOKINGS) {
                PlayerMyBookingsScreen(
                    ratedBookingIds = ratedBookingIds,
                    onRateBooking = { bookingId -> navController.navigate(PlayerRoutes.rateField(bookingId)) },
                    onOpenMaps = openFieldOnMaps,
                    onShareWhatsApp = { message -> shareOnWhatsApp(context, message) },
                    onTabSelected = onTabSelected,
                    bookings = bookings,
                    onCancelBooking = { viewModel.cancel(it) },
                    onOpenDispute = { id, reason -> viewModel.dispute(id, reason) }
                )
            }

            composable(PlayerRoutes.FAVORITES) {
                PlayerFavoritesScreen(
                    favoriteIds = favoriteIds,
                    onToggleFavorite = toggleFavorite,
                    onFieldClick = openField,
                    onBookField = bookField,
                    onTabSelected = onTabSelected,
                    fields = fields
                )
            }

            composable(PlayerRoutes.PROFILE) {
                PlayerProfileScreen(
                    isArabic = isArabic,
                    onToggleLanguage = { isArabic = !isArabic },
                    onOpenTerms = { navController.navigate(PlayerRoutes.TERMS_READ) },
                    onRegisterField = { navController.navigate(PlayerRoutes.OWNER_MODULE) },
                    onEditProfile = { showToast(context, "تعديل الملف الشخصي قريبًا") },
                    onLogout = logoutToLogin,
                    onTabSelected = onTabSelected,
                    profile = profile ?: PlayerProfileUi(name = "", email = "", phone = "", noShowCount = 0)
                )
            }

            composable(
                route = PlayerRoutes.FIELD_DETAILS,
                arguments = listOf(navArgument(PlayerRoutes.ARG_FIELD_ID) { type = NavType.StringType })
            ) { entry ->
                val fieldId = entry.arguments?.getString(PlayerRoutes.ARG_FIELD_ID).orEmpty()
                val today = remember { DateTimeUtils.formatDate(DateTimeUtils.todayCairo()) }
                val todayFlow = remember(fieldId) { viewModel.slots(fieldId, today) }
                val todaySlots by todayFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val field = fields.firstOrNull { it.id == fieldId } ?: return@composable
                PlayerFieldDetailsScreen(
                    fieldId = fieldId,
                    isFavorite = fieldId in favoriteIds,
                    onToggleFavorite = { toggleFavorite(fieldId) },
                    onBack = { navController.popBackStack() },
                    onOpenMaps = { openFieldOnMaps(fieldId) },
                    onChooseSlot = { bookField(fieldId) },
                    field = field,
                    todaySlots = todaySlots.filter { it.isAvailable }.take(4)
                )
            }

            composable(
                route = PlayerRoutes.SLOT_SELECTION,
                arguments = listOf(navArgument(PlayerRoutes.ARG_FIELD_ID) { type = NavType.StringType })
            ) { entry ->
                val fieldId = entry.arguments?.getString(PlayerRoutes.ARG_FIELD_ID).orEmpty()
                val field = fields.firstOrNull { it.id == fieldId } ?: return@composable
                PlayerSlotSelectionScreen(
                    field = field,
                    slotsFor = { dayId -> viewModel.slots(fieldId, dayId) },
                    onBack = { navController.popBackStack() },
                    onConfirmBooking = { dayId, slotIds ->
                        viewModel.book(fieldId, dayId, slotIds) { bookingId ->
                            navController.navigate(PlayerRoutes.bookingSuccess(bookingId)) {
                                popUpTo(PlayerRoutes.HOME)
                            }
                        }
                    },
                    isSubmitting = isBusy
                )
            }

            composable(
                route = PlayerRoutes.BOOKING_SUCCESS,
                arguments = listOf(navArgument(PlayerRoutes.ARG_BOOKING_ID) { type = NavType.StringType })
            ) { entry ->
                val bookingId = entry.arguments?.getString(PlayerRoutes.ARG_BOOKING_ID).orEmpty()
                val booking = lastBooking?.takeIf { it.id == bookingId }
                    ?: bookings.firstOrNull { it.id == bookingId }
                    ?: return@composable
                PlayerBookingSuccessScreen(
                    booking = booking,
                    onCopyCode = { code -> copyToClipboard(context, code) },
                    onShareWhatsApp = { message -> shareOnWhatsApp(context, message) },
                    onBackToHome = {
                        navController.navigate(PlayerRoutes.HOME) {
                            popUpTo(PlayerRoutes.HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = PlayerRoutes.RATE_FIELD,
                arguments = listOf(navArgument(PlayerRoutes.ARG_BOOKING_ID) { type = NavType.StringType })
            ) { entry ->
                val bookingId = entry.arguments?.getString(PlayerRoutes.ARG_BOOKING_ID).orEmpty()
                PlayerRateFieldScreen(
                    bookingId = bookingId,
                    onClose = { navController.popBackStack() },
                    onSubmit = { _, _ ->
                        ratedBookingIds = ratedBookingIds + bookingId
                        showToast(context, "شكرًا لتقييمك")
                        navController.popBackStack()
                    },
                    bookingUi = bookings.firstOrNull { it.id == bookingId }
                )
            }

            composable(PlayerRoutes.OWNER_HOME) {
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        OwnerNavHost(
                            startDestination = OwnerRoutes.DASHBOARD,
                            onExit = logoutToLogin
                        )
                        SwitchAccountButton(
                            onClick = logoutToLogin,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }

            composable(PlayerRoutes.OWNER_MODULE) {
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                    OwnerNavHost(
                        startDestination = OwnerRoutes.REGISTRATION,
                        onExit = { navController.popBackStack() }
                    )
                }
            }

            composable(PlayerRoutes.ADMIN) {
                AdminScreen(onLogout = logoutToLogin)
            }
        }
    }
}

/** تسجيل خروج / تبديل الحساب (لوحة المالك مفيهاش زرار خروج). */
@Composable
private fun SwitchAccountButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.padding(4.dp)) {
        Text(text = "⇄ تبديل الحساب", color = MaterialTheme.colorScheme.primary)
    }
}

private fun showToast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("booking_code", text))
    // Android 13+ بيعرض تأكيد النسخ بنفسه.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) showToast(context, "تم نسخ كود الحجز")
}

/** يفتح واتساب بالرسالة الجاهزة، ولو مش متثبت يفتح قائمة المشاركة العادية. */
private fun shareOnWhatsApp(context: Context, message: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    try {
        context.startActivity(Intent(sendIntent).setPackage("com.whatsapp"))
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(Intent.createChooser(sendIntent, "مشاركة الحجز"))
        } catch (e: ActivityNotFoundException) {
            showToast(context, "لا يوجد تطبيق للمشاركة")
        }
    }
}

/** بنبحث بالاسم والعنوان على الخرائط. */
private fun openMapsSearch(context: Context, query: String) {
    val encoded = Uri.encode(query)
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, "geo:0,0?q=$encoded".toUri()))
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, "https://www.google.com/maps/search/?api=1&query=$encoded".toUri())
            )
        } catch (e: ActivityNotFoundException) {
            showToast(context, "لا يوجد تطبيق خرائط")
        }
    }
}
