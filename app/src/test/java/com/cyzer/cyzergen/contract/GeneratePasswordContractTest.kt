package com.cyzer.cyzergen.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratePasswordContractTest {

    @Test
    fun sha256HexMatchesKnownVector() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256Hex("abc".toByteArray(Charsets.UTF_8))
        )
    }

    @Test
    fun certificatePinningComparesAgainstTheSuiteCertificate() {
        // "abc" is not the suite cert, so it must never be accepted.
        assertFalse(matchesSuiteCertificate("abc".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun onlyTheDeclaredContractVersionIsSupported() {
        assertTrue(GeneratePasswordContract.isSupportedRequest(GeneratePasswordContract.CONTRACT_VERSION))
        assertFalse(GeneratePasswordContract.isSupportedRequest(0))
        assertFalse(GeneratePasswordContract.isSupportedRequest(GeneratePasswordContract.CONTRACT_VERSION + 1))
        assertFalse(GeneratePasswordContract.isSupportedRequest(-1))
    }

    @Test
    fun contractNamesItsCallerPackageAndErrorCodes() {
        assertEquals("com.cyzer.cyzerpass", GeneratePasswordContract.CALLER_PACKAGE)
        assertEquals("com.cyzer.cyzergen.action.GENERATE_PASSWORD", GeneratePasswordContract.ACTION_GENERATE_PASSWORD)
        assertEquals(64, GeneratePasswordContract.SUITE_CERT_SHA256.length)
        assertEquals("not_authorized", GeneratePasswordContract.ERROR_NOT_AUTHORIZED)
        assertEquals("unsupported_version", GeneratePasswordContract.ERROR_UNSUPPORTED_VERSION)
    }
}
