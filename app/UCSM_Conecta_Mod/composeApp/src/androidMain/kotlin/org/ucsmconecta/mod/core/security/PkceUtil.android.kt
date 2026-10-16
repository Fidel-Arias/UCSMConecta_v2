package org.ucsmconecta.mod.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

actual object PkceUtil {
    actual fun generatePkcePair(): PkcePair {
        val random = SecureRandom()
        val bytes = ByteArray(64)
        random.nextBytes(bytes)
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        return PkcePair(codeVerifier = verifier, codeChallenge = challenge)
    }
}
