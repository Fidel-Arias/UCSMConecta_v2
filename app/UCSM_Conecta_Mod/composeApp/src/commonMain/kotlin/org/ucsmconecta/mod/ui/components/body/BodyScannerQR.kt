package org.ucsmconecta.mod.ui.components.body

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import org.ucsmconecta.mod.ui.components.icons.getIconArrowDropDown
import org.ucsmconecta.mod.ui.components.icons.getIconArrowDropUp
import org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistenciaRegistrada
import org.ucsmconecta.mod.data.model.bloques.DataResponseBloque
import org.ucsmconecta.mod.data.model.ubicacion.DataResponseUbicacion
import org.ucsmconecta.mod.data.model.uistate.UiState
import org.ucsmconecta.mod.ui.components.camera.CameraWithFrame
import org.ucsmconecta.mod.ui.components.icons.getIconInfo
import org.ucsmconecta.mod.ui.components.icons.getIconQRScanner
import org.ucsmconecta.mod.ui.components.inputs.CustomSelect
import org.ucsmconecta.mod.ui.components.message.MessageModal
import org.ucsmconecta.mod.ui.theme.PrimaryColor
import org.ucsmconecta.mod.ui.theme.SecondaryColor
import org.ucsmconecta.mod.ui.viewmodel.BloqueViewModel
import org.ucsmconecta.mod.ui.viewmodel.ScannerViewModel

