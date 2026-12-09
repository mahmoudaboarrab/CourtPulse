package com.courtpulse.app.owner.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.courtpulse.app.owner.bookings.OwnerBookingsScreen
import com.courtpulse.app.owner.dashboard.OwnerDashboardScreen
import com.courtpulse.app.owner.editfield.EditFieldScreen
import com.courtpulse.app.owner.noshow.NoShowScreen
import com.courtpulse.app.owner.registration.OwnerRegistrationScreen
import com.courtpulse.app.owner.slots.ManageSlotsScreen
import com.courtpulse.app.util.DateTimeUtils
import java.time.LocalDate

/**
 * NavHost الخاص بشاشات Owner الست فقط (هذا الملف لا يلمس Player Module).
 * نقطة البداية: OwnerDashboardScreen (لا يوجد منطق تسجيل دخول/تحقق جلسة هنا؛
 * خارج حدود مهمة Navigation الحالية — Owner مفترَض بالفعل مسجّل دخوله قبل الوصول لهذا NavHost).
 *
 * كل التنقل يعتمد فقط على الـ callbacks الموجودة أصلًا في كل شاشة (onNavigateToX،
 * onOpenDispute، onSaved، onRegistered، onBack) — لا تعديل على منطق أي شاشة أو ViewModel.
 */
@Composable
fun OwnerNavHost(
    navController: NavHostController = rememberNavController(),
    // افتراضيًا Dashboard زي ما كان؛ Player Profile بيفتح Owner على REGISTRATION مباشرة.
    startDestination: String = OwnerRoutes.DASHBOARD,
    // بيتنادى لما مفيش شاشة Owner نرجع لها (مثلاً بعد التسجيل لو REGISTRATION هي البداية).
    onExit: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(OwnerRoutes.DASHBOARD) {
            OwnerDashboardScreen(
                onNavigateToBookings = {
                    navController.navigate(OwnerRoutes.BOOKINGS)
                },
                onNavigateToSlots = { fieldId ->
                    navController.navigate(
                        OwnerRoutes.manageSlots(fieldId = fieldId, initialDate = todayAsInitialDate())
                    )
                },
                onNavigateToEditField = { fieldId ->
                    navController.navigate(OwnerRoutes.editField(fieldId))
                },
                onNavigateToRegistration = {
                    navController.navigate(OwnerRoutes.REGISTRATION)
                }
            )
        }

        composable(OwnerRoutes.BOOKINGS) {
            OwnerBookingsScreen(
                onOpenDispute = {
                    // Option A المعتمدة: التنقل فقط لـ NoShowScreen بدون تمرير bookingId —
                    // NoShowScreen لم تُعدَّل، المالك يدخل كود الحجز يدويًا هناك كما كان.
                    navController.navigate(OwnerRoutes.NO_SHOW)
                }
            )
        }

        composable(
            route = OwnerRoutes.MANAGE_SLOTS,
            arguments = listOf(
                navArgument(OwnerRoutes.ARG_FIELD_ID) { type = NavType.StringType },
                navArgument(OwnerRoutes.ARG_INITIAL_DATE) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val fieldId = backStackEntry.arguments?.getString(OwnerRoutes.ARG_FIELD_ID).orEmpty()
            val initialDate = backStackEntry.arguments?.getString(OwnerRoutes.ARG_INITIAL_DATE).orEmpty()
            ManageSlotsScreen(
                fieldId = fieldId,
                initialDate = initialDate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = OwnerRoutes.EDIT_FIELD,
            arguments = listOf(
                navArgument(OwnerRoutes.ARG_FIELD_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val fieldId = backStackEntry.arguments?.getString(OwnerRoutes.ARG_FIELD_ID).orEmpty()
            EditFieldScreen(
                fieldId = fieldId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(OwnerRoutes.REGISTRATION) {
            OwnerRegistrationScreen(
                onRegistered = { if (!navController.popBackStack()) onExit() }
            )
        }

        composable(OwnerRoutes.NO_SHOW) {
            NoShowScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}

/**
 * قيمة افتراضية لـ initialDate عند التنقل من Dashboard إلى Manage Slots.
 * Dashboard الحالي لا يعرض اختيار تاريخ قبل الانتقال (خارج نطاق Navigation الحالية)،
 * فنستخدم تاريخ اليوم بصيغة yyyy-MM-dd المعتمدة بالمشروع (DateTimeUtils) كقيمة بداية منطقية؛
 * المالك يقدر يغيّرها من داخل ManageSlotsScreen نفسها (حقل التاريخ موجود فيها أصلًا).
 */
private fun todayAsInitialDate(): String = DateTimeUtils.formatDate(LocalDate.now())
