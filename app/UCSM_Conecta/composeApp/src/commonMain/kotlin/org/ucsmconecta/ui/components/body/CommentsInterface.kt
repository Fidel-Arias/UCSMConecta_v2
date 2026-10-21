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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.ui.components.card.CardComment
import org.ucsmconecta.ui.components.card.CommentReplyUi
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.components.inputs.CommentTextField
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.components.header.ScreenTitle
import org.ucsmconecta.ui.theme.ErrorTextColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.labelFontFamily
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.viewmodel.MeViewModel
import org.ucsmconecta.util.parseCreatedAt
import ucsmconecta.composeapp.generated.resources.Res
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
    val righteousFont = labelFontFamily()
    val scrollState = rememberScrollState()
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<MeCommentDto?>(null) }

    val commentsState by meViewModel.commentsState.collectAsState()
    val isPosting by meViewModel.isPostingComment.collectAsState()
    val deletingCode by meViewModel.deletingCommentCode.collectAsState()
    val profileState by meViewModel.profileState.collectAsState()
    // El autor se compara por código de persona (no por nombre) para identificar mis comentarios
    val myPersonCode = (profileState as? ApiResult.Success)?.data?.person?.code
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
        ScreenTitle(title = title, modifier = Modifier.zIndex(2f))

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
                    .padding(top = 60.dp, bottom = if (replyingTo != null) 140.dp else 84.dp),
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
                        val allActive = state.data.filter { it.isActive }
                        val activeCodes = allActive.map { it.code }.toSet()
                        // Comentarios raíz: sin padre, o cuyo padre ya no está disponible
                        val comments = allActive.filter {
                            it.parentCommentCode == null || it.parentCommentCode !in activeCodes
                        }
                        if (comments.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Aún no hay comentarios.\n¡Sé el primero!",
                                    color = InkMutedColor,
                                    textAlign = TextAlign.Center,
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                    fontFamily = righteousFont
                                )
                            }
                        } else {
                            comments.forEach { comment ->
                                // Parsear fecha/hora del createdAt (formato ISO: 2025-07-17T09:30:00)
                                val (date, hour) = parseCreatedAt(comment.createdAt)
                                // Respuestas: anidadas en el comentario o devueltas como lista plana con parentCommentCode
                                val replies = (comment.replies.filter { it.isActive } +
                                    allActive.filter { it.parentCommentCode == comment.code })
                                    .distinctBy { it.code }
                                    .map { reply ->
                                        val (rDate, rHour) = parseCreatedAt(reply.createdAt)
                                        CommentReplyUi(
                                            code = reply.code,
                                            nameUser = reply.author.fullName,
                                            date = rDate,
                                            hour = rHour,
                                            text = reply.content ?: "(mensaje eliminado)",
                                            canDelete = myPersonCode != null && reply.author.personCode == myPersonCode,
                                            isDeleting = deletingCode == reply.code,
                                            onDelete = { meViewModel.deleteComment(reply.code) }
                                        )
                                    }
                                CardComment(
                                    fotoPerfil = painterResource(Res.drawable.userman_icon),
                                    nameUser = comment.author.fullName,
                                    date = date,
                                    hour = hour,
                                    comment = comment.content ?: "(mensaje eliminado)",
                                    onReply = { replyingTo = comment },
                                    replies = replies,
                                    canDelete = myPersonCode != null && comment.author.personCode == myPersonCode,
                                    isDeleting = deletingCode == comment.code,
                                    onDelete = { meViewModel.deleteComment(comment.code) }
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
                            Text("Error al cargar los comentarios", color = ErrorTextColor, fontFamily = righteousFont, fontSize = 16.sp)
                            Text(
                                text = state.exception.message ?: "Error al cargar los comentarios",
                                color = InkMutedColor,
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
                if (text.isNotEmpty() && !isPosting) {
                    // El texto y la respuesta se limpian solo si el envío tuvo éxito
                    meViewModel.postComment(content = text, parentCode = replyingTo?.code) {
                        commentText = ""
                        replyingTo = null
                    }
                }
            },
            isSending = isPosting,
            replyingToName = replyingTo?.author?.fullName,
            onCancelReply = { replyingTo = null },
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .align(Alignment.BottomCenter)
                .zIndex(3f)
        )
    }
}

