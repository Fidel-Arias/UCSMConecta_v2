package org.ucsmconecta.mod.ui.components.body

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.Font
import org.ucsmconecta.mod.core.network.createHttpClient
import org.ucsmconecta.mod.core.security.SavedCredentials
import org.ucsmconecta.mod.core.security.getCredentialStore
import org.ucsmconecta.mod.core.security.getTokenStorage
import org.ucsmconecta.mod.data.model.uistate.UiState
import org.ucsmconecta.mod.data.network.ApiService
import org.ucsmconecta.mod.data.repository.AuthRepository
import org.ucsmconecta.mod.ui.components.header.HeaderBodyLogin
import org.ucsmconecta.mod.ui.components.icons.getIconKey
import org.ucsmconecta.mod.ui.components.modal.OAuthWebViewModal
import org.ucsmconecta.mod.ui.theme.PrimaryColor
import org.ucsmconecta.mod.ui.viewmodel.LoginViewModel
import ucsmconectamod.composeapp.generated.resources.ReadexProBold
import ucsmconectamod.composeapp.generated.resources.Res

@Composable
fun BodyLogin(onLoginSuccess: () -> Unit) {
    val READEX_PRO_BOLD = FontFamily(
        Font(Res.font.ReadexProBold)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeaderBodyLogin()
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "XXXIII Jornada Internacional de Ingeniería de Sistemas",
            fontFamily = READEX_PRO_BOLD,
            fontSize = 18.sp,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))
        LoginCard(READEX_PRO_BOLD, onLoginSuccess = onLoginSuccess)
    }
}

@Composable
fun LoginCard(
    readexProBold: FontFamily,
    onLoginSuccess: () -> Unit
) {
    var showOAuthModal by remember { mutableStateOf(false) }
    var authorizeUrl by remember { mutableStateOf("") }

    val tokenStorage = getTokenStorage()
    val client = createHttpClient()
    val apiService = remember { ApiService(client, tokenStorage) }
    val repository = remember { AuthRepository(apiService, tokenStorage) }
    val viewModel: LoginViewModel = viewModel { LoginViewModel(repository) }

    val uiState by viewModel.uiState.collectAsState()

    // Datos guardados en el teléfono: precargan el formulario. Lo que se escribe queda pendiente y solo se guarda
    // si el login resulta correcto, para no guardar una contraseña equivocada.
    val credentialStore = remember { getCredentialStore() }
    var savedCredentials by remember { mutableStateOf<SavedCredentials?>(null) }
    var pendingCredentials by remember { mutableStateOf<SavedCredentials?>(null) }

    LaunchedEffect(Unit) {
        savedCredentials = credentialStore.load()
        if (uiState is UiState.Success) {
            viewModel.resetState()
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is UiState.Error) pendingCredentials = null
    }
    val scope = rememberCoroutineScope()

    if (showOAuthModal && authorizeUrl.isNotBlank()) {
        OAuthWebViewModal(
            url = authorizeUrl,
            onDismiss = {
                showOAuthModal = false
                pendingCredentials = null
            },
            onCodeReceived = { code ->
                showOAuthModal = false
                viewModel.handleAuthorizationCode(code)
            },
            expectedState = LoginViewModel.savedState,
            savedCredentials = savedCredentials,
            onCredentialsCaptured = { pendingCredentials = it }
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0F0C1B).copy(alpha = 0.68f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Badge Superior
            Surface(
                shape = CircleShape,
                color = PrimaryColor.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, PrimaryColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "ACCESO COLABORADORES",
                    fontFamily = readexProBold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "INICIAR SESIÓN",
                fontFamily = readexProBold,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.White
            )

            Text(
                text = "Ingresa con tu cuenta institucional de la Universidad Católica de Santa María",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 22.dp),
                lineHeight = 18.sp
            )

            when (uiState) {
                is UiState.Idle -> {
                    InstitutionalLoginButton(
                        onClick = {
                            scope.launch {
                                savedCredentials = credentialStore.load()
                                authorizeUrl = viewModel.buildAuthorizeUrl()
                                showOAuthModal = true
                            }
                        },
                        text = "Iniciar Sesión Institucional UCSM"
                    )
                }
                is UiState.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFFFFD700),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Autenticando con servidor UCSM...",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                is UiState.Success<*> -> {
                    LaunchedEffect(Unit) {
                        // Se guardan antes de continuar: onLoginSuccess abre otra pantalla y resetState reinicia el estado
                        pendingCredentials?.let {
                            credentialStore.save(it.kind, it.identifier, it.password.orEmpty())
                            savedCredentials = it
                            pendingCredentials = null
                        }
                        onLoginSuccess()
                        viewModel.resetState()
                    }
                }
                is UiState.Error -> {
                    val message = (uiState as UiState.Error).message
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF3B0D11),
                        border = BorderStroke(1.dp, Color(0xFFFF4D4D).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = message,
                            color = Color(0xFFFFB3B3),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    LaunchedEffect(message) {
                        delay(4000)
                        viewModel.resetState()
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    InstitutionalLoginButton(
                        onClick = {
                            scope.launch {
                                savedCredentials = credentialStore.load()
                                authorizeUrl = viewModel.buildAuthorizeUrl()
                                showOAuthModal = true
                            }
                        },
                        text = "Reintentar Sesión Institucional"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun InstitutionalLoginButton(
    onClick: () -> Unit,
    text: String
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryColor
        ),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = getIconKey(),
                contentDescription = "Key",
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}