package org.ucsmconecta.ui.viewmodel.legacy

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.ucsmconecta.data.model.legacy.UiState
import org.ucsmconecta.data.model.legacy.ParticipanteResponse

/**
 * @deprecated ViewModel legacy. Reemplazado por MeViewModel (profileState) vía arquitectura limpia.
 * Mantenido únicamente para compatibilidad de compilación.
 * NO se usa en la UI actual.
 */
@Deprecated("Use MeViewModel.profileState instead")
class ParticipanteViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<ParticipanteResponse>>(UiState.Idle)
    val uiState: StateFlow<UiState<ParticipanteResponse>> = _uiState

    @Suppress("UNUSED_PARAMETER")
    fun cargarDatosColaborador(id: Long) {
        // Deprecated — el perfil ahora viene de MeViewModel.profileState
        _uiState.value = UiState.Error("Endpoint eliminado. Use MeViewModel.profileState")
    }
}