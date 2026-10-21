package org.ucsmconecta.ui.components.card

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.SecondaryColor

/**
 * Credencial QR presentada como una tarjeta de acreditación: panel oscuro con ranura de cordón,
 * código sobre fondo blanco para que el lector lo detecte bien, y datos del titular debajo.
 */
@Composable
fun CardQRCode(
    qrImageState: ApiResult<ByteArray>,
    modifier: Modifier = Modifier,
    righteousFont: FontFamily,
    participantName: String = "",
    documentNumber: String = "",
    congressName: String = ""
) {
    var showDialog by remember { mutableStateOf(false) }
    val badgeShape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(badgeShape)
            .background(InkColor)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Ranura del cordón
        Spacer(
            modifier = Modifier
                .width(56.dp)
                .height(8.dp)
                .clip(CircleShape)
                .background(SecondaryColor.copy(alpha = 0.7f))
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "CÓDIGO QR",
            fontSize = 18.sp,
            fontFamily = righteousFont,
            color = Color.White,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .clickable(
                    enabled = qrImageState is ApiResult.Success,
                    onClickLabel = "Ampliar código QR",
                    role = Role.Button
                ) { showDialog = true },
            contentAlignment = Alignment.Center
        ) {
            when (qrImageState) {
                is ApiResult.Loading -> {
                    CircularProgressIndicator(color = PrimaryColor)
                }

                is ApiResult.Success -> {
                    val bytes = qrImageState.data
                    val bitmap = remember(bytes) {
                        try {
                            bytes.decodeToImageBitmap()
                        } catch (_: Exception) {
                            null
                        }
                    }

                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "QR Code",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        QrMessage(
                            description = "Error al decodificar QR",
                            text = "Error de imagen QR",
                            font = righteousFont
                        )
                    }
                }

                is ApiResult.Error -> {
                    QrMessage(
                        description = "Error al cargar QR",
                        text = "Sin código QR",
                        font = righteousFont
                    )
                }
            }
        }

        if (participantName.isNotBlank() || documentNumber.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            if (participantName.isNotBlank()) {
                Text(
                    text = participantName,
                    fontSize = 16.sp,
                    fontFamily = righteousFont,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (documentNumber.isNotBlank()) {
                Text(
                    text = "DNI $documentNumber",
                    fontSize = 14.sp,
                    color = SecondaryColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (qrImageState is ApiResult.Success) {
            Text(
                text = "Toca el código para ampliarlo",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showDialog && qrImageState is ApiResult.Success) {
        val bytes = qrImageState.data
        val bitmap = remember(bytes) {
            try {
                bytes.decodeToImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            QrAccessSheet(
                bitmap = bitmap,
                participantName = participantName,
                documentNumber = documentNumber,
                congressName = congressName,
                font = righteousFont,
                onClose = { showDialog = false }
            )
        }
    }
}

/**
 * Hoja de acceso en pantalla ampliada: franja de marca con los datos del titular, QR grande
 * sobre fondo blanco con marco de color (fácil de leer para el lector) y acción de cierre clara.
 */
@Composable
private fun QrAccessSheet(
    bitmap: ImageBitmap?,
    participantName: String,
    documentNumber: String,
    congressName: String,
    font: FontFamily,
    onClose: () -> Unit
) {
    val sheetShape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .clip(sheetShape)
            .background(Color.White)
    ) {
        // Franja superior: identidad del titular
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(InkColor)
                .padding(start = 22.dp, end = 6.dp, top = 8.dp, bottom = 18.dp)
        ) {
            Column(modifier = Modifier.padding(end = 48.dp, top = 10.dp)) {
                Text(
                    text = "Credencial de acceso",
                    fontSize = 13.sp,
                    color = SecondaryColor,
                    fontFamily = font
                )
                if (participantName.isNotBlank()) {
                    Text(
                        text = participantName,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = Color.White,
                        fontFamily = font,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (documentNumber.isNotBlank()) {
                    Text(
                        text = "DNI $documentNumber",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
            ) {
                Text(
                    text = "✕",
                    fontSize = 18.sp,
                    color = Color.White,
                    modifier = Modifier.semantics { contentDescription = "Cerrar" }
                )
            }
        }
        // Acento de marca bajo la franja
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(PrimaryColor)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(4.dp, PrimaryColor, RoundedCornerShape(24.dp))
                    .padding(8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "QR Ampliado",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    QrMessage(
                        description = "Error al decodificar QR",
                        text = "Error de imagen QR",
                        font = font
                    )
                }
            }

            if (congressName.isNotBlank()) {
                Text(
                    text = congressName,
                    fontSize = 14.sp,
                    color = InkMutedColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            Text(
                text = "Acerca el código al lector para registrar tu asistencia",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = InkMutedColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )

            Button(
                onClick = onClose,
                modifier = Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryColor,
                    contentColor = InkColor
                )
            ) {
                Text("Cerrar", fontSize = 16.sp, fontFamily = font)
            }
        }
    }
}

@Composable
private fun QrMessage(description: String, text: String, font: FontFamily) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = getIconError(),
            contentDescription = description,
            tint = InkMutedColor,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = InkMutedColor,
            fontFamily = font
        )
    }
}
