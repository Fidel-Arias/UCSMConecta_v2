package com.ucsm.conecta.ucsmconecta.shared.security

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import java.util.UUID

class CustomUserDetails(
    val userCode: UUID,
    val personCode: UUID,

    val email: String?,
    val documentNumber: String,

    val names: String,
    val paternalSurname: String,
    val maternalSurname: String?,

    private val identifier: String,
    // @Transient: la sesión se guarda en disco al reiniciar y el hash de la contraseña no debe ir ahí
    @Transient
    private val passwordHash: String,

    private val enabled: Boolean,
    private val accountNonLocked: Boolean,

    val roles: Set<String>
) : UserDetails {

    override fun getAuthorities(): Collection<GrantedAuthority> {
        val authorities = mutableSetOf<GrantedAuthority>()
        for (role in roles) {
            val cleanRole = role.removePrefix("ROLE_")
            authorities.add(SimpleGrantedAuthority("ROLE_$cleanRole"))
            authorities.add(SimpleGrantedAuthority(cleanRole))
        }
        return authorities
    }

    override fun getPassword(): String =
        passwordHash

    override fun getUsername(): String =
        identifier

    override fun isEnabled(): Boolean =
        enabled

    override fun isAccountNonExpired(): Boolean =
        true

    override fun isAccountNonLocked(): Boolean =
        accountNonLocked

    override fun isCredentialsNonExpired(): Boolean =
        true

    fun fullName(): String {
        return listOfNotNull(
            names,
            paternalSurname,
            maternalSurname
        ).joinToString(" ")
    }

    companion object {
        /** Fijo para que las sesiones guardadas sigan leyéndose tras un despliegue que no cambie esta clase. */
        private const val serialVersionUID: Long = 1L
    }
}
