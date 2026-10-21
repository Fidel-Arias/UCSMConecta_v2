package org.ucsmconecta.data.repository

import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.data.model.me.MeCongressDto
import org.ucsmconecta.data.model.me.MeProfileDto
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.data.model.me.MyRefreshmentDto
import org.ucsmconecta.data.model.me.PresentationRegistrationDto
import org.ucsmconecta.data.model.me.VoteDto
import org.ucsmconecta.data.network.ApiService
import org.ucsmconecta.domain.repository.MeRepository

/**
 * Implementación concreta del repositorio MeRepository consumiendo ApiService
 */
class MeRepositoryImpl(
    private val apiService: ApiService
) : MeRepository {

    override suspend fun getProfile(): Result<MeProfileDto> {
        return apiService.obtenerPerfilMe()
    }

    override suspend fun getCongresses(): Result<List<MeCongressDto>> {
        return apiService.obtenerMisCongresos()
    }

    override suspend fun getSchedule(congressCode: String): Result<MeScheduleDto> {
        return apiService.obtenerCronogramaMe(congressCode)
    }

    override suspend fun getAttendances(congressCode: String): Result<List<MyAttendanceDto>> {
        return apiService.obtenerMisAsistencias(congressCode)
    }

    override suspend fun getRefreshments(congressCode: String): Result<List<MyRefreshmentDto>> {
        return apiService.obtenerMisRefrigerios(congressCode)
    }

    override suspend fun getComments(congressCode: String): Result<List<MeCommentDto>> {
        return apiService.obtenerComentariosMe(congressCode)
    }

    override suspend fun postComment(
        congressCode: String,
        content: String,
        parentCode: String?
    ): Result<MeCommentDto> {
        return apiService.publicarComentarioMe(congressCode, content, parentCode)
    }

    override suspend fun deleteComment(
        congressCode: String,
        commentCode: String
    ): Result<Unit> {
        return apiService.eliminarComentarioMe(congressCode, commentCode)
    }

    // ── Inscripción a Presentaciones ──────────────────────────────────────────

    override suspend fun registerToPresentation(
        congressCode: String,
        participantCongressCode: String,
        sessionCode: String
    ): Result<PresentationRegistrationDto> {
        return apiService.inscribirseAPresentacion(congressCode, participantCongressCode, sessionCode)
    }

    override suspend fun cancelRegistration(
        congressCode: String,
        participantCongressCode: String,
        registrationCode: String,
        reason: String?
    ): Result<PresentationRegistrationDto> {
        return apiService.cancelarInscripcion(congressCode, participantCongressCode, registrationCode, reason)
    }

    // ── Votación ──────────────────────────────────────────────────────────────

    override suspend fun createVote(
        congressCode: String,
        attendanceCode: String,
        score: Int
    ): Result<VoteDto> {
        return apiService.crearVoto(congressCode, attendanceCode, score)
    }

    override suspend fun updateVote(
        congressCode: String,
        voteCode: String,
        score: Int,
        attendanceCode: String
    ): Result<VoteDto> {
        return apiService.actualizarVoto(congressCode, voteCode, score, attendanceCode)
    }
}
