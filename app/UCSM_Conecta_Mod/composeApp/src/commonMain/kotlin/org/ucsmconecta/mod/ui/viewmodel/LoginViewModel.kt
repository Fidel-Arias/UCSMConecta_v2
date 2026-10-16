package org.ucsmconecta.mod.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.ucsmconecta.mod.core.BuildConfig
import org.ucsmconecta.mod.core.security.PkceUtil
import org.ucsmconecta.mod.data.model.login.OAuthTokenResponse
import org.ucsmconecta.mod.data.model.uistate.UiState
import org.ucsmconecta.mod.data.repository.AuthRepository

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    init {
        activeInstance = this
    }

    private val _uiState = MutableStateFlow<UiState<OAuthTokenResponse>>(UiState.Idle)
    val uiState: StateFlow<UiState<OAuthTokenResponse>> = _uiState

    /**
     * Genera la URL de autorización OAuth2 con PKCE para abrir en el modal WebView embebido.
     */
    fun buildAuthorizeUrl(): String {
        val pkcePair = PkceUtil.generatePkcePair()
        savedVerifier = pkcePair.codeVerifier

        val baseUrl = BuildConfig.BASE_URL.trimEnd('/')
        return "$baseUrl/oauth2/authorize" +
                "?client_id=ucsmconecta-mobile" +
                "&redirect_uri=ucsmconecta://oauth/callback" +
                "&response_type=code" +
                "&code_challenge=${pkcePair.codeChallenge}" +
                "&code_challenge_method=S256" +
                "&prompt=login"
    }

    /**
     * Procesa el authorization_code recibido via WebView modal y realiza el intercambio por tokens.
     */
    fun handleAuthorizationCode(code: String) {
        val verifier = savedVerifier
        if (verifier.isNullOrBlank()) {
            _uiState.value = UiState.Error("Falta el comprobante de PKCE (code_verifier)")
            return
        }

        _uiState.value = UiState.Loading

        viewModelScope.launch {
            val result = authRepository.exchangeCodeForToken(code, verifier)
            result.fold(
                onSuccess = { response ->
                    _uiState.value = UiState.Success(response)
                },
                onFailure = { e ->
                    _uiState.value = UiState.Error(e.message ?: "Error al autenticar con OAuth2")
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = UiState.Idle
        savedVerifier = null
    }

    companion object {
        var activeInstance: LoginViewModel? = null
        var savedVerifier: String? = null
    }
}