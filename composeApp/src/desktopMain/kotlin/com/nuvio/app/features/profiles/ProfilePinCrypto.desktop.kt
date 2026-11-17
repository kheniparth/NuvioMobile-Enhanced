package com.nuvio.app.features.profiles

import java.security.MessageDigest
import java.security.SecureRandom

internal actual object ProfilePinCrypto {
    actual fun sha256Hex(value: String): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

    actual fun secureRandomBytes(size: Int): ByteArray {
        require(size > 0) { "Random byte count must be positive" }
        return ByteArray(size).also { SecureRandom().nextBytes(it) }
    }
}
