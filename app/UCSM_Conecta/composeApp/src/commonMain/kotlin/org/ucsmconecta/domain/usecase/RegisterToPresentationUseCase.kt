package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.PresentationRegistrationDto
import org.ucsmconecta.domain.repository.MeRepository

class RegisterToPresentationUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(
        congressCode: String,
        participantCongressCode: String,
        sessionCode: String
    ): Result<PresentationRegistrationDto> {
        return repository.registerToPresentation(congressCode, participantCongressCode, sessionCode)
    }
}
