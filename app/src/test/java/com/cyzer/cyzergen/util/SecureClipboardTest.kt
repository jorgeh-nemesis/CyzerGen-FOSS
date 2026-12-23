package com.cyzer.cyzergen.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureClipboardTest {
    private val digest = SecureClipboard.sha256("s3cret-Pa55")

    @Test
    fun unreadableClipboardIsClearedBecauseTheAppCannotVerifyIt() {
        assertTrue(SecureClipboard.shouldClear(clipVisible = false, currentText = null, expectedDigest = digest))
    }

    @Test
    fun readableClipboardWithOurSecretIsCleared() {
        assertTrue(SecureClipboard.shouldClear(true, "s3cret-Pa55", digest))
    }

    @Test
    fun readableClipboardWithSomethingElseIsLeftAlone() {
        assertFalse(SecureClipboard.shouldClear(true, "a link the user copied later", digest))
        assertFalse(SecureClipboard.shouldClear(true, null, digest))
    }
}
