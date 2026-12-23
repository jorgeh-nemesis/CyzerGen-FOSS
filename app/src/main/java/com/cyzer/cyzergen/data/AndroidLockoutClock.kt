package com.cyzer.cyzergen.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/** [LockoutClock] backed by the platform clocks and the boot counter. */
class AndroidLockoutClock(context: Context) : LockoutClock {
    private val resolver = context.applicationContext.contentResolver

    override fun wallMs(): Long = System.currentTimeMillis()

    override fun elapsedMs(): Long = SystemClock.elapsedRealtime()

    override fun bootCount(): Int =
        runCatching { Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT, 0) }.getOrDefault(0)
}
