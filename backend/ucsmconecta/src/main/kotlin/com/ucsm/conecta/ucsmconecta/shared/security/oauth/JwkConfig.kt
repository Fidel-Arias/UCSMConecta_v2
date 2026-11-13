package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Path

@Configuration
class JwkConfig {

    @Bean
    fun jwkSource(
        @Value("\${app.oauth2.jwk-file:/var/ucsmconecta/keys/jwk.json}") jwkFile: String
    ): JWKSource<SecurityContext> =
        ImmutableJWKSet(JWKSet(PersistentRsaKey.loadOrCreate(Path.of(jwkFile))))
}
