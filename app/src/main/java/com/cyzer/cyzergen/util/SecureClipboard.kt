package com.cyzer.cyzergen.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.cyzer.cyzergen.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Writes generated secrets to the system clipboard with the Android 13+ sensitive flag,
 * then clears the clipboard after a short delay if the app still owns its contents.
 */
object SecureClipboard {
    private const val AUTO_CLEAR_DELAY_MS = 45_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoClearJob: Job? = null

    fun copy(context: Context, text: String): Boolean {
        if (text.isEmpty()) return false

        val appContext = context.applicationContext
        val clipboard = appContext.getSystemService(ClipboardManager::class.java) ?: return false

        autoClearJob?.cancel()

        val clip = ClipData.newPlainText(appContext.getString(R.string.app_name), text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)

        autoClearJob = scope.launch {
            delay(AUTO_CLEAR_DELAY_MS)
            clearIfOwned(appContext, text)
        }
        return true
    }

    /**
     * Clears the clipboard only when it still contains [expected], so a newer copy
     * made by the user or another app is never destroyed.
     */
    fun clearIfOwned(context: Context, expected: String): Boolean {
        val appContext = context.applicationContext
        val clipboard = appContext.getSystemService(ClipboardManager::class.java) ?: return false

        val currentText = clipboard.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.text
            ?.toString()

        if (currentText != expected) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboard.clearPrimaryClip()
        } else {
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
        return true
    }
}
