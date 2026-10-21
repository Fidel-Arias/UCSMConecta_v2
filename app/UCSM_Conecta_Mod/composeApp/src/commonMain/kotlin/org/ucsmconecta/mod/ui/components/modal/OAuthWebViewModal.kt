package org.ucsmconecta.mod.ui.components.modal

import androidx.compose.runtime.Composable

/**
 * Modal embebido para mostrar la página de autenticación OAuth2
 * en un WebView dentro de la misma aplicación sin abrir navegadores externos.
 */
@Composable
expect fun OAuthWebViewModal(
    url: String,
    onDismiss: () -> Unit,
    onCodeReceived: (String) -> Unit
)
