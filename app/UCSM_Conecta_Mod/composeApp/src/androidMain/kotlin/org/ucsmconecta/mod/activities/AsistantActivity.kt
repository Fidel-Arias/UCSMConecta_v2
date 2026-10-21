package org.ucsmconecta.mod.activities

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.ucsmconecta.mod.ActivityHolder
import org.ucsmconecta.mod.ui.screens.AsistantApp
import org.ucsmconecta.mod.ui.theme.PrimaryColor
import org.ucsmconecta.mod.core.security.getTokenStorage

class AsistantActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        registerActivityLifecycleCallbacks(ActivityHolder)

        // Ocultar la barra de navegación
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        // La barra de estado toma el color de la franja de la escuela (PrimaryColor, que se dibuja detrás de ella).
        // El color de fondo es claro, así que los iconos (hora, batería, etc.) van oscuros.
        window.statusBarColor = PrimaryColor.toArgb()
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        val tokenStorage = getTokenStorage()

        setContent {
            AsistantApp(token = tokenStorage)
        }
    }
}