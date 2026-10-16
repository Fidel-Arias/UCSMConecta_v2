package org.ucsmconecta.domain.repository

import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.data.model.me.MeCongressDto
import org.ucsmconecta.data.model.me.MeProfileDto
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.data.model.me.MyRefreshmentDto
import org.ucsmconecta.data.model.me.PresentationRegistrationDto
import org.ucsmconecta.data.model.me.VoteDto

/**
 * Contrato del dominio para las operaciones del participante (/api/v2/me)
 */
interface MeRepository {
    suspend fun getProfile(): Result<MeProfileDto>
    suspend fun getCongresses(): Result<List<MeCongressDto>>
    suspend fun getSchedule(congressCode: String): Result<MeScheduleDto>
    suspend fun getAttendances(congressCode: String): Result<List<MyAttendanceDto>>
    suspend fun getRefreshments(congressCode: String): Result<List<MyRefreshmentDto>>
    suspend fun getComments(congressCode: String): Result<List<MeCommentDto>>
    suspend fun postComment(congressCode: String, content: String, parentCode: String? = null): Result<MeCommentDto>
    suspend fun deleteComment(congressCode: String, commentCode: String): Result<Unit>

    // ── Inscripción a Presentaciones ─────────────────────────────────────────
    suspend fun registerToPresentation(
        congressCode: String,
        participantCongressCode: String,
        sessionCode: String
    ): Result<PresentationRegistrationDto>

    suspend fun cancelRegistration(
        congressCode: String,
        participantCongressCode: String,
        registrationCode: String,
        reason: String? = null
    ): Result<PresentationRegistrationDto>

    // ── Votación ─────────────────────────────────────────────────────────────
    suspend fun createVote(
        congressCode: String,
        attendanceCode: String,
        score: Int
    ): Result<VoteDto>

    suspend fun updateVote(
        congressCode: String,
        voteCode: String,
        score: Int,
        attendanceCode: String
    ): Result<VoteDto>
}
