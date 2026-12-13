package com.courtpulse.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.courtpulse.app.R
import com.courtpulse.app.notifications.InAppNotice
import androidx.navigation.toRoute
import com.courtpulse.app.ui.auth.ForgotPasswordScreen
import com.courtpulse.app.ui.auth.LoginScreen
import com.courtpulse.app.ui.auth.ProfilePhotoScreen
import com.courtpulse.app.ui.auth.ResetPasswordScreen
import com.courtpulse.app.ui.auth.SignUpScreen
import com.courtpulse.app.ui.auth.SplashScreen
import com.courtpulse.app.ui.auth.VerifyEmailScreen
import com.courtpulse.app.ui.auth.TermsScreen
import com.courtpulse.app.ui.common.LocalSnackbar
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.stateColor
import com.courtpulse.app.ui.dev.DevToolsScreen
import com.courtpulse.app.ui.owner.EditCourtScreen
import com.courtpulse.app.ui.owner.ManageSlotsScreen
import com.courtpulse.app.ui.owner.OwnerBookingsScreen
import com.courtpulse.app.ui.owner.OwnerDashboardScreen
import com.courtpulse.app.ui.owner.OwnerDashboardViewModel
import com.courtpulse.app.ui.owner.OwnerObjectionScreen
import com.courtpulse.app.ui.player.AddCourtScreen
import com.courtpulse.app.ui.player.BannedScreen
import com.courtpulse.app.ui.player.BookingSuccessScreen
import com.courtpulse.app.ui.player.CourtDetailsScreen
import com.courtpulse.app.ui.player.FavoritesScreen
import com.courtpulse.app.ui.player.HomeScreen
import com.courtpulse.app.ui.player.MyBookingsScreen
import com.courtpulse.app.ui.player.ObjectionScreen
import com.courtpulse.app.ui.player.ProfileScreen
import com.courtpulse.app.ui.player.RateScreen
import com.courtpulse.app.ui.player.SlotPickerScreen
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

// ───────────────────────────── Type-safe routes ─────────────────────────────

@Serializable data object SplashRoute
@Serializable data object TermsRoute
@Serializable data object LoginRoute
@Serializable data object SignUpRoute
@Serializable data class VerifyEmailRoute(val email: String)
@Serializable data class ForgotPasswordRoute(val email: String = "")
@Serializable data class ResetPasswordRoute(val email: String)
@Serializable data object DevToolsRoute
@Serializable data object BannedRoute

@Serializable data object HomeRoute
@Serializable data object MyBookingsRoute
@Serializable data object FavoritesRoute
@Serializable data object ProfileRoute
@Serializable data object DeviceFilesRoute
@Serializable data object OwnerRoute

@Serializable data class CourtRoute(val courtId: Long)
@Serializable data class SlotPickerRoute(val courtId: Long, val date: String? = null, val slotId: Int? = null)
@Serializable data class BookingSuccessRoute(val bookingId: Long)
@Serializable data class RateRoute(val bookingId: Long)
@Serializable data class ObjectionRoute(val bookingId: Long)
@Serializable data object AddCourtRoute
@Serializable data class OwnerBookingsRoute(val courtId: Long)
@Serializable data class ManageSlotsRoute(val courtId: Long)
@Serializable data class EditCourtRoute(val courtId: Long)
@Serializable data class OwnerObjectionRoute(val bookingId: Long)

private data class Tab(
    val route: Any,
    val label: Int,
    val icon: ImageVector,
    val iconOn: ImageVector,
    /** Destinations that keep this tab highlighted (and the bottom bar visible). */
    val group: List<KClass<*>>,
)

/**
 * Root: picks the graph from the session (auth / banned / main) and hosts the
 * snackbar + in-app notification banner shared by every screen.
 */
@Composable
fun AppRoot(vm: AppViewModel, state: AppState?) {
    val snackbar = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalSnackbar provides snackbar) {
        Box(Modifier.fillMaxSize().background(CpColors.Background)) {
            val user = state?.user
            when {
                state == null || !state.seeded -> BootScreen()
                user == null -> key("auth") { AuthNav(vm, state) }
                state.banned -> key("banned", user.id) { BannedNav(vm) }
                // Optional photo step right after the first sign-in (saved or skipped once per account).
                !user.avatarPromptDone -> key("avatar", user.id) { ProfilePhotoScreen() }
                // Keyed on the role too: when a player adds their first court the whole graph switches to the owner one.
                else -> key("main", user.id, user.isOwner) { MainNav(vm, user.isOwner) }
            }
            NoticeBanner(vm)
            SnackbarHost(
                snackbar,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding()
                    .padding(start = CpSpacing.page, end = CpSpacing.page, bottom = 88.dp),
            ) { data -> CpSnackbar(data.visuals.message) }
        }
    }
}

