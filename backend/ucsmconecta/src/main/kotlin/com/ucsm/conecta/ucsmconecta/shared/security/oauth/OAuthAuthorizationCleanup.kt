package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/** JdbcOAuth2AuthorizationService no borra nada: esta tarea elimina las autorizaciones ya vencidas. */
@Component
@EnableScheduling
class OAuthAuthorizationCleanup(private val jdbc: JdbcTemplate) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(initialDelayString = "PT10M", fixedDelayString = "PT1H")
    fun deleteExpired() {
        val deleted = jdbc.update(DELETE_EXPIRED)
        if (deleted > 0) log.info("OAuth: {} autorizaciones vencidas eliminadas", deleted)
    }

    companion object {
        /** Con refresh token manda su vencimiento; sin él, el del token de acceso; sin ninguno, el del código. */
        const val DELETE_EXPIRED = """
            DELETE FROM auth.oauth2_authorization
            WHERE COALESCE(refresh_token_expires_at, access_token_expires_at, authorization_code_expires_at) < now()
        """
    }
}
