package org.ucsmconecta.mod.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.ucsmconecta.mod.ui.components.body.BodyRegistroManual
import org.ucsmconecta.mod.ui.components.body.BodyRegistroRefrigerio
import org.ucsmconecta.mod.ui.components.body.BodyScannerQR
import org.ucsmconecta.mod.ui.components.navbar.NavBar
import org.ucsmconecta.mod.ui.components.refresh.RefreshableContent
import org.ucsmconecta.mod.ui.components.titles.OfflineState
import org.ucsmconecta.mod.ui.components.titles.rememberIsConnected
import org.ucsmconecta.mod.ui.components.titles.rememberIsOffline
import org.ucsmconecta.mod.ui.components.titles.TextConBorde
import org.ucsmconecta.mod.ui.components.titles.WelcomeHeader
import org.ucsmconecta.mod.core.network.createHttpClient
import org.ucsmconecta.mod.core.security.TokenStorage
import org.ucsmconecta.mod.data.model.colaborador.DataResposeColaboradorCongreso
import org.ucsmconecta.mod.data.model.uistate.UiState
import org.ucsmconecta.mod.data.network.ApiService
import org.ucsmconecta.mod.data.repository.ColaboradorRepository
import org.ucsmconecta.mod.core.errors.UnauthorizedException
import org.ucsmconecta.mod.ui.theme.ErrorColor
import org.ucsmconecta.mod.ui.theme.PrimaryColor
import org.ucsmconecta.mod.core.util.backLogin
import org.ucsmconecta.mod.ui.viewmodel.BloqueViewModel
import org.ucsmconecta.mod.ui.viewmodel.ColaboradorCongresoViewModel
import org.ucsmconecta.mod.ui.viewmodel.ParticipanteViewModel
import org.ucsmconecta.mod.ui.viewmodel.ScannerViewModel
import org.ucsmconecta.mod.ui.viewmodel.TipoParticipanteViewModel
import org.ucsmconecta.mod.ui.viewmodel.UbicacionViewModel

