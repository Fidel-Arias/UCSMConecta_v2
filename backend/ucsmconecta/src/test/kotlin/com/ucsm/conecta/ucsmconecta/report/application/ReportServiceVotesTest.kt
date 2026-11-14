package com.ucsm.conecta.ucsmconecta.report.application

import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.SessionAttendanceCount
import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.SessionScoreCount
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaRepository
import org.mockito.Mockito.RETURNS_DEEP_STUBS
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ReportServiceVotesTest {

    private val congressCode = UUID.randomUUID()
    private val congressRepository = mock(CongressJpaRepository::class.java)
    private val sessionRepository = mock(PresentationSessionJpaRepository::class.java)
    private val attendanceRepository = mock(AttendanceJpaRepository::class.java)
    private val voteRepository = mock(VoteJpaRepository::class.java)
    private val service = ReportService(
        congressRepository, mock(ConferenceDayJpaRepository::class.java), sessionRepository,
        mock(PresentationRegistrationJpaRepository::class.java), attendanceRepository,
        mock(RefreshmentJpaRepository::class.java), voteRepository, mock(ExcelExportService::class.java)
    )

    private fun session(id: Long, title: String): PresentationSessionJpaEntity {
        val s = mock(PresentationSessionJpaEntity::class.java, RETURNS_DEEP_STUBS)
        `when`(s.id).thenReturn(id)
        `when`(s.code).thenReturn(UUID.randomUUID())
        `when`(s.presentation.title).thenReturn(title)
        `when`(s.location.name).thenReturn("Sala")
        `when`(s.timeBlock.conferenceDay.date).thenReturn(LocalDate.of(2026, 11, 12))
        `when`(s.timeBlock.startTime).thenReturn(LocalTime.of(14, 0))
        `when`(s.timeBlock.endTime).thenReturn(LocalTime.of(15, 0))
        return s
    }

    private fun votes(session: Long, score: Int, n: Long) = object : SessionScoreCount {
        override val sessionId = session; override val score = score.toShort(); override val votes = n
    }

    private fun attended(session: Long, n: Long) = object : SessionAttendanceCount {
        override val sessionId = session; override val total = n
    }

    private fun givenData() {
        val congress = mock(CongressJpaEntity::class.java)
        `when`(congress.code).thenReturn(congressCode)
        `when`(congress.name).thenReturn("Congreso de prueba")
        `when`(congressRepository.findByCode(congressCode)).thenReturn(congress)
        val sessions = listOf(session(1, "Ponencia A"), session(2, "Ponencia B"), session(3, "Ponencia sin votos"))
        `when`(sessionRepository.findAllByCongressCodeWithDetails(congressCode)).thenReturn(sessions)
        `when`(voteRepository.countBySessionAndScore(congressCode, com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus.PRESENT)).thenReturn(
            listOf(votes(1, 5, 3), votes(1, 4, 1), votes(2, 3, 2), votes(2, 1, 1))
        )
        `when`(attendanceRepository.countBySession(congressCode, com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus.PRESENT)).thenReturn(
            listOf(attended(1, 10), attended(2, 3), attended(3, 7))
        )
    }

    @Test
    fun `cada ponencia trae sus votos, promedio, participacion y distribucion`() {
        givenData()
        val report = service.getVotesReport(congressCode)
        val a = report.sessions[0]
        assertEquals("Ponencia A", a.presentationTitle)
        assertEquals(4L, a.votesCount)
        assertEquals(10L, a.attendedCount)
        assertEquals(4.75, a.averageScore)              // (3*5 + 1*4) / 4
        assertEquals(40.0, a.participationRatePercent)  // 4 de 10
        assertEquals(listOf(0L, 0L, 0L, 1L, 3L), listOf(a.distribution.score1, a.distribution.score2, a.distribution.score3, a.distribution.score4, a.distribution.score5))
        val b = report.sessions[1]
        assertEquals(2.33, b.averageScore)              // (2*3 + 1*1) / 3 = 2.333...
        assertEquals(100.0, b.participationRatePercent) // 3 de 3
    }

    @Test
    fun `una ponencia sin votos aparece con promedio nulo y participacion cero`() {
        givenData()
        val c = service.getVotesReport(congressCode).sessions[2]
        assertEquals(0L, c.votesCount)
        assertNull(c.averageScore)
        assertEquals(0.0, c.participationRatePercent)
        assertEquals(7L, c.attendedCount)
    }

    @Test
    fun `el total suma todas las ponencias`() {
        givenData()
        val total = service.getVotesReport(congressCode).total
        assertEquals(3, total.totalSessions)
        assertEquals(2, total.sessionsWithVotes)
        assertEquals(7L, total.votesCount)               // 4 + 3
        assertEquals(20L, total.attendedCount)           // 10 + 3 + 7
        assertEquals(3.71, total.averageScore)           // (15 + 4 + 6 + 1) / 7 = 3.714...
        assertEquals(35.0, total.participationRatePercent)
        assertEquals(listOf(1L, 0L, 2L, 1L, 3L), listOf(total.distribution.score1, total.distribution.score2, total.distribution.score3, total.distribution.score4, total.distribution.score5))
    }

    @Test
    fun `un congreso que no existe da error`() {
        assertFailsWith<ResourceNotFoundException> { service.getVotesReport(UUID.randomUUID()) }
    }
}
