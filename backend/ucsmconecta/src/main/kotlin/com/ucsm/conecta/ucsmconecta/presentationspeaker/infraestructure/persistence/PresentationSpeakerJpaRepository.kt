package com.ucsm.conecta.ucsmconecta.presentationspeaker.infraestructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PresentationSpeakerJpaRepository :
    JpaRepository<PresentationSpeakerJpaEntity, Long> {

    fun existsByPresentationIdAndSpeakerId(
        presentationId: Long,
        speakerId: Long
    ): Boolean

    @Query(
        """
        SELECT ps
        FROM PresentationSpeakerJpaEntity ps
        JOIN FETCH ps.presentation p
        JOIN FETCH ps.speaker s
        LEFT JOIN FETCH s.academicDegree ad
        WHERE p.code = :presentationCode
          AND p.congress.code = :congressCode
        ORDER BY s.paternalSurname ASC, s.names ASC
        """
    )
    fun findAllByPresentation(
        @Param("presentationCode")
        presentationCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): List<PresentationSpeakerJpaEntity>

    @Query(
        """
        SELECT ps
        FROM PresentationSpeakerJpaEntity ps
        JOIN FETCH ps.presentation p
        JOIN FETCH ps.speaker s
        LEFT JOIN FETCH s.academicDegree ad
        WHERE p.code = :presentationCode
          AND p.congress.code = :congressCode
          AND s.code = :speakerCode
        """
    )
    fun findAssociation(
        @Param("presentationCode")
        presentationCode: UUID,

        @Param("speakerCode")
        speakerCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationSpeakerJpaEntity?

    @Query(
        """
    SELECT ps
    FROM PresentationSpeakerJpaEntity ps

    JOIN FETCH ps.speaker speaker
    LEFT JOIN FETCH speaker.academicDegree academicDegree

    WHERE ps.presentation.id = :presentationId
      AND speaker.isActive = true

    ORDER BY speaker.paternalSurname ASC,
             speaker.names ASC
    """
    )
    fun findActiveByPresentationId(
        @Param("presentationId")
        presentationId: Long
    ): List<PresentationSpeakerJpaEntity>
}