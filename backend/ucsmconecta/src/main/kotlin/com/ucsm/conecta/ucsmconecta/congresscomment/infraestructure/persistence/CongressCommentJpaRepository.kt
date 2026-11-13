package com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface CongressCommentJpaRepository :
    JpaRepository<CongressCommentJpaEntity, Long> {

    @Query(
        """
        SELECT cc
        FROM CongressCommentJpaEntity cc

        JOIN FETCH cc.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person
        JOIN FETCH pc.congress congress

        LEFT JOIN FETCH cc.parentComment parent

        WHERE cc.code = :commentCode
          AND congress.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("commentCode")
        commentCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): CongressCommentJpaEntity?

    @Query(
        """
        SELECT cc
        FROM CongressCommentJpaEntity cc

        JOIN FETCH cc.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person
        JOIN FETCH pc.congress congress

        LEFT JOIN FETCH cc.parentComment parent

        WHERE cc.code = :parentCommentCode
          AND congress.code = :congressCode
        """
    )
    fun findParentByCodeAndCongressCode(
        @Param("parentCommentCode")
        parentCommentCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): CongressCommentJpaEntity?

    @Query(
        // JOIN FETCH del autor y del padre: antes cada comentario disparaba 3 o 4 consultas más (N+1)
        value = """
        SELECT cc
        FROM CongressCommentJpaEntity cc

        JOIN FETCH cc.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person
        LEFT JOIN FETCH cc.parentComment parent

        WHERE pc.congress.code = :congressCode

          AND (
                :active IS NULL
                OR cc.isActive = :active
          )

          AND (
                :rootOnly = false
                OR cc.parentComment IS NULL
          )
        """,
        countQuery = """
        SELECT COUNT(cc)
        FROM CongressCommentJpaEntity cc

        JOIN cc.participantCongress pc

        WHERE pc.congress.code = :congressCode

          AND (
                :active IS NULL
                OR cc.isActive = :active
          )

          AND (
                :rootOnly = false
                OR cc.parentComment IS NULL
          )
        """
    )
    fun findByCongress(
        @Param("congressCode")
        congressCode: UUID,

        @Param("active")
        active: Boolean?,

        @Param("rootOnly")
        rootOnly: Boolean,

        pageable: Pageable
    ): Page<CongressCommentJpaEntity>

    @Query(
        """
        SELECT cc
        FROM CongressCommentJpaEntity cc

        JOIN FETCH cc.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person

        WHERE cc.parentComment.code = :parentCommentCode
          AND pc.congress.code = :congressCode
          AND cc.isActive = true

        ORDER BY cc.createdAt ASC
        """
    )
    fun findActiveReplies(
        @Param("parentCommentCode")
        parentCommentCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): List<CongressCommentJpaEntity>

    /** Respuestas activas de varios comentarios de una sola vez (en vez de una consulta por comentario). */
    @Query(
        """
        SELECT cc
        FROM CongressCommentJpaEntity cc

        JOIN FETCH cc.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person
        JOIN FETCH cc.parentComment parent

        WHERE parent.code IN :parentCommentCodes
          AND pc.congress.code = :congressCode
          AND cc.isActive = true

        ORDER BY cc.createdAt ASC
        """
    )
    fun findActiveRepliesByParentCodes(
        @Param("parentCommentCodes")
        parentCommentCodes: Collection<UUID>,

        @Param("congressCode")
        congressCode: UUID
    ): List<CongressCommentJpaEntity>
}
