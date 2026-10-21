package org.ucsmconecta.activities

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.ucsmconecta.ui.screens.InterfazUserApp
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.core.security.getTokenStorage

class InterfaceActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ocultar la barra de navegación
        WindowCompat.setDecorFitsSystemWindows(window, false)

        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        // Cambiar el color de la barra de estado a cyan
        window.statusBarColor = PrimaryColor.toArgb() // cyan

        val token = getTokenStorage()

        setContent {
            InterfazUserApp(tokenStorage = token)
        }
    }
}