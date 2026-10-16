package com.ucsm.conecta.ucsmconecta.me.api.dto

import java.util.UUID

data class MeProfileResponse(

    val participantCode: UUID,

    val person: PersonSummary,

    val participantType: ParticipantTypeSummary,

    val professionalSchool: ProfessionalSchoolSummary
) {

    data class PersonSummary(
        val code: UUID,
        val names: String,
        val paternalSurname: String,
        val maternalSurname: String?,
        val fullName: String,
        val documentNumber: String,
        val email: String?
    )

    data class ParticipantTypeSummary(
        val code: UUID,
        val name: String
    )

    data class ProfessionalSchoolSummary(
        val code: UUID,
        val name: String,
        val acronym: String?
    )
}