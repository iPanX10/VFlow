package com.aevon.vflow.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

// Reaches the computer through: adb reverse tcp:8080 tcp:8080
private const val BASE_URL = "http://127.0.0.1:8080/api/v1/auth"
private const val KEY_ALIAS = "vflow_token"

/** Returns null on success, or a message to show to the user. */
suspend fun authenticate(
    context: Context,
    register: Boolean,
    name: String,
    email: String,
    password: String,
): String? = withContext(Dispatchers.IO) {
    try {
        val body = JSONObject().put("name", name).put("email", email).put("password", password)
        val connection = URL("$BASE_URL/${if (register) "register" else "login"}")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val ok = connection.responseCode in 200..299
            val stream = if (ok) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (ok) {
                val json = JSONObject(text)
                saveSession(context, json.getJSONObject("user").getString("email"), json.getString("access_token"))
                null
            } else if (connection.responseCode == 429) {
                "Terlalu banyak percobaan, tunggu satu menit"
            } else {
                JSONObject(text).optString("error", "Permintaan gagal")
            }
        } finally {
            connection.disconnect()
        }
    } catch (e: IOException) {
        "Tidak bisa terhubung ke server. Pastikan backend sedang jalan."
    } catch (e: org.json.JSONException) {
        "Jawaban server tidak dikenali"
    }
}

fun signedInEmail(context: Context): String? = session(context).getString("email", null)

fun signOut(context: Context) = session(context).edit().clear().apply()

fun sessionToken(context: Context): String? {
    val saved = session(context).getString("token", null) ?: return null
    return try {
        val bytes = Base64.decode(saved, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, tokenKey(), GCMParameterSpec(128, bytes, 0, 12))
        String(cipher.doFinal(bytes, 12, bytes.size - 12))
    } catch (e: GeneralSecurityException) {
        null
    }
}

private fun session(context: Context) = context.getSharedPreferences("session", Context.MODE_PRIVATE)

/** The token is encrypted with a key that never leaves the Android Keystore. */
private fun saveSession(context: Context, email: String, token: String) {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, tokenKey()) }
    val encrypted = cipher.iv + cipher.doFinal(token.toByteArray())
    session(context).edit()
        .putString("email", email)
        .putString("token", Base64.encodeToString(encrypted, Base64.NO_WRAP))
        .apply()
}

private fun tokenKey(): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
        init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        generateKey()
    }
}
