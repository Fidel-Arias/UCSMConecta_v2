package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.domain.repository.MeRepository

class GetLiveCommentsUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(congressCode: String): Result<List<MeCommentDto>> {
        return repository.getComments(congressCode)
    }
}
