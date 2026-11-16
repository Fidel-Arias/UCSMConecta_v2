package com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AttendanceJpaRepository :
    JpaRepository<AttendanceJpaEntity, Long> {

    fun existsByPresentationRegistrationId(
        presentationRegistrationId: Long
    ): Boolean

    fun findByPresentationRegistrationId(
        presentationRegistrationId: Long
    ): AttendanceJpaEntity?

    @Query(
        """
        SELECT a
        FROM AttendanceJpaEntity a

        JOIN FETCH a.presentationRegistration pr

        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.participant participant
        JOIN FETCH participant.person person

        JOIN FETCH pc.congress congress

        JOIN FETCH pr.presentationSession ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH ps.location location

        JOIN FETCH pr.timeBlock tb
        JOIN FETCH tb.conferenceDay cd

        WHERE a.code = :attendanceCode
          AND congress.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("attendanceCode")
        attendanceCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): AttendanceJpaEntity?

    @Query(
        """
        SELECT a
        FROM AttendanceJpaEntity a

        JOIN a.presentationRegistration pr
        JOIN pr.participantCongress pc
        JOIN pc.congress congress

        WHERE congress.code = :congressCode

          AND (
                :status IS NULL
                OR a.status = :status
          )
        """
    )
    fun findByCongress(
        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: AttendanceStatus?,

        pageable: Pageable
    ): Page<AttendanceJpaEntity>

    /**
     * Listado del panel: con los datos de la persona y la sesión ya cargados (sin consultas por fila), filtrable por
     * estado, día y texto (DNI que empieza por, o parte del nombre). [q] llega en minúsculas y sin comodines.
     */
    @Query(
        value = """
        SELECT a
        FROM AttendanceJpaEntity a
        JOIN FETCH a.presentationRegistration pr
        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.participant participant
        JOIN FETCH participant.person person
        JOIN FETCH pc.congress congress
        JOIN FETCH pr.presentationSession ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH ps.location location
        JOIN FETCH pr.timeBlock tb
        JOIN FETCH tb.conferenceDay cd
        WHERE congress.code = :congressCode
          AND (:status IS NULL OR a.status = :status)
          AND cd.date BETWEEN :from AND :to
          AND (
                :q = ''
                OR person.documentNumber LIKE CONCAT(:q, '%')
                OR LOWER(CONCAT(person.names, ' ', person.paternalSurname, ' ', COALESCE(person.maternalSurname, ''))) LIKE CONCAT('%', :q, '%')
          )
        """,
        countQuery = """
        SELECT COUNT(a)
        FROM AttendanceJpaEntity a
        JOIN a.presentationRegistration pr
        JOIN pr.participantCongress pc
        JOIN pc.participant participant
        JOIN participant.person person
        JOIN pc.congress congress
        JOIN pr.timeBlock tb
        JOIN tb.conferenceDay cd
        WHERE congress.code = :congressCode
          AND (:status IS NULL OR a.status = :status)
          AND cd.date BETWEEN :from AND :to
          AND (
                :q = ''
                OR person.documentNumber LIKE CONCAT(:q, '%')
                OR LOWER(CONCAT(person.names, ' ', person.paternalSurname, ' ', COALESCE(person.maternalSurname, ''))) LIKE CONCAT('%', :q, '%')
          )
        """
    )
    fun searchForAdmin(
        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: AttendanceStatus?,

        // Rango de fechas (PostgreSQL no puede tipar un parámetro nulo en "IS NULL"): un día = from == to
        @Param("from")
        from: java.time.LocalDate,

        @Param("to")
        to: java.time.LocalDate,

        @Param("q")
        q: String,

        pageable: Pageable
    ): Page<AttendanceJpaEntity>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query(
        """
    SELECT a
    FROM AttendanceJpaEntity a
    JOIN a.presentationRegistration pr
    JOIN pr.participantCongress pc
    JOIN pc.congress congress
    WHERE a.code = :attendanceCode
      AND congress.code = :congressCode
    """
    )
    fun findByCodeAndCongressCodeForUpdate(
        @Param("attendanceCode")
        attendanceCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): AttendanceJpaEntity?

    @Query(
        """
    SELECT a
    FROM AttendanceJpaEntity a

    JOIN FETCH a.presentationRegistration pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation
    JOIN FETCH ps.location location

    JOIN FETCH pr.timeBlock tb
    JOIN FETCH tb.conferenceDay cd

    WHERE pc.id = :participantCongressId

    ORDER BY a.attendedAt DESC
    """
    )
    fun findAllByParticipantCongressIdWithDetails(
        @Param("participantCongressId")
        participantCongressId: Long
    ): List<AttendanceJpaEntity>

    @Query(
        """
    SELECT a
    FROM AttendanceJpaEntity a

    JOIN FETCH a.presentationRegistration pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation
    JOIN FETCH ps.location location

    JOIN FETCH pr.timeBlock tb
    JOIN FETCH tb.conferenceDay cd

    WHERE a.code = :attendanceCode
      AND pc.id = :participantCongressId
      AND congress.code = :congressCode
    """
    )
    fun findMyAttendanceWithDetails(
        @Param("attendanceCode")
        attendanceCode: UUID,

        @Param("participantCongressId")
        participantCongressId: Long,

        @Param("congressCode")
        congressCode: UUID
    ): AttendanceJpaEntity?

    @Query(
        """
    SELECT a
    FROM AttendanceJpaEntity a
    JOIN FETCH a.presentationRegistration pr
    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.participant pt
    JOIN FETCH pt.person p
    WHERE pr.timeBlock.id = :timeBlockId
      AND a.status = com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus.PRESENT
    ORDER BY a.attendedAt DESC
    """
    )
    fun findByTimeBlockId(
        @Param("timeBlockId")
        timeBlockId: Long
    ): List<AttendanceJpaEntity>

    @Query(
        """
        SELECT a
        FROM AttendanceJpaEntity a
        JOIN FETCH a.presentationRegistration pr
        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.congress congress
        JOIN FETCH pc.participant pt
        JOIN FETCH pt.person person
        JOIN FETCH pt.participantType ptype
        JOIN FETCH pt.professionalSchool pschool
        JOIN FETCH pr.presentationSession ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH ps.location location
        JOIN FETCH pr.timeBlock tb
        JOIN FETCH tb.conferenceDay cd
        WHERE congress.code = :congressCode
          AND (:dayCode IS NULL OR cd.code = :dayCode)
        ORDER BY cd.date ASC, tb.startTime ASC, a.attendedAt ASC
        """
    )
    fun findAttendanceByCongressAndDayWithDetails(
        @Param("congressCode")
        congressCode: UUID,
        @Param("dayCode")
        dayCode: UUID?
    ): List<AttendanceJpaEntity>

    @Query(
        """
        SELECT a
        FROM AttendanceJpaEntity a
        JOIN FETCH a.presentationRegistration pr
        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.congress congress
        JOIN FETCH pc.participant pt
        JOIN FETCH pt.person person
        JOIN FETCH pt.participantType ptype
        JOIN FETCH pt.professionalSchool pschool
        JOIN FETCH pr.presentationSession ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH ps.location location
        JOIN FETCH pr.timeBlock tb
        JOIN FETCH tb.conferenceDay cd
        WHERE congress.code = :congressCode
          AND (:sessionCode IS NULL OR ps.code = :sessionCode)
        ORDER BY cd.date ASC, presentation.title ASC, a.attendedAt ASC
        """
    )
    fun findAttendanceByCongressAndSessionWithDetails(
        @Param("congressCode")
        congressCode: UUID,
        @Param("sessionCode")
        sessionCode: UUID?
    ): List<AttendanceJpaEntity>

    /** Asistencias del congreso agrupadas por sesión, sin cargar las filas. Para el reporte de votaciones. */
    @Query(
        """
        SELECT r.presentationSession.id AS sessionId, COUNT(a) AS total
        FROM AttendanceJpaEntity a
        JOIN a.presentationRegistration r
        JOIN r.participantCongress pc
        WHERE pc.congress.code = :congressCode
          AND a.status = :status
        GROUP BY r.presentationSession.id
        """
    )
    fun countBySession(
        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: AttendanceStatus
    ): List<SessionAttendanceCount>

    /** Un registro por participante del congreso con sus totales (reporte por participante). */
    @Query(
        """
        SELECT pc.id AS pcId, person.documentNumber AS documentNumber, person.names AS names,
               person.paternalSurname AS paternalSurname, person.maternalSurname AS maternalSurname,
               person.email AS email, pt.description AS participantType, ps.name AS professionalSchool,
               pc.status AS status,
               COUNT(DISTINCT r.id) AS registrations,
               COALESCE(SUM(CASE WHEN a.status = :present THEN 1 ELSE 0 END), 0) AS attended,
               COALESCE(SUM(CASE WHEN a.status = :cancelled THEN 1 ELSE 0 END), 0) AS cancelled,
               MIN(CASE WHEN a.status = :present THEN a.attendedAt END) AS firstAt,
               MAX(CASE WHEN a.status = :present THEN a.attendedAt END) AS lastAt
        FROM ParticipantCongressJpaEntity pc
        JOIN pc.participant p
        JOIN p.person person
        JOIN p.participantType pt
        JOIN p.professionalSchool ps
        LEFT JOIN PresentationRegistrationJpaEntity r ON r.participantCongress = pc
        LEFT JOIN AttendanceJpaEntity a ON a.presentationRegistration = r
        WHERE pc.congress.code = :congressCode
          AND pc.status IN :statuses
        GROUP BY pc.id, person.documentNumber, person.names, person.paternalSurname, person.maternalSurname,
                 person.email, pt.description, ps.name, pc.status
        ORDER BY person.paternalSurname, person.maternalSurname, person.names
        """
    )
    fun summarizeByParticipant(
        @Param("congressCode") congressCode: UUID,
        @Param("statuses") statuses: Collection<ParticipantCongressStatus>,
        @Param("present") present: AttendanceStatus,
        @Param("cancelled") cancelled: AttendanceStatus
    ): List<ParticipantAttendanceSummary>

    /** Asistencias válidas por participante y día. */
    @Query(
        """
        SELECT r.participantCongress.id AS pcId, cd.date AS day, COUNT(a) AS total
        FROM AttendanceJpaEntity a
        JOIN a.presentationRegistration r
        JOIN r.timeBlock tb
        JOIN tb.conferenceDay cd
        WHERE r.participantCongress.congress.code = :congressCode
          AND a.status = :status
        GROUP BY r.participantCongress.id, cd.date
        """
    )
    fun countByParticipantAndDay(
        @Param("congressCode") congressCode: UUID,
        @Param("status") status: AttendanceStatus
    ): List<ParticipantDayCount>
}

interface ParticipantAttendanceSummary {
    val pcId: Long
    val documentNumber: String
    val names: String
    val paternalSurname: String
    val maternalSurname: String?
    val email: String?
    val participantType: String
    val professionalSchool: String
    val status: ParticipantCongressStatus
    val registrations: Long
    val attended: Long
    val cancelled: Long
    val firstAt: java.time.Instant?
    val lastAt: java.time.Instant?
}

interface ParticipantDayCount {
    val pcId: Long
    val day: java.time.LocalDate
    val total: Long
}

/** Fila del conteo de asistencias: la sesión y cuántas asistencias válidas tiene. */
interface SessionAttendanceCount {
    val sessionId: Long
    val total: Long
}
