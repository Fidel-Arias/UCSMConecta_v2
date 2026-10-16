package com.ucsm.conecta.ucsmconecta.shared.security.authorization

import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service("congressAuthorizationService")
class CongressAuthorizationService(
    private val congressAuthorizationRepository:
    CongressAuthorizationRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver
) {

    /**
     * Gestión general del congreso.
     *
     * SUPER_ADMIN:
     * acceso global.
     *
     * ADMIN / ORGANIZER:
     * únicamente al congreso asignado.
     */
    @Transactional(readOnly = true)
    fun canManage(
        congressCode: UUID,
        authentication: Authentication
    ): Boolean {

        if (!authentication.isAuthenticated) {
            return false
        }

        if (hasGlobalRole(
                authentication,
                "SUPER_ADMIN"
            )
        ) {
            return true
        }

        val userCode =
            authenticatedUserResolver
                .getUserCode(authentication)

        return congressAuthorizationRepository
            .hasCongressRole(
                userCode = userCode,
                congressCode = congressCode,
                roleKeys = setOf(
                    "ADMIN",
                    "ORGANIZER"
                )
            )
    }

    /**
     * Registrar o gestionar asistencia.
     */
    @Transactional(readOnly = true)
    fun canManageAttendance(
        congressCode: UUID,
        authentication: Authentication
    ): Boolean {

        if (!authentication.isAuthenticated) {
            return false
        }

        if (hasGlobalRole(
                authentication,
                "SUPER_ADMIN"
            )
        ) {
            return true
        }

        val userCode =
            authenticatedUserResolver
                .getUserCode(authentication)

        return congressAuthorizationRepository
            .hasCongressRole(
                userCode = userCode,
                congressCode = congressCode,
                roleKeys = setOf(
                    "ADMIN",
                    "ORGANIZER",
                    "ATTENDANCE_STAFF"
                )
            )
    }

    /**
     * Entrega y gestión de refrigerios.
     */
    @Transactional(readOnly = true)
    fun canManageRefreshment(
        congressCode: UUID,
        authentication: Authentication
    ): Boolean {

        if (!authentication.isAuthenticated) {
            return false
        }

        if (hasGlobalRole(
                authentication,
                "SUPER_ADMIN"
            )
        ) {
            return true
        }

        val userCode =
            authenticatedUserResolver
                .getUserCode(authentication)

        return congressAuthorizationRepository
            .hasCongressRole(
                userCode = userCode,
                congressCode = congressCode,
                roleKeys = setOf(
                    "ADMIN",
                    "ORGANIZER",
                    "REFRESHMENT_STAFF"
                )
            )
    }

    /**
     * Acceso a comentarios / WebSocket del congreso (Staff, Admins y Participantes inscritos).
     */
    @Transactional(readOnly = true)
    fun canAccessCongressComments(
        congressCode: UUID,
        authentication: Authentication
    ): Boolean {

        if (!authentication.isAuthenticated) {
            return false
        }

        if (hasGlobalRole(
                authentication,
                "SUPER_ADMIN"
            )
        ) {
            return true
        }

        val userCode =
            authenticatedUserResolver
                .getUserCode(authentication)

        val isStaff =
            congressAuthorizationRepository
                .hasCongressRole(
                    userCode = userCode,
                    congressCode = congressCode,
                    roleKeys = setOf(
                        "ADMIN",
                        "ORGANIZER",
                        "ATTENDANCE_STAFF",
                        "REFRESHMENT_STAFF"
                    )
                )

        if (isStaff) {
            return true
        }

        return congressAuthorizationRepository
            .isParticipantEnrolledInCongress(
                userCode = userCode,
                congressCode = congressCode
            )
    }

    /**
     * Lectura de la agenda, ponencias, sesiones y días de conferencia.
     * Permitido a cualquier usuario autenticado.
     */
    @Transactional(readOnly = true)
    fun canReadCongress(
        congressCode: UUID,
        authentication: Authentication
    ): Boolean {
        return authentication.isAuthenticated
    }

    private fun hasGlobalRole(
        authentication: Authentication,
        role: String
    ): Boolean {

        return authentication
            .authorities
            .any {
                it.authority == "ROLE_$role"
            }
    }
}