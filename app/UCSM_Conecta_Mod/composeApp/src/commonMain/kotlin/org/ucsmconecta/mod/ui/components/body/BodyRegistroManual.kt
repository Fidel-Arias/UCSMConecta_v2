package org.ucsmconecta.mod.ui.components.body

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.ucsmconecta.mod.data.model.bloques.DataResponseBloque
import org.ucsmconecta.mod.data.model.participante.DataTipoParticipanteResponse
import org.ucsmconecta.mod.core.util.toTitleCase
import org.ucsmconecta.mod.data.model.ubicacion.DataResponseUbicacion
import org.ucsmconecta.mod.data.model.uistate.UiState
import org.ucsmconecta.mod.ui.components.icons.getIconEditDocument
import org.ucsmconecta.mod.ui.components.icons.getIconKeyboard
import org.ucsmconecta.mod.ui.components.icons.getIconUserAdd
import org.ucsmconecta.mod.ui.components.inputs.CustomSelect
import org.ucsmconecta.mod.ui.components.message.MessageModal
import org.ucsmconecta.mod.ui.theme.PrimaryColor
import org.ucsmconecta.mod.ui.viewmodel.BloqueViewModel
import org.ucsmconecta.mod.ui.viewmodel.ParticipanteViewModel
import org.ucsmconecta.mod.ui.viewmodel.ScannerViewModel

