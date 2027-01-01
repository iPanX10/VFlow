package com.aevon.vflow.data

import android.content.Context
import com.aevon.vflow.VFlowApplication
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val SYNC_URL = "http://127.0.0.1:8080/api/v1/sync/notes"

/** Two-way sync of notes. Returns a message to show to the user. */
suspend fun syncNotes(context: Context): String = withContext(Dispatchers.IO) {
    val email = signedInEmail(context) ?: return@withContext "Masuk dulu"
    // Local notes belong to one account, so never upload them into another one.
    val owner = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    if (owner.getString("owner", email) != email) {
        return@withContext "Catatan di perangkat ini milik akun ${owner.getString("owner", "")}"
    }
    try {
        val token = sessionToken(context) ?: return@withContext "Sesi habis, masuk lagi"
        val dao = (context.applicationContext as VFlowApplication).database.dao()
        val body = JSONObject().put("notes", JSONArray(dao.allNotes().map { it.toJson() }))
        val connection = URL(SYNC_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 30_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            when (connection.responseCode) {
                200 -> {
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    val notes = JSONObject(text).getJSONArray("notes")
                    for (i in 0 until notes.length()) {
                        val remote = notes.getJSONObject(i).toNote()
                        val local = dao.findNote(remote.id)
                        if (local == null || remote.updatedAt.toEpochMilli() > local.updatedAt.toEpochMilli()) {
                            dao.upsertNote(remote)
                        }
                    }
                    owner.edit().putString("owner", email).apply()
                    "Catatan sudah sinkron"
                }
                401 -> "Sesi habis, keluar lalu masuk lagi"
                else -> "Sinkronisasi gagal (${connection.responseCode})"
            }
        } finally {
            connection.disconnect()
        }
    } catch (e: IOException) {
        "Tidak bisa terhubung ke server"
    } catch (e: JSONException) {
        "Jawaban server tidak dikenali"
    }
}

private fun NoteEntity.toJson() = JSONObject()
    .put("id", id)
    .put("categoryId", categoryId)
    .put("title", title)
    .put("content", content)
    .put("isPinned", isPinned)
    .put("createdAt", createdAt.toEpochMilli())
    .put("updatedAt", updatedAt.toEpochMilli())
    .put("deletedAt", deletedAt?.toEpochMilli() ?: JSONObject.NULL)

private fun JSONObject.toNote() = NoteEntity(
    id = getString("id"),
    categoryId = getString("categoryId"),
    title = getString("title"),
    content = getString("content"),
    isPinned = getBoolean("isPinned"),
    createdAt = Instant.ofEpochMilli(getLong("createdAt")),
    updatedAt = Instant.ofEpochMilli(getLong("updatedAt")),
    deletedAt = if (isNull("deletedAt")) null else Instant.ofEpochMilli(getLong("deletedAt")),
)
