package org.ucsmconecta.core.security

data class PkcePair(
    val codeVerifier: String,
    val codeChallenge: String
)

expect object PkceUtil {
    fun generatePkcePair(): PkcePair
}
