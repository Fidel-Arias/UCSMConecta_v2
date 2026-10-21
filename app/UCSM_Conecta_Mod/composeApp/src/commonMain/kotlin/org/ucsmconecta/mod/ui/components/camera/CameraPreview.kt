package org.ucsmconecta.mod.ui.components.camera

import androidx.compose.runtime.Composable

@Composable
expect fun CameraPreview(
    reductionFactor: Float,
    onCameraStatusChanged: (active: Boolean, permanentlyDenied: Boolean) -> Unit,
    onQrDetected: (String) -> Unit
)