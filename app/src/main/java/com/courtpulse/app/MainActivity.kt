package com.courtpulse.app

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.core.withLanguage
import com.courtpulse.app.data.storage.SharedFilesRepository
import com.courtpulse.app.notifications.Notifier
import com.courtpulse.app.ui.AppRoot
import com.courtpulse.app.ui.AppViewModel
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.LocalNow
import com.courtpulse.app.ui.theme.CourtPulseTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single activity. The language is applied in [attachBaseContext] (strings + layout direction);
 * when the user switches language the activity is recreated, which flips RTL/LTR instantly
 * while keeping the navigation back stack.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var sharedFiles: SharedFilesRepository

    private var appliedLanguage: AppLanguage = AppLanguage.AR

    override fun attachBaseContext(newBase: Context) {
        appliedLanguage = SettingsStore.readLanguageBlocking(newBase)
        super.attachBaseContext(newBase.withLanguage(appliedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = hiltViewModel()
            val state by vm.state.collectAsStateWithLifecycle()
            val wanted = state?.settings?.language
            LaunchedEffect(wanted) {
                if (wanted != null && wanted != appliedLanguage) {
                    notifier.createChannels(wanted)
                    recreate()
                }
            }
            CourtPulseTheme(appliedLanguage) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (appliedLanguage == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalAppLanguage provides appliedLanguage,
                    LocalNow provides (state?.now ?: System.currentTimeMillis()),
                ) {
                    AppRoot(vm, state)
                }
            }
        }
    }

    /**
     * App start and every return to the app: check the shared files again, so a receipt or the data file
     * deleted / renamed / edited by hand in the Files app is detected (never crashes; see SharedFilesRepository).
     */
    override fun onResume() {
        super.onResume()
        sharedFiles.refreshInBackground()
    }
}
