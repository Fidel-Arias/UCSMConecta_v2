package org.ucsmconecta.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.core.security.getTokenStorage
import org.ucsmconecta.ui.components.body.BodyLogin
import org.ucsmconecta.ui.components.body.BodyParticipantes
import org.ucsmconecta.ui.components.header.header
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.campusUcsmTarde

@Composable
actual fun App(startActivityInterface: () -> Unit) {
    val tokenStorage = getTokenStorage()
    var isAuthenticated by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val token = tokenStorage.getAccessToken()
        if (token != null) {
            isAuthenticated = true
        }
    }

    if (isAuthenticated) {
        InterfazUserApp(tokenStorage = tokenStorage)
    } else {
        val painter = painterResource(Res.drawable.campusUcsmTarde)
        val headerHeight = 80.dp

        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        var mostrarLogin by remember { mutableStateOf(false) }

        val windowSize = LocalWindowInfo.current.containerSize
        val density = LocalDensity.current
        val screenWidth = with(density) { windowSize.width.toDp() }

        val offsetX by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (mostrarLogin) -screenWidth else 0.dp,
            label = "slideLeft"
        )

        MaterialTheme {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Image(
                        painter = painter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                    )

                    header()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(x = offsetX)
                            .padding(top = headerHeight)
                    ) {
                        BodyParticipantes(
                            snackbarHostState = snackbarHostState,
                            scope = scope,
                            onCardSelected = {
                                mostrarLogin = true
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = mostrarLogin,
                        enter = fadeIn(animationSpec = tween(300)),
                        exit = fadeOut(animationSpec = tween(300)),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = headerHeight)
                    ) {
                        BodyLogin(
                            onLoginSuccess = {
                                isAuthenticated = true
                            }
                        )
                    }
                }
            }
        }
    }
}