package com.courtpulse.app.ui.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.LayoutDirection
import com.courtpulse.app.data.model.UserRole

/** جذر الواجهة: RTL، ولو مفيش جلسة → تسجيل الدخول، وإلا الشاشة حسب الدور النشط. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(vm: AppViewModel) {
    val session by vm.sessionFlow.collectAsState()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            color = MaterialTheme.colorScheme.background
        ) {
            val s = session
            if (s == null) {
                LoginScreen(vm)
            } else {
                BackHandler(enabled = vm.stack.isNotEmpty()) { vm.back() }
                when (val screen = vm.currentScreen) {
                    Screen.Home -> when (s.activeRole) {
                        UserRole.ADMIN -> AdminHome(vm)
                        UserRole.OWNER -> OwnerHome(vm, s.user.uid)
                        else -> PlayerHome(vm)
                    }
                    is Screen.Court -> CourtScreen(vm, screen.fieldId)
                    is Screen.OwnerCourt -> OwnerCourtScreen(vm, s.user.uid, screen.fieldId)
                    Screen.RegisterCourt -> RegisterCourtScreen(vm)
                }
            }
        }
    }
}
