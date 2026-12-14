package com.chinacallerid

import java.io.InputStream
import java.security.MessageDigest

/** Verifies a downloaded release asset before it is passed to PackageInstaller. */
internal object ApkDigestVerifier {
    private val SHA256_HEX = Regex("^[0-9a-f]{64}$")

    fun verify(input: InputStream, expectedSha256: String) {
        require(SHA256_HEX.matches(expectedSha256)) { "更新包缺少有效的 SHA-256 校验值" }
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count > 0) digest.update(buffer, 0, count)
        }
        val actual = digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        if (!MessageDigest.isEqual(
                actual.toByteArray(Charsets.US_ASCII),
                expectedSha256.toByteArray(Charsets.US_ASCII)
            )
        ) {
            throw SecurityException("更新包 SHA-256 校验失败，已阻止安装")
        }
    }
}
