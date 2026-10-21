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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.theme.PrimaryColor

@Composable
fun CardQRCode(
    qrImageState: ApiResult<ByteArray>,
    modifier: Modifier = Modifier,
    righteousFont: FontFamily
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CÓDIGO QR",
            fontSize = 20.sp,
            fontFamily = righteousFont,
            color = Color.Black,
        )

        Spacer(modifier = Modifier.height(15.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .aspectRatio(1f)
                .clickable {
                    if (qrImageState is ApiResult.Success) {
                        showDialog = true
                    }
                },
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(6.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (qrImageState) {
                    is ApiResult.Loading -> {
                        CircularProgressIndicator(
                            color = PrimaryColor
                        )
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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = getIconError(),
                                    contentDescription = "Error al decodificar QR",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Error de imagen QR",
                                    fontSize = 13.sp,
                                    color = Color.Gray,
                                    fontFamily = righteousFont
                                )
                            }
                        }
                    }

                    is ApiResult.Error -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = getIconError(),
                                contentDescription = "Error al cargar QR",
                                tint = Color.Gray,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sin código QR",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                fontFamily = righteousFont
                            )
                        }
                    }
                }
            }
        }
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
        Dialog(onDismissRequest = { showDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "QR Ampliado",
                        modifier = Modifier
                            .size(300.dp)
                            .padding(16.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}