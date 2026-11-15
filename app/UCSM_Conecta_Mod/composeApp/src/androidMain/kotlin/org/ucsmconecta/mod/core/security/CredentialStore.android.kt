package org.ucsmconecta.mod.core.security

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.ucsmconecta.mod.MyApplication
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda el usuario (correo o DNI) y la contraseña en una base SQLite local de una sola fila.
 * Ningún valor se guarda en claro: cada uno se cifra con AES-256-GCM y una clave del Android Keystore
 * (no exportable). Si la clave deja de existir (restauración, cambio de bloqueo de pantalla) se descarta lo guardado.
 */
class CredentialStoreAndroid(context: Context) : CredentialStore {

    private val helper = object : SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE credentials (" +
                    "id INTEGER PRIMARY KEY CHECK (id = 1), " +
                    "kind TEXT NOT NULL, " +
                    "identifier BLOB NOT NULL, " +
                    "password BLOB, " +
                    "updated_at INTEGER NOT NULL)"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    override suspend fun save(kind: String, identifier: String, password: String) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", 1)
            put("kind", kind)
            put("identifier", encrypt(identifier, "identifier"))
            put("password", encrypt(password, "password"))
            put("updated_at", System.currentTimeMillis())
        }
        helper.writableDatabase.insertWithOnConflict("credentials", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }

    override suspend fun load(): SavedCredentials? = withContext(Dispatchers.IO) {
        try {
            helper.readableDatabase.query("credentials", arrayOf("kind", "identifier", "password"), "id = 1", null, null, null, null).use { c ->
                if (!c.moveToFirst()) return@use null
                SavedCredentials(
                    kind = c.getString(0),
                    identifier = decrypt(c.getBlob(1), "identifier"),
                    password = if (c.isNull(2)) null else decrypt(c.getBlob(2), "password")
                )
            }
        } catch (e: Exception) {
            // clave invalidada o datos dañados: no se puede recuperar, se vacía para que el usuario escriba de nuevo
            Log.w(TAG, "No se pudieron leer los datos guardados; se descartan (${e.javaClass.simpleName})")
            clearBlocking()
            null
        }
    }

    override suspend fun forgetPassword() = withContext(Dispatchers.IO) {
        helper.writableDatabase.execSQL("UPDATE credentials SET password = NULL")
    }

    override suspend fun clear() = withContext(Dispatchers.IO) { clearBlocking() }

    private fun clearBlocking() {
        helper.writableDatabase.delete("credentials", null, null)
    }

    // ── Cifrado ───────────────────────────────────────────────────────────────

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    /** El nombre de la columna va como dato asociado: un valor copiado a otra columna no se descifra. */
    private fun encrypt(plain: String, column: String): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        cipher.updateAAD(column.toByteArray())
        return cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    }

    private fun decrypt(blob: ByteArray, column: String): String {
        val iv = blob.copyOfRange(0, IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv)) }
        cipher.updateAAD(column.toByteArray())
        return String(cipher.doFinal(blob, IV_BYTES, blob.size - IV_BYTES), Charsets.UTF_8)
    }

    private companion object {
        const val TAG = "CredentialStore"
        const val DB_NAME = "ucsm_credentials.db"
        const val DB_VERSION = 1
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "ucsmconecta_credentials_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}

actual fun getCredentialStore(): CredentialStore = CredentialStoreAndroid(MyApplication.instance.applicationContext)
