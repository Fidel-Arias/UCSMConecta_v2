package com.ucsm.conecta.ucsmconecta.qridentify.infraestructure

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class QrIdentifyRepository(
    private val jdbc: NamedParameterJdbcTemplate
) {

    /** Nombre completo del dueño del QR, buscando por el hash del token o por el código de inscripción. */
    fun findFullName(tokenHash: String, registrationCode: UUID?): String? =
        jdbc.query(
            """
            SELECT concat_ws(' ', pe.names, pe.paternal_surname, pe.maternal_surname) AS full_name
              FROM ucsm.participant_congress pc
              JOIN ucsm.participant p ON p.id = pc.participant_id
              JOIN ucsm.person pe ON pe.id = p.person_id
             WHERE lower(pc.qr_token_hash) = :hash
                OR (CAST(:code AS text) IS NOT NULL AND pc.code = CAST(CAST(:code AS text) AS uuid))
             LIMIT 1
            """.trimIndent(),
            mapOf("hash" to tokenHash, "code" to registrationCode?.toString())
        ) { rs, _ -> rs.getString("full_name") }.firstOrNull()
}
