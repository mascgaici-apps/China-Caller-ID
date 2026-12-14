package com.chinacallerid

import java.io.ByteArrayInputStream
import org.junit.Assert.fail
import org.junit.Test

class ApkDigestVerifierTest {
    @Test
    fun acceptsMatchingSha256() {
        ApkDigestVerifier.verify(
            ByteArrayInputStream("abc".toByteArray()),
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        )
    }

    @Test(expected = SecurityException::class)
    fun rejectsModifiedDownload() {
        ApkDigestVerifier.verify(
            ByteArrayInputStream("abd".toByteArray()),
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingOrMalformedExpectedDigest() {
        ApkDigestVerifier.verify(ByteArrayInputStream(byteArrayOf(1, 2, 3)), "not-a-digest")
    }
}
