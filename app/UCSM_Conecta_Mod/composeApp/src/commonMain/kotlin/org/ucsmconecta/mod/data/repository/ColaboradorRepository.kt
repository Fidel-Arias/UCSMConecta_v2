package org.ucsmconecta.mod.data.repository

import org.ucsmconecta.mod.data.model.asistencia.DataRequestAsistencia
import org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistencia
import org.ucsmconecta.mod.data.model.bloques.DataResponseBloque
import org.ucsmconecta.mod.data.model.colaborador.DataResposeColaboradorCongreso
import org.ucsmconecta.mod.data.model.participante.DataRequestParticipante
import org.ucsmconecta.mod.data.model.participante.DataResponseParticipante
import org.ucsmconecta.mod.data.model.participante.DataTipoParticipanteResponse
import org.ucsmconecta.mod.data.model.refrigerio.DataRequestRefrigerio
import org.ucsmconecta.mod.data.model.refrigerio.DataResponseRefrigerio
import org.ucsmconecta.mod.data.model.ubicacion.DataResponseUbicacion
import org.ucsmconecta.mod.data.network.ApiService

class ColaboradorRepository(
    private val api: ApiService
) {
    suspend fun obtenerDatosColaboradorCongreso(idColaborador: Long): Result<DataResposeColaboradorCongreso> {
        return api.obtenerDatosColaborador(idColaborador)
    }

    suspend fun obtenerTodasLasUbicaciones(): Result<List<DataResponseUbicacion>> {
        return api.obtenerTodasLasUbicaciones()
    }

    suspend fun obtenerTodosLosBloquesPorDiayHora(ubicacionId: Long): Result<List<DataResponseBloque>> {
        return api.obtenerTodosLosBloquesPorDia(ubicacionId)
    }

    suspend fun obtenerTodosLosTiposParticipantes(): Result<List<DataTipoParticipanteResponse>> {
        return api.obtenerTodosLosTiposParticipantes()
    }

    suspend fun registrarAsistencia(
        documentoParticipante: String,
        bloqueId: Long,
        congresoCod: String,
        ubicacionId: Long? = null,
        ubicacionCod: String? = null
    ): Result<DataResponseAsistencia> {
        return api.registrarAsistencia(
            DataRequestAsistencia(
                documentoParticipante = documentoParticipante,
                bloqueId = bloqueId,
                ubicacionId = ubicacionId,
                ubicacionCod = ubicacionCod,
                congresoCod = congresoCod
            )
        )
    }

    suspend fun registrarRefrigerio(documentoParticipante: String, congresoCod: String): Result<DataResponseRefrigerio> {
        return api.registrarRefrigerio(DataRequestRefrigerio(
            documentoParticipante,
            congresoCod
        ))
    }

    suspend fun registrarParticipante(
        nombres: String,
        apPaterno: String,
        apMaterno: String,
        numDocumento: String,
        email: String,
        tipoParticipanteId: Long,
        congresoCodigo: String,
        escuelaCodigo: String,
        password: String? = null
    ): Result<DataResponseParticipante> {
        return api.registratParticipante(
            request = DataRequestParticipante(
                nombres = nombres,
                apPaterno = apPaterno,
                apMaterno = apMaterno,
                numDocumento = numDocumento,
                email = email,
                tipoParticipanteId = tipoParticipanteId,
                password = password
            ),
            escuelaCod = escuelaCodigo,
            congresoCod = congresoCodigo
        )
    }

    suspend fun obtenerAsistenciasPorBloque(bloqueId: Long, ubicacionId: Long? = null, ubicacionCod: String? = null): Result<List<org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistenciaRegistrada>> {
        return api.obtenerAsistenciasPorBloque(bloqueId, ubicacionId, ubicacionCod)
    }

    suspend fun obtenerAforoPorBloque(bloqueId: Long, ubicacionId: Long? = null, ubicacionCod: String? = null): Result<org.ucsmconecta.mod.data.model.asistencia.DataResponseAforo> {
        return api.obtenerAforoPorBloque(bloqueId, ubicacionId, ubicacionCod)
    }
}