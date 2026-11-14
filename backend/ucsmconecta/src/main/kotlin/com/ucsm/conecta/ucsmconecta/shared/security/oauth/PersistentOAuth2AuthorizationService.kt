package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.slf4j.LoggerFactory
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import java.security.Principal

/**
 * Guarda las autorizaciones (códigos, tokens de acceso y refresh tokens) en PostgreSQL vía [delegate]
 * para que sobrevivan a reinicios y las compartan varias instancias.
 *
 * Spring serializaría el usuario autenticado completo (CustomUserDetails, con el hash de la contraseña).
 * En su lugar se guarda solo el nombre de usuario y, al leer, se vuelve a cargar el usuario de la BD:
 * así la contraseña no llega a la tabla y, al renovar, los roles son los actuales y una cuenta
 * desactivada ya no puede renovar.
 */
class PersistentOAuth2AuthorizationService(
    private val delegate: OAuth2AuthorizationService,
    private val userDetailsService: UserDetailsService
) : OAuth2AuthorizationService {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun save(authorization: OAuth2Authorization) {
        val principal = authorization.getAttribute<Any>(PRINCIPAL_ATTRIBUTE)
        val slim = if (principal == null) authorization else OAuth2Authorization.from(authorization)
            .attribute(
                PRINCIPAL_ATTRIBUTE,
                UsernamePasswordAuthenticationToken.authenticated(
                    authorization.principalName, null, listOf(SimpleGrantedAuthority("AUTHENTICATED"))
                )
            )
            .build()
        delegate.save(slim)
    }

    override fun remove(authorization: OAuth2Authorization) = delegate.remove(authorization)

    override fun findById(id: String): OAuth2Authorization? = delegate.findById(id)?.let(::rehydrate)

    override fun findByToken(token: String, tokenType: OAuth2TokenType?): OAuth2Authorization? =
        delegate.findByToken(token, tokenType)?.let(::rehydrate)

    private fun rehydrate(authorization: OAuth2Authorization): OAuth2Authorization? {
        if (authorization.getAttribute<Any>(PRINCIPAL_ATTRIBUTE) == null) return authorization
        val user = try {
            userDetailsService.loadUserByUsername(authorization.principalName)
        } catch (_: UsernameNotFoundException) {
            // cuenta inexistente o desactivada: la autorización deja de servir y la app pedirá iniciar sesión
            log.info("Autorización descartada: el usuario ya no está activo")
            return null
        }
        return OAuth2Authorization.from(authorization)
            .attribute(PRINCIPAL_ATTRIBUTE, UsernamePasswordAuthenticationToken.authenticated(user, null, user.authorities))
            .build()
    }

    private companion object {
        val PRINCIPAL_ATTRIBUTE: String = Principal::class.java.name
    }
}
