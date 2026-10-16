package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MeProfileDto
import org.ucsmconecta.domain.repository.MeRepository

class GetStudentProfileUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(): Result<MeProfileDto> {
        return repository.getProfile()
    }
}
