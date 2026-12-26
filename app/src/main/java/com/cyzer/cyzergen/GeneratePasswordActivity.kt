package com.cyzer.cyzergen

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import com.cyzer.cyzergen.contract.GeneratePasswordContract
import com.cyzer.cyzergen.data.PreferencesManager
import com.cyzer.cyzergen.ui.LocalHostActivity
import com.cyzer.cyzergen.ui.screens.GeneratePasswordScreen
import com.cyzer.cyzergen.ui.screens.GeneratorViewModel
import com.cyzer.cyzergen.ui.screens.LockScreen
import com.cyzer.cyzergen.ui.theme.CyzerGenTheme
import com.cyzer.cyzergen.ui.theme.GlassBackdropController
import com.cyzer.cyzergen.ui.theme.GlassWindowBlurRadius
import com.cyzer.cyzergen.ui.theme.LocalGlassBackdropController
import com.cyzer.cyzergen.ui.theme.cyzerAmbientBackground
import com.cyzer.cyzergen.ui.theme.rememberGlassEnabled
import com.cyzer.cyzergen.util.LocaleHelper
import kotlinx.coroutines.flow.first

/**
 * Answers the Cyzer Pass "generate a password" request.
 *
 * Authorization happens before any UI or generation: the calling package must be Cyzer Pass
 * signed with the Cyzer suite certificate, and the contract version must be supported. The
 * generated secret is returned only through the activity result (never a clipboard, log, or
 * saved instance state). If the user enabled Gen's own PIN lock, it is enforced first.
 */
class GeneratePasswordActivity : FragmentActivity() {
    private lateinit var prefsManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!authorizeCaller()) return

        enableEdgeToEdge()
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
                LocalHostActivity provides this@GeneratePasswordActivity
            ) {
                CyzerGenTheme {
                    val glassBackdrop = remember { GlassBackdropController() }
                    val glassEnabled = rememberGlassEnabled()
                    val blurModifier = if (glassEnabled && glassBackdrop.activeCount > 0) {
                        Modifier.blur(GlassWindowBlurRadius, GlassWindowBlurRadius)
                    } else {
                        Modifier
                    }
                    var isUnlocked by remember { mutableStateOf(false) }
                    var isSecurityEnabled by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(true) }

                    // Mirror MainActivity: leaving the app with the lock enabled drops the
                    // session's secrets and requires unlocking again on return.
                    DisposableEffect(Unit) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_STOP && isSecurityEnabled) {
                                isUnlocked = false
                                ViewModelProvider(this@GeneratePasswordActivity)[GeneratorViewModel::class.java]
                                    .resetSession()
                            }
                        }
                        lifecycle.addObserver(observer)
                        onDispose { lifecycle.removeObserver(observer) }
                    }

                    LaunchedEffect(Unit) {
                        try {
                            val lockEnabled = prefsManager.isSecurityLockEnabled.first()
                            isSecurityEnabled = lockEnabled && prefsManager.hasPinConfigured()
                            if (lockEnabled && !isSecurityEnabled) {
                                runCatching { prefsManager.setSecurityLockEnabled(false) }
                            }
                            if (!isSecurityEnabled) isUnlocked = true
                        } finally {
                            isLoading = false
                        }
                    }

                    CompositionLocalProvider(LocalGlassBackdropController provides glassBackdrop) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(blurModifier)
                                .cyzerAmbientBackground()
                        ) {
                            if (!isLoading) {
                                if (isUnlocked) {
                                    GeneratePasswordScreen(
                                        onUsePassword = ::deliverPassword,
                                        onCancel = { finish() }
                                    )
                                } else {
                                    LockScreen(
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
        }
    }

    private fun authorizeCaller(): Boolean {
        if (!GeneratePasswordContract.isTrustedCaller(applicationContext, callingPackage)) {
            finishWithError(GeneratePasswordContract.ERROR_NOT_AUTHORIZED)
            return false
        }
        val version = intent?.getIntExtra(GeneratePasswordContract.EXTRA_CONTRACT_VERSION, -1) ?: -1
        if (intent?.action != GeneratePasswordContract.ACTION_GENERATE_PASSWORD ||
            !GeneratePasswordContract.isSupportedRequest(version)
        ) {
            finishWithError(GeneratePasswordContract.ERROR_UNSUPPORTED_VERSION)
            return false
        }
        return true
    }

    private fun finishWithError(error: String) {
        setResult(
            RESULT_CANCELED,
            Intent().putExtra(GeneratePasswordContract.EXTRA_ERROR, error)
        )
        finish()
    }

    private fun deliverPassword(password: String) {
        if (password.isEmpty()) return
        val data = Intent()
            .putExtra(GeneratePasswordContract.EXTRA_GENERATED_PASSWORD, password)
            .putExtra(
                GeneratePasswordContract.EXTRA_CONTRACT_VERSION,
                GeneratePasswordContract.CONTRACT_VERSION
            )
        setResult(RESULT_OK, data)
        finish()
    }
}
