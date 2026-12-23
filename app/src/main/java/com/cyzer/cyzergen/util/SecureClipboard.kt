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
import java.security.MessageDigest

/**
 * Writes generated secrets to the system clipboard with the Android 13+ sensitive flag, then
 * clears the clipboard [AUTO_CLEAR_DELAY_MS] later.
 *
 * The timer lives in a process-wide scope, so it keeps running when the app is locked or in the
 * background, and it only holds a SHA-256 digest of the secret, never the plaintext.
 *
 * Android 10+ hides the clipboard contents from apps that are not in the foreground. When the
 * clipboard cannot be read, the app cannot tell whether it still holds the secret, so it clears
 * it anyway: leaving a password behind is worse than losing a later copy. When the contents are
 * readable and differ from the secret, they are left alone.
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

        val digest = sha256(text)
        autoClearJob = scope.launch {
            delay(AUTO_CLEAR_DELAY_MS)
            clearIfOwned(appContext, digest)
        }
        return true
    }

    /** Clears the clipboard unless it is readable and holds something other than our secret. */
    fun clearIfOwned(context: Context, expectedDigest: ByteArray): Boolean {
        val clipboard = context.applicationContext.getSystemService(ClipboardManager::class.java) ?: return false

        val clip = try {
            clipboard.primaryClip
        } catch (_: SecurityException) {
            null
        }
        val visible = clip != null && clip.itemCount > 0
        val currentText = if (visible) clip?.getItemAt(0)?.text?.toString() else null
        if (!shouldClear(visible, currentText, expectedDigest)) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboard.clearPrimaryClip()
        } else {
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
        return true
    }

    /**
     * Decision rule, kept free of Android types so it can be unit-tested: an unreadable clipboard is
     * cleared, a readable one only when its text is exactly the secret that was copied.
     */
    internal fun shouldClear(clipVisible: Boolean, currentText: String?, expectedDigest: ByteArray): Boolean {
        if (!clipVisible) return true
        return currentText != null && MessageDigest.isEqual(sha256(currentText), expectedDigest)
    }

    internal fun sha256(text: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
}
