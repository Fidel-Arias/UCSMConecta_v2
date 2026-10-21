package org.ucsmconecta.ui.viewmodel.legacy

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.ucsmconecta.data.model.legacy.UiState
import org.ucsmconecta.data.model.legacy.BloqueResponse

/**
 * @deprecated ViewModel legacy. Reemplazado por MeViewModel (scheduleState) vía arquitectura limpia.
 * Mantenido únicamente para compatibilidad de compilación.
 * NO se usa en la UI actual.
 */
@Deprecated("Use MeViewModel.scheduleState instead")
class BloqueViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<List<BloqueResponse>>>(UiState.Idle)
    val uiState: StateFlow<UiState<List<BloqueResponse>>> = _uiState

    fun cargarTodosLosBloquesPorDia() {
        // Deprecated — el cronograma ahora viene de MeViewModel.scheduleState
        _uiState.value = UiState.Error("Endpoint eliminado. Use MeViewModel.scheduleState")
    }
}