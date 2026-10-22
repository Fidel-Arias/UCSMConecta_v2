package org.ucsmconecta.ui.components.header

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.SecondaryColor
import org.ucsmconecta.ui.theme.labelFontFamily
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.campusUcsmManiana
import ucsmconecta.composeapp.generated.resources.logoJinis2026

/** Altura del fondo; el panel blanco lo cubre desde [CampusHeaderPanelTop]. */
private val CampusHeaderHeight = 250.dp

/** Distancia desde el borde superior de la pantalla (barra de estado incluida) hasta donde empieza el panel blanco. */
@Composable
fun campusHeaderPanelTop(): Dp = 180.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/**
 * Cabecera con la foto del campus. La foto llega hasta el borde superior de la pantalla, así la barra
 * de estado (hora, batería) queda sobre un degradado verde oscuro y sus iconos claros se leen bien.
 */
@Composable
fun CampusHeader(modifier: Modifier = Modifier) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = modifier.fillMaxWidth().height(CampusHeaderHeight + statusBarTop)) {
        Image(
            painter = painterResource(Res.drawable.campusUcsmManiana),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )

        // Degradado de marca: oscuro arriba (barra de estado), más abierto al centro para que la foto
        // respire y de nuevo oscuro abajo, donde asoma el panel blanco.
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to InkColor.copy(alpha = 0.88f),
                        0.35f to InkColor.copy(alpha = 0.55f),
                        0.7f to InkColor.copy(alpha = 0.38f),
                        1f to InkColor.copy(alpha = 0.7f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarTop + 6.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(Res.drawable.logoJinis2026),
                contentDescription = "JINIS 2026",
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentScale = ContentScale.Fit
            )
            AppBadge()
        }
    }
}

@Composable
private fun AppBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, SecondaryColor.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(7.dp)
                .height(7.dp)
                .clip(CircleShape)
                .background(PrimaryColor)
        )
        Box(Modifier.width(7.dp))
        Text(
            text = "UCSMConecta",
            color = Color.White,
            fontSize = 12.sp,
            fontFamily = labelFontFamily(),
            maxLines = 1,
            softWrap = false
        )
    }
}
