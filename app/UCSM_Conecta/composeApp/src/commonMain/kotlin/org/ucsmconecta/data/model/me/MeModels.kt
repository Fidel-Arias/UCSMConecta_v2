package org.ucsmconecta.data.model.me

import kotlinx.serialization.Serializable

@Serializable
data class MeProfileDto(
    val participantCode: String,
    val person: PersonSummaryDto,
    val participantType: ParticipantTypeSummaryDto,
    val professionalSchool: ProfessionalSchoolSummaryDto
) {
    @Serializable
    data class PersonSummaryDto(
        val code: String,
        val names: String,
        val paternalSurname: String,
        val maternalSurname: String? = null,
        val fullName: String,
        val documentNumber: String,
        val email: String? = null
    )

    @Serializable
    data class ParticipantTypeSummaryDto(
        val code: String,
        val name: String
    )

    @Serializable
    data class ProfessionalSchoolSummaryDto(
        val code: String,
        val name: String,
        val acronym: String
    )
}

@Serializable
data class MeCongressDto(
    val participantCongressCode: String,
    val status: String,
    val registeredAt: String,
    val congress: CongressSummaryDto
) {
    @Serializable
    data class CongressSummaryDto(
        val code: String,
        val acronym: String,
        val name: String,
        val startDate: String,
        val endDate: String,
        val isActive: Boolean
    )
}

@Serializable
data class MeScheduleDto(
    val congress: CongressHeaderDto,
    val days: List<DaySummaryDto> = emptyList()
) {
    @Serializable
    data class CongressHeaderDto(
        val code: String,
        val acronym: String,
        val name: String
    )

    @Serializable
    data class DaySummaryDto(
        val code: String,
        val date: String,
        val blocks: List<TimeBlockSummaryDto> = emptyList()
    )

    @Serializable
    data class TimeBlockSummaryDto(
        val code: String,
        val startTime: String,
        val endTime: String,
        val sessions: List<SessionSummaryDto> = emptyList()
    )

    @Serializable
    data class SessionSummaryDto(
        val code: String,
        val presentation: PresentationSummaryDto,
        val location: LocationSummaryDto,
        val speakers: List<SpeakerSummaryDto> = emptyList(),
        val myRegistration: MyRegistrationSummaryDto? = null,
        val registeredCount: Int = 0
    )

    @Serializable
    data class PresentationSummaryDto(
        val code: String,
        val title: String,
        val description: String? = null
    )

    @Serializable
    data class LocationSummaryDto(
        val code: String,
        val name: String,
        val description: String? = null,
        val capacity: Int
    )

    @Serializable
    data class SpeakerSummaryDto(
        val code: String,
        val fullName: String,
        val academicDegree: String? = null
    )

    @Serializable
    data class MyRegistrationSummaryDto(
        val code: String,
        val status: String
    )
}

@Serializable
data class MyAttendanceDto(
    val code: String,
    val status: String,
    val attendedAt: String,
    val cancelledAt: String? = null,
    val registration: RegistrationSummaryDto? = null,
    val presentationSession: PresentationSessionSummaryDto? = null
) {
    @Serializable
    data class RegistrationSummaryDto(
        val code: String,
        val session: SessionSummaryDto? = null
    )

    @Serializable
    data class SessionSummaryDto(
        val code: String,
        val presentation: PresentationSummaryDto? = null,
        val timeBlock: TimeBlockSummaryDto? = null,
        val location: LocationSummaryDto? = null
    )

    @Serializable
    data class PresentationSummaryDto(
        val code: String,
        val title: String
    )

    @Serializable
    data class TimeBlockSummaryDto(
        val code: String,
        val date: String? = null,
        val startTime: String? = null,
        val endTime: String? = null
    )

    @Serializable
    data class LocationSummaryDto(
        val code: String,
        val name: String
    )

    @Serializable
    data class PresentationSessionSummaryDto(
        val code: String,
        val presentationTitle: String? = null,
        val locationName: String? = null,
        val date: String? = null,
        val startTime: String? = null,
        val endTime: String? = null
    )

    val sessionCode: String?
        get() = registration?.session?.code ?: presentationSession?.code
}

@Serializable
data class MyRefreshmentDto(
    val code: String,
    val status: String,
    val deliveredAt: String,
    val cancelledAt: String? = null
)

@Serializable
data class MeCommentDto(
    val code: String,
    val content: String? = null,
    val isActive: Boolean,
    val createdAt: String,
    val editedAt: String? = null,
    val deletedAt: String? = null,
    val author: AuthorSummaryDto,
    val parentCommentCode: String? = null,
    val replies: List<MeCommentDto> = emptyList()
) {
    @Serializable
    data class AuthorSummaryDto(
        val participantCongressCode: String,
        val participantCode: String,
        val personCode: String,
        val fullName: String
    )
}

@Serializable
data class CreateMyCommentRequestDto(
    val content: String,
    val parentCommentCode: String? = null
)

@Serializable
data class UpdateMyCommentRequestDto(
    val content: String
)

@Serializable
data class CongressCommentSocketEventDto(
    val type: String, // "CREATED" | "UPDATED" | "DELETED"
    val congressCode: String,
    val comment: MeCommentDto,
    val occurredAt: String? = null
)

@Serializable
data class PresentationRegistrationSocketEventDto(
    val type: String,
    val congressCode: String,
    val sessionCode: String,
    val registeredCount: Int,
    val capacity: Int? = null,
    val registrationCode: String? = null,
    val attendanceCode: String? = null,
    val attendedAt: String? = null,
    val occurredAt: String? = null
)

// ── Inscripción a Presentaciones ────────────────────────────────────────────

@Serializable
data class PresentationRegistrationDto(
    val code: String,
    val status: String,         // "ACTIVE" | "CANCELLED"
    val registeredAt: String,
    val cancelledAt: String? = null,
    val cancellationReason: String? = null,
    val cancellationSource: String? = null,
    val participantCongressCode: String? = null,
    val session: SessionRegistrationSummaryDto
) {
    @Serializable
    data class SessionRegistrationSummaryDto(
        val code: String,
        val presentation: PresentationBriefDto,
        val timeBlock: TimeBlockBriefDto,
        val location: LocationBriefDto
    )

    @Serializable
    data class PresentationBriefDto(
        val code: String,
        val title: String,
        val description: String? = null
    )

    @Serializable
    data class TimeBlockBriefDto(
        val code: String,
        val conferenceDayCode: String? = null,
        val date: String? = null,
        val startTime: String,
        val endTime: String
    )

    @Serializable
    data class LocationBriefDto(
        val code: String,
        val name: String
    )
}

@Serializable
data class CreateRegistrationRequestDto(
    val presentationSessionCode: String
)

@Serializable
data class CancelRegistrationRequestDto(
    val reason: String? = null
)

// ── Votación por Estrellas ───────────────────────────────────────────────────

@Serializable
data class VoteDto(
    val code: String,
    val score: Int,
    val createdAt: String,
    val updatedAt: String? = null,
    val attendanceCode: String  // código de la asistencia asociada
)

@Serializable
data class MyVoteResponseDto(
    val code: String,
    val score: Int,
    val createdAt: String,
    val updatedAt: String? = null,
    val attendance: AttendanceSummaryDto
) {
    @Serializable
    data class AttendanceSummaryDto(
        val code: String,
        val presentationCode: String? = null,
        val presentationTitle: String? = null,
        val sessionCode: String? = null
    )
}

@Serializable
data class CreateVoteRequestDto(
    val attendanceCode: String,
    val score: Int
)

@Serializable
data class UpdateVoteRequestDto(
    val score: Int
)
