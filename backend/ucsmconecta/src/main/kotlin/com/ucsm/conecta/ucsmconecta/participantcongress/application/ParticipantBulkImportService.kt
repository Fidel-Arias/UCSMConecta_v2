package com.ucsm.conecta.ucsmconecta.participantcongress.application

import com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaRepository
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaEntity
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaRepository
import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.BulkImportResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ImportJobResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ImportJobStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ImportedParticipantSummaryDto
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.RowImportErrorDto
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.io.ByteArrayInputStream
import java.time.Instant
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.UUID

@Service
class ParticipantBulkImportService(
    private val congressRepository: CongressJpaRepository,
    private val personRepository: PersonJpaRepository,
    private val userAccountRepository: UserAccountJpaRepository,
    private val professionalSchoolRepository: ProfessionalSchoolJpaRepository,
    private val participantTypeRepository: ParticipantTypeJpaRepository,
    private val participantRepository: ParticipantJpaRepository,
    private val participantCongressRepository: ParticipantCongressJpaRepository,
    private val passwordEncoder: PasswordEncoder,
    private val qrGeneratorService: QrGeneratorService,
    private val auditLogService: AuditLogService,
    private val uuidV7Generator: UuidV7Generator,
    private val importJobManager: ImportJobManager,
    private val messagingTemplate: SimpMessagingTemplate,
    @Qualifier("importTaskExecutor") private val importTaskExecutor: Executor
) {

    private val formatter = DataFormatter()

    fun initiateBulkImport(congressCodeStr: String, file: MultipartFile, currentUserId: Long? = null): ImportJobResponse {
        val congressUuid = try {
            UUID.fromString(congressCodeStr)
        } catch (e: Exception) {
            throw IllegalArgumentException("Código de congreso inválido: $congressCodeStr")
        }

        val congress = congressRepository.findByCodeWithProfessionalSchool(congressUuid)
            ?: throw ResourceNotFoundException("404", "Congreso no encontrado con código: $congressCodeStr")

        val fileBytes = file.bytes
        val jobId = uuidV7Generator.generate().toString()

        val initialJob = ImportJobResponse(
            jobId = jobId,
            congressCode = congressCodeStr,
            status = ImportJobStatus.PROCESSING,
            message = "Procesamiento de importación masiva iniciado en segundo plano..."
        )

        importJobManager.saveJob(initialJob)

        // Se entrega al executor a mano: @Async no actúa en una llamada dentro de la misma clase y la petición
        // HTTP quedaba esperando toda la importación (Nginx cortaba con 504 a los 120 s).
        try {
            importTaskExecutor.execute {
                processImportAsync(jobId, congressUuid, congressCodeStr, fileBytes, currentUserId)
            }
        } catch (e: RejectedExecutionException) {
            return importJobManager.updateJob(jobId) { current ->
                current.copy(
                    status = ImportJobStatus.FAILED,
                    message = "Hay demasiadas importaciones en curso. Intenta de nuevo en unos minutos.",
                    completedAt = Instant.now()
                )
            } ?: initialJob
        }

        return initialJob
    }

    fun getImportJobStatus(jobId: String): ImportJobResponse? {
        return importJobManager.getJob(jobId)
    }

    fun processImportAsync(
        jobId: String,
        congressUuid: UUID,
        congressCodeStr: String,
        fileBytes: ByteArray,
        currentUserId: Long?
    ) {
        try {
            val congress = congressRepository.findByCodeWithProfessionalSchool(congressUuid)
                ?: throw ResourceNotFoundException("404", "Congreso no encontrado con código: $congressCodeStr")

            val defaultParticipantType = participantTypeRepository.findByTypeKeyIgnoreCase("ESTUDIANTE")
                ?: participantTypeRepository.findAll().firstOrNull()
                ?: throw IllegalStateException("No existe un tipo de participante por defecto configurado")

            // Índice de tipos activos por type_key y descripción (case-insensitive)
            val participantTypesByKey = participantTypeRepository.findAll()
                .filter { it.isActive }
                .flatMap { listOf(it.typeKey.trim().lowercase() to it, it.description.trim().lowercase() to it) }
                .toMap()

            val workbook = WorkbookFactory.create(ByteArrayInputStream(fileBytes))
            val sheet = workbook.getSheetAt(0)
            val totalRows = sheet.lastRowNum

            importJobManager.updateJob(jobId) { current ->
                current.copy(totalRows = totalRows)
            }

            val processedDnisInFile = mutableSetOf<String>()
            val importedParticipants = mutableListOf<ImportedParticipantSummaryDto>()
            val errors = mutableListOf<RowImportErrorDto>()

            for (rowIndex in 1..sheet.lastRowNum) {
                val row = sheet.getRow(rowIndex)
                if (row == null) {
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                val dni = formatter.formatCellValue(row.getCell(0)).trim()
                val names = formatter.formatCellValue(row.getCell(1)).trim()
                val paternalSurname = formatter.formatCellValue(row.getCell(2)).trim()
                val maternalSurnameRaw = formatter.formatCellValue(row.getCell(3)).trim()
                val maternalSurname = if (maternalSurnameRaw.isBlank()) null else maternalSurnameRaw
                val schoolInput = formatter.formatCellValue(row.getCell(4)).trim()
                val email = formatter.formatCellValue(row.getCell(5)).trim()
                val password = formatter.formatCellValue(row.getCell(6)).trim()
                val participantTypeInput = formatter.formatCellValue(row.getCell(7)).trim()

                // Ignorar fila vacía completa
                if (dni.isBlank() && names.isBlank() && paternalSurname.isBlank()) {
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                // 1. Validaciones de formato
                if (dni.isBlank() || !dni.matches(Regex("^[0-9]{8}$"))) {
                    errors.add(RowImportErrorDto(rowIndex, dni, "INVALID_DNI", "El DNI debe tener exactamente 8 dígitos"))
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                if (names.isBlank() || paternalSurname.isBlank() || password.isBlank()) {
                    errors.add(RowImportErrorDto(rowIndex, dni, "MISSING_REQUIRED_FIELD", "Nombres, Apellido Paterno y Contraseña son obligatorios"))
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                if (email.isNotBlank() && !email.contains("@")) {
                    errors.add(RowImportErrorDto(rowIndex, dni, "INVALID_EMAIL", "El formato del correo es inválido"))
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                // 2. Comprobar DNI duplicado en el mismo archivo
                if (!processedDnisInFile.add(dni)) {
                    errors.add(RowImportErrorDto(rowIndex, dni, "DUPLICATE_DOCUMENT_IN_FILE", "DNI duplicado dentro del archivo Excel"))
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                // 3. Resolver escuela profesional y validar coincidencia con el congreso
                val resolvedSchool = resolveProfessionalSchool(schoolInput)
                if (resolvedSchool == null || resolvedSchool.id != congress.professionalSchool.id) {
                    errors.add(
                        RowImportErrorDto(
                            rowIndex,
                            dni,
                            "SCHOOL_CONGRESS_MISMATCH",
                            "La escuela profesional ('$schoolInput') no coincide con la escuela del congreso ('${congress.professionalSchool.schoolKey}')"
                        )
                    )
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                // 4. Resolver tipo de participante (columna H). Vacío => tipo por defecto
                val explicitType = participantTypeInput.isNotBlank()
                val resolvedType = if (explicitType) {
                    participantTypesByKey[participantTypeInput.lowercase()]
                } else {
                    defaultParticipantType
                }
                if (resolvedType == null) {
                    errors.add(
                        RowImportErrorDto(
                            rowIndex,
                            dni,
                            "INVALID_PARTICIPANT_TYPE",
                            "El tipo de participante ('$participantTypeInput') no existe o está inactivo"
                        )
                    )
                    updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
                    continue
                }

                // 5. Intentar guardar participante (procesamiento independiente por fila)
                try {
                    val summary = processRow(
                        rowIndex = rowIndex,
                        dni = dni,
                        names = names,
                        paternalSurname = paternalSurname,
                        maternalSurname = maternalSurname,
                        email = if (email.isBlank()) null else email,
                        password = password,
                        congress = congress,
                        school = resolvedSchool,
                        participantType = resolvedType,
                        overrideParticipantType = explicitType,
                        currentUserId = currentUserId
                    )
                    if (summary != null) {
                        importedParticipants.add(summary)
                    } else {
                        errors.add(RowImportErrorDto(rowIndex, dni, "DUPLICATE_DOCUMENT", "El participante con DNI $dni ya está inscrito en este congreso"))
                    }
                } catch (e: Exception) {
                    errors.add(RowImportErrorDto(rowIndex, dni, "UNHANDLED_ERROR", e.message ?: "Error al procesar la fila"))
                }

                updateProgress(jobId, rowIndex, importedParticipants.size, errors.size)
            }

            val successCount = importedParticipants.size
            val failureCount = errors.size

            auditLogService.logEvent(
                action = "PARTICIPANT_BULK_IMPORT",
                targetEntity = "ParticipantCongress",
                details = "Importación masiva completada en segundo plano para congreso $congressCodeStr: $successCount éxitos, $failureCount errores",
                userId = currentUserId
            )

            val completedJob = importJobManager.updateJob(jobId) { current ->
                current.copy(
                    status = ImportJobStatus.COMPLETED,
                    processedRows = totalRows,
                    successCount = successCount,
                    failureCount = failureCount,
                    importedParticipants = importedParticipants,
                    errors = errors,
                    message = "Importación masiva completada con éxito. Éxitos: $successCount, Errores: $failureCount.",
                    completedAt = Instant.now()
                )
            } ?: return

            // Enviar notificación por WebSocket a clientes suscritos
            messagingTemplate.convertAndSend("/topic/congresses/$congressCodeStr/import-jobs", completedJob)

        } catch (e: Exception) {
            val failedJob = importJobManager.updateJob(jobId) { current ->
                current.copy(
                    status = ImportJobStatus.FAILED,
                    message = "Fallo crítico en importación masiva: ${e.message}",
                    completedAt = Instant.now()
                )
            }
            if (failedJob != null) {
                messagingTemplate.convertAndSend("/topic/congresses/$congressCodeStr/import-jobs", failedJob)
            }
        }
    }

    private fun updateProgress(jobId: String, processedRows: Int, successCount: Int, failureCount: Int) {
        importJobManager.updateJob(jobId) { current ->
            current.copy(
                processedRows = processedRows,
                successCount = successCount,
                failureCount = failureCount
            )
        }
    }

    fun importParticipantsFromExcel(congressCodeStr: String, file: MultipartFile, currentUserId: Long? = null): BulkImportResponse {
        val job = initiateBulkImport(congressCodeStr, file, currentUserId)
        return BulkImportResponse(
            congressCode = congressCodeStr,
            totalRows = job.totalRows,
            successCount = job.successCount,
            failureCount = job.failureCount,
            importedParticipants = job.importedParticipants,
            errors = job.errors
        )
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected fun processRow(
        rowIndex: Int,
        dni: String,
        names: String,
        paternalSurname: String,
        maternalSurname: String?,
        email: String?,
        password: String,
        congress: com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity,
        school: ProfessionalSchoolJpaEntity,
        participantType: com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaEntity,
        overrideParticipantType: Boolean,
        currentUserId: Long?
    ): ImportedParticipantSummaryDto? {
        // A. Buscar o crear Person
        var person = personRepository.findByDocumentNumber(dni)
        if (person == null) {
            person = PersonJpaEntity(
                code = uuidV7Generator.generate(),
                names = names,
                paternalSurname = paternalSurname,
                maternalSurname = maternalSurname,
                documentNumber = dni,
                email = email,
                isActive = true
            )
            person.createdByUserId = currentUserId
            person = personRepository.save(person)
        } else {
            // Actualizar datos si es necesario
            if (email != null && person.email == null) {
                person.email = email
                person = personRepository.save(person)
            }
        }

        // B. Buscar o crear UserAccount con contraseña encriptada
        var userAccount = userAccountRepository.findByIdentifier(dni)
        if (userAccount == null) {
            userAccount = UserAccountJpaEntity(
                code = uuidV7Generator.generate(),
                person = person,
                passwordHash = passwordEncoder.encode(password)!!,
                isActive = true
            )
            userAccount.createdByUserId = currentUserId
            userAccountRepository.save(userAccount)
        }

        // C. Buscar o crear Participant
        var participant = participantRepository.findByPersonId(person.id!!)
        if (participant == null) {
            participant = ParticipantJpaEntity(
                code = uuidV7Generator.generate(),
                person = person,
                participantType = participantType,
                professionalSchool = school,
                isActive = true
            )
            participant.createdByUserId = currentUserId
            participant = participantRepository.save(participant)
        } else if (overrideParticipantType && participant.participantType.id != participantType.id) {
            // Actualizar el tipo si se especificó explícitamente en el Excel
            participant.participantType = participantType
            participant.updatedByUserId = currentUserId
            participant = participantRepository.save(participant)
        }

        // D. Verificar si ya está registrado en este congreso
        val alreadyEnrolled = participantCongressRepository.existsByParticipantIdAndCongressId(participant.id!!, congress.id!!)
        if (alreadyEnrolled) {
            return null
        }

        // E. Crear ParticipantCongress
        val pcCode = uuidV7Generator.generate()
        var participantCongress = ParticipantCongressJpaEntity(
            code = pcCode,
            participant = participant,
            congress = congress,
            status = ParticipantCongressStatus.REGISTERED
        )
        participantCongress.createdByUserId = currentUserId
        participantCongress = participantCongressRepository.save(participantCongress)

        // F. Generar Token QR y guardar HASH SHA-256 + Imagen PNG en disco
        val qrResult = qrGeneratorService.generateAndSaveQrCode(pcCode)
        participantCongress.qrTokenHash = qrResult.tokenHash
        participantCongressRepository.save(participantCongress)

        val fullName = "${person.names} ${person.paternalSurname} ${person.maternalSurname ?: ""}".trim()
        return ImportedParticipantSummaryDto(
            rowNumber = rowIndex,
            participantCongressCode = pcCode.toString(),
            documentNumber = dni,
            fullName = fullName,
            email = person.email
        )
    }

    private fun resolveProfessionalSchool(schoolInput: String): ProfessionalSchoolJpaEntity? {
        if (schoolInput.isBlank()) return null
        return professionalSchoolRepository.findBySchoolKeyIgnoreCase(schoolInput)
            ?: professionalSchoolRepository.findByNameIgnoreCase(schoolInput)
    }
}
