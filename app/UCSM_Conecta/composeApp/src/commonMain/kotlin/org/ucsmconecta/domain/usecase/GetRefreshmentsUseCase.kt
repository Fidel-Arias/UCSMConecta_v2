package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MyRefreshmentDto
import org.ucsmconecta.domain.repository.MeRepository

/**
 * Caso de uso: obtener el estado de los refrigerios del participante en un congreso.
 */
class GetRefreshmentsUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(congressCode: String): Result<List<MyRefreshmentDto>> {
        return repository.getRefreshments(congressCode)
    }
}
