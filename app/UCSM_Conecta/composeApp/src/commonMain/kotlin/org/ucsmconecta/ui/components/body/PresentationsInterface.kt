package org.ucsmconecta.ui.components.body

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.ui.components.card.CardPresentations
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.components.header.ScreenTitle
import org.ucsmconecta.ui.theme.ErrorSurfaceColor
import org.ucsmconecta.ui.theme.ErrorTextColor
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.MistColor
import org.ucsmconecta.ui.theme.PrimaryDarkColor
import org.ucsmconecta.ui.theme.SecondaryColor
import org.ucsmconecta.ui.theme.labelFontFamily
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.viewmodel.MeViewModel
import org.ucsmconecta.ui.viewmodel.RegistrationActionState
import org.ucsmconecta.ui.viewmodel.VoteActionState

@Composable
fun PresentationsInterface(
    title: String,
    modifier: Modifier,
    meViewModel: MeViewModel
) {
    val righteousFont = labelFontFamily()
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    // 0 = todas las ponencias, 1 = solo mis suscripciones (inscripciones activas)
    var selectedTab by remember { mutableIntStateOf(0) }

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
        ScreenTitle(title = title, modifier = Modifier.zIndex(2f))

        // Contenido scrollable
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .background(color = Color.White)
                .fillMaxSize()
                .padding(top = 60.dp, bottom = 16.dp)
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
                                color = InkMutedColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val isActiveReg: (String?) -> Boolean = { it == "ACTIVE" }
                        val subscriptionsCount = schedule.days.sumOf { day ->
                            day.blocks.sumOf { block ->
                                block.sessions.count { isActiveReg(it.myRegistration?.status) }
                            }
                        }
                        val onlyMine = selectedTab == 1

                        SubscriptionTabs(
                            selectedTab = selectedTab,
                            subscriptionsCount = subscriptionsCount,
                            labelFont = righteousFont,
                            onSelect = { selectedTab = it }
                        )

                        if (onlyMine && subscriptionsCount == 0) {
                            Text(
                                text = "Aún no te has inscrito a ninguna ponencia.\nInscríbete desde la pestaña Ponencias.",
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = InkMutedColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp, vertical = 40.dp)
                            )
                        }

                        schedule.days.forEach { day ->
                            if (onlyMine && day.blocks.none { b -> b.sessions.any { isActiveReg(it.myRegistration?.status) } }) {
                                return@forEach
                            }
                            // Encabezado del día
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(top = 14.dp, bottom = 6.dp)
                            ) {
                                Text(
                                    text = "📅 ${day.date}",
                                    fontSize = 15.sp,
                                    fontFamily = righteousFont,
                                    color = InkColor,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(SecondaryColor)
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            day.blocks.forEach { block ->
                                // Sesiones del bloque
                                block.sessions.forEach { session ->
                                    if (onlyMine && !isActiveReg(session.myRegistration?.status)) return@forEach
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
                                        font = righteousFont,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ErrorSurfaceColor)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = getIconError(),
                            contentDescription = "Error",
                            tint = ErrorColor,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Error al cargar el cronograma", color = ErrorTextColor, fontFamily = righteousFont, fontSize = 16.sp)
                        Text(
                            text = state.exception.message ?: "Error al cargar el cronograma",
                            color = InkMutedColor,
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
                containerColor = InkColor,
                contentColor = Color.White,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            )
        }
    }
}

/** Selector de subsección: todas las ponencias o solo aquellas a las que el participante se inscribió. */
@Composable
private fun SubscriptionTabs(
    selectedTab: Int,
    subscriptionsCount: Int,
    labelFont: FontFamily,
    onSelect: (Int) -> Unit
) {
    val tabs = listOf("Ponencias", "Mis suscripciones")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(MistColor)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = selectedTab == index
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) PrimaryColor else Color.Transparent)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontFamily = labelFont,
                    color = if (selected) InkColor else InkMutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (index == 1) {
                    Text(
                        text = subscriptionsCount.toString(),
                        fontSize = 12.sp,
                        fontFamily = labelFont,
                        color = if (selected) PrimaryDarkColor else InkColor,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White else SecondaryColor)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
