package com.ucsm.conecta.ucsmconecta.qridentify.application

import com.ucsm.conecta.ucsmconecta.qridentify.api.dto.QrIdentifyResponse
import com.ucsm.conecta.ucsmconecta.qridentify.infraestructure.QrIdentifyRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.CongressAuthorizationService
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID

/** Cómo se busca un QR: el token se guarda cifrado (SHA-256) y el código de inscripción también vale. */
class QrLookupKeys(val tokenHash: String, val registrationCode: UUID?)

@Service
class QrIdentifyService(
    private val repository: QrIdentifyRepository,
    private val congressAuthorizationService: CongressAuthorizationService
) {

    /**
     * Solo identifica QR de congresos que el usuario gestiona (Super Administrador: todos; administrador u
     * organizador: los suyos). Un QR de otro congreso responde igual que uno desconocido, para no revelar quién existe.
     */
    fun identify(rawCode: String, authentication: Authentication): QrIdentifyResponse {
        val keys = lookupKeys(rawCode)
        val owner = repository.findOwner(keys.tokenHash, keys.registrationCode)
            ?.takeIf { congressAuthorizationService.canManage(it.congressCode, authentication) }
            ?: throw ResourceNotFoundException(
                errorCode = "QR_NOT_FOUND",
                message = "Este código QR no pertenece a ningún participante de tus congresos"
            )
        return QrIdentifyResponse(fullName = owner.fullName)
    }

    companion object {
        private val uuidPattern = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        fun lookupKeys(rawCode: String): QrLookupKeys {
            val code = rawCode.trim()
            val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.toByteArray(Charsets.UTF_8)))
            val uuid = if (uuidPattern.matches(code)) UUID.fromString(code) else null
            return QrLookupKeys(hash, uuid)
        }
    }
}
