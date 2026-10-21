package org.ucsmconecta.ui.screens

import androidx.compose.runtime.Composable
import org.ucsmconecta.core.security.TokenStorage

@Composable
expect fun InterfazUserApp(tokenStorage: TokenStorage)
