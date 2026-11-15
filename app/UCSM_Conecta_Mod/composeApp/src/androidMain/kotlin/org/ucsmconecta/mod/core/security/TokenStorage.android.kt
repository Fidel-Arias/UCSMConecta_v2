package org.ucsmconecta.mod.core.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.ucsmconecta.mod.MyApplication
import java.io.IOException
import java.security.GeneralSecurityException

class TokenStorageAndroid(context: Context): TokenStorage {

    private val PREFS_FILE_NAME = "auth_prefs_mod"
    private val applicationContext = context.applicationContext

    private val prefs: SharedPreferences? by lazy {
        initializeEncryptedPrefs()
    }

    private fun initializeEncryptedPrefs(): SharedPreferences? {
        try {
            val masterKey = MasterKey.Builder(applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            return EncryptedSharedPreferences.create(
                applicationContext,
                PREFS_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: GeneralSecurityException) {
            Log.e("TokenStorageMod", "Error de seguridad/descifrado: ${e.message}. Forzando limpieza.", e)
            cleanupCorruptedPrefs()
            return initializeEncryptedPrefsRetry()
        } catch (e: IOException) {
            Log.e("TokenStorageMod", "Error de I/O al cargar las preferencias: ${e.message}.", e)
            cleanupCorruptedPrefs()
            return initializeEncryptedPrefsRetry()
        }
    }

    private fun cleanupCorruptedPrefs() {
        val success = applicationContext.deleteSharedPreferences(PREFS_FILE_NAME)
        Log.i("TokenStorageMod", "Archivo de preferencias limpiado: $success")
    }

    private fun initializeEncryptedPrefsRetry(): SharedPreferences? {
        return try {
            val masterKey = MasterKey.Builder(applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                applicationContext,
                PREFS_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            Log.e("TokenStorageMod", "Fallo definitivo tras la limpieza: ${e.message}", e)
            null
        }
    }

    override suspend fun saveTokens(accessToken: String, refreshToken: String?, role: String, id: Long) {
        prefs?.edit {
            val now = System.currentTimeMillis()
            putString("jwt_token", accessToken)
                .putString("refresh_token", refreshToken)
                .putString("role", role)
                .putLong("id", id)
                .putLong("token_timestamp", now)
        } ?: Log.w("TokenStorageMod", "No se pudo guardar tokens. Preferencias no inicializadas.")
    }

    override suspend fun getAccessToken(): String? {
        val prefsInstance = prefs ?: return null
        // La vigencia la decide el servidor: si el token venció responde 401 y la app lo renueva con el refresh token.
        // Antes se borraba a las 24 h por cuenta propia y obligaba a iniciar sesión aunque el refresh siguiera vigente.
        return prefsInstance.getString("jwt_token", null)
    }

    override suspend fun getRefreshToken(): String? {
        val prefsInstance = prefs ?: return null
        return prefsInstance.getString("refresh_token", null)
    }

    override suspend fun getRole(): String? = prefs?.getString("role", null)
    override suspend fun getId(): Long = prefs?.getLong("id", 0L) ?: 0L

    override suspend fun clear() {
        prefs?.edit { clear() }
    }
}

actual fun getTokenStorage(): TokenStorage {
    val appContext = MyApplication.instance.applicationContext
    return TokenStorageAndroid(appContext)
}
