package org.ucsmconecta.mod.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.ucsmconecta.mod.core.security.TokenStorage
import org.ucsmconecta.mod.core.security.getTokenStorage
import org.ucsmconecta.mod.ui.screens.LoginApp

class LoginActivity : ComponentActivity() {
    private val tokenStorage: TokenStorage = getTokenStorage()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Ocultar la barra de estado y navegación
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        lifecycleScope.launch {
            val token = tokenStorage.getToken()

            if (token != null) {
                startActivityAsistant()
                finish()
                return@launch
            }

            setContent {
                LoginApp { startActivityAsistant() }
            }
        }
    }

    private fun startActivityAsistant() {
        startActivity(Intent(this, AsistantActivity::class.java))
    }
}