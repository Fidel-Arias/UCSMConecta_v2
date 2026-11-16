package org.ucsmconecta.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.ucsmconecta.core.network.createHttpClient
import org.ucsmconecta.core.security.OAuthState
import org.ucsmconecta.core.security.TokenStorage
import org.ucsmconecta.core.security.getTokenStorage
import org.ucsmconecta.data.network.ApiService
import org.ucsmconecta.data.repository.AuthRepository
import org.ucsmconecta.ui.screens.App
import org.ucsmconecta.ui.viewmodel.LoginViewModel

class LoginActivity : ComponentActivity() {
    private val tokenStorage: TokenStorage = getTokenStorage()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        handleDeepLink(intent)

        lifecycleScope.launch {
            val token = tokenStorage.getToken()

            if (token != null) {
                startActivityInterface()
                finish()
                return@launch
            }

            LoginViewModel.activeInstance?.resetState()

            setContent {
                App { startActivityInterface() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "ucsmconecta" && uri.host == "oauth" && uri.path == "/callback") {
            val code = uri.getQueryParameter("code")
            val error = uri.getQueryParameter("error")

            if (!code.isNullOrBlank()) {
                // La respuesta debe traer el state de este intento; si no, se descarta
                if (!OAuthState.matches(LoginViewModel.savedState, uri.getQueryParameter("state"))) {
                    Log.e("LoginActivity", "OAuth callback con state inválido: se descarta")
                    return
                }
                val activeVm = LoginViewModel.activeInstance
                if (activeVm != null) {
                    activeVm.handleAuthorizationCode(code)
                } else {
                    lifecycleScope.launch {
                        val client = createHttpClient(tokenStorage)
                        val repo = AuthRepository(ApiService(client, tokenStorage), tokenStorage)
                        val verifier = LoginViewModel.savedVerifier
                        if (!verifier.isNullOrBlank()) {
                            val res = repo.exchangeCodeForToken(code, verifier)
                            if (res.isSuccess) {
                                startActivityInterface()
                                finish()
                            }
                        }
                    }
                }
            } else if (!error.isNullOrBlank()) {
                Log.e("LoginActivity", "OAuth callback error: $error")
            }
        }
    }

    private fun startActivityInterface() {
        startActivity(Intent(this, InterfaceActivity::class.java))
    }
}