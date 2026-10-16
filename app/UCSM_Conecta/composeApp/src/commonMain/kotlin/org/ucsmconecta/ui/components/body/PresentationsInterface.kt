package org.ucsmconecta.ui.components.body

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.ui.components.card.CardPresentations
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.viewmodel.MeViewModel
import org.ucsmconecta.ui.viewmodel.RegistrationActionState
import org.ucsmconecta.ui.viewmodel.VoteActionState
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.Righteous_Regular
import ucsmconecta.composeapp.generated.resources.ponencias_icon

@Composable
fun PresentationsInterface(
    title: String,
    modifier: Modifier,
    meViewModel: MeViewModel
) {
    val righteousFont = FontFamily(Font(Res.font.Righteous_Regular))
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }

    val scheduleState by meViewModel.scheduleState.collectAsState()
    val attendancesState by meViewModel.attendancesState.collectAsState()
    val myVotesMap by meViewModel.myVotesMap.collectAsState()
    val registrationActionState by meViewModel.registrationActionState.collectAsState()
    val voteActionState by meViewModel.voteActionState.collectAsState()

    // Lista de asistencias aplanada para búsqueda rápida por sessionCode
    val attendancesBySession: Map<String, MyAttendanceDto> = remember(attendancesState) {
        when (val s = attendancesState) {
            is ApiResult.Success -> s.data
                .filter { it.sessionCode?.isNotBlank() == true && (it.status == "PRESENT" || it.status == "ATTENDED") }
                .associateBy { it.sessionCode!! }
            else -> emptyMap()
        }
    }

    // Estado de carga de inscripción (per session)
    val isRegistrationLoading = registrationActionState is RegistrationActionState.Loading
    val isVoteLoading = voteActionState is VoteActionState.Loading

    // Mostrar Snackbar en respuesta a acciones de inscripción
    LaunchedEffect(registrationActionState) {
        when (val state = registrationActionState) {
            is RegistrationActionState.Success -> {
                snackbarHostState.showSnackbar(state.message)
                meViewModel.clearRegistrationActionState()
            }
            is RegistrationActionState.Error -> {
                snackbarHostState.showSnackbar("⚠ ${state.message}")
                meViewModel.clearRegistrationActionState()
            }
            else -> {}
        }
    }

    // Mostrar Snackbar en respuesta a acciones de votación
    LaunchedEffect(voteActionState) {
        when (val state = voteActionState) {
            is VoteActionState.Success -> {
                snackbarHostState.showSnackbar(state.message)
                meViewModel.clearVoteActionState()
            }
            is VoteActionState.Error -> {
                snackbarHostState.showSnackbar("⚠ ${state.message}")
                meViewModel.clearVoteActionState()
            }
            else -> {}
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

        // Contenido scrollable
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .background(color = Color.White)
                .fillMaxSize()
                .padding(top = 56.dp, bottom = 10.dp)
                .zIndex(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (val state = scheduleState) {
                is ApiResult.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(top = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryColor)
                    }
                }

                is ApiResult.Success -> {
                    val schedule: MeScheduleDto = state.data
                    val totalSessions = schedule.days.sumOf { day ->
                        day.blocks.sumOf { block -> block.sessions.size }
                    }

                    if (schedule.days.isEmpty() || totalSessions == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Sin Ponencia actualmente",
                                fontSize = 16.sp,
                                fontFamily = righteousFont,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        schedule.days.forEach { day ->
                            // Encabezado del día
                            Text(
                                text = "📅 ${day.date}",
                                fontSize = 16.sp,
                                fontFamily = righteousFont,
                                color = PrimaryColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )

                            day.blocks.forEach { block ->
                                // Sesiones del bloque
                                block.sessions.forEach { session ->
                                    val ponentes = session.speakers
                                        .joinToString(", ") { it.fullName }
                                        .ifEmpty { "Sin ponente asignado" }

                                    // Determinar estado de inscripción para esta sesión
                                    val registration = session.myRegistration
                                    val isActive = registration?.status == "ACTIVE"

                                    // Asistencia y voto para esta sesión
                                    val attendance = attendancesBySession[session.code]
                                    val voteForSession = myVotesMap[session.code]

                                    CardPresentations(
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        ),
                                        title = session.presentation.title,
                                        ponente = ponentes,
                                        lugar = session.location.name,
                                        startHour = block.startTime,
                                        endHour = block.endTime,
                                        date = day.date,
                                        font = FontFamily(Font(Res.font.Righteous_Regular)),
                                        // Aforo
                                        registeredCount = session.registeredCount,
                                        capacity = session.location.capacity,
                                        // Inscripción
                                        sessionCode = session.code,
                                        myRegistrationCode = if (isActive) registration.code else null,
                                        myRegistrationStatus = registration?.status,
                                        isRegistrationLoading = isRegistrationLoading,
                                        onRegister = { sessionCode ->
                                            meViewModel.registerToPresentation(sessionCode)
                                        },
                                        onCancelRegistration = { registrationCode ->
                                            meViewModel.cancelRegistration(registrationCode)
                                        },
                                        // Votación
                                        attendance = attendance,
                                        existingVote = voteForSession,
                                        isVoteLoading = isVoteLoading,
                                        onVote = { attCode, score, existingVoteCode ->
                                            meViewModel.votePresentation(
                                                attendanceCode = attCode,
                                                sessionCode = session.code,
                                                score = score,
                                                existingVoteCode = existingVoteCode
                                            )
                                        }
                                    )
                                }
                            }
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
                        Text("Error al cargar el cronograma", color = ErrorColor)
                        Text(
                            text = state.exception.message ?: "Error al cargar el cronograma",
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        // Snackbar de feedback (inscripción y votación)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .zIndex(3f)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Color(0xFF323232),
                contentColor = Color.White,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            )
        }
    }
}
