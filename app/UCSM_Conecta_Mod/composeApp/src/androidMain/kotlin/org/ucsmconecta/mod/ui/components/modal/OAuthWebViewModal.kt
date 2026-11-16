package org.ucsmconecta.mod.ui.components.modal

import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import org.json.JSONObject
import org.ucsmconecta.mod.core.BuildConfig
import org.ucsmconecta.mod.core.security.CredentialRules
import org.ucsmconecta.mod.core.security.OAuthState
import org.ucsmconecta.mod.core.security.SavedCredentials
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun OAuthWebViewModal(
    url: String,
    onDismiss: () -> Unit,
    onCodeReceived: (String) -> Unit,
    expectedState: String?,
    savedCredentials: SavedCredentials?,
    onCredentialsCaptured: (SavedCredentials) -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    val apiUri = remember { Uri.parse(BuildConfig.BASE_URL) }
    // Solo en builds de desarrollo: permite inspeccionar el WebView desde el computador
    remember { WebView.setWebContentsDebuggingEnabled(BuildConfig.IS_DEBUG) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        // La contraseña se escribe en esta ventana: en producción se impide capturarla en pantalla y verla en recientes
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (!BuildConfig.IS_DEBUG) {
                dialogWindow?.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header del Modal con botón de cerrar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF003B46))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Autenticación Colaborador UCSM",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color.White
                        )
                    }
                }

                // Indicador de carga
                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF07575B)
                    )
                }

                // WebView embebido
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { context ->
                            try {
                                val cookieManager = android.webkit.CookieManager.getInstance()
                                cookieManager.removeAllCookies(null)
                                cookieManager.flush()
                                android.webkit.WebStorage.getInstance().deleteAllData()
                            } catch (_: Exception) {}

                            WebView(context).apply {
                                clearCache(true)
                                clearHistory()
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.useWideViewPort = true
                                // El WebView solo debe hablar con el servidor de la app, por HTTPS y sin acceso a archivos del teléfono
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.javaScriptCanOpenWindowsAutomatically = false
                                settings.setSupportMultipleWindows(false)
                                settings.setGeolocationEnabled(false)

                                // Solo la página de login del servidor puede entregar o recibir los datos guardados
                                val onLoginPage = java.util.concurrent.atomic.AtomicBoolean(false)
                                val main = Handler(Looper.getMainLooper())
                                fun isApiUrl(u: Uri) =
                                    u.scheme == apiUri.scheme && u.host == apiUri.host && u.port == apiUri.port
                                fun isLoginPage(u: Uri) = isApiUrl(u) && u.path == "/login"

                                addJavascriptInterface(object {
                                    @JavascriptInterface
                                    fun capture(kind: String?, identifier: String?, password: String?) {
                                        if (!onLoginPage.get()) return
                                        val creds = CredentialRules.sanitize(kind, identifier, password) ?: return
                                        main.post { onCredentialsCaptured(creds) }
                                    }
                                }, "UcsmCreds")

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, urlStr: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, urlStr, favicon)
                                        isLoading = true
                                        onLoginPage.set(urlStr?.let { isLoginPage(Uri.parse(it)) } == true)
                                    }

                                    override fun onPageFinished(view: WebView?, urlStr: String?) {
                                        super.onPageFinished(view, urlStr)
                                        isLoading = false
                                        onLoginPage.set(urlStr?.let { isLoginPage(Uri.parse(it)) } == true)
                                        val saved = savedCredentials
                                        if (onLoginPage.get() && saved != null) {
                                            // Precarga el formulario; no lo envía (un intento con una contraseña vieja contaría para el bloqueo)
                                            view?.evaluateJavascript(
                                                "window.ucsmFill && window.ucsmFill(" +
                                                    "${JSONObject.quote(saved.kind)}," +
                                                    "${JSONObject.quote(saved.identifier)}," +
                                                    "${JSONObject.quote(saved.password.orEmpty())})",
                                                null
                                            )
                                        }
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: android.webkit.WebResourceRequest?
                                    ): Boolean {
                                        val redirectUrl = request?.url?.toString() ?: return false
                                        if (redirectUrl.startsWith("ucsmconecta://oauth/callback")) {
                                            val uri = Uri.parse(redirectUrl)
                                            val code = uri.getQueryParameter("code")
                                            if (!code.isNullOrBlank()) {
                                                // La respuesta debe traer el state de este intento; si no, se descarta
                                                if (OAuthState.matches(expectedState, uri.getQueryParameter("state"))) onCodeReceived(code) else onDismiss()
                                            } else {
                                                onDismiss()
                                            }
                                            return true
                                        }
                                        // Cualquier otra dirección que no sea el servidor de la app se bloquea
                                        return !isApiUrl(Uri.parse(redirectUrl))
                                    }
                                }
                                loadUrl(url)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
