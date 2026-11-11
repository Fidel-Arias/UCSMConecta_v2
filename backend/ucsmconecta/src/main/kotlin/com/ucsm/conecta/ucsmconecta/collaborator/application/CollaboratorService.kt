package com.ucsm.conecta.ucsmconecta.collaborator.application

import com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaRepository
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaRepository
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaEntity
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestAsistencia
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestParticipante
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataRequestRefrigerio
import com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseCollaborator
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaEntity
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaRepository
import com.ucsm.conecta.ucsmconecta.location.infraestructure.persistence.LocationJpaRepository
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaEntity
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.RoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.application.QrGeneratorService
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class CollaboratorService(
    private val personRepository: PersonJpaRepository,
    private val participantRepository: ParticipantJpaRepository,
    private val participantTypeRepository: ParticipantTypeJpaRepository,
    private val professionalSchoolRepository: ProfessionalSchoolJpaRepository,
    private val congressRepository: CongressJpaRepository,
    private val participantCongressRepository: ParticipantCongressJpaRepository,
    private val timeBlockRepository: TimeBlockJpaRepository,
    private val presentationSessionRepository: PresentationSessionJpaRepository,
    private val presentationRegistrationRepository: PresentationRegistrationJpaRepository,
    private val attendanceRepository: AttendanceJpaRepository,
    private val refreshmentRepository: RefreshmentJpaRepository,
    private val locationRepository: LocationJpaRepository,
    private val uuidV7Generator: UuidV7Generator,
    private val qrGeneratorService: QrGeneratorService,
    private val userAccountRepository: UserAccountJpaRepository,
    private val roleRepository: RoleJpaRepository,
    private val userRoleRepository: UserRoleJpaRepository,
    private val passwordEncoder: PasswordEncoder
) {

    @Transactional
    fun registrarParticipante(
        request: DataRequestParticipante,
        escuelaCod: String?,
        congresoCod: String?
    ): DataResponseCollaborator {
        try {
            val docNum = request.numDocumento.trim()
            if (docNum.isBlank()) {
                return DataResponseCollaborator(error = "El número de documento no puede estar vacío.")
            }
            if (request.nombres.isBlank() || request.apPaterno.isBlank()) {
                return DataResponseCollaborator(error = "Los nombres y apellido paterno son obligatorios.")
            }

            val emailClean = request.email.trim().lowercase().ifEmpty { null }

            // Validar si el correo pertenece a otra persona con distinto DNI
            if (emailClean != null) {
                val existingPersonByEmail = personRepository.findByEmailIgnoreCase(emailClean)
                if (existingPersonByEmail != null && existingPersonByEmail.documentNumber != docNum) {
                    return DataResponseCollaborator(
                        error = "El correo electrónico $emailClean ya pertenece a otra persona registrada con DNI ${existingPersonByEmail.documentNumber}."
                    )
                }
            }

            // 1. Buscar o Crear Persona
            var person = personRepository.findByDocumentNumber(docNum)
            if (person == null) {
                person = PersonJpaEntity(
                    code = uuidV7Generator.generate(),
                    names = request.nombres.trim().uppercase(),
                    paternalSurname = request.apPaterno.trim().uppercase(),
                    maternalSurname = request.apMaterno.trim().uppercase().ifEmpty { null },
                    documentNumber = docNum,
                    email = emailClean,
                    isActive = true
                )
                person = personRepository.save(person)
            } else {
                person.names = request.nombres.trim().uppercase()
                person.paternalSurname = request.apPaterno.trim().uppercase()
                if (request.apMaterno.isNotBlank()) person.maternalSurname = request.apMaterno.trim().uppercase()
                if (!emailClean.isNullOrBlank()) person.email = emailClean
                person = personRepository.save(person)
            }

            val personId = requireNotNull(person.id)

            // 2. Buscar o Crear UserAccount para acceso de participante
            val rawPassword = request.password?.takeIf { it.isNotBlank() } ?: docNum
            var userAccount = userAccountRepository.findByPersonId(personId)
                ?: userAccountRepository.findByIdentifier(docNum)
                ?: if (!emailClean.isNullOrBlank()) userAccountRepository.findByIdentifier(emailClean) else null

            if (userAccount == null) {
                userAccount = UserAccountJpaEntity(
                    code = uuidV7Generator.generate(),
                    person = person,
                    passwordHash = passwordEncoder.encode(rawPassword)!!,
                    isActive = true
                )
                userAccount = userAccountRepository.save(userAccount)

                val participantRole = roleRepository.findByRoleKey("ROLE_PARTICIPANT")
                    ?: roleRepository.findByRoleKey("PARTICIPANT")
                if (participantRole != null) {
                    userRoleRepository.save(
                        UserRoleJpaEntity(
                            user = userAccount,
                            role = participantRole
                        )
                    )
                }
            } else {
                if (!userAccount.isActive) {
                    userAccount.isActive = true
                }
                if (!request.password.isNullOrBlank()) {
                    userAccount.passwordHash = passwordEncoder.encode(request.password.trim())!!
                }
                userAccount = userAccountRepository.save(userAccount)

                val activeRoles = userRoleRepository.findActiveRolesByUserId(userAccount.id!!)
                if (activeRoles.none { it.role.roleKey == "ROLE_PARTICIPANT" || it.role.roleKey == "PARTICIPANT" }) {
                    val participantRole = roleRepository.findByRoleKey("ROLE_PARTICIPANT")
                        ?: roleRepository.findByRoleKey("PARTICIPANT")
                    if (participantRole != null) {
                        userRoleRepository.save(
                            UserRoleJpaEntity(
                                user = userAccount,
                                role = participantRole
                            )
                        )
                    }
                }
            }

            // 3. Buscar o Crear Participant
            var participant = participantRepository.findByPersonId(personId)
            if (participant == null) {
                val participantType = participantTypeRepository.findById(request.tipoParticipanteId).orElse(null)
                    ?: return DataResponseCollaborator(error = "Tipo de participante no válido.")

                val school = if (!escuelaCod.isNullOrBlank()) {
                    runCatching { UUID.fromString(escuelaCod) }.getOrNull()?.let {
                        professionalSchoolRepository.findByCode(it)
                    } ?: professionalSchoolRepository.findAll().firstOrNull()
                } else {
                    professionalSchoolRepository.findAll().firstOrNull()
                } ?: return DataResponseCollaborator(error = "Escuela profesional no encontrada.")

                participant = ParticipantJpaEntity(
                    code = uuidV7Generator.generate(),
                    person = person,
                    participantType = participantType,
                    professionalSchool = school,
                    isActive = true
                )
                participant = participantRepository.save(participant)
            }

            val participantId = requireNotNull(participant.id)

            // 3. Buscar Congreso y Matricular
            val congress = if (!congresoCod.isNullOrBlank()) {
                runCatching { UUID.fromString(congresoCod) }.getOrNull()?.let {
                    congressRepository.findByCode(it)
                } ?: congressRepository.findAll().firstOrNull()
            } else {
                congressRepository.findAll().firstOrNull()
            } ?: return DataResponseCollaborator(error = "Congreso no encontrado.")

            val congressId = requireNotNull(congress.id)

            if (participantCongressRepository.existsByParticipantIdAndCongressId(participantId, congressId)) {
                return DataResponseCollaborator(
                    error = "El participante con DNI $docNum ya se encuentra matriculado en este congreso."
                )
            }

            var participantCongress = ParticipantCongressJpaEntity(
                code = uuidV7Generator.generate(),
                participant = participant,
                congress = congress,
                status = ParticipantCongressStatus.REGISTERED
            )
            participantCongress = participantCongressRepository.save(participantCongress)

            val qrResult = qrGeneratorService.generateAndSaveQrCode(participantCongress.code)
            participantCongress.qrTokenHash = qrResult.tokenHash
            participantCongressRepository.save(participantCongress)

            return DataResponseCollaborator(
                success = "Participante ${person.names} ${person.paternalSurname} registrado con éxito con DNI: ${person.documentNumber}"
            )
        } catch (e: Exception) {
            return DataResponseCollaborator(error = "Error al registrar participante: ${e.message}")
        }
    }

    private fun computeSha256(input: String): String {
        return try {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
            java.util.HexFormat.of().formatHex(hashBytes)
        } catch (_: Exception) {
            input
        }
    }

    private fun resolveParticipantCongress(input: String, congressCod: String?): ParticipantCongressJpaEntity? {
        val cleanInput = input.trim()
        if (cleanInput.isBlank()) return null

        // 1. Intentar por número de documento (DNI)
        val personByDoc = personRepository.findByDocumentNumber(cleanInput)
        if (personByDoc != null) {
            val participant = participantRepository.findByPersonId(personByDoc.id!!)
            if (participant != null) {
                val matriculas = participantCongressRepository.findAllByParticipantIdWithDetails(participant.id!!)
                val matched = matriculas.find {
                    congressCod.isNullOrBlank() || it.congress.code.toString().equals(congressCod.trim(), ignoreCase = true)
                }
                if (matched != null) return matched
                val fallback = matriculas.find { it.status == ParticipantCongressStatus.REGISTERED } ?: matriculas.firstOrNull()
                if (fallback != null) return fallback
            }
        }

        // 2. Intentar por correo electrónico
        val personByEmail = personRepository.findByEmailIgnoreCase(cleanInput)
        if (personByEmail != null) {
            val participant = participantRepository.findByPersonId(personByEmail.id!!)
            if (participant != null) {
                val matriculas = participantCongressRepository.findAllByParticipantIdWithDetails(participant.id!!)
                val matched = matriculas.find {
                    congressCod.isNullOrBlank() || it.congress.code.toString().equals(congressCod.trim(), ignoreCase = true)
                }
                if (matched != null) return matched
                val fallback = matriculas.find { it.status == ParticipantCongressStatus.REGISTERED } ?: matriculas.firstOrNull()
                if (fallback != null) return fallback
            }
        }

        // 3. Intentar por Hash de Token QR (SHA-256 del token leído por la cámara)
        val tokenHash = computeSha256(cleanInput)
        val allMatriculas = participantCongressRepository.findAll()
        val matchedByHash = allMatriculas.find { pc ->
            (pc.qrTokenHash != null && pc.qrTokenHash.equals(tokenHash, ignoreCase = true)) ||
            (pc.qrTokenHash != null && pc.qrTokenHash.equals(cleanInput, ignoreCase = true)) ||
            pc.code.toString().equals(cleanInput, ignoreCase = true)
        }
        if (matchedByHash != null) {
            return participantCongressRepository.findAllByParticipantIdWithDetails(matchedByHash.participant.id!!)
                .find { it.id == matchedByHash.id } ?: matchedByHash
        }

        // 4. Intentar por UUID directo (código de matrícula en el congreso)
        val uuid = runCatching { UUID.fromString(cleanInput) }.getOrNull()
        if (uuid != null) {
            val pcByCode = allMatriculas.find { it.code == uuid }
            if (pcByCode != null) {
                return participantCongressRepository.findAllByParticipantIdWithDetails(pcByCode.participant.id!!)
                    .find { it.id == pcByCode.id } ?: pcByCode
            }
        }

        return null
    }

    /**
     * Si el bloque tiene una sola ponencia activa no hay nada que elegir: la inscripción no se exige
     * y se crea aquí para que la asistencia siga colgando de una inscripción (reportes, aforo).
     */
    private fun autoRegisterIfSingleSession(
        participantCongress: ParticipantCongressJpaEntity,
        timeBlock: TimeBlockJpaEntity
    ): PresentationRegistrationJpaEntity? {
        val sessions = presentationSessionRepository.findActiveByTimeBlockIdWithDetails(timeBlock.id!!)
        if (sessions.size != 1) return null
        return presentationRegistrationRepository.save(
            PresentationRegistrationJpaEntity(
                code = uuidV7Generator.generate(),
                participantCongress = participantCongress,
                presentationSession = sessions.single(),
                timeBlock = timeBlock,
                status = PresentationRegistrationStatus.ACTIVE
            )
        )
    }

    @Transactional
    fun registrarAsistencia(
        request: DataRequestAsistencia
    ): DataResponseCollaborator {
        try {
            val input = request.documentoParticipante.trim()
            if (input.isBlank()) {
                return DataResponseCollaborator(error = "Ingrese un número de documento o escanee un QR válido.")
            }

            // 1. Resolver Matrícula del Participante (por DNI, QR token o Código)
            val participantCongress = resolveParticipantCongress(input, request.congresoCod)
                ?: return DataResponseCollaborator(
                    error = "No se encontró ninguna inscripción activa para el participante con el documento o QR proporcionado."
                )

            val person = participantCongress.participant.person

            // 2. Validar estado de la matrícula
            if (participantCongress.status == ParticipantCongressStatus.CANCELLED || participantCongress.status == ParticipantCongressStatus.SUSPENDED) {
                return DataResponseCollaborator(
                    error = "La matrícula de ${person.names} ${person.paternalSurname} se encuentra suspendida o cancelada."
                )
            }

            if (!participantCongress.participant.isActive || !person.isActive) {
                return DataResponseCollaborator(
                    error = "El participante ${person.names} ${person.paternalSurname} se encuentra inactivo."
                )
            }

            // 3. Buscar Bloque Horario
            val timeBlock = timeBlockRepository.findById(request.bloqueId).orElse(null)
                ?: return DataResponseCollaborator(error = "El bloque horario seleccionado no existe.")

            // 4. Validar Inscripción previa a la Presentación (PresentationRegistration)
            val registration = presentationRegistrationRepository.findByParticipantCongressIdAndTimeBlockIdAndStatus(
                participantCongress.id!!,
                timeBlock.id!!,
                PresentationRegistrationStatus.ACTIVE
            ) ?: autoRegisterIfSingleSession(participantCongress, timeBlock)
              ?: return DataResponseCollaborator(
                error = "El participante ${person.names} ${person.paternalSurname} no se encuentra inscrito en ninguna ponencia de este bloque horario."
            )

            // 5. Validar ubicación / sala
            val sessionLocation = registration.presentationSession.location
            val locationMatches = when {
                !request.ubicacionCod.isNullOrBlank() -> sessionLocation.code.toString().equals(request.ubicacionCod.trim(), ignoreCase = true)
                request.ubicacionId != null -> sessionLocation.id == request.ubicacionId
                else -> true
            }

            if (!locationMatches) {
                val registeredTitle = registration.presentationSession.presentation.title
                val registeredLocation = sessionLocation.name
                return DataResponseCollaborator(
                    error = "El participante no está inscrito en esta sala/ubicación. Su registro es para '$registeredTitle' en '$registeredLocation'."
                )
            }

            // 6. Verificar si ya registró asistencia
            if (attendanceRepository.existsByPresentationRegistrationId(registration.id!!)) {
                return DataResponseCollaborator(
                    error = "El participante ${person.names} ${person.paternalSurname} ya tiene su asistencia marcada en este bloque."
                )
            }

            // 7. Verificar aforo de la ubicación
            if (sessionLocation.capacity != null && sessionLocation.capacity!! > 0) {
                val countPresentes = attendanceRepository.findByTimeBlockId(timeBlock.id!!)
                    .count { it.presentationRegistration.presentationSession.location.id == sessionLocation.id }
                if (countPresentes >= sessionLocation.capacity!!) {
                    return DataResponseCollaborator(
                        error = "Aforo completo. La ubicación '${sessionLocation.name}' alcanzó su capacidad máxima (${sessionLocation.capacity} personas)."
                    )
                }
            }

            // 8. Guardar Asistencia
            val attendance = AttendanceJpaEntity(
                code = uuidV7Generator.generate(),
                presentationRegistration = registration,
                status = AttendanceStatus.PRESENT
            )
            attendanceRepository.save(attendance)

            return DataResponseCollaborator(
                success = "Asistencia registrada correctamente para: ${person.names} ${person.paternalSurname} (DNI: ${person.documentNumber})"
            )
        } catch (e: Exception) {
            return DataResponseCollaborator(error = "Error al marcar asistencia: ${e.message}")
        }
    }

    @Transactional
    fun registrarRefrigerio(
        request: DataRequestRefrigerio
    ): DataResponseCollaborator {
        try {
            val input = request.documentoParticipante.trim()
            if (input.isBlank()) {
                return DataResponseCollaborator(error = "Ingrese un número de documento o escanee un QR válido.")
            }

            val participantCongress = resolveParticipantCongress(input, request.congresoCod)
                ?: return DataResponseCollaborator(
                    error = "No se encontró ninguna inscripción activa para el participante con el documento o QR proporcionado."
                )

            val person = participantCongress.participant.person

            if (participantCongress.status == ParticipantCongressStatus.CANCELLED || participantCongress.status == ParticipantCongressStatus.SUSPENDED) {
                return DataResponseCollaborator(
                    error = "La matrícula de ${person.names} ${person.paternalSurname} se encuentra suspendida o cancelada."
                )
            }

            val congress = participantCongress.congress
            val zoneId = ZoneId.of("America/Lima")
            val today = LocalDate.now(zoneId)

            if (congress.startDate != null && congress.endDate != null) {
                if (today.isBefore(congress.startDate) || today.isAfter(congress.endDate)) {
                    return DataResponseCollaborator(error = "No se pueden registrar refrigerios fuera de las fechas del congreso (${congress.startDate} a ${congress.endDate}).")
                }
            }

            val participantCongressId = requireNotNull(participantCongress.id)
            val startOfDay = today.atStartOfDay(zoneId).toInstant()
            val startOfNextDay = today.plusDays(1).atStartOfDay(zoneId).toInstant()

            val deliveredToday = refreshmentRepository.countByParticipantCongressIdAndStatusAndDeliveredAtGreaterThanEqualAndDeliveredAtLessThan(
                participantCongressId,
                RefreshmentStatus.DELIVERED,
                startOfDay,
                startOfNextDay
            )

            val deliveredTotal = refreshmentRepository.countByParticipantCongressIdAndStatus(
                participantCongressId,
                RefreshmentStatus.DELIVERED
            )

            val dailyLimit = congress.dailyRefreshmentLimit.toLong()
            val maxLimit = congress.maxRefreshmentsAllowed.toLong()

            if (deliveredToday >= dailyLimit) {
                return DataResponseCollaborator(
                    error = "El participante ${person.names} ${person.paternalSurname} ya alcanzó su límite diario de refrigerios ($deliveredToday/$dailyLimit)."
                )
            }

            if (deliveredTotal >= maxLimit) {
                return DataResponseCollaborator(
                    error = "El participante ${person.names} ${person.paternalSurname} alcanzó el límite total de refrigerios del congreso ($deliveredTotal/$maxLimit)."
                )
            }

            val refreshment = RefreshmentJpaEntity(
                code = uuidV7Generator.generate(),
                participantCongress = participantCongress,
                status = RefreshmentStatus.DELIVERED
            )
            refreshmentRepository.save(refreshment)

            return DataResponseCollaborator(
                success = "Refrigerio entregado exitosamente a: ${person.names} ${person.paternalSurname} (Entregas de hoy: ${deliveredToday + 1}/$dailyLimit)"
            )
        } catch (e: Exception) {
            return DataResponseCollaborator(error = "Error al entregar refrigerio: ${e.message}")
        }
    }

    @Transactional(readOnly = true)
    fun obtenerAforoYAsistenciasPorBloque(
        bloqueId: Long,
        ubicacionId: Long? = null,
        ubicacionCod: String? = null
    ): com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseAforo {
        val asistenciasEntities = attendanceRepository.findByTimeBlockId(bloqueId)
        val zoneId = ZoneId.of("America/Lima")
        val formatter = java.time.format.DateTimeFormatter.ofPattern("hh:mm a")

        val session = when {
            !ubicacionCod.isNullOrBlank() -> {
                presentationSessionRepository.findAll().firstOrNull {
                    it.timeBlock.id == bloqueId && it.location.code.toString().equals(ubicacionCod.trim(), ignoreCase = true)
                }
            }
            ubicacionId != null -> {
                presentationSessionRepository.findAll().firstOrNull {
                    it.timeBlock.id == bloqueId && it.location.id == ubicacionId
                }
            }
            else -> null
        } ?: presentationSessionRepository.findActiveByTimeBlockIdWithDetails(bloqueId).firstOrNull()
          ?: presentationSessionRepository.findAll().firstOrNull { it.timeBlock.id == bloqueId }

        val targetLocation = session?.location ?: when {
            !ubicacionCod.isNullOrBlank() -> try { locationRepository.findByCode(UUID.fromString(ubicacionCod.trim())) } catch (e: Exception) { null }
            ubicacionId != null -> locationRepository.findById(ubicacionId).orElse(null)
            else -> null
        }
        val locationName = targetLocation?.name ?: "Ubicación Asignada"
        val maxCapacity = targetLocation?.capacity ?: 100

        val filteredEntities = if (targetLocation != null) {
            asistenciasEntities.filter { att ->
                att.presentationRegistration.presentationSession.location.id == targetLocation.id
            }
        } else {
            asistenciasEntities
        }

        val asistencias = filteredEntities.map { att ->
            val person = att.presentationRegistration.participantCongress.participant.person
            val fullName = listOfNotNull(person.names, person.paternalSurname, person.maternalSurname).joinToString(" ")
            val horaLocal = att.attendedAt.atZone(zoneId).format(formatter)

            com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseAsistenciaRegistrada(
                id = att.id ?: 0L,
                documentoNumber = person.documentNumber,
                nombreCompleto = fullName,
                horaAsistencia = horaLocal,
                estado = att.status.name
            )
        }

        val currentCount = asistencias.size
        val percentage = if (maxCapacity > 0) ((currentCount.toFloat() / maxCapacity.toFloat()) * 100).toInt() else 0

        return com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseAforo(
            bloqueId = bloqueId,
            ubicacionesNombre = locationName,
            aforoActual = currentCount,
            capacidadMaxima = maxCapacity,
            aforoLleno = currentCount >= maxCapacity,
            porcentajeOcupacion = percentage.coerceAtMost(100),
            asistencias = asistencias
        )
    }

    @Transactional(readOnly = true)
    fun obtenerAsistenciasPorBloque(
        bloqueId: Long,
        ubicacionId: Long? = null,
        ubicacionCod: String? = null
    ): List<com.ucsm.conecta.ucsmconecta.collaborator.api.dto.DataResponseAsistenciaRegistrada> {
        return obtenerAforoYAsistenciasPorBloque(bloqueId, ubicacionId, ubicacionCod).asistencias
    }
}