@Composable
private fun BootScreen() {
    Box(Modifier.fillMaxSize().background(CpColors.Surface), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.lg)) {
            IconTile(
                Icons.Outlined.SportsSoccer, CpColors.Primary, size = 80.dp, iconSize = 44.dp, shape = CpShapes.xl,
                container = CpColors.SurfaceContainer, border = CpColors.Primary.copy(alpha = 0.4f),
            )
            CircularProgressIndicator(Modifier.size(28.dp), color = CpColors.Primary, strokeWidth = 3.dp)
        }
    }
}

// ───────────────────────────── Graphs ─────────────────────────────

@Composable
private fun AuthNav(vm: AppViewModel, state: AppState) {
    val nav = rememberNavController()
    val current by rememberUpdatedState(state)
    NavHost(
        nav, startDestination = SplashRoute,
        enterTransition = { fadeIn(tween(150)) }, exitTransition = { fadeOut(tween(150)) },
    ) {
        composable<SplashRoute> {
            SplashScreen(
                onStart = { nav.navigate(if (current.settings.termsAccepted) LoginRoute else TermsRoute) },
                onToggleLanguage = vm::toggleLanguage,
                onDevTools = { nav.navigate(DevToolsRoute) },
            )
        }
        composable<TermsRoute> {
            TermsScreen(
                onBack = { nav.popBackStack() },
                onAccept = {
                    vm.acceptTerms()
                    // From the splash: continue to sign-in. From sign-up ("read the terms"): just go back.
                    if (nav.previousBackStackEntry?.destination?.hasRoute(SplashRoute::class) == true) {
                        nav.navigate(LoginRoute) { popUpTo(SplashRoute) }
                    } else {
                        nav.popBackStack()
                    }
                },
            )
        }
        composable<LoginRoute> {
            LoginScreen(
                onBack = { nav.popBackStack() },
                onSignUp = { nav.navigate(SignUpRoute) },
                onForgot = { email -> nav.navigate(ForgotPasswordRoute(email)) },
                onVerify = { email -> nav.navigate(VerifyEmailRoute(email)) },
            )
        }
        composable<SignUpRoute> {
            SignUpScreen(
                onBack = { nav.popBackStack() },
                onSignIn = { if (!nav.popBackStack(LoginRoute, inclusive = false)) nav.navigate(LoginRoute) },
                onTerms = { nav.navigate(TermsRoute) },
                onCodeSent = { email -> nav.navigate(VerifyEmailRoute(email)) },
            )
        }
        composable<VerifyEmailRoute> { entry ->
            VerifyEmailScreen(entry.toRoute<VerifyEmailRoute>().email, onBack = { nav.popBackStack() })
        }
        composable<ForgotPasswordRoute> { entry ->
            ForgotPasswordScreen(
                entry.toRoute<ForgotPasswordRoute>().email,
                onBack = { nav.popBackStack() },
                onCodeSent = { email -> nav.navigate(ResetPasswordRoute(email)) },
            )
        }
        composable<ResetPasswordRoute> { entry ->
            ResetPasswordScreen(
                entry.toRoute<ResetPasswordRoute>().email,
                onBack = { nav.popBackStack() },
                onDone = { if (!nav.popBackStack(LoginRoute, inclusive = false)) nav.navigate(LoginRoute) },
            )
        }
        composable<DevToolsRoute> { DevToolsScreen(onBack = { nav.popBackStack() }) }
    }
}

@Composable
private fun BannedNav(vm: AppViewModel) {
    val nav = rememberNavController()
    NavHost(
        nav, startDestination = BannedRoute,
        enterTransition = { fadeIn(tween(150)) }, exitTransition = { fadeOut(tween(150)) },
    ) {
        composable<BannedRoute> {
            BannedScreen(
                onObjection = { nav.navigate(ObjectionRoute(it)) },
                onTerms = { nav.navigate(TermsRoute) },
                onLogout = vm::logout,
                onDevTools = { nav.navigate(DevToolsRoute) },
            )
        }
        composable<ObjectionRoute> { ObjectionScreen(onBack = { nav.popBackStack() }) }
        composable<TermsRoute> { TermsScreen(onBack = { nav.popBackStack() }, onAccept = { nav.popBackStack() }) }
        composable<DevToolsRoute> { DevToolsScreen(onBack = { nav.popBackStack() }) }
    }
}

