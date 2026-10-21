package org.ucsmconecta.ui.components.body

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.ui.components.icons.getIconError
import org.ucsmconecta.ui.components.inputs.InputReadOnly
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.viewmodel.MeViewModel
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.Righteous_Regular
import ucsmconecta.composeapp.generated.resources.userman_icon
import org.ucsmconecta.ui.components.card.CardQRCode

// ─────────────────────────────────────────────────────────────────────────────
// Componentes internos reutilizables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NameUser(name: String) {
    val imagePerfil = painterResource(Res.drawable.userman_icon)
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = imagePerfil,
            contentDescription = "Mi Perfil",
            modifier = Modifier.size(60.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = name,
            fontSize = 20.sp,
            color = Color.Black,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Start,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            modifier = Modifier
                .horizontalScroll(scrollState)
                .weight(1f)
                .padding(end = 8.dp),
        )
    }
}

@Composable
private fun BlockDataUser(
    value: String,
    label: String,
    righteousFont: FontFamily,
) {
    Column(
        modifier = Modifier.wrapContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(80.dp)
                .height(90.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(color = Color.LightGray)
        ) {
            Text(
                text = value,
                fontSize = if (value.length <= 3) 32.sp else 18.sp,
                fontFamily = righteousFont,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .wrapContentSize(Alignment.Center),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = label,
            fontSize = 14.sp,
            fontFamily = righteousFont,
            modifier = Modifier.padding(top = 5.dp),
            textAlign = TextAlign.Center,
        )
    }
}



// ─────────────────────────────────────────────────────────────────────────────
// Pantalla principal de Perfil
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun PerfilInterface(
    title: String,
    modifier: Modifier,
    meViewModel: MeViewModel
) {
    val righteousFont = FontFamily(Font(Res.font.Righteous_Regular))
    val scrollState = rememberScrollState()

    val profileState by meViewModel.profileState.collectAsState()
    val attendancesState by meViewModel.attendancesState.collectAsState()
    val activeCongress by meViewModel.activeCongress.collectAsState()
    val qrImageState by meViewModel.qrImageState.collectAsState()

    LaunchedEffect(activeCongress) {
        activeCongress?.congress?.code?.let { code ->
            meViewModel.loadAttendances(code)
            meViewModel.loadQrImage(code)
        }
    }

    println("Profile: $profileState")
    println("QR: $qrImageState")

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
                .padding(top = 56.dp, bottom = 10.dp, start = 30.dp, end = 30.dp)
                .zIndex(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (profileState) {
                is ApiResult.Loading -> {
                    Spacer(modifier = Modifier.height(48.dp))
                    CircularProgressIndicator(color = PrimaryColor)
                }

                is ApiResult.Success -> {
                    val profile = (profileState as ApiResult.Success).data

                    NameUser(profile.person.fullName)

                    Spacer(modifier = Modifier.height(18.dp))

                    // Bloques estadísticos: asistencias confirmadas + escuela
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Contador de asistencias
                        val totalAttendances = when (val s = attendancesState) {
                            is ApiResult.Success -> s.data.count { it.status == "PRESENT" || it.status == "ATTENDED" }.toString()
                            is ApiResult.Loading -> "…"
                            else -> "0"
                        }
                        BlockDataUser(
                            value = totalAttendances,
                            label = "Asistencias",
                            righteousFont = righteousFont
                        )

                        // Día actual del mes en zona horaria Perú
                        val currentDayNumber = try {
                            @OptIn(kotlin.time.ExperimentalTime::class)
                            kotlin.time.Clock.System.now()
                                .toLocalDateTime(TimeZone.of("America/Lima"))
                                .dayOfMonth.toString()
                        } catch (_: Exception) {
                            "28"
                        }
                        BlockDataUser(
                            value = currentDayNumber,
                            label = "Día actual",
                            righteousFont = righteousFont
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    InputReadOnly(
                        value = profile.person.documentNumber,
                        label = "N° DE DOCUMENTO",
                        righteousFont = righteousFont
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    InputReadOnly(
                        value = profile.participantType.name,
                        label = "TIPO",
                        righteousFont = righteousFont
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    InputReadOnly(
                        value = profile.professionalSchool.name,
                        label = "ESCUELA PROFESIONAL",
                        righteousFont = righteousFont
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    InputReadOnly(
                        value = activeCongress?.congress?.name ?: "Sin congreso asignado",
                        label = "CONGRESO",
                        righteousFont = righteousFont
                    )
                    if (profile.person.email != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        InputReadOnly(
                            value = profile.person.email,
                            label = "CORREO",
                            righteousFont = righteousFont
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    CardQRCode(
                        qrImageState = qrImageState,
                        righteousFont = righteousFont
                    )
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
                        Text("Error al cargar tu perfil", color = ErrorColor)
                        Text(
                            text = (profileState as ApiResult.Error).exception.message ?: "",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