@Composable
fun AsistantApp(
    token: TokenStorage
) {
    var selectedItemNavbar by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    var congresoColaborador by remember { mutableStateOf("") }
    var escuelaCodigo by remember { mutableStateOf("") }

    // Conexion con el cliente Ktor autenticado
    val client = remember { createHttpClient(token) }

    // Llamando a repository
    val repository = remember { ColaboradorRepository(ApiService(client, token)) }

    // Cargando la vista del viewModel
    val colaboradorCongresoViewModel = viewModel { ColaboradorCongresoViewModel(repository) }
    val ubicacionViewModel = viewModel { UbicacionViewModel(repository) }
    val bloqueViewModel = viewModel { BloqueViewModel(repository) }
    val scannerViewModel = viewModel { ScannerViewModel(repository) }
    val participanteViewModel = viewModel { ParticipanteViewModel(repository) }
    val tipoParticipanteViewModel = viewModel { TipoParticipanteViewModel(repository) }

    // Estado del ViewModel
    val colaboradorState by colaboradorCongresoViewModel.uiState.collectAsState()
    val ubicacionState by ubicacionViewModel.uiState.collectAsState()
    val bloqueState by bloqueViewModel.uiState.collectAsState()
    val tipoParticipanteState by tipoParticipanteViewModel.uiState.collectAsState()

    var firstLoad by remember { mutableStateOf(true) }

    // Conectividad: el indicador es inmediato; el aviso en cada sección espera 1 s para evitar falsos negativos
    val isConnected = rememberIsConnected()
    val isOffline = rememberIsOffline(isConnected)

    // Nombre de la escuela del usuario que inició sesión (vacío mientras carga)
    val carrera = (colaboradorState as? UiState.Success<DataResposeColaboradorCongreso>)
        ?.data?.colaborador?.escuelaProfesional?.nombre.orEmpty()

    LaunchedEffect(Unit) {
        if (firstLoad) {
            val tokenValue = token.getToken()
            if (tokenValue == null) {
                backLogin()
            } else {
                try {
                    recargarDatos(colaboradorCongresoViewModel, ubicacionViewModel, tipoParticipanteViewModel, token)
                } catch (e: UnauthorizedException) {
                    token.clear()
                    backLogin()
                } catch (e: Exception) {
                    println("Error al cargar datos: ${e.message}")
                }
            }
            firstLoad = false
        }
    }

    LaunchedEffect(ubicacionState, colaboradorState, bloqueState) {
        val errUbicacion = (ubicacionState as? UiState.Error)?.message ?: ""
        val errColaborador = (colaboradorState as? UiState.Error)?.message ?: ""
        val errBloque = (bloqueState as? UiState.Error)?.message ?: ""
        val fullErr = "$errUbicacion $errColaborador $errBloque"

        if (fullErr.contains("401") || fullErr.contains("Unauthorized") || fullErr.contains("expirad")) {
            token.clear()
            backLogin()
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            // El fondo se aplica antes del padding de la barra de estado para que el color
            // se extienda detrás de la hora, la batería, etc.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = PrimaryColor)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Texto largo: máx. 2 líneas con puntos suspensivos (ver TextConBorde)
                TextConBorde(carrera.ifBlank { " " })
            }
        },
        bottomBar = {
            NavBar(
                selectedItemNavbar = selectedItemNavbar,
                onItemSelected = { selectedItemNavbar = it }
            )
        }
    ) { innerPadding ->
        when (colaboradorState) {
            is UiState.Loading -> CircularProgressIndicator(color = PrimaryColor)
            is UiState.Success -> {
                val data = (colaboradorState as UiState.Success<DataResposeColaboradorCongreso>).data
                val nombreFormateado = data.colaborador.nombres.trim().split(" ")[0]

                congresoColaborador = data.congreso.codigo
                escuelaCodigo = data.colaborador.escuelaProfesional.codigo

                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                        .background(Color.White)
                ) {
                    WelcomeHeader(nombreFormateado, isConnected)

                    RefreshableContent(
                        selectedItem = selectedItemNavbar,
                        onRefresh = {
                            coroutineScope.launch {
                                recargarDatos(colaboradorCongresoViewModel, ubicacionViewModel, tipoParticipanteViewModel, token)
                            }
                        }
                    ) {
                        if (isOffline) {
                            OfflineState(
                                onRetry = {
                                    coroutineScope.launch {
                                        recargarDatos(colaboradorCongresoViewModel, ubicacionViewModel, tipoParticipanteViewModel, token)
                                    }
                                }
                            )
                        } else when (selectedItemNavbar) {
                            0 -> BodyScannerQR(
                                ubicacionState = ubicacionState,
                                bloqueState = bloqueState,
                                scannerViewModel = scannerViewModel,
                                bloqueViewModel = bloqueViewModel
                            )
                            1 -> BodyRegistroManual(
                                scannerViewModel = scannerViewModel,
                                bloqueState = bloqueState,
                                congresoCod = congresoColaborador,
                                escuelaCod = escuelaCodigo,
                                participanteViewModel = participanteViewModel,
                                ubicacionState = ubicacionState,
                                tipoParticipanteState = tipoParticipanteState,
                                bloqueViewModel = bloqueViewModel
                            )
                            2 -> BodyRegistroRefrigerio(
                                scannerViewModel = scannerViewModel,
                                congresoCod = congresoColaborador
                            )
                        }
                    }
                }
            }
            is UiState.Error -> Text("Error al cargar colaborador", color = ErrorColor)
            else -> Unit
        }
    }
}

suspend fun recargarDatos(
    colaboradorCongresoViewModel: ColaboradorCongresoViewModel,
    ubicacionViewModel: UbicacionViewModel,
    tipoParticipanteViewModel: TipoParticipanteViewModel,
    token: TokenStorage
) {
    val id = token.getId()
    colaboradorCongresoViewModel.cargarDatosColaborador(id)
    ubicacionViewModel.cargarTodasLasUbicaciones()
    tipoParticipanteViewModel.cargarDatosTipoParticipantes()
}
