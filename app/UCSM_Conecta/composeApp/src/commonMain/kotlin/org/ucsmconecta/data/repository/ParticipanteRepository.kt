package org.ucsmconecta.data.repository

import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.data.model.me.MeCongressDto
import org.ucsmconecta.data.model.me.MeProfileDto
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.data.model.me.MyRefreshmentDto
import org.ucsmconecta.data.network.ApiService

/**
 * Repositorio legacy — mantiene compatibilidad con ViewModels anteriores.
 * Los endpoints de datos de participante, bloques y asistencias por documento
 * fueron eliminados del ApiService al migrar a /api/v2/me.
 *
 * La lógica nueva debe usar MeRepositoryImpl vía clean architecture.
 */
class ParticipanteRepository(
    private val api: ApiService
) {
    suspend fun obtenerPerfilMe(): Result<MeProfileDto> {
        return api.obtenerPerfilMe()
    }

    suspend fun obtenerMisCongresos(): Result<List<MeCongressDto>> {
        return api.obtenerMisCongresos()
    }

    suspend fun obtenerCronogramaMe(congressCode: String): Result<MeScheduleDto> {
        return api.obtenerCronogramaMe(congressCode)
    }

    suspend fun obtenerMisAsistenciasMe(congressCode: String): Result<List<MyAttendanceDto>> {
        return api.obtenerMisAsistencias(congressCode)
    }

    suspend fun obtenerMisRefrigeriosMe(congressCode: String): Result<List<MyRefreshmentDto>> {
        return api.obtenerMisRefrigerios(congressCode)
    }

    suspend fun obtenerComentariosMe(congressCode: String): Result<List<MeCommentDto>> {
        return api.obtenerComentariosMe(congressCode)
    }

    suspend fun publicarComentarioMe(congressCode: String, content: String, parentCode: String? = null): Result<MeCommentDto> {
        return api.publicarComentarioMe(congressCode, content, parentCode)
    }

    suspend fun eliminarComentarioMe(congressCode: String, commentCode: String): Result<Unit> {
        return api.eliminarComentarioMe(congressCode, commentCode)
    }
}