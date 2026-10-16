package org.ucsmconecta.data.network

import org.ucsmconecta.core.BuildConfig

object ApiConfig {
    /**
     * URL base inyectada de forma segura por BuildConfig según el entorno (Debug/Release).
     */
    val BASE_URL: String get() = BuildConfig.BASE_URL
}
