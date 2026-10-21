package com.ucsm.conecta.ucsmconecta.congresscomment.api.dto

import java.time.Instant
import java.util.UUID

data class CongressCommentResponse(

    val code: UUID,

    val content: String?,

    val isActive: Boolean,

    val createdAt: Instant,

    val editedAt: Instant?,

    val deletedAt: Instant?,

    val author: AuthorSummary,

    val parentCommentCode: UUID?,

    val replies: List<CongressCommentResponse> = emptyList()

) {

    data class AuthorSummary(
        val participantCongressCode: UUID,
        val participantCode: UUID,
        val personCode: UUID,
        val fullName: String
    )
}