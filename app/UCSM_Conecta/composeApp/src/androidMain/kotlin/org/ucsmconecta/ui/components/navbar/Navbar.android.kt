package org.ucsmconecta.ui.components.navbar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.SecondaryColor

@Composable
actual fun Navbar(
    selectedItem: Int,
    onItemSelected: (Int) -> Unit
) {
    NavigationBar(
        containerColor = Color.White
    ) {
        NavigationBarItem(
            selected = selectedItem == 0,
            onClick = { onItemSelected(0) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = InkColor,
                unselectedIconColor = InkMutedColor,
                selectedTextColor = InkColor,
                unselectedTextColor = InkMutedColor,
                indicatorColor = SecondaryColor
            ),
            icon = {
                Icon(
                    imageVector = Icons.Filled.PersonOutline,
                    contentDescription = "Perfil",
                )
            },
            label = {
                Text(
                    text = "Perfil",
                    fontSize = 12.sp,
                )
            }
        )
        NavigationBarItem(
            selected = selectedItem == 1,
            onClick = { onItemSelected(1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = InkColor,
                unselectedIconColor = InkMutedColor,
                selectedTextColor = InkColor,
                unselectedTextColor = InkMutedColor,
                indicatorColor = SecondaryColor
            ),
            icon = {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = "Ponencias",
                )
            },
            label = {
                Text(
                    text = "Ponencias",
                    fontSize = 12.sp,
                )
            }
        )
        NavigationBarItem(
            selected = selectedItem == 2,
            onClick = { onItemSelected(2) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = InkColor,
                unselectedIconColor = InkMutedColor,
                selectedTextColor = InkColor,
                unselectedTextColor = InkMutedColor,
                indicatorColor = SecondaryColor
            ),
            icon = {
                Icon(
                    imageVector = Icons.Filled.ChatBubbleOutline,
                    contentDescription = "Comentarios",
                )
            },
            label = {
                Text(
                    text = "Comentarios",
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
        NavigationBarItem(
            selected = selectedItem == 3,
            onClick = { onItemSelected(3) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = InkColor,
                unselectedIconColor = InkMutedColor,
                selectedTextColor = InkColor,
                unselectedTextColor = InkMutedColor,
                indicatorColor = SecondaryColor
            ),
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Salir",
                )
            },
            label = {
                Text(
                    text = "Salir",
                    fontSize = 12.sp,
                )
            }
        )
    }
}