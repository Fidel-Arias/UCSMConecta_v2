package org.ucsmconecta.mod.ui.components.titles

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.Font
import ucsmconectamod.composeapp.generated.resources.ReadexProBold
import ucsmconectamod.composeapp.generated.resources.ReadexPro_SemiBold
import ucsmconectamod.composeapp.generated.resources.Res
import org.ucsmconecta.mod.ui.theme.ErrorSurfaceColor
import org.ucsmconecta.mod.ui.theme.ErrorTextColor
import org.ucsmconecta.mod.ui.theme.InkColor
import org.ucsmconecta.mod.ui.theme.InkMutedColor
import org.ucsmconecta.mod.ui.theme.MistColor
import org.ucsmconecta.mod.ui.theme.PrimaryDarkColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.ucsmconecta.mod.ui.components.icons.getIconWifiOff
import org.ucsmconecta.mod.core.util.getNetworkMonitor
import org.ucsmconecta.mod.ui.theme.CircleOnline
import org.ucsmconecta.mod.ui.theme.ErrorColor
import org.ucsmconecta.mod.ui.theme.PrimaryColor
import kotlin.time.Duration.Companion.milliseconds

/**
 * Encabezado de bienvenida: saludo y nombre a la izquierda, estado de conexión a la derecha.
 * El nombre se recorta con puntos suspensivos para no empujar el indicador de estado.
 */
@Composable
fun WelcomeHeader(
    name: String,
    isConnected: Boolean
) {
    val displayFont = FontFamily(Font(Res.font.ReadexProBold))
    val labelFont = FontFamily(Font(Res.font.ReadexPro_SemiBold))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Bienvenido",
                fontFamily = labelFont,
                fontSize = 14.sp,
                color = InkMutedColor,
                maxLines = 1
            )
            Text(
                text = name.ifBlank { "Moderador" },
                fontFamily = displayFont,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                color = InkColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        ConnectionStatus(isConnected)
    }
}

/** Estado inmediato de la conexión a internet. */
@Composable
fun rememberIsConnected(): Boolean {
    val networkMonitor = remember { getNetworkMonitor() }
    val isConnected by networkMonitor.isConnected.collectAsState(initial = true)
    return isConnected
}

/** Solo es true tras 1 s sin conexión, para evitar falsos negativos al cambiar de red. */
@Composable
fun rememberIsOffline(isConnected: Boolean): Boolean {
    var offline by remember { mutableStateOf(false) }
    LaunchedEffect(isConnected) {
        if (!isConnected) {
            delay(1000.milliseconds)
            offline = true
        } else {
            offline = false
        }
    }
    return offline
}

/** Píldora de estado: el punto late solo mientras hay conexión. */
@Composable
fun ConnectionStatus(isConnected: Boolean) {
    val accent = if (isConnected) PrimaryDarkColor else ErrorTextColor
    val dot = if (isConnected) CircleOnline else ErrorColor

    val pulse = rememberInfiniteTransition(label = "pulse")
    val haloScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 2.1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "haloScale"
    )
    val haloAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "haloAlpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(if (isConnected) MistColor else ErrorSurfaceColor, CircleShape)
            .border(1.dp, accent.copy(alpha = 0.25f), CircleShape)
            .padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp)
            .semantics { contentDescription = if (isConnected) "En línea" else "Sin conexión" }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(16.dp)) {
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                            alpha = haloAlpha
                        }
                        .background(dot, CircleShape)
                )
            }
            Box(modifier = Modifier.size(10.dp).background(dot, CircleShape))
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (isConnected) "En línea" else "Desconectado",
            fontFamily = FontFamily(Font(Res.font.ReadexPro_SemiBold)),
            fontSize = 13.sp,
            color = accent,
            maxLines = 1
        )
    }
}

/**
 * Aviso de falta de conexión que ocupa la sección (reemplaza al antiguo modal "Error de conexión").
 * Es desplazable para que el gesto de deslizar para recargar siga funcionando.
 */
@Composable
fun OfflineState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = getIconWifiOff(),
            contentDescription = "Sin conexión",
            tint = ErrorColor,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Sin internet",
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = Color.Black,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Error de conexión",
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            color = ErrorColor,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Verifique su conexión a Internet.",
            fontSize = 15.sp,
            color = Color(0xFF616161),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryColor,
                contentColor = Color.Black
            )
        ) {
            Text("Reintentar", fontWeight = FontWeight.SemiBold)
        }
    }
}
