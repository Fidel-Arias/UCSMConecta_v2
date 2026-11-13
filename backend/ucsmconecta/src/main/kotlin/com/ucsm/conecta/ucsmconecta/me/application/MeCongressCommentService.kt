package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CongressCommentResponse
import com.ucsm.conecta.ucsmconecta.congresscomment.application.event.CongressCommentChangedEvent
import com.ucsm.conecta.ucsmconecta.congresscomment.application.event.CongressCommentEventType
import com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence.CongressCommentJpaEntity
import com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence.CongressCommentJpaRepository
import com.ucsm.conecta.ucsmconecta.me.api.dto.CreateMyCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.UpdateMyCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class MeCongressCommentService(

    private val currentParticipantResolver:
    CurrentParticipantResolver,

    private val commentRepository:
    CongressCommentJpaRepository,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val uuidV7Generator:
    UuidV7Generator,

    private val eventPublisher:
    ApplicationEventPublisher
) {

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        rootOnly: Boolean,
        page: Int,
        size: Int,
        authentication: Authentication
    ): PageResponse<CongressCommentResponse> {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val participantId =
            requireNotNull(participant.id)

        // Verificar que el participante pertenezca al congreso (BOLA)
        participantCongressRepository
            .findByParticipantIdAndCongressCodeWithDetails(
                participantId = participantId,
                congressCode = congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode = "MY_CONGRESS_NOT_FOUND",
                message = "El participante no se encuentra inscrito en este congreso"
            )

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.DESC,
                    "createdAt"
                )
            )

        val result =
            commentRepository
                .findByCongress(
                    congressCode = congressCode,
                    active = true,
                    rootOnly = rootOnly,
                    pageable = pageable
                )

        // Las respuestas de toda la página en una sola consulta (antes: una por comentario)
        val repliesByParent: Map<UUID, List<CongressCommentJpaEntity>> =
            if (rootOnly && result.content.isNotEmpty()) {
                commentRepository
                    .findActiveRepliesByParentCodes(
                        parentCommentCodes = result.content.map { it.code },
                        congressCode = congressCode
                    )
                    .groupBy { requireNotNull(it.parentComment).code }
            } else {
                emptyMap()
            }

        return PageResponse(
            content =
                result.content.map {
                    buildResponse(
                        it,
                        replies = repliesByParent[it.code].orEmpty().map { reply -> buildResponse(reply, replies = emptyList()) }
                    )
                },
            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            first = result.isFirst,
            last = result.isLast
        )
    }

    @Transactional
    fun create(
        congressCode: UUID,
        request: CreateMyCongressCommentRequest,
        authentication: Authentication
    ): CongressCommentResponse {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val participantId =
            requireNotNull(participant.id)

        val participantCongress =
            participantCongressRepository
                .findByParticipantIdAndCongressCodeWithDetails(
                    participantId = participantId,
                    congressCode = congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode = "MY_CONGRESS_NOT_FOUND",
                    message = "El participante no se encuentra inscrito en este congreso"
                )

        validateParticipantEligibility(participantCongress.status)

        val parentComment =
            request.parentCommentCode?.let { parentCode ->
                val parent =
                    commentRepository
                        .findParentByCodeAndCongressCode(
                            parentCode,
                            congressCode
                        )
                        ?: throw ResourceNotFoundException(
                            errorCode = "PARENT_COMMENT_NOT_FOUND",
                            message = "Comentario padre no encontrado"
                        )

                if (!parent.isActive) {
                    throw BusinessRuleException(
                        errorCode = "PARENT_COMMENT_INACTIVE",
                        message = "No se puede responder a un comentario eliminado"
                    )
                }

                parent
            }

        val content = normalizeContent(request.content)

        val comment =
            CongressCommentJpaEntity(
                code = uuidV7Generator.generate(),
                participantCongress = participantCongress,
                parentComment = parentComment,
                content = content,
                isActive = true
            )

        val saved = commentRepository.save(comment)

        val response = toResponse(saved, includeReplies = false)

        eventPublisher.publishEvent(
            CongressCommentChangedEvent(
                type = CongressCommentEventType.CREATED,
                congressCode = congressCode,
                comment = response
            )
        )

        return response
    }

    @Transactional
    fun update(
        congressCode: UUID,
        commentCode: UUID,
        request: UpdateMyCongressCommentRequest,
        authentication: Authentication
    ): CongressCommentResponse {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val comment =
            findEntity(congressCode, commentCode)

        verifyCommentOwnership(comment, participant.id!!)

        if (!comment.isActive) {
            throw ConflictException(
                errorCode = "COMMENT_ALREADY_DELETED",
                message = "No se puede editar un comentario eliminado"
            )
        }

        val normalized = normalizeContent(request.content)

        if (normalized != comment.content) {
            comment.content = normalized
            comment.editedAt = Instant.now()
        }

        val saved = commentRepository.save(comment)

        val response = toResponse(saved, includeReplies = false)

        eventPublisher.publishEvent(
            CongressCommentChangedEvent(
                type = CongressCommentEventType.UPDATED,
                congressCode = congressCode,
                comment = response
            )
        )

        return response
    }

    @Transactional
    fun delete(
        congressCode: UUID,
        commentCode: UUID,
        authentication: Authentication
    ) {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val comment =
            findEntity(congressCode, commentCode)

        verifyCommentOwnership(comment, participant.id!!)

        if (!comment.isActive) {
            throw ConflictException(
                errorCode = "COMMENT_ALREADY_DELETED",
                message = "El comentario ya se encuentra eliminado"
            )
        }

        comment.isActive = false
        comment.deletedAt = Instant.now()

        val saved = commentRepository.save(comment)

        val response = toResponse(saved, includeReplies = false)

        eventPublisher.publishEvent(
            CongressCommentChangedEvent(
                type = CongressCommentEventType.DELETED,
                congressCode = congressCode,
                comment = response
            )
        )
    }

    private fun findEntity(
        congressCode: UUID,
        commentCode: UUID
    ): CongressCommentJpaEntity {

        return commentRepository
            .findByCodeAndCongressCodeWithDetails(
                commentCode = commentCode,
                congressCode = congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode = "CONGRESS_COMMENT_NOT_FOUND",
                message = "Comentario no encontrado"
            )
    }

    private fun verifyCommentOwnership(
        comment: CongressCommentJpaEntity,
        authenticatedParticipantId: Long
    ) {
        if (comment.participantCongress.participant.id != authenticatedParticipantId) {
            throw AccessDeniedException(
                "Solo el autor puede modificar o eliminar este comentario"
            )
        }
    }

    private fun validateParticipantEligibility(
        status: ParticipantCongressStatus
    ) {
        if (
            status != ParticipantCongressStatus.REGISTERED &&
            status != ParticipantCongressStatus.OBSERVED
        ) {
            throw BusinessRuleException(
                errorCode = "PARTICIPANT_CONGRESS_NOT_ELIGIBLE",
                message = "El participante no está habilitado para comentar"
            )
        }
    }

    private fun normalizeContent(content: String): String {
        val normalized = content.trim()
        if (normalized.isBlank()) {
            throw BusinessRuleException(
                errorCode = "EMPTY_COMMENT_CONTENT",
                message = "El comentario no puede estar vacío"
            )
        }
        return normalized
    }

    private fun toResponse(
        comment: CongressCommentJpaEntity,
        includeReplies: Boolean
    ): CongressCommentResponse {

        val replies =
            if (includeReplies && comment.parentComment == null) {
                commentRepository
                    .findActiveReplies(
                        parentCommentCode = comment.code,
                        congressCode = comment.participantCongress.congress.code
                    )
                    .map {
                        toResponse(it, includeReplies = false)
                    }
            } else {
                emptyList()
            }

        return buildResponse(comment, replies)
    }

    private fun buildResponse(
        comment: CongressCommentJpaEntity,
        replies: List<CongressCommentResponse>
    ): CongressCommentResponse {

        val participantCongress = comment.participantCongress
        val participant = participantCongress.participant
        val person = participant.person

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            )
                .joinToString(" ")

        return CongressCommentResponse(
            code = comment.code,
            content = if (comment.isActive) comment.content else null,
            isActive = comment.isActive,
            createdAt = comment.createdAt,
            editedAt = comment.editedAt,
            deletedAt = comment.deletedAt,
            author =
                CongressCommentResponse.AuthorSummary(
                    participantCongressCode = participantCongress.code,
                    participantCode = participant.code,
                    personCode = person.code,
                    fullName = fullName
                ),
            parentCommentCode = comment.parentComment?.code,
            replies = replies
        )
    }
}
