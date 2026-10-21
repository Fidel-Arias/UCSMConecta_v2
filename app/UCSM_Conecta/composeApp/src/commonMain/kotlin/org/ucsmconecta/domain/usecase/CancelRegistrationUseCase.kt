package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.PresentationRegistrationDto
import org.ucsmconecta.domain.repository.MeRepository

class CancelRegistrationUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(
        congressCode: String,
        participantCongressCode: String,
        registrationCode: String,
        reason: String? = null
    ): Result<PresentationRegistrationDto> {
        return repository.cancelRegistration(congressCode, participantCongressCode, registrationCode, reason)
    }
}