@Composable
fun BodyRegistroManual(
    ubicacionState: UiState<List<DataResponseUbicacion>>,
    bloqueState: UiState<List<DataResponseBloque>>,
    congresoCod: String,
    scannerViewModel: ScannerViewModel,
    participanteViewModel: ParticipanteViewModel,
    tipoParticipanteState: UiState<List<DataTipoParticipanteResponse>>,
    escuelaCod: String,
    bloqueViewModel: BloqueViewModel
) {
    val scrollState = rememberScrollState()
    var showDialogDni by remember { mutableStateOf(false) }
    var showDialogRegParticipante by remember { mutableStateOf(false) }

    val mensajeAsistencia by scannerViewModel.mensajeAsistencia.collectAsState()
    val tipoMensaje by scannerViewModel.tipoMensaje.collectAsState()

    val mensajeRegistro by participanteViewModel.mensajeRegistro.collectAsState()
    val tipoMensajeRegistro by participanteViewModel.tipoMensaje.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(scrollState)
    ) {
        // Tarjeta Principal de Registro
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(PrimaryColor.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getIconEditDocument(),
                            contentDescription = "Registro Manual",
                            tint = PrimaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Registro Manual",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Gestión manual de asistencias e inscripciones",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Opción 1: Marcar Asistencia por DNI
                OptionCard(
                    title = "Registrar DNI / Pasaporte",
                    description = "Marcar asistencia manualmente ingresando el documento de un participante previamente inscrito.",
                    icon = getIconKeyboard(),
                    buttonText = "Ingresar DNI",
                    iconBgColor = PrimaryColor.copy(alpha = 0.12f),
                    iconTintColor = PrimaryColor,
                    buttonColor = PrimaryColor,
                    onClick = { showDialogDni = true }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Opción 2: Registrar Nuevo Participante
                OptionCard(
                    title = "Registrar Nuevo Participante",
                    description = "Inscribir un nuevo asistente al congreso ingresando sus datos personales completos.",
                    icon = getIconUserAdd(),
                    buttonText = "Nuevo Registro",
                    iconBgColor = Color(0xFFFFF7ED),
                    iconTintColor = Color(0xFFEA580C),
                    buttonColor = Color(0xFFEA580C),
                    onClick = { showDialogRegParticipante = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Modal Registro Manual DNI / Pasaporte
    RegistroDniDialog(
        showDialog = showDialogDni,
        bloqueState = bloqueState,
        ubicacionState = ubicacionState,
        bloqueViewModel = bloqueViewModel,
        onDismiss = { showDialogDni = false },
        onSubmit = { documento, bloqueId, ubicacionId, ubicacionCod ->
            showDialogDni = false
            scannerViewModel.registrarAsistencia(
                documentoParticipante = documento,
                bloqueId = bloqueId,
                ubicacionId = ubicacionId,
                ubicacionCod = ubicacionCod,
                congresoCod = congresoCod
            )
        }
    )

    // Modal Registro Nuevo Participante
    RegistroParticipanteDialog(
        showDialog = showDialogRegParticipante,
        onDismiss = { showDialogRegParticipante = false },
        tipoParticipanteState = tipoParticipanteState,
        onSubmit = { nombres, apPaterno, apMaterno, email, documento, tipoParticipanteId, password ->
            showDialogRegParticipante = false
            participanteViewModel.registrarParticipante(
                nombres = nombres,
                apPaterno = apPaterno,
                apMaterno = apMaterno,
                numDocumento = documento,
                email = email,
                tipoParticipanteId = tipoParticipanteId,
                congresoCodigo = congresoCod,
                escuelaCodigo = escuelaCod,
                password = password
            )
        }
    )

    // Mensajes Modales de Confirmación
    mensajeAsistencia?.let { msg ->
        MessageModal(
            message = msg,
            isError = tipoMensaje == false,
            onDismiss = { scannerViewModel.clearMensaje() }
        )
    }

    mensajeRegistro?.let { msg ->
        MessageModal(
            message = msg,
            isError = tipoMensajeRegistro == false,
            onDismiss = { participanteViewModel.clearMensaje() }
        )
    }
}

@Composable
private fun OptionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    buttonText: String,
    iconBgColor: Color,
    iconTintColor: Color,
    buttonColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(iconBgColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTintColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = buttonText,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun RegistroDniDialog(
    showDialog: Boolean,
    bloqueState: UiState<List<DataResponseBloque>>,
    ubicacionState: UiState<List<DataResponseUbicacion>>,
    bloqueViewModel: BloqueViewModel,
    onDismiss: () -> Unit,
    onSubmit: (String, Long, Long?, String?) -> Unit
) {
    if (showDialog) {
        Dialog(
            onDismissRequest = { onDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 16.dp)
            ) {
                var documento by remember { mutableStateOf("") }
                var selectedBloque by remember { mutableStateOf<DataResponseBloque?>(null) }
                var selectedUbicacion by remember { mutableStateOf<DataResponseUbicacion?>(null) }

                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Registro por DNI / Pasaporte",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Ingrese el número de documento y seleccione la ubicación y el bloque de ponencia",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = documento,
                        onValueChange = { if (it.length <= 15) documento = it },
                        label = { Text("N° DNI o Pasaporte") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryColor,
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = PrimaryColor,
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    when (ubicacionState) {
                        is UiState.Loading -> CircularProgressIndicator(color = PrimaryColor, modifier = Modifier.padding(12.dp))
                        is UiState.Success -> {
                            val ubicaciones = ubicacionState.data
                            if (ubicaciones.isEmpty()) {
                                CustomSelect(
                                    label = "Ubicación",
                                    opciones = listOf("No hay ubicaciones disponibles"),
                                    onOptionSelected = { }
                                )
                            } else {
                                CustomSelect(
                                    label = "Ubicación",
                                    opciones = listOf("Seleccione una ubicación") + ubicaciones.map { it.nombre },
                                    onOptionSelected = { selectedNombre ->
                                        selectedUbicacion = ubicaciones.find { it.nombre == selectedNombre }
                                        selectedBloque = null
                                        selectedUbicacion?.let { 
                                            bloqueViewModel.cargarTodosLosBloquesPorDia(it.id)
                                        }
                                    }
                                )
                            }
                        }
                        is UiState.Error -> CustomSelect(
                            label = "Ubicación",
                            opciones = listOf(ubicacionState.message),
                            onOptionSelected = { }
                        )
                        else -> Unit
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SelectBloque(
                        bloqueState = bloqueState,
                        selectedUbicacion = selectedUbicacion,
                        onBloqueSeleccionado = { selectedBloque = it }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onDismiss() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancelar", color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                if (documento.isNotBlank() && selectedBloque != null) {
                                    val targetLocId = selectedBloque?.ubicacion?.id ?: selectedUbicacion?.id
                                    val targetLocCod = selectedBloque?.ubicacion?.codigo ?: selectedUbicacion?.codigo
                                    onSubmit(documento, selectedBloque!!.id, targetLocId, targetLocCod)
                                }
                            },
                            enabled = documento.isNotBlank() && selectedBloque != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryColor,
                                disabledContainerColor = PrimaryColor.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Registrar", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RegistroParticipanteDialog(
    showDialog: Boolean,
    tipoParticipanteState: UiState<List<DataTipoParticipanteResponse>>,
    onDismiss: () -> Unit,
    onSubmit: (nombres: String, apPaterno: String, apMaterno: String, email: String, documento: String, tipoParticipanteId: Long, password: String?) -> Unit
) {
    if (showDialog) {
        Dialog(
            onDismissRequest = { onDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 16.dp)
            ) {
                var nombres by remember { mutableStateOf("") }
                var apPaterno by remember { mutableStateOf("") }
                var apMaterno by remember { mutableStateOf("") }
                var documento by remember { mutableStateOf("") }
                var email by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var tipoParticipanteSelected by remember { mutableStateOf<DataTipoParticipanteResponse?>(null) }

                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Nuevo Participante",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEA580C),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Complete los datos personales para registrar al nuevo asistente al congreso",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = nombres,
                        onValueChange = { nombres = it.toTitleCase() },
                        label = { Text("Nombres") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEA580C),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFFEA580C),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = apPaterno,
                        onValueChange = { apPaterno = it.toTitleCase() },
                        label = { Text("Apellido Paterno") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEA580C),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFFEA580C),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = apMaterno,
                        onValueChange = { apMaterno = it.toTitleCase() },
                        label = { Text("Apellido Materno") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEA580C),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFFEA580C),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = documento,
                        onValueChange = { if (it.length <= 15) documento = it },
                        label = { Text("N° DNI o Pasaporte") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEA580C),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFFEA580C),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Correo Electrónico") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEA580C),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFFEA580C),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña (Opcional)") },
                        placeholder = { Text("Por defecto será su N° DNI") },
                        supportingText = { Text("Si se deja en blanco, la contraseña inicial será el documento.", fontSize = 11.sp, color = Color(0xFF64748B)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFEA580C),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFFEA580C),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    when (tipoParticipanteState) {
                        is UiState.Loading -> CircularProgressIndicator(color = Color(0xFFEA580C), modifier = Modifier.padding(12.dp))
                        is UiState.Success -> {
                            val tipoParticipantes = tipoParticipanteState.data
                            if (tipoParticipantes.isEmpty()) {
                                CustomSelect(
                                    label = "Tipo de Participante",
                                    opciones = listOf("No hay tipos disponibles"),
                                    onOptionSelected = { }
                                )
                            } else {
                                CustomSelect(
                                    label = "Tipo de Participante",
                                    opciones = listOf("Seleccione tipo de participante") + tipoParticipantes.map { it.descripcion },
                                    onOptionSelected = { selectedNombre ->
                                        tipoParticipanteSelected = tipoParticipantes.find { it.descripcion == selectedNombre }
                                    }
                                )
                            }
                        }
                        is UiState.Error -> CustomSelect(
                            label = "Tipo de Participante",
                            opciones = listOf(tipoParticipanteState.message),
                            onOptionSelected = { }
                        )
                        else -> Unit
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val isFormValid = nombres.isNotBlank() && 
                            apPaterno.isNotBlank() && 
                            apMaterno.isNotBlank() && 
                            documento.isNotBlank() && 
                            email.isNotBlank() && 
                            tipoParticipanteSelected != null

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onDismiss() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancelar", color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                if (isFormValid) {
                                    onSubmit(
                                        nombres,
                                        apPaterno,
                                        apMaterno,
                                        email,
                                        documento,
                                        tipoParticipanteSelected!!.id,
                                        password.trim().ifBlank { null }
                                    )
                                }
                            },
                            enabled = isFormValid,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEA580C),
                                disabledContainerColor = Color(0xFFEA580C).copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Registrar", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
