package org.ucsmconecta.ui.components.inputs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.ucsmconecta.ui.theme.SecondaryColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.LineColor
import org.ucsmconecta.ui.theme.MistColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.PrimaryDarkColor
import ucsmconecta.composeapp.generated.resources.ClosedEyes_icon
import ucsmconecta.composeapp.generated.resources.Eye_icon
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.send_icon

//@Composable
//fun EmailTextField(
//    value: String,
//    onValueChange: (String) -> Unit,
//    label: String,
//    textFieldColors: TextFieldColors,
//) {
//    val ArrobaIcon = painterResource(Res.drawable.arroba)
//    OutlinedTextField(
//        value = value,
//        onValueChange = onValueChange,
//        placeholder = {Text(label)},
//        singleLine = true,
//        leadingIcon = {
//            IconButton(
//                onClick = {}
//            ) {
//                Image(
//                    painter = ArrobaIcon,
//                    contentDescription = "Icono de correo",
//                    modifier = Modifier
//                        .size(30.dp)
//                )
//            }
//        },
//        shape = RoundedCornerShape(16.dp),
//        colors = textFieldColors,
//        modifier = Modifier
//            .fillMaxWidth()
//    )
//}

@Composable
fun DocumentoTextField(
    value: String,
    passwordVisible: Boolean,
    onValueChange: (String) -> Unit,
    onPasswordVisibilityChange: () -> Unit,
    label: String,
    textFieldColors: TextFieldColors,
) {
    // Iconos para los campos de texto
    val EyeIcon = painterResource(Res.drawable.Eye_icon)
    val ClosedEyeIcon = painterResource(Res.drawable.ClosedEyes_icon)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {Text(label)},
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        leadingIcon = {
            val image = if (passwordVisible) EyeIcon else ClosedEyeIcon
            val description = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña"

            IconButton(onClick = onPasswordVisibilityChange) {
                Image(
                    painter = image,
                    contentDescription = description,
                    modifier = Modifier
                        .size(30.dp)
                )
            }
        },
        shape = RoundedCornerShape(16.dp),
        colors = textFieldColors,

        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun CommentTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier,
    replyingToName: String? = null,
    onCancelReply: () -> Unit = {},
    isSending: Boolean = false
) {
    val fieldShape = RoundedCornerShape(28.dp)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(replyingToName) {
        if (replyingToName != null) focusRequester.requestFocus()
    }
    Column(modifier = modifier.fillMaxWidth()) {
    // Aviso del comentario al que se responde
    if (replyingToName != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SecondaryColor.copy(alpha = 0.4f))
                .padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Respondiendo a $replyingToName",
                fontSize = 14.sp,
                color = InkColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCancelReply, modifier = Modifier.size(44.dp)) {
                Text(
                    text = "✕",
                    fontSize = 16.sp,
                    color = InkColor,
                    modifier = Modifier.semantics { contentDescription = "Cancelar respuesta" }
                )
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Caja de texto en forma de píldora
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(fieldShape)
                .background(MistColor)
                .border(1.dp, LineColor, fieldShape)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = InkColor
                ),
                singleLine = true,
                enabled = !isSending,
                cursorBrush = SolidColor(PrimaryDarkColor),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = if (replyingToName != null) "Escribe una respuesta..." else "Enviar un comentario...",
                                fontSize = 16.sp,
                                color = InkMutedColor
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Botón de enviar (área táctil de 48dp)
        IconButton(
            onClick = onSendClick,
            enabled = !isSending,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(PrimaryColor)
        ) {
            if (isSending) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(22.dp)
                        .semantics { contentDescription = "Enviando comentario" },
                    color = InkColor,
                    strokeWidth = 2.5.dp
                )
            } else {
                Icon(
                    painter = painterResource(Res.drawable.send_icon),
                    contentDescription = "Enviar comentario",
                    modifier = Modifier.size(22.dp),
                    tint = InkColor
                )
            }
        }
    }
    }
}
