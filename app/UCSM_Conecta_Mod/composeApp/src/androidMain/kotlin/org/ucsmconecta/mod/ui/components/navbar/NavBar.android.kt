package org.ucsmconecta.mod.ui.components.navbar

import android.app.Activity
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.ucsmconecta.mod.activities.LoginActivity
import org.ucsmconecta.mod.core.security.getCredentialStore
import org.ucsmconecta.mod.core.security.getTokenStorage

@Composable
actual fun NavBar(
    selectedItemNavbar: Int,
    onItemSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    NavBarStructure(
        selectedItem = selectedItemNavbar,
        onItemSelected = { newItem ->
            if (newItem == 3) {
                CoroutineScope(Dispatchers.IO).launch {
                    getTokenStorage().clear()
                    // Cerrar sesión borra la contraseña guardada en el teléfono; el usuario se conserva para precargarlo
                    try { getCredentialStore().forgetPassword() } catch (_: Exception) {}
                }
                (context as? Activity)?.let { activity ->
                    activity.startActivity(Intent(activity, LoginActivity::class.java))
                    activity.finish()
                }
            } else {
                onItemSelected(newItem)
            }
        }
    )
}