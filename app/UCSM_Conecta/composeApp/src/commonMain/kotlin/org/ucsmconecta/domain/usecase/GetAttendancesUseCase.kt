package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.domain.repository.MeRepository

/**
 * Caso de uso: obtener las asistencias registradas del participante en un congreso.
 */
class GetAttendancesUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(congressCode: String): Result<List<MyAttendanceDto>> {
        return repository.getAttendances(congressCode)
    }
}