@Composable
private fun MainNav(vm: AppViewModel, isOwner: Boolean) {
    val nav = rememberNavController()
    val tabs = remember(isOwner) { buildTabs(isOwner) }
    val entry by nav.currentBackStackEntryAsState()
    val dest = entry?.destination
    val activeTab = tabs.firstOrNull { t -> t.group.any { dest?.hasRoute(it) == true } }
    val back: () -> Unit = { nav.popBackStack() }
    val goTab: (Any) -> Unit = { route -> nav.navigateTab(route) }

    NotificationPermissionRequest()

    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            NavHost(
                nav, startDestination = if (isOwner) OwnerRoute else HomeRoute,
                enterTransition = { fadeIn(tween(150)) }, exitTransition = { fadeOut(tween(150)) },
            ) {
                // One role per account: each graph only contains the screens of its role.
                if (!isOwner) {
                    composable<HomeRoute> {
                        HomeScreen(onCourt = { nav.navigate(CourtRoute(it)) }, onBook = { nav.navigate(SlotPickerRoute(it)) })
                    }
                    composable<MyBookingsRoute> {
                        MyBookingsScreen(
                            onRate = { nav.navigate(RateRoute(it)) },
                            onObjection = { nav.navigate(ObjectionRoute(it)) },
                            onCourt = { nav.navigate(CourtRoute(it)) },
                            onExplore = { goTab(HomeRoute) },
                        )
                    }
                    composable<FavoritesRoute> {
                        FavoritesScreen(
                            onCourt = { nav.navigate(CourtRoute(it)) },
                            onBook = { nav.navigate(SlotPickerRoute(it)) },
                            onExplore = { goTab(HomeRoute) },
                        )
                    }
                    composable<CourtRoute> { CourtDetailsScreen(onBack = back, onBook = { c, d, s -> nav.navigate(SlotPickerRoute(c, d, s)) }) }
                    composable<SlotPickerRoute> {
                        SlotPickerScreen(
                            onBack = back,
                            onBooked = { id -> nav.navigate(BookingSuccessRoute(id)) { popUpTo<SlotPickerRoute> { inclusive = true } } },
                        )
                    }
                    composable<BookingSuccessRoute> { BookingSuccessScreen(onClose = back, onMyBookings = { goTab(MyBookingsRoute) }) }
                    composable<RateRoute> { RateScreen(onBack = back) }
                    composable<ObjectionRoute> { ObjectionScreen(onBack = back) }
                } else {
                    composable<OwnerRoute> {
                        OwnerDashboardScreen(
                            onBookings = { nav.navigate(OwnerBookingsRoute(it)) },
                            onSlots = { nav.navigate(ManageSlotsRoute(it)) },
                            onEditCourt = { nav.navigate(EditCourtRoute(it)) },
                            onAddCourt = { nav.navigate(AddCourtRoute) },
                            onObjection = { nav.navigate(OwnerObjectionRoute(it)) },
                        )
                    }
                    composable<OwnerBookingsRoute> {
                        OwnerBookingsScreen(onBack = back, onObjection = { nav.navigate(OwnerObjectionRoute(it)) })
                    }
                    composable<ManageSlotsRoute> { ManageSlotsScreen(onBack = back) }
                    composable<EditCourtRoute> {
                        EditCourtScreen(onBack = back, onDeleted = { if (!nav.popBackStack<OwnerRoute>(inclusive = false)) goTab(OwnerRoute) })
                    }
                    composable<OwnerObjectionRoute> { OwnerObjectionScreen(onBack = back) }
                }
                // "سجّل ملعبك" opens the form directly, for players and owners. A player's first court flips the role
                // and AppRoot swaps to the owner graph by itself; an owner returns to the dashboard on the new court.
                composable<AddCourtRoute> {
                    AddCourtScreen(
                        onBack = back,
                        onAdded = { id ->
                            nav.previousBackStackEntry?.savedStateHandle?.set(OwnerDashboardViewModel.KEY_COURT, id)
                            back()
                        },
                    )
                }
                composable<ProfileRoute> {
                    ProfileScreen(
                        onToggleLanguage = vm::toggleLanguage,
                        onLogout = vm::logout,
                        onAddCourt = { nav.navigate(AddCourtRoute) },
                        onOwnerArea = { if (isOwner) goTab(OwnerRoute) },
                        onTerms = { nav.navigate(TermsRoute) },
                        onDevTools = { nav.navigate(DevToolsRoute) },
                        onDeviceFiles = { nav.navigate(DeviceFilesRoute) },
                    )
                }
                composable<TermsRoute> { TermsScreen(onBack = back, onAccept = back) }
                composable<DevToolsRoute> { DevToolsScreen(onBack = back) }
                composable<DeviceFilesRoute> { com.courtpulse.app.ui.player.DeviceFilesScreen(onBack = back) }
            }
        }
        if (activeTab != null) {
            CpBottomNav(tabs, activeTab) { goTab(it.route) }
        }
    }
}

