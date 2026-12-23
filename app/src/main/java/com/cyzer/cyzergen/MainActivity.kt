package com.cyzer.cyzergen

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import com.cyzer.cyzergen.ui.screens.GeneratorViewModel
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.LocalHostActivity
import com.cyzer.cyzergen.ui.screens.LockScreen
import com.cyzer.cyzergen.ui.screens.MainScreen
import com.cyzer.cyzergen.ui.theme.CyzerGenTheme
import com.cyzer.cyzergen.util.LocaleHelper
import kotlinx.coroutines.flow.first

class MainActivity : FragmentActivity() {
    private lateinit var prefsManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Release builds hide generated secrets from screenshots, screen recordings and the
        // recents thumbnail. Debug builds leave FLAG_SECURE off for development and UI testing.
        if (!BuildConfig.DEBUG) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        prefsManager = PreferencesManager(applicationContext)

        setContent {
            val currentLocale by prefsManager.selectedLocale.collectAsState(initial = "en")
            val context = LocalContext.current
            val localizedContext = remember(context, currentLocale) {
                LocaleHelper.wrap(context, currentLocale)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalHostActivity provides this@MainActivity
            ) {
                CyzerGenTheme {
                    var isUnlocked by remember { mutableStateOf(false) }
                    var isSecurityEnabled by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(true) }

                    // Lock again whenever the app leaves the foreground, and drop the secrets held in
                    // memory so nothing generated earlier is visible after the next unlock.
                    DisposableEffect(Unit) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_STOP && isSecurityEnabled) {
                                isUnlocked = false
                                ViewModelProvider(this@MainActivity)[GeneratorViewModel::class.java].resetSession()
                            }
                        }
                        this@MainActivity.lifecycle.addObserver(observer)
                        onDispose { this@MainActivity.lifecycle.removeObserver(observer) }
                    }

                    LaunchedEffect(Unit) {
                        try {
                            val lockEnabled = prefsManager.isSecurityLockEnabled.first()
                            isSecurityEnabled = lockEnabled && prefsManager.hasPinConfigured()

                            // If the lock flag survived but the Keystore-backed PIN hash
                            // is unavailable (for example after a restore), reset the
                            // unusable lock instead of trapping the user on a screen
                            // that can never be unlocked.
                            if (lockEnabled && !isSecurityEnabled) {
                                runCatching { prefsManager.setSecurityLockEnabled(false) }
                            }

                            if (!isSecurityEnabled) isUnlocked = true
                        } finally {
                            isLoading = false
                        }
                    }

                    if (!isLoading) {
                        if (isUnlocked) MainScreen(prefsManager)
                        else LockScreen(
                            authManager = prefsManager.authManager,
                            preferencesManager = prefsManager,
                            onUnlockValidated = { isUnlocked = true }
                        )
                    }
                }
            }
        }
    }
}