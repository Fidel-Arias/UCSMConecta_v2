package org.ucsmconecta.ui.components.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

// En iOS no existe la librería de iconos Material de Android, por lo que los iconos se
// definen como vectores (mismos trazos que Material Icons, 24x24).

private fun materialIcon(name: String, pathData: String, autoMirror: Boolean = false): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(),
            fill = SolidColor(Color.Black)
        )
    }.build()

private val errorIcon: ImageVector by lazy {
    materialIcon(
        "Error",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM13,17h-2v-2h2v2zM13,13h-2L11,7h2v6z"
    )
}

private val keyIcon: ImageVector by lazy {
    materialIcon(
        "VpnKey",
        "M12.65,10C11.83,7.67 9.61,6 7,6c-3.31,0 -6,2.69 -6,6s2.69,6 6,6c2.61,0 4.83,-1.67 5.65,-4H17v4h4v-4h2v-4H12.65zM7,14c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2z"
    )
}

private val groupsIcon: ImageVector by lazy {
    materialIcon(
        "Groups",
        "M12,12.75c1.63,0 3.07,0.39 4.24,0.9 1.08,0.48 1.76,1.56 1.76,2.73L18,18H6v-1.61c0,-1.18 0.68,-2.26 1.76,-2.73 1.17,-0.52 2.61,-0.91 4.24,-0.91zM4,13c1.1,0 2,-0.9 2,-2 0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2c0,1.1 0.9,2 2,2zM5.13,14.1C4.76,14.04 4.39,14 4,14c-0.99,0 -1.93,0.21 -2.78,0.58C0.48,14.9 0,15.62 0,16.43L0,18h4.5v-1.61c0,-0.83 0.23,-1.61 0.63,-2.29zM20,13c1.1,0 2,-0.9 2,-2 0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2c0,1.1 0.9,2 2,2zM24,16.43c0,-0.81 -0.48,-1.53 -1.22,-1.85C21.93,14.21 20.99,14 20,14c-0.39,0 -0.76,0.04 -1.13,0.1 0.4,0.68 0.63,1.46 0.63,2.29L19.5,18L24,18v-1.57zM12,6c1.66,0 3,1.34 3,3 0,1.66 -1.34,3 -3,3s-3,-1.34 -3,-3c0,-1.66 1.34,-3 3,-3z"
    )
}

private val profileIcon: ImageVector by lazy {
    materialIcon(
        "PersonOutline",
        "M12,5.9c1.16,0 2.1,0.94 2.1,2.1s-0.94,2.1 -2.1,2.1S9.9,9.16 9.9,8s0.94,-2.1 2.1,-2.1m0,9c2.97,0 6.1,1.46 6.1,2.1v1.1L5.9,18.1L5.9,17c0,-0.64 3.13,-2.1 6.1,-2.1M12,4C9.79,4 8,5.79 8,8s1.79,4 4,4 4,-1.79 4,-4 -1.79,-4 -4,-4zM12,13c-2.67,0 -8,1.34 -8,4v3h16v-3c0,-2.66 -5.33,-4 -8,-4z"
    )
}

private val chatIcon: ImageVector by lazy {
    materialIcon(
        "ChatBubbleOutline",
        "M20,2H4c-1.1,0 -2,0.9 -2,2v18l4,-4h14c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2zM20,16L6,16l-2,2L4,4h16v12z"
    )
}

private val logoutIcon: ImageVector by lazy {
    materialIcon(
        "Logout",
        "M17,7l-1.41,1.41L18.17,11H8v2h10.17l-2.58,2.58L17,17l5,-5zM4,5h8V3H4c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h8v-2H4V5z",
        autoMirror = true
    )
}

actual fun getIconError(): ImageVector = errorIcon

actual fun getIconKey(): ImageVector = keyIcon

actual fun getIconGroups(): ImageVector = groupsIcon

actual fun getIconProfile(): ImageVector = profileIcon

actual fun getIconChat(): ImageVector = chatIcon

actual fun getIconLogout(): ImageVector = logoutIcon
