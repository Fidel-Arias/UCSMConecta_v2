package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaEntity
import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationspeaker.infraestructure.persistence.PresentationSpeakerJpaRepository
import com.ucsm.conecta.ucsmconecta.me.application.CurrentParticipantResolver
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaEntity
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaRepository
import org.mockito.Mockito.RETURNS_DEEP_STUBS
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.security.core.Authentication
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MeServiceScheduleTest {

    private val congressCode = UUID.randomUUID()
    private val sessionCode = UUID.randomUUID()
    private val otherSessionCode = UUID.randomUUID()

    private val resolver = mock(CurrentParticipantResolver::class.java)
    private val participantCongressRepository = mock(ParticipantCongressJpaRepository::class.java)
    private val congressRepository = mock(CongressJpaRepository::class.java)
    private val dayRepository = mock(ConferenceDayJpaRepository::class.java)
    private val blockRepository = mock(TimeBlockJpaRepository::class.java)
    private val sessionRepository = mock(PresentationSessionJpaRepository::class.java)
    private val speakerRepository = mock(PresentationSpeakerJpaRepository::class.java)
    private val registrationRepository = mock(PresentationRegistrationJpaRepository::class.java)

    private val service = MeService(
        resolver, participantCongressRepository, congressRepository, dayRepository, blockRepository,
        sessionRepository, speakerRepository, registrationRepository, mock()
    )
    private val auth = mock(Authentication::class.java)

    private fun session(id: Long, code: UUID): PresentationSessionJpaEntity {
        val s = mock(PresentationSessionJpaEntity::class.java, RETURNS_DEEP_STUBS)
        `when`(s.id).thenReturn(id)
        `when`(s.code).thenReturn(code)
        `when`(s.presentation.id).thenReturn(id)
        `when`(s.presentation.code).thenReturn(UUID.randomUUID())
        `when`(s.presentation.title).thenReturn("Ponencia $id")
        `when`(s.presentation.description).thenReturn(null)
        `when`(s.location.code).thenReturn(UUID.randomUUID())
        `when`(s.location.name).thenReturn("Sala")
        `when`(s.location.description).thenReturn(null)
        `when`(s.location.capacity).thenReturn(100)
        return s
    }

    private fun registration(forSession: PresentationSessionJpaEntity): PresentationRegistrationJpaEntity {
        val r = mock(PresentationRegistrationJpaEntity::class.java)
        `when`(r.code).thenReturn(UUID.randomUUID())
        `when`(r.status).thenReturn(PresentationRegistrationStatus.ACTIVE)
        `when`(r.presentationSession).thenReturn(forSession)
        return r
    }

    private fun givenCongress(participantCongressId: Long?) {
        val congress = mock(CongressJpaEntity::class.java)
        `when`(congress.code).thenReturn(congressCode)
        `when`(congress.acronym).thenReturn("JINIS")
        `when`(congress.name).thenReturn("Congreso")
        if (participantCongressId == null) {
            `when`(resolver.resolve(auth)).thenThrow(IllegalStateException("no es participante"))
            `when`(congressRepository.findByCode(congressCode)).thenReturn(congress)
        } else {
            val participant = mock(ParticipantJpaEntity::class.java)
            `when`(participant.id).thenReturn(7L)
            `when`(resolver.resolve(auth)).thenReturn(participant)
            val pc = mock(ParticipantCongressJpaEntity::class.java)
            `when`(pc.id).thenReturn(participantCongressId)
            `when`(pc.congress).thenReturn(congress)
            `when`(participantCongressRepository.findByParticipantIdAndCongressCodeWithDetails(7L, congressCode)).thenReturn(pc)
        }

        val day = mock(ConferenceDayJpaEntity::class.java)
        `when`(day.id).thenReturn(1L)
        `when`(day.code).thenReturn(UUID.randomUUID())
        `when`(day.date).thenReturn(LocalDate.of(2026, 11, 12))
        `when`(dayRepository.findActiveByCongressCode(congressCode)).thenReturn(listOf(day))
        val block = mock(TimeBlockJpaEntity::class.java)
        `when`(block.id).thenReturn(1L)
        `when`(block.code).thenReturn(UUID.randomUUID())
        `when`(block.startTime).thenReturn(LocalTime.of(16, 30))
        `when`(block.endTime).thenReturn(LocalTime.of(17, 30))
        `when`(blockRepository.findActiveByConferenceDayId(1L)).thenReturn(listOf(block))
        val sessions = listOf(session(1L, sessionCode), session(2L, otherSessionCode))
        `when`(sessionRepository.findActiveByTimeBlockIdWithDetails(1L)).thenReturn(sessions)
        `when`(speakerRepository.findActiveByPresentationId(1L)).thenReturn(emptyList())
        `when`(speakerRepository.findActiveByPresentationId(2L)).thenReturn(emptyList())
        `when`(registrationRepository.countActiveByPresentationSessionId(1L)).thenReturn(5L)
        `when`(registrationRepository.countActiveByPresentationSessionId(2L)).thenReturn(9L)
    }

    private fun sessionsOf(response: com.ucsm.conecta.ucsmconecta.me.api.dto.MeScheduleResponse) =
        response.days.single().blocks.single().sessions

    @Test
    fun `cada usuario ve solo su propia inscripcion y el resto es igual`() {
        givenCongress(participantCongressId = 10L)
        val mine = registration(session(1L, sessionCode))
        `when`(registrationRepository.findAllByParticipantCongressIdWithDetails(10L)).thenReturn(listOf(mine))

        val sessions = sessionsOf(service.getSchedule(congressCode, auth))

        assertEquals(listOf(sessionCode, otherSessionCode), sessions.map { it.code })
        assertEquals(mine.code, assertNotNull(sessions[0].myRegistration).code)
        assertNull(sessions[1].myRegistration)
        assertEquals(listOf(5, 9), sessions.map { it.registeredCount })
    }

    @Test
    fun `una inscripcion cancelada no aparece como propia`() {
        givenCongress(participantCongressId = 10L)
        val cancelled = registration(session(1L, sessionCode))
        `when`(cancelled.status).thenReturn(PresentationRegistrationStatus.CANCELLED)
        `when`(registrationRepository.findAllByParticipantCongressIdWithDetails(10L)).thenReturn(listOf(cancelled))

        assertNull(sessionsOf(service.getSchedule(congressCode, auth))[0].myRegistration)
    }

    @Test
    fun `el cronograma comun se consulta una sola vez para muchas peticiones`() {
        givenCongress(participantCongressId = null)

        repeat(50) { service.getSchedule(congressCode, auth) }

        verify(dayRepository, times(1)).findActiveByCongressCode(congressCode)
        verify(sessionRepository, times(1)).findActiveByTimeBlockIdWithDetails(1L)
        verify(registrationRepository, times(1)).countActiveByPresentationSessionId(1L)
    }
}
