package org.ucsmconecta.ui.components.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.data.model.me.VoteDto
import org.ucsmconecta.ui.components.inputs.StarRatingBar
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.PrimaryColor

private val SuccessGreen = Color(0xFF4CAF50)
private val AmberStar    = Color(0xFFFFB300)
private val SoftGray     = Color(0xFFF5F5F5)
private val ChipGreen    = Color(0xFFE8F5E9)
private val ChipGreenText= Color(0xFF2E7D32)
private val ChipBlue     = Color(0xFFE3F2FD)
private val ChipBlueText = Color(0xFF1565C0)
private val ChipRed      = Color(0xFFFFEBEE)
private val ChipRedText  = Color(0xFFC62828)

/**
 * Tarjeta de presentación rediseñada con:
 * - Contador de aforo en tiempo real (Inscritos / Capacidad)
 * - Badge de estado de inscripción (ACTIVO / Sin inscribir)
 * - Botón de inscripción / cancelar inscripción (con bloqueo por aforo máximo)
 * - Sección de votación por estrellas (si hay asistencia registrada)
 */
@Composable
fun CardPresentations(
    modifier: Modifier = Modifier,
    title: String,
    ponente: String,
    lugar: String,
    startHour: String,
    endHour: String,
    date: String,
    font: FontFamily,
    // Aforo
    registeredCount: Int = 0,
    capacity: Int = 0,
    // Inscripción
    sessionCode: String = "",
    myRegistrationCode: String? = null,
    myRegistrationStatus: String? = null,
    isRegistrationLoading: Boolean = false,
    onRegister: (sessionCode: String) -> Unit = {},
    onCancelRegistration: (registrationCode: String) -> Unit = {},
    // Votación
    attendance: MyAttendanceDto? = null,
    existingVote: VoteDto? = null,
    isVoteLoading: Boolean = false,
    onVote: (attendanceCode: String, score: Int, existingVoteCode: String?) -> Unit = { _, _, _ -> }
) {
    val isInscrito = myRegistrationStatus == "ACTIVE"
    var localVoteScore by remember(existingVote) {
        mutableIntStateOf(existingVote?.score ?: 0)
    }
    var showVoteConfirm by remember { mutableStateOf(false) }
    var pendingScore by remember { mutableIntStateOf(0) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(2.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // ── Fila principal: info + badge ──────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Información de la ponencia
                Column(modifier = Modifier.weight(1f)) {
                    // Título
                    Text(
                        text = title,
                        fontFamily = font,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Ponente
                    Text(
                        text = ponente,
                        fontSize = 11.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Light,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    // Lugar
                    Text(
                        text = "📍 $lugar",
                        fontSize = 10.sp,
                        color = Color(0xFF616161),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    // Horario y fecha
                    val horaFmt = try {
                        val s = startHour.substring(0, 2).toInt()
                        val e = endHour.substring(0, 2).toInt()
                        val fs = if (s < 12) "$startHour AM" else "$startHour PM"
                        val fe = if (e < 12) "$endHour AM" else "$endHour PM"
                        "🕐 $fs – $fe"
                    } catch (_: Exception) { "🕐 $startHour – $endHour" }
                    Text(text = horaFmt, fontSize = 10.sp, color = Color(0xFF616161))
                    Text(text = "📅 $date", fontSize = 10.sp, color = Color(0xFF616161))
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Badges de Aforo e Inscripción
                val hasAttendance = attendance != null
                val isFull = capacity > 0 && registeredCount >= capacity

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Badge 1: Contador de Aforo en tiempo real con Icono Material
                    if (capacity > 0 || registeredCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isFull) ChipRed else ChipBlue)
                                .border(
                                    width = 1.dp,
                                    color = if (isFull) ChipRedText else ChipBlueText,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = "Aforo",
                                    tint = if (isFull) ChipRedText else ChipBlueText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (capacity > 0) "$registeredCount / $capacity" else "$registeredCount",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFull) ChipRedText else ChipBlueText
                                )
                            }
                        }
                    }

                    // Badge 2: Inscripción / Asistencia
                    if (sessionCode.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (hasAttendance || isInscrito) ChipGreen else SoftGray)
                                .border(
                                    width = 1.dp,
                                    color = if (hasAttendance || isInscrito) SuccessGreen else Color(0xFFBDBDBD),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (hasAttendance) "✓ Asistido" else if (isInscrito) "✓ Inscrito" else "Sin inscribir",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasAttendance || isInscrito) ChipGreenText else Color(0xFF757575)
                            )
                        }
                    }
                }
            }

            // ── Botón de inscripción / cancelar (Oculto si ya registró asistencia) ──
            if (sessionCode.isNotBlank() && attendance == null) {
                Spacer(modifier = Modifier.height(10.dp))
                val isFull = capacity > 0 && registeredCount >= capacity

                if (isRegistrationLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryColor,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                } else if (isInscrito && myRegistrationCode != null) {
                    // Botón cancelar (Permite liberar cupo dinámicamente)
                    OutlinedButton(
                        onClick = { onCancelRegistration(myRegistrationCode) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorColor),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorColor)
                    ) {
                        Text("✕ Cancelar inscripción", fontSize = 12.sp)
                    }
                } else if (isFull) {
                    // Botón bloqueado por aforo completo
                    Button(
                        onClick = { },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = Color(0xFFEEEEEE),
                            disabledContentColor = Color(0xFF757575)
                        )
                    ) {
                        Text("⛔ Capacidad Máxima ($lugar)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    // Botón inscribirse
                    Button(
                        onClick = { onRegister(sessionCode) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                    ) {
                        Text("+ Inscribirme a esta ponencia", fontSize = 12.sp, color = Color.White)
                    }
                }
            }

            // ── Sección de votación (solo si hay asistencia) ──────────────────
            if (attendance != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(8.dp))

                val hasVoted = existingVote != null
                val activeScore = existingVote?.score ?: localVoteScore

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hasVoted) Color(0xFFF1F8E9) else Color(0xFFFFFDE7))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (hasVoted) "✓ Tu calificación: $activeScore/5" else "¿Cómo fue esta ponencia?",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasVoted) ChipGreenText else AmberStar
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (isVoteLoading) {
                        CircularProgressIndicator(
                            color = AmberStar,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        StarRatingBar(
                            rating = activeScore,
                            onRatingChange = { newScore ->
                                if (!hasVoted) {
                                    localVoteScore = newScore
                                    pendingScore = newScore
                                    showVoteConfirm = true
                                }
                            },
                            isReadOnly = hasVoted,
                            starColor = AmberStar,
                            showLabel = true
                        )

                        // Confirmación del voto (solo si aún no ha votado)
                        if (!hasVoted) {
                            AnimatedVisibility(
                                visible = showVoteConfirm,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Enviar calificación de $pendingScore/5",
                                        fontSize = 11.sp,
                                        color = Color(0xFF616161)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                localVoteScore = 0
                                                showVoteConfirm = false
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray)
                                        ) {
                                            Text("Cancelar", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = {
                                                showVoteConfirm = false
                                                onVote(
                                                    attendance.code,
                                                    pendingScore,
                                                    null
                                                )
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = AmberStar)
                                        ) {
                                            Text("Calificar", fontSize = 11.sp, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
