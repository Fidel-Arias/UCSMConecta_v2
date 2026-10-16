package org.ucsmconecta.ui.viewmodel.legacy

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @deprecated ViewModel legacy. Reemplazado por MeViewModel vía arquitectura limpia.
 * Mantenido únicamente para compatibilidad de compilación.
 * NO se usa en la UI actual.
 */
@Deprecated("Use MeViewModel instead")
class AsistenciaViewModel : ViewModel() {

    private val _cantidadAsistencias = MutableStateFlow<Int?>(null)
    val cantidadAsistencias = _cantidadAsistencias.asStateFlow()

    private val _errorMensaje = MutableStateFlow<String?>(null)
    val errorMensaje = _errorMensaje.asStateFlow()

    @Suppress("UNUSED_PARAMETER")
    fun obtenerCantidadAsistencias(numDocumento: String, congresoCod: String) {
        // Deprecated — la lógica de asistencias ahora viene de MeViewModel.attendancesState
    }
}
