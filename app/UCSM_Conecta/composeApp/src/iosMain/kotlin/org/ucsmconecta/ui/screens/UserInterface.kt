package org.ucsmconecta.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.ucsmconecta.core.errors.UnauthorizedException
import org.ucsmconecta.core.security.TokenStorage
import org.ucsmconecta.core.security.getTokenStorage
import org.ucsmconecta.di.AppModule
import org.ucsmconecta.ui.components.body.CommentsInterface
import org.ucsmconecta.ui.components.body.PerfilInterface
import org.ucsmconecta.ui.components.body.PresentationsInterface
import org.ucsmconecta.ui.components.navbar.Navbar
import org.ucsmconecta.ui.theme.UcsmTheme
import org.ucsmconecta.ui.components.refresh.RefreshableContent
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.campusUcsmManiana

@Composable
actual fun InterfazUserApp(tokenStorage: TokenStorage) {
    val imageUCSMManiana = painterResource(Res.drawable.campusUcsmManiana)
    var selectedItemNavbar by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()

    val appModule = remember(tokenStorage) { AppModule(tokenStorage) }
    val meViewModel = remember(appModule) { appModule.meViewModel }

    LaunchedEffect(Unit) {
        val token = tokenStorage.getAccessToken()
        if (token != null) {
            try {
                meViewModel.loadAll()
            } catch (e: UnauthorizedException) {
                tokenStorage.clear()
            } catch (e: Exception) {
                println("[UCSM_Conecta iOS] Error al cargar datos iniciales: ${e.message}")
            }
        }
    }

    UcsmTheme {
        Scaffold(
            bottomBar = {
                Navbar(
                    selectedItem = selectedItemNavbar,
                    onItemSelected = { newItem ->
                        when (newItem) {
                            3 -> {
                                CoroutineScope(Dispatchers.Default).launch {
                                    getTokenStorage().clear()
                                }
                            }
                            else -> selectedItemNavbar = newItem
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Image(
                    painter = imageUCSMManiana,
                    contentDescription = "Campus UCSM",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .align(Alignment.TopCenter),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.35f))
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .padding(top = 180.dp),
                    shadowElevation = 8.dp,
                    shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp),
                    color = Color.White
                ) {
                    RefreshableContent(
                        selectedItem = selectedItemNavbar,
                        onRefresh = {
                            coroutineScope.launch {
                                meViewModel.refreshAll()
                            }
                        }
                    ) {
                        when (selectedItemNavbar) {
                            0 -> PerfilInterface(
                                title = "PERFIL",
                                modifier = Modifier.fillMaxSize(),
                                meViewModel = meViewModel
                            )
                            1 -> PresentationsInterface(
                                title = "PONENCIAS",
                                modifier = Modifier.fillMaxSize(),
                                meViewModel = meViewModel
                            )
                            2 -> CommentsInterface(
                                title = "COMENTARIOS",
                                modifier = Modifier.fillMaxSize(),
                                meViewModel = meViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}