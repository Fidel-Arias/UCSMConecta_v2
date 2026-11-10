package com.ucsm.conecta.ucsmconecta.credentialmail.application

import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.CredentialMailItemResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.CredentialMailStatus
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.CredentialMailSummaryResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.MailProviderCheckResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.MailProviderQuotaResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.SendCredentialMailsRequest
import com.ucsm.conecta.ucsmconecta.credentialmail.api.dto.SendCredentialMailsResponse
import com.ucsm.conecta.ucsmconecta.credentialmail.config.MailProperties
import com.ucsm.conecta.ucsmconecta.credentialmail.infraestructure.CredentialMailRepository
import com.ucsm.conecta.ucsmconecta.credentialmail.infraestructure.MailTarget
import com.ucsm.conecta.ucsmconecta.participantcongress.application.QrGeneratorService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException

@Service
class CredentialMailService(
    private val repository: CredentialMailRepository,
    private val renderer: CredentialMailRenderer,
    private val sender: CredentialMailSender,
    private val qrGeneratorService: QrGeneratorService,
    private val props: MailProperties,
    @Qualifier("mailTaskExecutor") private val executor: Executor
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val zone = ZoneId.of("America/Lima")

    @Volatile
    private var schemaReady = false

    @EventListener(ApplicationReadyEvent::class)
    fun prepareOnStartup() {
        try {
            ensureReady()
        } catch (e: Exception) {
            log.error("No se pudo preparar ucsm.credential_mail al arrancar: {}", e.message)
        }
    }

    fun summary(congressCode: UUID): CredentialMailSummaryResponse {
        ensureCongress(congressCode)
        val counts = repository.counts(congressCode)
        val used = repository.usedSince(startOfToday())
        return CredentialMailSummaryResponse(
            total = counts.total,
            pending = counts.pending,
            sending = counts.sending,
            sent = counts.sent,
            failed = counts.failed,
            providers = props.providers.map {
                MailProviderQuotaResponse(
                    key = it.key,
                    name = it.name,
                    dailyLimit = it.dailyLimit,
                    sentToday = used[it.key] ?: 0,
                    enabled = it.usable && sender.isUsable(it.key)
                )
            }
        )
    }

    fun list(
        congressCode: UUID,
        status: CredentialMailStatus?,
        search: String?,
        page: Int,
        size: Int
    ): PageResponse<CredentialMailItemResponse> {
        ensureCongress(congressCode)
        val (rows, total) = repository.list(congressCode, status?.name, search, page, size)
        val totalPages = if (total == 0L) 0 else ((total + size - 1) / size).toInt()
        return PageResponse(
            content = rows.map {
                CredentialMailItemResponse(
                    registrationCode = it.registrationCode,
                    fullName = it.fullName,
                    documentNumber = it.documentNumber,
                    email = it.email,
                    status = CredentialMailStatus.valueOf(it.status),
                    provider = it.provider,
                    attempts = it.attempts,
                    lastError = it.lastError,
                    sentAt = it.sentAt
                )
            },
            page = page,
            size = size,
            totalElements = total,
            totalPages = totalPages,
            first = page == 0,
            last = page + 1 >= totalPages
        )
    }

    /**
     * Pone en cola el envío (sin bloquear la petición): reserva la cuota de hoy de cada proveedor,
     * marca las inscripciones como "enviando" y un hilo aparte manda los correos de uno en uno.
     */
    fun send(congressCode: UUID, request: SendCredentialMailsRequest): SendCredentialMailsResponse {
        ensureCongress(congressCode)
        repository.recoverStale()

        val usable = props.providers.filter { it.usable && sender.isUsable(it.key) }
        if (usable.isEmpty()) {
            throw BusinessRuleException(
                errorCode = "MAIL_PROVIDER_NOT_CONFIGURED",
                message = "No hay ningún proveedor de correo configurado. Revisa las claves SMTP del servidor."
            )
        }

        val used = repository.usedSince(startOfToday())
        val remaining = usable.map { it.key to (it.dailyLimit - (used[it.key] ?: 0)).coerceAtLeast(0) }
        val totalRemaining = remaining.sumOf { it.second }
        if (totalRemaining == 0) {
            throw BusinessRuleException(
                errorCode = "MAIL_DAILY_QUOTA_EXHAUSTED",
                message = "Se agotó la cuota de envío de hoy. Los pendientes se podrán enviar mañana."
            )
        }

        val targets = repository.findTargets(
            code = congressCode,
            onlyFailed = request.onlyFailed == true,
            registrationCodes = request.registrationCodes.orEmpty(),
            limit = totalRemaining
        )
        if (targets.isEmpty()) return SendCredentialMailsResponse(queued = 0, remainingToday = totalRemaining)

        val providers = CredentialMailAllocator.assign(targets.size, remaining)
        repository.markSending(targets, providers)

        val jobs = targets.zip(providers)
        try {
            executor.execute { process(jobs) }
        } catch (e: RejectedExecutionException) {
            targets.forEach { repository.markFailed(it.participantCongressId, "Cola de envío llena") }
            throw BusinessRuleException(
                errorCode = "MAIL_QUEUE_FULL",
                message = "Hay demasiados envíos en curso. Espera a que terminen e intenta de nuevo."
            )
        }
        return SendCredentialMailsResponse(queued = targets.size, remainingToday = totalRemaining - targets.size)
    }

    /** Comprueba las claves de un proveedor (conexión y autenticación) sin enviar ningún correo. */
    fun checkProvider(congressCode: UUID, providerKey: String): MailProviderCheckResponse {
        ensureCongress(congressCode)
        val provider = props.providers.firstOrNull { it.key == providerKey }
            ?: throw ResourceNotFoundException(errorCode = "MAIL_PROVIDER_NOT_FOUND", message = "Proveedor no encontrado")
        if (!provider.usable || !sender.isUsable(provider.key)) {
            return MailProviderCheckResponse(false, "Está desactivado o faltan sus claves SMTP en el servidor.")
        }
        return try {
            sender.testConnection(provider.key)
            MailProviderCheckResponse(true, "Conexión y credenciales correctas.")
        } catch (e: Exception) {
            MailProviderCheckResponse(false, "No se pudo conectar: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun process(jobs: List<Pair<MailTarget, String>>) {
        val available = props.providers.filter { it.usable && sender.isUsable(it.key) }.map { it.key }
        jobs.forEachIndexed { i, (target, providerKey) ->
            try {
                // El QR existente en disco; si falta, el servicio genera uno válido con el código de inscripción
                val qr = runCatching { qrGeneratorService.getQrImageBytes(target.registrationCode) }
                    .onFailure { log.warn("No se pudo obtener el QR de {}: {}", target.registrationCode, it.message) }
                    .getOrNull()
                val mail = renderer.render(target.names, target.email, hasQr = qr != null)
                val qrName = CredentialMailSender.qrFileName(target.names)
                val usedProvider = CredentialMailFailover.send(providerKey, available) {
                    sender.send(it, target.email, mail, qr, qrName)
                }
                repository.markSent(target.participantCongressId, usedProvider)
            } catch (e: Exception) {
                repository.markFailed(target.participantCongressId, e.message ?: e.javaClass.simpleName)
            }
            if (i < jobs.lastIndex) Thread.sleep(PAUSE_BETWEEN_MAILS_MS)
        }
    }

    private fun startOfToday() = LocalDate.now(zone).atStartOfDay(zone).toInstant()

    private fun ensureCongress(congressCode: UUID) {
        ensureReady()
        if (!repository.congressExists(congressCode)) {
            throw ResourceNotFoundException(errorCode = "CONGRESS_NOT_FOUND", message = "Congreso no encontrado")
        }
    }

    private fun ensureReady() {
        if (schemaReady) return
        try {
            repository.ensureSchema()
            schemaReady = true
        } catch (e: Exception) {
            throw BusinessRuleException(
                errorCode = "CREDENTIAL_MAIL_SCHEMA",
                message = "No se pudo preparar la tabla ucsm.credential_mail. " +
                    "Ejecuta backend/db/credential_mail.sql con un usuario con permisos."
            )
        }
    }

    companion object {
        private const val PAUSE_BETWEEN_MAILS_MS = 250L
    }
}
