package org.ucsmconecta.ui.components.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.ErrorTextColor
import org.ucsmconecta.ui.theme.ErrorSurfaceColor
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.MistColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.PrimaryDarkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.LineColor
import org.ucsmconecta.ui.theme.SecondaryColor
import org.jetbrains.compose.ui.tooling.preview.Preview
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.userman_icon

/** Respuesta ya formateada para mostrarse dentro del hilo de un comentario. */
data class CommentReplyUi(
    val code: String,
    val nameUser: String,
    val date: String,
    val hour: String,
    val text: String,
    val canDelete: Boolean = false,
    val isDeleting: Boolean = false,
    val onDelete: (() -> Unit)? = null
)

@Composable
fun CardComment(
    fotoPerfil: Painter,
    nameUser: String,
    date: String,
    hour: String,
    comment: String,
    onReply: (() -> Unit)? = null,
    replies: List<CommentReplyUi> = emptyList(),
    canDelete: Boolean = false,
    isDeleting: Boolean = false,
    onDelete: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(1.dp, LineColor)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Foto de perfil para el comentario
                Image(
                    painter = fotoPerfil,
                    contentDescription = nameUser,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SecondaryColor)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    // Nombre del usuario
                    Text(
                        text = nameUser,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Fecha y hora del comentario
                    Text(
                        text = "$date a las $hour",
                        fontSize = 12.sp,
                        color = InkMutedColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Comentario
            Text(
                text = comment,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = InkColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onReply != null) {
                    TextButton(
                        onClick = onReply,
                        modifier = Modifier.heightIn(min = 44.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = PrimaryDarkColor)
                    ) {
                        Text(
                            text = "↩ Responder",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (canDelete && onDelete != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    DeleteControl(isDeleting = isDeleting, onConfirm = onDelete)
                }
            }

            // Hilo de respuestas: sangría con línea de acento
            if (replies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (replies.size == 1) "1 respuesta" else "${replies.size} respuestas",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMutedColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                replies.forEach { reply ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, top = 6.dp)
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(PrimaryColor)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MistColor)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = reply.nameUser,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${reply.date} a las ${reply.hour}",
                                fontSize = 12.sp,
                                color = InkMutedColor
                            )
                            Text(
                                text = reply.text,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = InkColor,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            if (reply.canDelete && reply.onDelete != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    DeleteControl(isDeleting = reply.isDeleting, onConfirm = reply.onDelete)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Acción destructiva con confirmación en un modal. El modal se adapta al ancho de la pantalla
 * (márgenes laterales, ancho máximo y botones apilados) y se puede cerrar tocando fuera.
 * Mientras se elimina, el botón de la tarjeta muestra un indicador y queda bloqueado.
 */
@Composable
private fun DeleteControl(isDeleting: Boolean, onConfirm: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }

    TextButton(
        onClick = { showDialog = true },
        enabled = !isDeleting,
        modifier = Modifier.heightIn(min = 44.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = ErrorTextColor,
            disabledContentColor = ErrorTextColor.copy(alpha = 0.7f)
        )
    ) {
        if (isDeleting) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = ErrorTextColor,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Eliminando...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        } else {
            Text(text = "Eliminar", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ErrorSurfaceColor)
                        .border(2.dp, ErrorColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "!",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = ErrorTextColor
                    )
                }
                Text(
                    text = "¿Eliminar comentario?",
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Text(
                    text = "Se quitará de la conversación y esta acción no se puede deshacer.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = InkMutedColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                // Botones apilados: legibles y fáciles de tocar en cualquier ancho
                Button(
                    onClick = {
                        showDialog = false
                        onConfirm()
                    },
                    modifier = Modifier
                        .padding(top = 22.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorTextColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(text = "Eliminar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showDialog = false },
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LineColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkColor)
                ) {
                    Text(text = "Cancelar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Preview
@Composable
fun CardCommentPreview() {
    CardComment(
        fotoPerfil = painterResource(Res.drawable.userman_icon),
        nameUser = "Fidel Arias Arias",
        date = "17/07/2025",
        hour = "09:30",
        comment = "Why can’t peple just enojy the Super Bowl! Sports events need so much security nowadays"
    )
}