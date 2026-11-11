package com.ucsm.conecta.ucsmconecta.collaborator.application

import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaEntity
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestAsistencia
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaEntity
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaRepository
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.Optional
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CollaboratorServiceAttendanceTest {

    private val personRepository = mock(PersonJpaRepository::class.java)
    private val participantRepository = mock(ParticipantJpaRepository::class.java)
    private val participantCongressRepository = mock(ParticipantCongressJpaRepository::class.java)
    private val timeBlockRepository = mock(TimeBlockJpaRepository::class.java)
    private val sessionRepository = mock(PresentationSessionJpaRepository::class.java)
    private val registrationRepository = mock(PresentationRegistrationJpaRepository::class.java)
    private val attendanceRepository = mock(AttendanceJpaRepository::class.java)
    private val uuidGenerator = mock(UuidV7Generator::class.java)

    private val service = CollaboratorService(
        personRepository, participantRepository, mock(), mock(), mock(),
        participantCongressRepository, timeBlockRepository, sessionRepository,
        registrationRepository, attendanceRepository, mock(), mock(),
        uuidGenerator, mock(), mock(), mock(), mock(), mock()
    )

    private val request = DataRequestAsistencia(documentoParticipante = "12345678", bloqueId = 5L)

    /** Participante registrado con DNI 12345678; [active] controla si su cuenta está activa. */
    private fun givenParticipant(active: Boolean = true) {
        val person = mock(PersonJpaEntity::class.java)
        `when`(person.id).thenReturn(1L)
        `when`(person.names).thenReturn("Ana")
        `when`(person.paternalSurname).thenReturn("Lopez")
        `when`(person.documentNumber).thenReturn("12345678")
        `when`(person.isActive).thenReturn(true)
        val participant = mock(ParticipantJpaEntity::class.java)
        `when`(participant.id).thenReturn(2L)
        `when`(participant.person).thenReturn(person)
        `when`(participant.isActive).thenReturn(active)
        val pc = mock(ParticipantCongressJpaEntity::class.java)
        `when`(pc.id).thenReturn(3L)
        `when`(pc.participant).thenReturn(participant)
        `when`(pc.status).thenReturn(ParticipantCongressStatus.REGISTERED)
        `when`(personRepository.findByDocumentNumber("12345678")).thenReturn(person)
        `when`(participantRepository.findByPersonId(1L)).thenReturn(participant)
        `when`(participantCongressRepository.findAllByParticipantIdWithDetails(2L)).thenReturn(listOf(pc))
        val block = mock(TimeBlockJpaEntity::class.java)
        `when`(block.id).thenReturn(5L)
        `when`(timeBlockRepository.findById(5L)).thenReturn(Optional.of(block))
        `when`(uuidGenerator.generate()).thenReturn(UUID.randomUUID())
        // Guardar una inscripción le asigna id, como haría la base de datos
        `when`(registrationRepository.save(any(PresentationRegistrationJpaEntity::class.java))).thenAnswer {
            (it.arguments[0] as PresentationRegistrationJpaEntity).also { r -> r.id = 9L }
        }
    }

    private fun givenActiveSessions(count: Int) {
        `when`(sessionRepository.findActiveByTimeBlockIdWithDetails(5L))
            .thenReturn(List(count) { mock(PresentationSessionJpaEntity::class.java, org.mockito.Mockito.RETURNS_DEEP_STUBS) })
    }

    @Test
    fun `con una sola ponencia en el bloque no exige inscripcion y la crea`() {
        givenParticipant()
        givenActiveSessions(1)

        val result = service.registrarAsistencia(request)

        assertNull(result.error)
        assertNotNull(result.success)
        verify(registrationRepository).save(any(PresentationRegistrationJpaEntity::class.java))
        verify(attendanceRepository).save(any(AttendanceJpaEntity::class.java))
    }

    @Test
    fun `con dos ponencias en el bloque sigue exigiendo inscripcion`() {
        givenParticipant()
        givenActiveSessions(2)

        val result = service.registrarAsistencia(request)

        assertTrue(result.error!!.contains("no se encuentra inscrito"))
        verify(registrationRepository, never()).save(any(PresentationRegistrationJpaEntity::class.java))
        verify(attendanceRepository, never()).save(any(AttendanceJpaEntity::class.java))
    }

    @Test
    fun `un participante inactivo no marca asistencia ni se inscribe`() {
        givenParticipant(active = false)
        givenActiveSessions(1)

        val result = service.registrarAsistencia(request)

        assertTrue(result.error!!.contains("inactivo"))
        verify(registrationRepository, never()).save(any(PresentationRegistrationJpaEntity::class.java))
    }
}
