package com.ucsm.conecta.ucsmconecta.shared.security.authorization

import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.data.repository.query.Param
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import java.util.UUID

interface CongressAuthorizationRepository :
    Repository<
            UserAccountJpaEntity,
            Long
            > {

    @Query(
        value = """
            SELECT EXISTS (
                SELECT 1
                FROM ucsm.congress_user_role cur

                INNER JOIN ucsm.user_account ua
                    ON ua.id = cur.user_id

                INNER JOIN ucsm.congress c
                    ON c.id = cur.congress_id

                INNER JOIN ucsm.role r
                    ON r.id = cur.role_id

                WHERE ua.code = :userCode
                  AND ua.is_active = TRUE

                  AND c.code = :congressCode
                  AND c.is_active = TRUE

                  AND (r.role_key IN (:roleKeys) OR REPLACE(r.role_key, 'ROLE_', '') IN (:roleKeys))
                  AND r.is_active = TRUE
                  
                  AND cur.is_active = TRUE
            )
        """,
        nativeQuery = true
    )
    fun hasCongressRole(
        @Param("userCode")
        userCode: UUID,

        @Param("congressCode")
        congressCode: UUID,

        @Param("roleKeys")
        roleKeys: Collection<String>
    ): Boolean

    @Query(
        value = """
            SELECT EXISTS (
                SELECT 1
                FROM ucsm.participant_congress pc

                INNER JOIN ucsm.participant p
                    ON p.id = pc.participant_id

                INNER JOIN ucsm.person pe
                    ON pe.id = p.person_id

                INNER JOIN ucsm.user_account ua
                    ON ua.person_id = pe.id

                INNER JOIN ucsm.congress c
                    ON c.id = pc.congress_id

                WHERE ua.code = :userCode
                  AND ua.is_active = TRUE
                  AND pe.is_active = TRUE
                  AND p.is_active = TRUE

                  AND c.code = :congressCode
                  AND c.is_active = TRUE

                  AND pc.status IN ('REGISTERED', 'OBSERVED')
            )
        """,
        nativeQuery = true
    )
    fun isParticipantEnrolledInCongress(
        @Param("userCode")
        userCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): Boolean
}