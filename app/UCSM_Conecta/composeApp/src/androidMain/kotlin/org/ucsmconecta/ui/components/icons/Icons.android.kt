package org.ucsmconecta.ui.components.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.ui.graphics.vector.ImageVector

actual fun getIconError(): ImageVector {
    return Icons.Filled.Error
}

actual fun getIconKey(): ImageVector {
    return Icons.Filled.VpnKey
}

actual fun getIconGroups(): ImageVector {
    return Icons.Filled.Groups
}

actual fun getIconProfile(): ImageVector {
    return Icons.Filled.PersonOutline
}

actual fun getIconChat(): ImageVector {
    return Icons.Filled.ChatBubbleOutline
}

actual fun getIconLogout(): ImageVector {
    return Icons.AutoMirrored.Filled.Logout
}