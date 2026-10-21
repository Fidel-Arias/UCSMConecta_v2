package org.ucsmconecta.mod.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.ucsmconecta.mod.data.repository.ColaboradorRepository

import org.ucsmconecta.mod.data.model.asistencia.DataResponseAforo
import org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistenciaRegistrada
import org.ucsmconecta.mod.data.model.uistate.UiState

class ScannerViewModel (
    private val repository: ColaboradorRepository
) : ViewModel() {

    private val _mensajeAsistencia = MutableStateFlow<String?>(null)
    val mensajeAsistencia = _mensajeAsistencia.asStateFlow()

    private val _tipoMensaje = MutableStateFlow<Boolean?>(null)
    val tipoMensaje = _tipoMensaje.asStateFlow()

    private val _asistenciasBloque = MutableStateFlow<UiState<List<DataResponseAsistenciaRegistrada>>>(UiState.Idle)
    val asistenciasBloque = _asistenciasBloque.asStateFlow()

    private val _aforoState = MutableStateFlow<UiState<DataResponseAforo>>(UiState.Idle)
    val aforoState = _aforoState.asStateFlow()

    fun registrarAsistencia(documentoParticipante: String, bloqueId: Long, congresoCod: String, ubicacionId: Long? = null, ubicacionCod: String? = null) {
        viewModelScope.launch {
            val result = repository.registrarAsistencia(documentoParticipante, bloqueId, congresoCod, ubicacionId, ubicacionCod)

            result
                .onSuccess { response ->
                    if (response.error != null) {
                        _mensajeAsistencia.value = response.error
                        _tipoMensaje.value = false // rojo
                    } else {
                        _mensajeAsistencia.value = response.success ?: "Operación exitosa"
                        _tipoMensaje.value = true // verde
                        cargarAforoPorBloque(bloqueId, ubicacionId, ubicacionCod)
                    }
                }
                .onFailure { error ->
                    println("ERROR: ${error.message}")
                    _mensajeAsistencia.value = error.message ?: "Error desconocido"
                    _tipoMensaje.value = false
                }
        }
    }

    fun cargarAsistenciasPorBloque(bloqueId: Long, ubicacionId: Long? = null, ubicacionCod: String? = null) {
        viewModelScope.launch {
            _asistenciasBloque.value = UiState.Loading
            repository.obtenerAsistenciasPorBloque(bloqueId, ubicacionId, ubicacionCod)
                .onSuccess { list ->
                    _asistenciasBloque.value = UiState.Success(list)
                }
                .onFailure { error ->
                    _asistenciasBloque.value = UiState.Error(error.message ?: "Error al cargar asistencias")
                }
        }
    }

    fun cargarAforoPorBloque(bloqueId: Long, ubicacionId: Long? = null, ubicacionCod: String? = null) {
        viewModelScope.launch {
            _aforoState.value = UiState.Loading
            repository.obtenerAforoPorBloque(bloqueId, ubicacionId, ubicacionCod)
                .onSuccess { aforo ->
                    _aforoState.value = UiState.Success(aforo)
                    _asistenciasBloque.value = UiState.Success(aforo.asistencias)
                }
                .onFailure { error ->
                    _aforoState.value = UiState.Error(error.message ?: "Error al consultar aforo")
                }
        }
    }


    fun registrarRefrigerio(documentoParticipante: String, congresoCod: String) {
        viewModelScope.launch {
            val result = repository.registrarRefrigerio(documentoParticipante, congresoCod)

            result
                .onSuccess { response ->
                    if (response.error != null) {
                        _mensajeAsistencia.value = response.error
                        _tipoMensaje.value = false
                    } else {
                        _mensajeAsistencia.value = response.success ?: "Operación exitosa"
                        _tipoMensaje.value = true
                    }
                }
                .onFailure { error ->
                    _mensajeAsistencia.value = error.message ?: "Error desconocido"
                    _tipoMensaje.value = false
                }
        }
    }

    fun clearMensaje() {
        _mensajeAsistencia.value = null
        _tipoMensaje.value = null
    }

    fun mostrarErrorQR() {
        _mensajeAsistencia.value = "QR inválido"
        _tipoMensaje.value = false
    }

}