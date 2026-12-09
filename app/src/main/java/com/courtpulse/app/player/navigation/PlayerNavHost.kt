package com.courtpulse.app.player.navigation

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.net.toUri
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.courtpulse.app.owner.navigation.OwnerNavHost
import com.courtpulse.app.owner.navigation.OwnerRoutes
import com.courtpulse.app.player.auth.PlayerLoginScreen
import com.courtpulse.app.player.booking.PlayerBookingSuccessScreen
import com.courtpulse.app.player.booking.PlayerSlotSelectionScreen
import com.courtpulse.app.player.bookings.PlayerMyBookingsScreen
import com.courtpulse.app.player.components.PlayerTab
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.details.PlayerFieldDetailsScreen
import com.courtpulse.app.player.favorites.PlayerFavoritesScreen
import com.courtpulse.app.player.home.PlayerHomeScreen
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.profile.PlayerProfileScreen
import com.courtpulse.app.player.rating.PlayerRateFieldScreen
import com.courtpulse.app.player.splash.PlayerSplashScreen
import com.courtpulse.app.player.terms.PlayerTermsScreen

/**
 * NavHost لشاشات Player الـ 11 بـ Mock Data (مرحلة اختبار الشاشات قبل ربط الـ Backend).
 * الحالة (المفضلة / التقييمات / اللغة) محلية هنا بس — TODO(Backend): نقلها لـ ViewModels + Firestore.
 * "سجّل ملعبك" من البروفايل بيفتح Owner Module (OwnerNavHost) على شاشة تسجيل الملعب.
 */
@Composable
fun PlayerNavHost(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    // اتجاه التطبيق الأصلي، عشان شاشات Owner تفضل بنفس شكلها (PlayerTheme بيفرض RTL).
    val appLayoutDirection = LocalLayoutDirection.current

    var isArabic by rememberSaveable { mutableStateOf(true) }
    var favoriteIds by rememberSaveable {
        mutableStateOf(MockPlayerData.fields.filter { it.isFavorite }.map { it.id }.toHashSet() as Set<String>)
    }
    var ratedBookingIds by rememberSaveable {
        mutableStateOf(MockPlayerData.bookings.filter { it.isRated }.map { it.id }.toHashSet() as Set<String>)
    }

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
    val openField: (String) -> Unit = { fieldId -> navController.navigate(PlayerRoutes.fieldDetails(fieldId)) }
    val bookField: (String) -> Unit = { fieldId -> navController.navigate(PlayerRoutes.slotSelection(fieldId)) }
    val openFieldOnMaps: (String) -> Unit = { fieldId ->
        val field = MockPlayerData.field(fieldId)
        openMapsSearch(context, "${field.name} ${field.address}")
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
                    onStart = { navController.navigate(PlayerRoutes.LOGIN) }
                )
            }

            composable(PlayerRoutes.LOGIN) {
                PlayerLoginScreen(
                    onBack = { navController.popBackStack() },
                    onLoggedIn = { navController.navigate(PlayerRoutes.TERMS_ACCEPT) },
                    onOwnerLoggedIn = {
                        navController.navigate(PlayerRoutes.OWNER_HOME) {
                            popUpTo(PlayerRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(PlayerRoutes.TERMS_ACCEPT) {
                PlayerTermsScreen(
                    onBack = { navController.popBackStack() },
                    onAccept = {
                        navController.navigate(PlayerRoutes.HOME) {
                            popUpTo(PlayerRoutes.SPLASH) { inclusive = true }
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
                    onTabSelected = onTabSelected
                )
            }

            composable(PlayerRoutes.BOOKINGS) {
                PlayerMyBookingsScreen(
                    ratedBookingIds = ratedBookingIds,
                    onRateBooking = { bookingId -> navController.navigate(PlayerRoutes.rateField(bookingId)) },
                    onOpenMaps = openFieldOnMaps,
                    onShareWhatsApp = { message -> shareOnWhatsApp(context, message) },
                    onTabSelected = onTabSelected
                )
            }

            composable(PlayerRoutes.FAVORITES) {
                PlayerFavoritesScreen(
                    favoriteIds = favoriteIds,
                    onToggleFavorite = toggleFavorite,
                    onFieldClick = openField,
                    onBookField = bookField,
                    onTabSelected = onTabSelected
                )
            }

            composable(PlayerRoutes.PROFILE) {
                PlayerProfileScreen(
                    isArabic = isArabic,
                    onToggleLanguage = { isArabic = !isArabic },
                    onOpenTerms = { navController.navigate(PlayerRoutes.TERMS_READ) },
                    onRegisterField = { navController.navigate(PlayerRoutes.OWNER_MODULE) },
                    onEditProfile = { showToast(context, "تعديل الملف الشخصي قريبًا") },
                    onLogout = {
                        navController.navigate(PlayerRoutes.SPLASH) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    onTabSelected = onTabSelected
                )
            }

            composable(
                route = PlayerRoutes.FIELD_DETAILS,
                arguments = listOf(navArgument(PlayerRoutes.ARG_FIELD_ID) { type = NavType.StringType })
            ) { entry ->
                val fieldId = entry.arguments?.getString(PlayerRoutes.ARG_FIELD_ID).orEmpty()
                PlayerFieldDetailsScreen(
                    fieldId = fieldId,
                    isFavorite = fieldId in favoriteIds,
                    onToggleFavorite = { toggleFavorite(fieldId) },
                    onBack = { navController.popBackStack() },
                    onOpenMaps = { openFieldOnMaps(fieldId) },
                    onChooseSlot = { bookField(fieldId) }
                )
            }

            composable(
                route = PlayerRoutes.SLOT_SELECTION,
                arguments = listOf(navArgument(PlayerRoutes.ARG_FIELD_ID) { type = NavType.StringType })
            ) { entry ->
                val fieldId = entry.arguments?.getString(PlayerRoutes.ARG_FIELD_ID).orEmpty()
                PlayerSlotSelectionScreen(
                    fieldId = fieldId,
                    onBack = { navController.popBackStack() },
                    onConfirmBooking = { dayId, slotIds ->
                        if (slotIds.isNotEmpty()) {
                            navController.navigate(PlayerRoutes.bookingSuccess(fieldId, dayId, slotIds))
                        }
                    }
                )
            }

            composable(
                route = PlayerRoutes.BOOKING_SUCCESS,
                arguments = listOf(
                    navArgument(PlayerRoutes.ARG_FIELD_ID) { type = NavType.StringType },
                    navArgument(PlayerRoutes.ARG_DAY_ID) { type = NavType.StringType },
                    navArgument(PlayerRoutes.ARG_SLOT_IDS) { type = NavType.StringType }
                )
            ) { entry ->
                val args = entry.arguments
                PlayerBookingSuccessScreen(
                    fieldId = args?.getString(PlayerRoutes.ARG_FIELD_ID).orEmpty(),
                    dayId = args?.getString(PlayerRoutes.ARG_DAY_ID).orEmpty(),
                    slotIds = PlayerRoutes.parseSlotIds(args?.getString(PlayerRoutes.ARG_SLOT_IDS).orEmpty()),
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
                    }
                )
            }

            composable(PlayerRoutes.OWNER_HOME) {
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                    OwnerNavHost(
                        startDestination = OwnerRoutes.DASHBOARD,
                        onExit = { navController.popBackStack() }
                    )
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
        }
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

/** الـ Mock Data مفيهاش إحداثيات، فبنبحث بالاسم والعنوان على الخرائط. */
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
