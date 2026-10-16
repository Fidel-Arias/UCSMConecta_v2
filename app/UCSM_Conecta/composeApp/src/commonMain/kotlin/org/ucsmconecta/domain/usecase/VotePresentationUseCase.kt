package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.VoteDto
import org.ucsmconecta.domain.repository.MeRepository

/**
 * Crea o actualiza un voto. Si ya existe voteCode, actualiza; si no, crea.
 */
class VotePresentationUseCase(
    private val repository: MeRepository
) {
    suspend fun create(
        congressCode: String,
        attendanceCode: String,
        score: Int
    ): Result<VoteDto> {
        return repository.createVote(congressCode, attendanceCode, score)
    }

    suspend fun update(
        congressCode: String,
        voteCode: String,
        score: Int,
        attendanceCode: String
    ): Result<VoteDto> {
        return repository.updateVote(congressCode, voteCode, score, attendanceCode)
    }
}