/** Owner: "My courts" + Profile only. Player: Home, Bookings, Favorites, Profile. */
private fun buildTabs(isOwner: Boolean): List<Tab> {
    val profile = Tab(ProfileRoute, R.string.tab_profile, Icons.Outlined.Person, Icons.Filled.Person, listOf(ProfileRoute::class))
    return if (isOwner) {
        listOf(
            Tab(
                OwnerRoute, R.string.tab_owner, Icons.Outlined.Stadium, Icons.Filled.Stadium,
                listOf(OwnerRoute::class, OwnerBookingsRoute::class, ManageSlotsRoute::class),
            ),
            profile,
        )
    } else {
        listOf(
            Tab(HomeRoute, R.string.tab_home, Icons.Outlined.Home, Icons.Filled.Home, listOf(HomeRoute::class)),
            Tab(MyBookingsRoute, R.string.tab_bookings, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth, listOf(MyBookingsRoute::class)),
            Tab(FavoritesRoute, R.string.tab_favorites, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite, listOf(FavoritesRoute::class)),
            profile,
        )
    }
}

private fun NavHostController.navigateTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

// ───────────────────────────── Chrome ─────────────────────────────

/** `nav.fixed bottom-0 bg-surface-container-low border-t px-gutter-lg py-gutter-sm grid-cols-4/5`. */
@Composable
private fun CpBottomNav(tabs: List<Tab>, active: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(CpColors.SurfaceContainerLow).navigationBarsPadding()) {
        HDivider()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = CpSpacing.lg, vertical = CpSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
        ) {
            tabs.forEach { t ->
                val on = t == active
                val c = stateColor(if (on) CpColors.Primary else CpColors.OnSurfaceVariant)
                Column(
                    Modifier.weight(1f).clip(CpShapes.md).clickable(role = Role.Tab) { onSelect(t) }
                        .padding(vertical = CpSpacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CpSpacing.xs),
                ) {
                    Icon(if (on) t.iconOn else t.icon, null, tint = c, modifier = Modifier.size(24.dp))
                    Text(stringResource(t.label), style = CpTheme.type.labelSm, color = c, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CpSnackbar(message: String) {
    Row(
        Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHighest)
            .border(1.dp, CpColors.Outline, CpShapes.md).padding(horizontal = CpSpacing.lg, vertical = CpSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, style = CpTheme.type.bodyMd, color = CpColors.OnSurface)
    }
}

/** In-app mirror of every local "push" (visible even when notification permission is denied). */
@Composable
private fun BoxScope.NoticeBanner(vm: AppViewModel) {
    var notice by remember { mutableStateOf<InAppNotice?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(vm) {
        vm.notices.collectLatest {
            notice = it
            visible = true
            delay(4500)
            visible = false
        }
    }
    AnimatedVisibility(
        visible,
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(CpSpacing.page),
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
    ) {
        val n = notice ?: return@AnimatedVisibility
        Row(
            Modifier.fillMaxWidth().clip(CpShapes.lg).background(CpColors.SurfaceContainerHigh)
                .border(1.dp, CpColors.Primary.copy(alpha = 0.4f), CpShapes.lg)
                .clickable { visible = false }.padding(CpSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Icons.Outlined.Notifications, CpColors.Primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(n.title, style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1)
                Text(n.body, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, maxLines = 3)
            }
        }
    }
}

/** Android 13+: ask once per session for POST_NOTIFICATIONS (denial is fine: the in-app banner still shows). */
@Composable
private fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Suppress("unused")
@Composable
private fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))
