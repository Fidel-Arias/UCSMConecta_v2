package org.ucsmconecta.ui.components.body

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.core.network.ApiResult
import org.ucsmconecta.ui.components.card.CardQRCode
import org.ucsmconecta.ui.components.header.ScreenTitle
import org.ucsmconecta.ui.components.icons.getIconError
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
import org.ucsmconecta.ui.theme.displayFontFamily
import org.ucsmconecta.ui.theme.labelFontFamily
import org.ucsmconecta.ui.viewmodel.MeViewModel
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.userman_icon
import kotlin.time.Clock

// ─────────────────────────────────────────────────────────────────────────────
// Componentes internos reutilizables
// ─────────────────────────────────────────────────────────────────────────────

/** Cabecera de identidad: avatar, nombre completo (hasta 2 líneas) y tipo de participante. */
@Composable
private fun NameUser(name: String, participantType: String, displayFont: FontFamily) {
    val imagePerfil = painterResource(Res.drawable.userman_icon)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(SecondaryColor)
                .border(3.dp, PrimaryColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = imagePerfil,
                contentDescription = "Mi Perfil",
                modifier = Modifier.size(56.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                color = InkColor,
                fontFamily = displayFont,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (participantType.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = participantType,
                    fontSize = 13.sp,
                    color = InkColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SecondaryColor)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/** Cifra destacada con su etiqueta, para el resumen de actividad. */
@Composable
private fun BlockDataUser(
    value: String,
    label: String,
    displayFont: FontFamily,
    labelFont: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MistColor)
            .border(1.dp, LineColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            fontSize = if (value.length <= 3) 36.sp else 22.sp,
            lineHeight = 40.sp,
            fontFamily = displayFont,
            color = PrimaryDarkColor,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 14.sp,
            fontFamily = labelFont,
            color = InkColor,
            maxLines = 1
        )
    }
}

/** Grupo de datos de solo lectura: título con marca de color y filas etiqueta/valor separadas por línea fina. */
@Composable
private fun DataGroupCard(
    title: String,
    items: List<Pair<String, String>>,
    labelFont: FontFamily
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MistColor)
            .border(1.dp, LineColor, shape)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 16.dp)
                    .clip(CircleShape)
                    .background(PrimaryColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontFamily = labelFont,
                color = PrimaryDarkColor
            )
        }
        items.forEachIndexed { index, (label, value) ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = LineColor,
                    thickness = 1.dp
                )
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontFamily = labelFont,
                    color = InkMutedColor
                )
                Text(
                    text = value,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    color = InkColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun SectionLabel(text: String, labelFont: FontFamily) {
    Text(
        text = text,
        fontSize = 16.sp,
        fontFamily = labelFont,
        color = InkColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp, bottom = 10.dp)
    )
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
    val displayFont = displayFontFamily()
    val labelFont = labelFontFamily()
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

    Box(modifier = modifier.fillMaxSize()) {
        // Título fijo en la parte superior
        ScreenTitle(title = title, modifier = Modifier.zIndex(2f))

        // Contenido scrollable
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .background(color = Color.White)
                .fillMaxSize()
                .padding(top = 60.dp, bottom = 16.dp, start = 24.dp, end = 24.dp)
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

                    Spacer(modifier = Modifier.height(16.dp))
                    NameUser(profile.person.fullName, profile.participantType.name, displayFont)

                    Spacer(modifier = Modifier.height(20.dp))

                    // Resumen de actividad: asistencias confirmadas + día actual
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val totalAttendances = when (val s = attendancesState) {
                            is ApiResult.Success -> s.data.count { it.status == "PRESENT" || it.status == "ATTENDED" }.toString()
                            is ApiResult.Loading -> "…"
                            else -> "0"
                        }
                        BlockDataUser(
                            value = totalAttendances,
                            label = "Asistencias",
                            displayFont = displayFont,
                            labelFont = labelFont,
                            modifier = Modifier.weight(1f)
                        )

                        // Día actual del mes en zona horaria Perú
                        val currentDayNumber = try {
                            @OptIn(kotlin.time.ExperimentalTime::class)
                            Clock.System.now()
                                .toLocalDateTime(TimeZone.of("America/Lima"))
                                .day.toString()
                        } catch (_: Exception) {
                            "28"
                        }
                        BlockDataUser(
                            value = currentDayNumber,
                            label = "Día actual",
                            displayFont = displayFont,
                            labelFont = labelFont,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Credencial: es lo que se muestra en el control de acceso, va primero
                    SectionLabel("Credencial de acceso", labelFont)
                    CardQRCode(
                        qrImageState = qrImageState,
                        righteousFont = labelFont,
                        participantName = profile.person.fullName,
                        documentNumber = profile.person.documentNumber,
                        congressName = activeCongress?.congress?.name ?: ""
                    )

                    SectionLabel("Mis datos", labelFont)
                    // El tipo de participante ya se muestra junto al nombre; aquí no se repite
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DataGroupCard(
                            title = "Identificación",
                            items = buildList {
                                add("N° de documento" to profile.person.documentNumber)
                                profile.person.email?.takeIf { it.isNotBlank() }?.let { add("Correo" to it) }
                            },
                            labelFont = labelFont
                        )
                        DataGroupCard(
                            title = "Participación",
                            items = listOf(
                                "Escuela profesional" to profile.professionalSchool.name,
                                "Congreso" to (activeCongress?.congress?.name ?: "Sin congreso asignado")
                            ),
                            labelFont = labelFont
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                is ApiResult.Error -> {
                    Spacer(modifier = Modifier.height(32.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ErrorSurfaceColor)
                            .border(1.dp, ErrorColor.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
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
                        Text(
                            "Error al cargar tu perfil",
                            color = ErrorTextColor,
                            fontFamily = labelFont,
                            fontSize = 16.sp
                        )
                        Text(
                            text = (profileState as ApiResult.Error).exception.message ?: "",
                            color = InkMutedColor,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
