package com.ucsm.conecta.ucsmconecta.qridentify.application

import com.ucsm.conecta.ucsmconecta.qridentify.api.dto.QrIdentifyResponse
import com.ucsm.conecta.ucsmconecta.qridentify.infraestructure.QrIdentifyRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID

/** Cómo se busca un QR: el token se guarda cifrado (SHA-256) y el código de inscripción también vale. */
class QrLookupKeys(val tokenHash: String, val registrationCode: UUID?)

@Service
class QrIdentifyService(
    private val repository: QrIdentifyRepository
) {

    fun identify(rawCode: String): QrIdentifyResponse {
        val keys = lookupKeys(rawCode)
        val fullName = repository.findFullName(keys.tokenHash, keys.registrationCode)
            ?: throw ResourceNotFoundException(
                errorCode = "QR_NOT_FOUND",
                message = "Este código QR no pertenece a ningún participante"
            )
        return QrIdentifyResponse(fullName = fullName)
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
