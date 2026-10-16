package org.ucsmconecta.domain.usecase

import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.domain.repository.MeRepository

class PostLiveCommentUseCase(
    private val repository: MeRepository
) {
    suspend operator fun invoke(
        congressCode: String,
        content: String,
        parentCode: String? = null
    ): Result<MeCommentDto> {
        return repository.postComment(congressCode, content, parentCode)
    }
}