@Composable
fun BodyScannerQR(
    ubicacionState: UiState<List<DataResponseUbicacion>>,
    bloqueState: UiState<List<DataResponseBloque>>,
    scannerViewModel: ScannerViewModel,
    bloqueViewModel: BloqueViewModel
) {
    val scrollState = rememberScrollState()
    var selectedUbicacion by remember { mutableStateOf<DataResponseUbicacion?>(null) }
    var selectedBloque by remember { mutableStateOf<DataResponseBloque?>(null) }

    val mensajeAsistencia by scannerViewModel.mensajeAsistencia.collectAsState()
    val tipoMensaje by scannerViewModel.tipoMensaje.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(scrollState)
        ) {
            // ----- SECCIÓN 1: Tarjeta de Selección de Ubicación y Bloque -----
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(PrimaryColor.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getIconQRScanner(),
                                    contentDescription = "Configuración",
                                    tint = PrimaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Control de Asistencia",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF0F172A)
                            )
                        }

                        // Badge de Estado de Cámara
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selectedBloque != null) Color(0xFFDCFCE7) else Color(0xFFFFF7ED)
                        ) {
                            Text(
                                text = if (selectedBloque != null) "● CÁMARA LISTA" else "● SELECCIONAR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedBloque != null) Color(0xFF15803D) else Color(0xFFC2410C),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    SelectUbicacion(ubicacionState) {
                        selectedUbicacion = it
                        selectedBloque = null
                        it?.let { ubicacion ->
                            bloqueViewModel.cargarTodosLosBloquesPorDia(ubicacion.id)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    SelectBloque(bloqueState, selectedUbicacion) {
                        selectedBloque = it
                        if (it != null) {
                            scannerViewModel.cargarAforoPorBloque(it.id, selectedUbicacion?.id, selectedUbicacion?.codigo)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ----- SECCIÓN 2: Visor de Cámara QR / Estado Inactivo -----
            if (selectedBloque != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0F172A),
                    shadowElevation = 4.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        CameraWithFrame(
                            scannerViewModel = scannerViewModel,
                            bloqueId = selectedBloque?.id,
                            ubicacionId = selectedBloque?.ubicacion?.id ?: selectedUbicacion?.id,
                            ubicacionCod = selectedBloque?.ubicacion?.codigo ?: selectedUbicacion?.codigo,
                            congresoCod = selectedBloque?.dia!!.congreso.codigo,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Apunte la cámara al código QR del participante",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(PrimaryColor.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = getIconInfo(),
                                contentDescription = "Info Escáner",
                                tint = PrimaryColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Escáner Inactivo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Seleccione una Ubicación y un Bloque Horario arriba para activar la cámara en tiempo real.",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ----- SECCIÓN 3: Widget Aforo en Tiempo Real -----
            WidgetAforoTiempoReal(
                selectedBloque = selectedBloque,
                scannerViewModel = scannerViewModel
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ----- SECCIÓN 4: Asistencias Registradas -----
            SubseccionAsistenciasRegistradas(
                selectedBloque = selectedBloque,
                scannerViewModel = scannerViewModel
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Modal de Feedback / Respuestas (Éxito o Error)
        mensajeAsistencia?.let { msg ->
            MessageModal(
                message = msg,
                isError = tipoMensaje == false,
                onDismiss = { scannerViewModel.clearMensaje() }
            )
        }
    }
}

@Composable
fun WidgetAforoTiempoReal(
    selectedBloque: DataResponseBloque?,
    scannerViewModel: ScannerViewModel
) {
    val aforoState by scannerViewModel.aforoState.collectAsState()
    val dataAforo = (aforoState as? UiState.Success)?.data

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⚡ Aforo en Tiempo Real",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFF0F172A)
                )

                if (selectedBloque != null && dataAforo != null) {
                    val badgeBg = when {
                        dataAforo.aforoLleno -> Color(0xFFFEE2E2)
                        dataAforo.porcentajeOcupacion >= 80 -> Color(0xFFFFEDD5)
                        else -> Color(0xFFD1FAE5)
                    }
                    val badgeTextColor = when {
                        dataAforo.aforoLleno -> Color(0xFFDC2626)
                        dataAforo.porcentajeOcupacion >= 80 -> Color(0xFFC2410C)
                        else -> Color(0xFF059669)
                    }
                    val badgeText = when {
                        dataAforo.aforoLleno -> "AFORO COMPLETO"
                        dataAforo.porcentajeOcupacion >= 80 -> "POR LLENARSE"
                        else -> "DISPONIBLE"
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeTextColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedBloque == null) {
                Text(
                    text = "Seleccione un bloque para consultar el aforo y la capacidad de la sala.",
                    fontSize = 13.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )
            } else {
                when (val state = aforoState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            color = PrimaryColor,
                            modifier = Modifier
                                .padding(vertical = 12.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                    }
                    is UiState.Success -> {
                        val aforo = state.data
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = aforo.ubicacionesNombre,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "${aforo.aforoActual} / ${aforo.capacidadMaxima} asistentes",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (aforo.aforoLleno) Color(0xFFDC2626) else PrimaryColor
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val progressFloat = (aforo.porcentajeOcupacion / 100f).coerceIn(0f, 1f)
                            val progressColor = when {
                                aforo.aforoLleno -> Color(0xFFDC2626)
                                aforo.porcentajeOcupacion >= 80 -> Color(0xFFEA580C)
                                else -> PrimaryColor
                            }

                            LinearProgressIndicator(
                                progress = { progressFloat },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                                color = progressColor,
                                trackColor = Color(0xFFE2E8F0)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Métricas Resumen (Pills)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricPill(
                                    label = "Presentes",
                                    value = "${aforo.aforoActual}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricPill(
                                    label = "Capacidad",
                                    value = "${aforo.capacidadMaxima}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricPill(
                                    label = "Ocupación",
                                    value = "${aforo.porcentajeOcupacion}%",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = state.message,
                            fontSize = 13.sp,
                            color = Color(0xFFDC2626)
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF64748B)
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        }
    }
}

@Composable
fun SubseccionAsistenciasRegistradas(
    selectedBloque: DataResponseBloque?,
    scannerViewModel: ScannerViewModel
) {
    var isExpanded by remember { mutableStateOf(false) }
    val asistenciasState by scannerViewModel.asistenciasBloque.collectAsState()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "📋 Asistencias Registradas",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )
                }

                Text(
                    text = if (isExpanded) "▲ Ocultar" else "▼ Ver Lista",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryColor
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))

                if (selectedBloque == null) {
                    Text(
                        text = "Seleccione una presentación para ver la lista de asistentes.",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    when (val state = asistenciasState) {
                        is UiState.Loading -> CircularProgressIndicator(
                            color = PrimaryColor,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                        is UiState.Success -> {
                            val list = state.data
                            if (list.isEmpty()) {
                                Text(
                                    text = "No hay asistencias registradas aún en esta presentación.",
                                    fontSize = 13.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PrimaryColor.copy(alpha = 0.08f)
                                    ) {
                                        Text(
                                            text = "Total participantes: ${list.size}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    list.forEach { item ->
                                        ItemAsistencia(item)
                                    }
                                }
                            }
                        }
                        is UiState.Error -> Text(
                            text = state.message,
                            fontSize = 13.sp,
                            color = Color(0xFFDC2626)
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun ItemAsistencia(item: DataResponseAsistenciaRegistrada) {
    val initial = item.nombreCompleto.firstOrNull()?.toString()?.uppercase() ?: "P"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(PrimaryColor.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = PrimaryColor
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = item.nombreCompleto,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "DNI: ${item.documentoNumber}",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PrimaryColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = item.horaAsistencia,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun SelectUbicacion(
    ubicacionState: UiState<List<DataResponseUbicacion>>,
    onUbicacionSeleccionada: (DataResponseUbicacion?) -> Unit
) {
    when (ubicacionState) {
        is UiState.Loading -> CircularProgressIndicator(color = PrimaryColor)
        is UiState.Success -> {
            val ubicaciones = ubicacionState.data
            if (ubicaciones.isEmpty()) {
                CustomSelect(
                    label = "Ubicación",
                    opciones = listOf("No hay ubicaciones presentes"),
                    onOptionSelected = {}
                )
            } else {
                CustomSelect(
                    label = "Ubicación",
                    opciones = listOf("Seleccione una ubicación") + ubicaciones.map { it.nombre },
                    onOptionSelected = { selected ->
                        onUbicacionSeleccionada(ubicaciones.find { it.nombre == selected })
                    }
                )
            }
        }
        is UiState.Error -> CustomSelect(
            label = "Ubicación",
            opciones = listOf(ubicacionState.message),
            onOptionSelected = {}
        )
        else -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectBloque(
    bloqueState: UiState<List<DataResponseBloque>>,
    selectedUbicacion: DataResponseUbicacion?,
    onBloqueSeleccionado: (DataResponseBloque?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedBloque by remember { mutableStateOf<DataResponseBloque?>(null) }

    LaunchedEffect(selectedUbicacion, bloqueState) {
        if (bloqueState is UiState.Success) {
            val validBloques = bloqueState.data
            if (selectedBloque != null && validBloques.none { it.id == selectedBloque?.id }) {
                selectedBloque = null
                onBloqueSeleccionado(null)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        when (bloqueState) {
            is UiState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF4F6F8)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryColor,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Cargando presentaciones del cronograma...",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val allBloques = bloqueState.data
                val filteredBloques = if (selectedUbicacion == null) {
                    allBloques
                } else {
                    val matched = allBloques.filter { block ->
                        block.ubicacion.id == selectedUbicacion.id ||
                        (selectedUbicacion.codigo != null && block.ubicacion.codigo.equals(selectedUbicacion.codigo, ignoreCase = true)) ||
                        block.ubicacion.nombre.trim().equals(selectedUbicacion.nombre.trim(), ignoreCase = true)
                    }
                    matched.ifEmpty { allBloques }
                }

                if (filteredBloques.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = getIconInfo(),
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "No hay presentaciones programadas para esta ubicación",
                                fontSize = 13.sp,
                                color = Color(0xFF92400E)
                            )
                        }
                    }
                } else {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        Surface(
                            modifier = Modifier
                                .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp)),
                            color = Color(0xFFF4F6F8),
                            border = BorderStroke(
                                1.dp,
                                if (selectedBloque != null) PrimaryColor.copy(alpha = 0.5f) else Color.Transparent
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Presentación / Sesión",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (selectedBloque == null) {
                                            Text(
                                                text = "Seleccione una presentación",
                                                fontSize = 14.sp,
                                                color = Color.Gray,
                                                fontWeight = FontWeight.Medium
                                            )
                                        } else {
                                            val b = selectedBloque!!
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = PrimaryColor.copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = "🕒 ${b.horaInicial} - ${b.horaFinal}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PrimaryColor,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = b.ponencia.nombre,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val ponenteNom = "${b.ponencia.ponente.nombres} ${b.ponencia.ponente.apellidos}".trim()
                                            if (ponenteNom.isNotEmpty()) {
                                                Text(
                                                    text = "👤 $ponenteNom",
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF64748B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = if (expanded) getIconArrowDropUp() else getIconArrowDropDown(),
                                        contentDescription = "Expandir",
                                        tint = Color(0xFF64748B)
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            containerColor = Color.White,
                            modifier = Modifier
                                .background(Color.White)
                                .fillMaxWidth()
                        ) {
                            filteredBloques.forEach { bloque ->
                                val isSelected = bloque.id == selectedBloque?.id
                                DropdownMenuItem(
                                    text = {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isSelected) PrimaryColor else PrimaryColor.copy(alpha = 0.1f)
                                                ) {
                                                    Text(
                                                        text = "🕒 ${bloque.horaInicial} - ${bloque.horaFinal}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else PrimaryColor,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = bloque.ponencia.nombre,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val ponenteNom = "${bloque.ponencia.ponente.nombres} ${bloque.ponencia.ponente.apellidos}".trim()
                                            if (ponenteNom.isNotEmpty()) {
                                                Text(
                                                    text = "👤 $ponenteNom",
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF64748B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedBloque = bloque
                                        expanded = false
                                        onBloqueSeleccionado(bloque)
                                    },
                                    modifier = Modifier.background(
                                        if (isSelected) Color(0xFFF1F5F9) else Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
            is UiState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFFECACA))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = getIconInfo(),
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = bloqueState.message.ifBlank { "No existen presentaciones para esta ubicación" },
                            fontSize = 13.sp,
                            color = Color(0xFF991B1B)
                        )
                    }
                }
            }
            else -> Unit
        }
    }
}
