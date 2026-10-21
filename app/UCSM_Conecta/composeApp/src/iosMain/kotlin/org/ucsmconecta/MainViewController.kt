package org.ucsmconecta

import androidx.compose.ui.window.ComposeUIViewController
import org.ucsmconecta.ui.screens.App

fun MainViewController() = ComposeUIViewController {
    App(startActivityInterface = {})
}