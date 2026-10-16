package org.ucsmconecta.ui.components.body

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.ui.components.card.CardComment
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.components.inputs.CommentTextField
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.viewmodel.MeViewModel
import org.ucsmconecta.util.parseCreatedAt
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.Righteous_Regular
import ucsmconecta.composeapp.generated.resources.userman_icon

/**
 * Pantalla de Comentarios en vivo del congreso activo.
 * Los comentarios vienen del backend via MeViewModel (/api/v2/me/congresses/{code}/comments).
 */
@Composable
fun CommentsInterface(
    title: String,
    modifier: Modifier,
    meViewModel: MeViewModel
) {
    val righteousFont = FontFamily(Font(Res.font.Righteous_Regular))
    val scrollState = rememberScrollState()
    var commentText by remember { mutableStateOf("") }

    val commentsState by meViewModel.commentsState.collectAsState()
    val activeCongress by meViewModel.activeCongress.collectAsState()

    androidx.compose.runtime.LaunchedEffect(activeCongress?.congress?.code) {
        val code = activeCongress?.congress?.code
        if (code != null) {
            meViewModel.loadComments(code)
        }
    }

    val commentsCount = (commentsState as? ApiResult.Success)?.data?.size ?: 0
    androidx.compose.runtime.LaunchedEffect(commentsCount) {
        if (commentsCount > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Título fijo en la parte superior
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color.White)
                .zIndex(2f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = 24.sp,
                color = Color.Black,
                textAlign = TextAlign.Center,
                fontFamily = righteousFont
            )
        }

        // Contenido scrollable con espacio para el input inferior
        Column(
            modifier = Modifier
                .background(color = Color.White)
                .fillMaxSize()
                .zIndex(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .fillMaxSize()
                    .padding(top = 56.dp, bottom = 70.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (val state = commentsState) {
                    is ApiResult.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryColor)
                        }
                    }

                    is ApiResult.Success -> {
                        val comments = state.data.filter { it.isActive }
                        if (comments.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Aún no hay comentarios.\n¡Sé el primero!",
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            comments.forEach { comment ->
                                // Parsear fecha/hora del createdAt (formato ISO: 2025-07-17T09:30:00)
                                val (date, hour) = parseCreatedAt(comment.createdAt)
                                CardComment(
                                    fotoPerfil = painterResource(Res.drawable.userman_icon),
                                    nameUser = comment.author.fullName,
                                    date = date,
                                    hour = hour,
                                    comment = comment.content ?: "(mensaje eliminado)"
                                )
                            }
                        }
                    }

                    is ApiResult.Error -> {
                        Spacer(modifier = Modifier.height(48.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = getIconError(),
                                contentDescription = "Error",
                                tint = ErrorColor,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Error al cargar los comentarios", color = ErrorColor)
                            Text(
                                text = state.exception.message ?: "Error al cargar los comentarios",
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Input de comentario fijado en la parte inferior
        CommentTextField(
            value = commentText,
            onValueChange = { commentText = it },
            onSendClick = {
                val text = commentText.trim()
                if (text.isNotEmpty()) {
                    meViewModel.postComment(content = text)
                    commentText = ""
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .align(Alignment.BottomCenter)
                .zIndex(3f)
        )
    }
}

