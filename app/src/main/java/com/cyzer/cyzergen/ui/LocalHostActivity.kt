package com.cyzer.cyzergen.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.fragment.app.FragmentActivity

/**
 * The hosting [FragmentActivity], provided explicitly by [com.cyzer.cyzergen.MainActivity].
 *
 * This exists because the app overrides [androidx.compose.ui.platform.LocalContext] with a
 * locale-aware [android.content.ContextWrapper], and Compose dialogs run in a separate window
 * subcomposition. Relying on LocalActivity/LocalContext for [androidx.biometric.BiometricPrompt]
 * is therefore fragile; this CompositionLocal is stable everywhere in the tree.
 */
val LocalHostActivity = staticCompositionLocalOf<FragmentActivity?> { null }
