package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.domain.repository.MeRepository

class GetCongressScheduleUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(congressCode: String): Result<MeScheduleDto> {
        return repository.getSchedule(congressCode)
    }
}
