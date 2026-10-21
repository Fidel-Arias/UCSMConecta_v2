package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MeCongressDto
import org.ucsmconecta.domain.repository.MeRepository

/**
 * Caso de uso: obtener la lista de congresos en los que está inscrito el participante autenticado.
 */
class GetCongressesUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(): Result<List<MeCongressDto>> {
        return repository.getCongresses()
    }
}
