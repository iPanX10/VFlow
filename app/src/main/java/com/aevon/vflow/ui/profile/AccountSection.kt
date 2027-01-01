package com.aevon.vflow.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.authenticate
import com.aevon.vflow.data.signOut
import com.aevon.vflow.data.signedInEmail
import com.aevon.vflow.data.syncNotes
import com.aevon.vflow.ui.components.SectionTitle
import com.aevon.vflow.ui.components.VFlowCard
import kotlinx.coroutines.launch

@Composable
fun AccountSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var signedIn by remember { mutableStateOf(signedInEmail(context)) }
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column {
        SectionTitle("Akun")
        VFlowCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val current = signedIn
                if (current != null) {
                    Text("Masuk sebagai $current")
                    Button(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            error = null
                            scope.launch {
                                error = syncNotes(context)
                                busy = false
                            }
                        },
                    ) { Text(if (busy) "Menyinkronkan…" else "Sinkronkan catatan") }
                    error?.let { Text(it) }
                    TextButton(onClick = { signOut(context); signedIn = null; error = null }) { Text("Keluar") }
                } else {
                    if (register) Field("Nama", name) { name = it }
                    Field("Email", email, KeyboardType.Email) { email = it }
                    Field("Password", password, KeyboardType.Password, hidden = true) { password = it }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !busy && email.isNotBlank() && password.isNotEmpty(),
                            onClick = {
                                busy = true
                                error = null
                                scope.launch {
                                    error = authenticate(context, register, name, email, password)
                                    busy = false
                                    if (error == null) {
                                        password = ""
                                        signedIn = signedInEmail(context)
                                    }
                                }
                            },
                        ) { Text(if (busy) "Memproses…" else if (register) "Daftar" else "Masuk") }
                        TextButton(enabled = !busy, onClick = { register = !register; error = null }) {
                            Text(if (register) "Sudah punya akun" else "Buat akun")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    type: KeyboardType = KeyboardType.Text,
    hidden: Boolean = false,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        visualTransformation = if (hidden) PasswordVisualTransformation()
        else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
    )
}
