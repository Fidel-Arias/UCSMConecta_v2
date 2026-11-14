package com.ucsm.conecta.ucsmconecta.credentialmail.infraestructure

import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

class MailTarget(val participantCongressId: Long, val registrationCode: UUID, val names: String, val email: String)

class MailCounts(val total: Int, val pending: Int, val sending: Int, val sent: Int, val failed: Int)

class MailRow(
    val registrationCode: UUID,
    val fullName: String,
    val documentNumber: String,
    val email: String?,
    val status: String,
    val provider: String?,
    val attempts: Int,
    val lastError: String?,
    val sentAt: Instant?
)

/**
 * Seguimiento de envíos en ucsm.credential_mail (una fila por inscripción). Sin fila = pendiente.
 * Se usa SQL directo para no acoplar el arranque de la app (ddl-auto: validate) a esta tabla nueva.
 */
@Repository
class CredentialMailRepository(
    private val jdbc: NamedParameterJdbcTemplate
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val base = """
        FROM ucsm.participant_congress pc
        JOIN ucsm.participant p ON p.id = pc.participant_id
        JOIN ucsm.person pe ON pe.id = p.person_id
        JOIN ucsm.congress c ON c.id = pc.congress_id
        LEFT JOIN ucsm.credential_mail cm ON cm.participant_congress_id = pc.id
        WHERE c.code = :code AND pc.status IN ('REGISTERED', 'OBSERVED')
    """

    private val hasEmail = "NULLIF(btrim(pe.email), '') IS NOT NULL"
    private val orderBy = "ORDER BY pe.paternal_surname, pe.maternal_surname NULLS LAST, pe.names"

    fun ensureSchema() {
        // CREATE ... IF NOT EXISTS exige permiso de CREATE en el esquema aunque la tabla exista, y el usuario
        // de la API (ucsm_app) no lo tiene: solo se intenta crear cuando falta.
        val exists = jdbc.jdbcTemplate.queryForObject("SELECT to_regclass('ucsm.credential_mail') IS NOT NULL", Boolean::class.java)
        if (exists == true) return
        jdbc.jdbcTemplate.execute(
            """
            CREATE TABLE IF NOT EXISTS ucsm.credential_mail (
                participant_congress_id BIGINT PRIMARY KEY REFERENCES ucsm.participant_congress(id) ON DELETE CASCADE,
                status VARCHAR(16) NOT NULL,
                provider VARCHAR(32),
                attempts INT NOT NULL DEFAULT 0,
                last_error TEXT,
                sent_at TIMESTAMPTZ,
                updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
            )
            """.trimIndent()
        )
        jdbc.jdbcTemplate.execute(
            "CREATE INDEX IF NOT EXISTS idx_credential_mail_status ON ucsm.credential_mail (status, updated_at)"
        )
    }

    fun congressExists(code: UUID): Boolean =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM ucsm.congress WHERE code = :code",
            mapOf("code" to code),
            Int::class.java
        ) == 1

    /** Los envíos que quedaron "en curso" por un reinicio del servidor pasan a fallidos para poder reintentarlos. */
    fun recoverStale() {
        jdbc.jdbcTemplate.update(
            """
            UPDATE ucsm.credential_mail
               SET status = 'FAILED', last_error = 'Envío interrumpido', updated_at = now()
             WHERE status = 'SENDING' AND updated_at < now() - interval '15 minutes'
            """.trimIndent()
        )
    }

    fun counts(code: UUID): MailCounts =
        jdbc.queryForObject(
            """
            SELECT COUNT(*) AS total,
                   COUNT(*) FILTER (WHERE cm.status IS NULL AND $hasEmail) AS pending,
                   COUNT(*) FILTER (WHERE cm.status = 'SENDING') AS sending,
                   COUNT(*) FILTER (WHERE cm.status = 'SENT') AS sent,
                   COUNT(*) FILTER (WHERE cm.status = 'FAILED') AS failed
            $base
            """.trimIndent(),
            mapOf("code" to code)
        ) { rs, _ ->
            MailCounts(rs.getInt("total"), rs.getInt("pending"), rs.getInt("sending"), rs.getInt("sent"), rs.getInt("failed"))
        }!!

    /** Correos enviados o en curso por proveedor desde [since] (cuenta contra la cuota diaria). */
    fun usedSince(since: Instant): Map<String, Int> =
        jdbc.query(
            """
            SELECT provider, COUNT(*) AS used FROM ucsm.credential_mail
             WHERE status IN ('SENT', 'SENDING') AND provider IS NOT NULL AND updated_at >= :since
             GROUP BY provider
            """.trimIndent(),
            mapOf("since" to java.sql.Timestamp.from(since))
        ) { rs, _ -> rs.getString("provider") to rs.getInt("used") }.toMap()

    fun list(code: UUID, status: String?, search: String?, page: Int, size: Int): Pair<List<MailRow>, Long> {
        val like = search?.takeIf { it.isNotBlank() }?.let { "%${it.trim()}%" }
        val filters = """
            AND (CAST(:status AS varchar) IS NULL OR COALESCE(cm.status, 'PENDING') = :status)
            AND (CAST(:search AS varchar) IS NULL
                 OR pe.document_number LIKE :search OR pe.names ILIKE :search
                 OR pe.paternal_surname ILIKE :search OR pe.maternal_surname ILIKE :search
                 OR pe.email ILIKE :search)
        """
        val params = MapSqlParameterSource()
            .addValue("code", code).addValue("status", status).addValue("search", like)

        val total = jdbc.queryForObject("SELECT COUNT(*) $base $filters", params, Long::class.java) ?: 0L

        val rows = jdbc.query(
            """
            SELECT pc.code AS registration_code, pe.names, pe.paternal_surname, pe.maternal_surname,
                   pe.document_number, NULLIF(btrim(pe.email), '') AS email,
                   COALESCE(cm.status, 'PENDING') AS mail_status, cm.provider,
                   COALESCE(cm.attempts, 0) AS attempts, cm.last_error, cm.sent_at
            $base $filters $orderBy
            LIMIT :size OFFSET :offset
            """.trimIndent(),
            params.addValue("size", size).addValue("offset", page.toLong() * size)
        ) { rs, _ ->
            MailRow(
                registrationCode = rs.getObject("registration_code", UUID::class.java),
                fullName = listOfNotNull(
                    rs.getString("names"), rs.getString("paternal_surname"), rs.getString("maternal_surname")
                ).joinToString(" "),
                documentNumber = rs.getString("document_number"),
                email = rs.getString("email"),
                status = rs.getString("mail_status"),
                provider = rs.getString("provider"),
                attempts = rs.getInt("attempts"),
                lastError = rs.getString("last_error"),
                sentAt = rs.getTimestamp("sent_at")?.toInstant()
            )
        }
        return rows to total
    }

    /**
     * A quién enviar. Con [registrationCodes] elige esas inscripciones (reenvío); si no, los fallidos o
     * los pendientes. Solo inscritos activos con correo.
     */
    fun findTargets(code: UUID, onlyFailed: Boolean, registrationCodes: List<UUID>, limit: Int): List<MailTarget> {
        val condition = when {
            registrationCodes.isNotEmpty() -> "AND pc.code IN (:codes) AND COALESCE(cm.status, '') <> 'SENDING'"
            onlyFailed -> "AND cm.status = 'FAILED'"
            else -> "AND cm.status IS NULL"
        }
        val params = MapSqlParameterSource().addValue("code", code).addValue("limit", limit)
        if (registrationCodes.isNotEmpty()) params.addValue("codes", registrationCodes)

        return jdbc.query(
            """
            SELECT pc.id AS pc_id, pc.code AS registration_code, pe.names, btrim(pe.email) AS email
            $base AND $hasEmail $condition $orderBy LIMIT :limit
            """.trimIndent(),
            params
        ) { rs, _ ->
            MailTarget(rs.getLong("pc_id"), rs.getObject("registration_code", UUID::class.java), rs.getString("names"), rs.getString("email"))
        }
    }

    fun markSending(targets: List<MailTarget>, providers: List<String>) {
        val batch = targets.mapIndexed { i, t ->
            MapSqlParameterSource().addValue("id", t.participantCongressId).addValue("provider", providers[i])
        }.toTypedArray()
        jdbc.batchUpdate(
            """
            INSERT INTO ucsm.credential_mail (participant_congress_id, status, provider, attempts, updated_at)
            VALUES (:id, 'SENDING', :provider, 0, now())
            ON CONFLICT (participant_congress_id)
            DO UPDATE SET status = 'SENDING', provider = :provider, last_error = NULL, updated_at = now()
            """.trimIndent(),
            batch
        )
    }

    fun markSent(participantCongressId: Long, provider: String) {
        jdbc.update(
            """
            UPDATE ucsm.credential_mail
               SET status = 'SENT', provider = :provider, sent_at = now(), attempts = attempts + 1,
                   last_error = NULL, updated_at = now()
             WHERE participant_congress_id = :id
            """.trimIndent(),
            mapOf("id" to participantCongressId, "provider" to provider)
        )
    }

    fun markFailed(participantCongressId: Long, error: String) {
        log.warn("Falló el envío de credenciales (inscripción {}): {}", participantCongressId, error)
        jdbc.update(
            """
            UPDATE ucsm.credential_mail
               SET status = 'FAILED', attempts = attempts + 1, last_error = :error, updated_at = now()
             WHERE participant_congress_id = :id
            """.trimIndent(),
            mapOf("id" to participantCongressId, "error" to error.take(500))
        )
    }
}
