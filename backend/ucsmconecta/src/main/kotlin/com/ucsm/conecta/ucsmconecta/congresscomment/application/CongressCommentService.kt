package com.ucsm.conecta.ucsmconecta.congresscomment.application

import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CongressCommentResponse
import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.CreateCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.congresscomment.api.dto.UpdateCongressCommentRequest
import com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence.CongressCommentJpaEntity
import com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence.CongressCommentJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.congresscomment.application.event.CongressCommentChangedEvent
import com.ucsm.conecta.ucsmconecta.congresscomment.application.event.CongressCommentEventType
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class CongressCommentService(

    private val commentRepository:
    CongressCommentJpaRepository,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val uuidV7Generator:
    UuidV7Generator,

    private val eventPublisher:
    ApplicationEventPublisher
) {

    @Transactional
    fun create(
        congressCode: UUID,
        request: CreateCongressCommentRequest
    ): CongressCommentResponse {

        val participantCongress =
            participantCongressRepository
                .findByCodeAndCongressCodeWithDetails(
                    request.participantCongressCode,
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_CONGRESS_NOT_FOUND",

                    message =
                        "Inscripción del participante al congreso no encontrada"
                )

        validateParticipant(
            participantCongress.status,
            participantCongress.participant.isActive,
            participantCongress.participant.person.isActive,
            participantCongress.congress.isActive
        )

        val parentComment =
            request.parentCommentCode
                ?.let { parentCode ->

                    val parent =
                        commentRepository
                            .findParentByCodeAndCongressCode(
                                parentCode,
                                congressCode
                            )
                            ?: throw ResourceNotFoundException(
                                errorCode =
                                    "PARENT_COMMENT_NOT_FOUND",

                                message =
                                    "Comentario padre no encontrado"
                            )

                    if (!parent.isActive) {
                        throw BusinessRuleException(
                            errorCode =
                                "PARENT_COMMENT_INACTIVE",

                            message =
                                "No se puede responder a un comentario eliminado"
                        )
                    }

                    parent
                }

        val content =
            normalizeContent(
                request.content
            )

        val comment =
            CongressCommentJpaEntity(
                code =
                    uuidV7Generator.generate(),

                participantCongress =
                    participantCongress,

                parentComment =
                    parentComment,

                content =
                    content,

                isActive =
                    true
            )

        val saved =
            commentRepository.save(
                comment
            )

        val response =
            toResponse(
                saved,
                includeReplies = false
            )

        eventPublisher.publishEvent(
            CongressCommentChangedEvent(
                type =
                    CongressCommentEventType.CREATED,

                congressCode =
                    congressCode,

                comment =
                    response
            )
        )

        return response
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        commentCode: UUID
    ): CongressCommentResponse {

        val comment =
            findEntity(
                congressCode,
                commentCode
            )

        return toResponse(
            comment,
            includeReplies = true
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        active: Boolean?,
        rootOnly: Boolean,
        page: Int,
        size: Int
    ): PageResponse<CongressCommentResponse> {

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
                    congressCode =
                        congressCode,

                    active =
                        active,

                    rootOnly =
                        rootOnly,

                    pageable =
                        pageable
                )

        return PageResponse(
            content =
                result.content.map {
                    toResponse(
                        it,
                        includeReplies = rootOnly
                    )
                },

            page =
                result.number,

            size =
                result.size,

            totalElements =
                result.totalElements,

            totalPages =
                result.totalPages,

            first =
                result.isFirst,

            last =
                result.isLast
        )
    }

    @Transactional
    fun update(
        congressCode: UUID,
        commentCode: UUID,
        request: UpdateCongressCommentRequest
    ): CongressCommentResponse {

        val comment =
            findEntity(
                congressCode,
                commentCode
            )

        if (!comment.isActive) {
            throw ConflictException(
                errorCode =
                    "COMMENT_ALREADY_DELETED",

                message =
                    "No se puede editar un comentario eliminado"
            )
        }

        val normalized =
            normalizeContent(
                request.content
            )

        if (normalized != comment.content) {
            comment.content =
                normalized

            comment.editedAt =
                Instant.now()
        }

        val saved =
            commentRepository.save(
                comment
            )

        val response =
            toResponse(
                saved,
                includeReplies = false
            )

        eventPublisher.publishEvent(
            CongressCommentChangedEvent(
                type =
                    CongressCommentEventType.UPDATED,

                congressCode =
                    congressCode,

                comment =
                    response
            )
        )

        return response
    }

    @Transactional
    fun delete(
        congressCode: UUID,
        commentCode: UUID
    ) {

        val comment =
            findEntity(
                congressCode,
                commentCode
            )

        if (!comment.isActive) {
            throw ConflictException(
                errorCode =
                    "COMMENT_ALREADY_DELETED",

                message =
                    "El comentario ya se encuentra eliminado"
            )
        }

        comment.isActive =
            false

        comment.deletedAt =
            Instant.now()

        val saved =
            commentRepository.save(
                comment
            )

        val response =
            toResponse(
                saved,
                includeReplies = false
            )

        eventPublisher.publishEvent(
            CongressCommentChangedEvent(
                type =
                    CongressCommentEventType.DELETED,

                congressCode =
                    congressCode,

                comment =
                    response
            )
        )
    }

    private fun findEntity(
        congressCode: UUID,
        commentCode: UUID
    ): CongressCommentJpaEntity {

        return commentRepository
            .findByCodeAndCongressCodeWithDetails(
                commentCode =
                    commentCode,

                congressCode =
                    congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "CONGRESS_COMMENT_NOT_FOUND",

                message =
                    "Comentario no encontrado"
            )
    }

    private fun validateParticipant(
        status: ParticipantCongressStatus,
        participantActive: Boolean,
        personActive: Boolean,
        congressActive: Boolean
    ) {

        if (
            status != ParticipantCongressStatus.REGISTERED &&
            status != ParticipantCongressStatus.OBSERVED
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_CONGRESS_NOT_ELIGIBLE",

                message =
                    "El participante no está habilitado para comentar"
            )
        }

        if (!participantActive) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_INACTIVE",

                message =
                    "El participante se encuentra inactivo"
            )
        }

        if (!personActive) {
            throw BusinessRuleException(
                errorCode =
                    "PERSON_INACTIVE",

                message =
                    "La persona asociada se encuentra inactiva"
            )
        }

        if (!congressActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONGRESS_INACTIVE",

                message =
                    "El congreso se encuentra inactivo"
            )
        }
    }

    private fun normalizeContent(
        content: String
    ): String {

        val normalized =
            content.trim()

        if (normalized.isBlank()) {
            throw BusinessRuleException(
                errorCode =
                    "EMPTY_COMMENT_CONTENT",

                message =
                    "El comentario no puede estar vacío"
            )
        }

        return normalized
    }

    private fun toResponse(
        comment: CongressCommentJpaEntity,
        includeReplies: Boolean
    ): CongressCommentResponse {

        val participantCongress =
            comment.participantCongress

        val participant =
            participantCongress.participant

        val person =
            participant.person

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            )
                .joinToString(" ")

        val replies =
            if (
                includeReplies &&
                comment.parentComment == null
            ) {

                commentRepository
                    .findActiveReplies(
                        parentCommentCode =
                            comment.code,

                        congressCode =
                            participantCongress
                                .congress
                                .code
                    )
                    .map {
                        toResponse(
                            it,
                            includeReplies = false
                        )
                    }

            } else {
                emptyList()
            }

        return CongressCommentResponse(
            code =
                comment.code,

            content =
                if (comment.isActive) {
                    comment.content
                } else {
                    null
                },

            isActive =
                comment.isActive,

            createdAt =
                comment.createdAt,

            editedAt =
                comment.editedAt,

            deletedAt =
                comment.deletedAt,

            author =
                CongressCommentResponse
                    .AuthorSummary(
                        participantCongressCode =
                            participantCongress.code,

                        participantCode =
                            participant.code,

                        personCode =
                            person.code,

                        fullName =
                            fullName
                    ),

            parentCommentCode =
                comment.parentComment
                    ?.code,

            replies =
                replies
        )
    }
}