package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.util.UUID

@Configuration
class JwkConfig {

    @Bean
    fun jwkSource(): JWKSource<SecurityContext> {

        val keyPair = generateRsaKey()

        val publicKey =
            keyPair.public as RSAPublicKey

        val privateKey =
            keyPair.private as RSAPrivateKey

        val rsaKey =
            RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(UUID.randomUUID().toString())
                .build()

        return ImmutableJWKSet(
            JWKSet(rsaKey)
        )
    }

    private fun generateRsaKey(): KeyPair {

        val generator =
            KeyPairGenerator.getInstance("RSA")

        generator.initialize(2048)

        return generator.generateKeyPair()
    }
}