package org.ucsmconecta.ui.components.body

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.core.network.createHttpClient
import org.ucsmconecta.core.security.getTokenStorage
import org.ucsmconecta.data.model.legacy.UiState
import org.ucsmconecta.data.network.ApiService
import org.ucsmconecta.data.repository.AuthRepository
import org.ucsmconecta.ui.components.icons.getIconKey
import org.ucsmconecta.ui.components.modal.OAuthWebViewModal
import org.ucsmconecta.ui.theme.ErrorColor
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.SecondaryColor
import org.ucsmconecta.ui.viewmodel.LoginViewModel
import ucsmconecta.composeapp.generated.resources.ReadexProBold
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.logoJinis2026
import kotlin.time.Duration.Companion.milliseconds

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

        SubtitleBody(
            subtitle = "XXXIII Jornada Internacional de Ingeniería de Sistemas",
            fontFamily = READEX_PRO_BOLD,
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.height(24.dp))
        LoginOAuth(
            readexProBold = READEX_PRO_BOLD,
            onLoginSuccess = onLoginSuccess
        )
    }
}

@Composable
fun HeaderBodyLogin() {
    val logoJinis = painterResource(Res.drawable.logoJinis2026)
    Box(
        modifier = Modifier
            .height(160.dp)
            .fillMaxWidth()
            .background(color = Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = logoJinis,
            contentDescription = "Logo JINIS",
            modifier = Modifier
                .fillMaxWidth(1f)
                .fillMaxHeight(),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun LoginOAuth(
    readexProBold: FontFamily,
    onLoginSuccess: () -> Unit
) {
    val tokenStorage = getTokenStorage()
    val client = createHttpClient(tokenStorage)

    val repository = remember { AuthRepository(ApiService(client, tokenStorage), tokenStorage) }
    val viewModel: LoginViewModel = viewModel { LoginViewModel(repository) }

    val uiState by viewModel.uiState.collectAsState()

    var showWebViewModal by remember { mutableStateOf(false) }
    var authorizeUrl by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (uiState is UiState.Success) {
            viewModel.resetState()
        }
    }

    if (showWebViewModal && authorizeUrl.isNotBlank()) {
        OAuthWebViewModal(
            url = authorizeUrl,
            onDismiss = { showWebViewModal = false },
            onCodeReceived = { code ->
                showWebViewModal = false
                viewModel.handleAuthorizationCode(code)
            }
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
                color = PrimaryColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, SecondaryColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "ACCESO PARTICIPANTES",
                    fontFamily = readexProBold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SecondaryColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                lineHeight = 20.sp
            )

            when (uiState) {
                is UiState.Idle -> {
                    InstitutionalLoginButton(
                        onClick = {
                            authorizeUrl = viewModel.buildAuthorizeUrl()
                            showWebViewModal = true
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
                            color = SecondaryColor,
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
                        onLoginSuccess()
                        viewModel.resetState()
                    }
                }

                is UiState.Error -> {
                    val message = (uiState as UiState.Error).message
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ErrorColor.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = message,
                            color = Color(0xFFFFB4AB),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    LaunchedEffect(message) {
                        delay(4000.milliseconds)
                        viewModel.resetState()
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    InstitutionalLoginButton(
                        onClick = {
                            authorizeUrl = viewModel.buildAuthorizeUrl()
                            showWebViewModal = true
                        },
                        text = "Reintentar Autenticación"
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
            .heightIn(min = 56.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryColor,
            contentColor = InkColor
        ),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = getIconKey(),
                contentDescription = null,
                tint = Color.White,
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
