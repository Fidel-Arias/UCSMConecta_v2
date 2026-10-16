package com.ucsm.conecta.ucsmconecta.participant.api.dto

import java.time.Instant
import java.util.UUID

data class ParticipantResponse(

    val code: UUID,

    val person: PersonSummary,

    val participantType:
    ParticipantTypeSummary,

    val professionalSchool:
    ProfessionalSchoolSummary,

    val isActive: Boolean,

    val createdAt: Instant,

    val updatedAt: Instant?

) {

    data class PersonSummary(

        val code: UUID,

        val names: String,

        val paternalSurname: String,

        val maternalSurname: String?,

        val fullName: String,

        val documentNumber: String,

        val email: String?,

        val isActive: Boolean
    )

    data class ParticipantTypeSummary(

        val code: UUID,

        val typeKey: String,

        val description: String
    )

    data class ProfessionalSchoolSummary(

        val code: UUID,

        val schoolKey: String,

        val name: String
    )
}