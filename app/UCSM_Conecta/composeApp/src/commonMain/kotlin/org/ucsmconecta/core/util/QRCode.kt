package org.ucsmconecta.core.util

import androidx.compose.ui.graphics.ImageBitmap

expect fun generateQRCodeBitmap(content: String, size: Int = 512): ImageBitmap
