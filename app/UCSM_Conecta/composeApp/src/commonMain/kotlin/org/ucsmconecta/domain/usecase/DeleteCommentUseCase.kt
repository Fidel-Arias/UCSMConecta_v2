package org.ucsmconecta.domain.usecase

import org.ucsmconecta.domain.repository.MeRepository

/**
 * Caso de uso: eliminar (soft-delete) un comentario propio del participante autenticado.
 */
class DeleteCommentUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(congressCode: String, commentCode: String): Result<Unit> {
        return repository.deleteComment(congressCode, commentCode)
    }
}
