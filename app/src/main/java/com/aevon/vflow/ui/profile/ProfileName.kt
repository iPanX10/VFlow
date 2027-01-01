package com.aevon.vflow.ui.profile

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight

private const val DEFAULT_NAME = "Pengguna VFlow"

/** Display name stored on this device; tap to change it. */
@Composable
fun ProfileName() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("profile", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("name", null) ?: DEFAULT_NAME) }
    var draft by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }

    Text(
        "$name ✎",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clickable {
            draft = if (name == DEFAULT_NAME) "" else name
            editing = true
        },
    )

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Nama kamu") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 40) draft = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        name = draft.trim()
                        prefs.edit().putString("name", name).apply()
                        editing = false
                    },
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Batal") } },
        )
    }
}
