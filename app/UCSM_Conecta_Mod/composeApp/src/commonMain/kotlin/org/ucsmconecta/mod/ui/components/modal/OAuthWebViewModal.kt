package org.ucsmconecta.mod.ui.components.modal

import androidx.compose.runtime.Composable
import org.ucsmconecta.mod.core.security.SavedCredentials

/**
 * Modal embebido para mostrar la página de autenticación OAuth2
 * en un WebView dentro de la misma aplicación sin abrir navegadores externos.
 *
 * [savedCredentials] precarga el formulario con los datos guardados en el teléfono (sin enviarlo).
 * [onCredentialsCaptured] entrega lo que el usuario escribió al enviar; quien llama lo guarda solo si el login resulta correcto.
 */
@Composable
expect fun OAuthWebViewModal(
    url: String,
    onDismiss: () -> Unit,
    onCodeReceived: (String) -> Unit,
    /** state enviado en la URL de autorización: si la respuesta trae otro, se descarta. */
    expectedState: String? = null,
    savedCredentials: SavedCredentials? = null,
    onCredentialsCaptured: (SavedCredentials) -> Unit = {}
)
