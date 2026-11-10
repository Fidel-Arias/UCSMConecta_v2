package com.ucsm.conecta.ucsmconecta.participantcongress.application

import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaRepository
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ImportJobStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import kotlin.test.Test
import kotlin.test.assertEquals

class ParticipantBulkImportServiceTest {

    private val congressCode = UUID.randomUUID()
    private val congressRepository = mock(CongressJpaRepository::class.java)
    private val participantTypeRepository = mock(ParticipantTypeJpaRepository::class.java)
    private val uuidV7Generator = mock(UuidV7Generator::class.java)
    private val jobManager = ImportJobManager()

    init {
        `when`(congressRepository.findByCodeWithProfessionalSchool(congressCode))
            .thenReturn(mock(CongressJpaEntity::class.java))
        `when`(uuidV7Generator.generate()).thenReturn(UUID.randomUUID())
    }

    private fun service(executor: Executor) = ParticipantBulkImportService(
        congressRepository,
        mock(PersonJpaRepository::class.java),
        mock(UserAccountJpaRepository::class.java),
        mock(ProfessionalSchoolJpaRepository::class.java),
        participantTypeRepository,
        mock(ParticipantJpaRepository::class.java),
        mock(ParticipantCongressJpaRepository::class.java),
        mock(PasswordEncoder::class.java),
        mock(QrGeneratorService::class.java),
        mock(AuditLogService::class.java),
        uuidV7Generator,
        jobManager,
        mock(SimpMessagingTemplate::class.java),
        executor
    )

    private val file = MockMultipartFile("file", "participantes.xlsx", null, byteArrayOf(1, 2, 3))

    @Test
    fun `responde al instante y deja el trabajo para el executor`() {
        val queued = mutableListOf<Runnable>()

        val job = service { queued.add(it) }.initiateBulkImport(congressCode.toString(), file)

        assertEquals(ImportJobStatus.PROCESSING, job.status)
        assertEquals(1, queued.size)
        // Nada se procesó todavía en el hilo de la petición
        verifyNoInteractions(participantTypeRepository)
        assertEquals(ImportJobStatus.PROCESSING, jobManager.getJob(job.jobId)?.status)
    }

    @Test
    fun `si el executor esta saturado el trabajo queda fallido y no se pierde el aviso`() {
        val job = service { throw RejectedExecutionException("cola llena") }
            .initiateBulkImport(congressCode.toString(), file)

        assertEquals(ImportJobStatus.FAILED, job.status)
        assertEquals(ImportJobStatus.FAILED, jobManager.getJob(job.jobId)?.status)
    }
}
