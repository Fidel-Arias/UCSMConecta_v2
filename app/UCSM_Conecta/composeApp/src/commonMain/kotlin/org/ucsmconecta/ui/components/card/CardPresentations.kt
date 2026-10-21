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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import org.ucsmconecta.ui.components.icons.getIconGroups
import org.ucsmconecta.ui.components.inputs.StarRatingBar
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.ErrorSurfaceColor
import org.ucsmconecta.ui.theme.ErrorTextColor
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.LineColor
import org.ucsmconecta.ui.theme.MistColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.PrimaryDarkColor
import org.ucsmconecta.ui.theme.SecondaryColor

// Estados: confirmado → aqua/teal, aforo → neutro, lleno/cancelar → rojo
private val SuccessGreen = PrimaryColor
private val StarColor    = PrimaryColor
private val SoftGray     = MistColor
private val ChipGreen    = SecondaryColor.copy(alpha = 0.45f)
private val ChipGreenText= PrimaryDarkColor
private val ChipBlue     = MistColor
private val ChipBlueText = PrimaryDarkColor
private val ChipRed      = ErrorSurfaceColor
private val ChipRedText  = ErrorTextColor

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
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, LineColor)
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
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = InkColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Ponente
                    Text(
                        text = ponente,
                        fontSize = 13.sp,
                        color = InkMutedColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    // Lugar
                    Text(
                        text = "📍 $lugar",
                        fontSize = 12.sp,
                        color = InkMutedColor,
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
                    Text(text = horaFmt, fontSize = 12.sp, color = InkMutedColor)
                    Text(text = "📅 $date", fontSize = 12.sp, color = InkMutedColor)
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
                                    imageVector = getIconGroups(),
                                    contentDescription = "Aforo",
                                    tint = if (isFull) ChipRedText else ChipBlueText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (capacity > 0) "$registeredCount / $capacity" else "$registeredCount",
                                    fontSize = 12.sp,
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
                                    color = if (hasAttendance || isInscrito) SuccessGreen else LineColor,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (hasAttendance) "✓ Asistido" else if (isInscrito) "✓ Inscrito" else "Sin inscribir",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasAttendance || isInscrito) ChipGreenText else InkMutedColor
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorTextColor),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorColor)
                    ) {
                        Text("✕ Cancelar inscripción", fontSize = 14.sp)
                    }
                } else if (isFull) {
                    // Botón bloqueado por aforo completo
                    Button(
                        onClick = { },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MistColor,
                            disabledContentColor = InkMutedColor
                        )
                    ) {
                        Text("⛔ Capacidad Máxima ($lugar)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    // Botón inscribirse
                    Button(
                        onClick = { onRegister(sessionCode) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor, contentColor = InkColor)
                    ) {
                        Text("+ Inscribirme a esta ponencia", fontSize = 14.sp, color = InkColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // ── Sección de votación (solo si hay asistencia) ──────────────────
            if (attendance != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = LineColor, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                val hasVoted = existingVote != null
                val activeScore = existingVote?.score ?: localVoteScore

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hasVoted) SecondaryColor.copy(alpha = 0.3f) else MistColor)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (hasVoted) "✓ Tu calificación: $activeScore/5" else "¿Cómo fue esta ponencia?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasVoted) ChipGreenText else InkColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (isVoteLoading) {
                        CircularProgressIndicator(
                            color = PrimaryColor,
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
                            starColor = StarColor,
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
                                        fontSize = 13.sp,
                                        color = InkMutedColor
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                localVoteScore = 0
                                                showVoteConfirm = false
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkMutedColor)
                                        ) {
                                            Text("Cancelar", fontSize = 13.sp)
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
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor, contentColor = InkColor)
                                        ) {
                                            Text("Calificar", fontSize = 13.sp, color = InkColor, fontWeight = FontWeight.SemiBold)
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
