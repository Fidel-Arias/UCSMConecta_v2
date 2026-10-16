package org.ucsmconecta.mod.core.security

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataWithBytes
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.dataUsingEncoding
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault

actual object PkceUtil {
    @OptIn(ExperimentalForeignApi::class)
    actual fun generatePkcePair(): PkcePair {
        val randomBytes = ByteArray(64)
        randomBytes.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, 64.toULong(), pinned.addressOf(0))
        }

        val verifier = toBase64Url(randomBytes)
        val verifierBytes = (verifier as NSString).dataUsingEncoding(NSUTF8StringEncoding)
            ?: NSData()

        val digest = ByteArray(CC_SHA256_DIGEST_LENGTH)
        digest.usePinned { pinnedDigest ->
            CC_SHA256(verifierBytes.bytes, verifierBytes.length.toUInt(), pinnedDigest.addressOf(0).reinterpret())
        }

        val challenge = toBase64Url(digest)
        return PkcePair(codeVerifier = verifier, codeChallenge = challenge)
    }

    private fun toBase64Url(bytes: ByteArray): String {
        @OptIn(ExperimentalForeignApi::class)
        val data = bytes.usePinned { pinned ->
            NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
        }
        val base64 = data.base64EncodedStringWithOptions(0UL)
        return base64
            .replace("+", "-")
            .replace("/", "_")
            .replace("=", "")
    }
}
