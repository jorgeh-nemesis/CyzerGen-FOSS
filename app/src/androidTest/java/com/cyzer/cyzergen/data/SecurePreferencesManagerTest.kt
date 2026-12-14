package com.cyzer.cyzergen.data

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*
import org.junit.Before

@RunWith(AndroidJUnit4::class)
class SecurePreferencesManagerTest {
    private lateinit var manager: SecurePreferencesManager

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        manager = SecurePreferencesManager(context)
        manager.clearPin()
    }

    @Test
    fun testPinVerification() {
        val pin = "1234"
        manager.savePinHash(pin)
        assertTrue(manager.verifyPin(pin))
        assertFalse(manager.verifyPin("4321"))
    }

    @Test
    fun testLeadingZeros() {
        val pin = "0012"
        manager.savePinHash(pin)
        assertTrue(manager.verifyPin(pin))
    }

    @Test
    fun testClearPin() {
        manager.savePinHash("1234")
        assertTrue(manager.hasPin())
        manager.clearPin()
        assertFalse(manager.hasPin())
    }
}
