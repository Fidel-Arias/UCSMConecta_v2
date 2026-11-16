package org.ucsmconecta.mod.ui.components.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.ucsmconecta.mod.core.security.OAuthState
import org.ucsmconecta.mod.core.security.SavedCredentials
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.interop.UIKitView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem
import platform.Foundation.NSURLRequest
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 24.dp, bottom = 16.dp, start = 12.dp, end = 12.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header del Modal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(Color(0xFF70001B))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Autenticación Institucional UCSM",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = onDismiss) {
                        Text(
                            text = "✕",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Indicador de carga
                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF70001B),
                        trackColor = Color.LightGray.copy(alpha = 0.5f)
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    UIKitView(
                        factory = {
                            val config = WKWebViewConfiguration()
                            config.websiteDataStore = platform.WebKit.WKWebsiteDataStore.nonPersistentDataStore()
                            val webView = WKWebView(frame = platform.CoreGraphics.CGRectZero.readValue(), configuration = config)

                            val delegate = object : NSObject(), WKNavigationDelegateProtocol {
                                override fun webView(
                                    webView: WKWebView,
                                    decidePolicyForNavigationAction: WKNavigationAction,
                                    decisionHandler: (WKNavigationActionPolicy) -> Unit
                                ) {
                                    val requestUrl = decidePolicyForNavigationAction.request.URL?.absoluteString
                                    if (requestUrl != null && requestUrl.startsWith("ucsmconecta://oauth/callback")) {
                                        val urlComponents = NSURLComponents.componentsWithString(requestUrl, false)
                                        val queryItems = urlComponents?.queryItems
                                        var code: String? = null
                                        var state: String? = null
                                        queryItems?.forEach { item ->
                                            val queryItem = item as? NSURLQueryItem
                                            if (queryItem?.name == "code") {
                                                code = queryItem.value
                                            }
                                            if (queryItem?.name == "state") {
                                                state = queryItem.value
                                            }
                                        }
                                        if (!code.isNullOrEmpty()) {
                                            // La respuesta debe traer el state de este intento; si no, se descarta
                                            if (OAuthState.matches(expectedState, state)) onCodeReceived(code!!) else onDismiss()
                                        } else {
                                            onDismiss()
                                        }
                                        decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
                                        return
                                    }
                                    decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
                                }

                                override fun webView(webView: WKWebView, didStartProvisionalNavigation: platform.WebKit.WKNavigation?) {
                                    isLoading = true
                                }

                                override fun webView(webView: WKWebView, didFinishNavigation: platform.WebKit.WKNavigation?) {
                                    isLoading = false
                                }
                            }

                            webView.navigationDelegate = delegate
                            val nsUrl = NSURL.URLWithString(url)
                            if (nsUrl != null) {
                                webView.loadRequest(NSURLRequest.requestWithURL(nsUrl))
                            }
                            webView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
