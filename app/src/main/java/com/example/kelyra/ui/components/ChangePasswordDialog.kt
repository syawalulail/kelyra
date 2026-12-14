package com.example.kelyra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.kelyra.ui.theme.*

/**
 * Change-password UI, wired to KelyraRepository.changePassword() (added when the
 * login-without-password-check bug was fixed, but left with no UI until now).
 *
 * Susulan 2026-09-06 -- [onSubmit] dulu SINKRON (mengembalikan `Result` langsung),
 * mengandalkan `runBlocking` di lapisan bawah. Itu bug ANR kelas yang sama dengan
 * login/daftar: dua panggilan jaringan Firebase berurutan memblokir thread utama
 * langsung dari onClick. Sekarang asinkron lewat callback, dan dialog ini menahan
 * tombolnya selama proses berjalan supaya tidak bisa ditekan dua kali (dua upaya
 * ganti sandi berbarengan).
 */
@Composable
fun ChangePasswordDialog(
    language: String,
    onSubmit: (oldPassword: String, newPassword: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val isId = language == "id"
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var showOld by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var succeeded by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MysticGoldAccent,
        unfocusedBorderColor = MysticalCardBorder,
        focusedLabelColor = MysticGoldAccent,
        unfocusedLabelColor = TextMuted,
        cursorColor = MysticGoldAccent,
        focusedTextColor = TextCream,
        unfocusedTextColor = TextCream
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(MysticPurplePrimary.copy(alpha = 0.8f), MysticGoldAccent.copy(alpha = 0.4f))
                    ),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MysticPurpleDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isId) "Ubah Kata Sandi" else "Change Password",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (succeeded) {
                    Text(
                        text = if (isId)
                            "✓ Kata sandi berhasil diubah. Gunakan kata sandi baru pada login berikutnya."
                        else
                            "✓ Password changed successfully. Use the new password next time you log in.",
                        color = MysticEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = if (isId) "Selesai" else "Done", fontWeight = FontWeight.Bold, color = MysticalDarkBg)
                    }
                } else {
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it; errorMessage = null },
                        label = { Text(if (isId) "Kata Sandi Lama" else "Current Password") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showOld) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showOld = !showOld }) {
                                Icon(
                                    imageVector = if (showOld) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = TextMuted
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; errorMessage = null },
                        label = { Text(if (isId) "Kata Sandi Baru (min. 4 karakter)" else "New Password (min. 4 chars)") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNew = !showNew }) {
                                Icon(
                                    imageVector = if (showNew) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = TextMuted
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; errorMessage = null },
                        label = { Text(if (isId) "Ulangi Kata Sandi Baru" else "Confirm New Password") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = msg, color = MysticCoral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            when {
                                oldPass.isBlank() -> errorMessage = if (isId) "Kata sandi lama wajib diisi." else "Current password is required."
                                newPass.length < 4 -> errorMessage = if (isId) "Kata sandi baru minimal 4 karakter." else "New password must be at least 4 characters."
                                newPass != confirmPass -> errorMessage = if (isId) "Konfirmasi kata sandi baru tidak cocok." else "New password confirmation doesn't match."
                                newPass == oldPass -> errorMessage = if (isId) "Kata sandi baru harus berbeda dari yang lama." else "New password must differ from the current one."
                                else -> {
                                    errorMessage = null
                                    isSubmitting = true
                                    onSubmit(oldPass, newPass) { result ->
                                        isSubmitting = false
                                        result.onSuccess {
                                            succeeded = true
                                        }.onFailure { e ->
                                            errorMessage = e.message ?: (if (isId) "Gagal mengubah kata sandi." else "Failed to change password.")
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = MysticGoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MysticalDarkBg
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = when {
                                isSubmitting -> if (isId) "Menyimpan..." else "Saving..."
                                else -> if (isId) "Simpan Kata Sandi Baru" else "Save New Password"
                            },
                            fontWeight = FontWeight.Bold,
                            color = MysticalDarkBg
                        )
                    }
                }
            }
        }
    }
}
