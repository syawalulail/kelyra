package com.example.kelyra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.kelyra.ui.theme.*

/**
 * TAHAP XXII (FASE 73, Standar Play Store) — jalur DALAM-APLIKASI penghapusan
 * akun, wajib kebijakan Google Play. Wired ke `KelyraRepository.deleteAccount`
 * lewat `MainViewModel.deleteAccount()`.
 *
 * Susulan 2026-09-06 -- [onSubmit] kini ASINKRON (callback). Sebelumnya sinkron,
 * sehingga `sedangMemproses` di bawah praktis tidak pernah terlihat: di-set true
 * lalu langsung false di baris berikutnya, sementara thread utama terblokir di
 * antaranya jadi tidak ada recomposition. Sekarang statusnya benar-benar tampil.
 * Catatan lama:
 * [onSubmit] sinkron (pola sama seperti `ChangePasswordDialog`'s [onSubmit]) --
 * panggilan Firebase yang mendasarinya sudah blocking sendiri di dalam
 * `AuthRepository`. Ini AKSI IRREVERSIBLE -- pengguna wajib mengetik kata
 * konfirmasi persis sebelum tombol hapus aktif, supaya tidak tersentuh tanpa
 * sengaja.
 */
@Composable
fun DeleteAccountDialog(
    language: String,
    onSubmit: (onResult: (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val isId = language == "id"
    val kataKonfirmasi = if (isId) "HAPUS" else "DELETE"
    var ketikan by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var sedangMemproses by remember { mutableStateOf(false) }
    var berhasil by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!sedangMemproses) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(MysticCoral.copy(alpha = 0.8f), MysticGoldAccent.copy(alpha = 0.3f))
                    ),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MysticCoral.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MysticCoral, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isId) "Hapus Akun" else "Delete Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!sedangMemproses) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextMuted)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (berhasil) {
                    Text(
                        text = if (isId)
                            "✓ Akun & seluruh datamu telah dihapus permanen."
                        else
                            "✓ Your account and all your data have been permanently deleted.",
                        color = MysticEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = if (isId)
                            "Tindakan ini PERMANEN dan tidak bisa dibatalkan. Seluruh riwayat bacaan, chat lanjutan, saldo tiket/kristal, dan profil akunmu akan dihapus dari server."
                        else
                            "This action is PERMANENT and cannot be undone. All your reading history, follow-up chats, ticket/crystal balance, and account profile will be deleted from the server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = if (isId)
                            "Ketik \"$kataKonfirmasi\" untuk melanjutkan:"
                        else
                            "Type \"$kataKonfirmasi\" to continue:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextCream,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = ketikan,
                        onValueChange = { ketikan = it; errorMessage = null },
                        placeholder = { Text(kataKonfirmasi) },
                        singleLine = true,
                        enabled = !sedangMemproses,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MysticCoral,
                            unfocusedBorderColor = MysticalCardBorder,
                            cursorColor = MysticCoral,
                            focusedTextColor = TextCream,
                            unfocusedTextColor = TextCream
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = msg, color = MysticCoral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (ketikan.trim() != kataKonfirmasi) {
                                errorMessage = if (isId)
                                    "Ketik persis \"$kataKonfirmasi\" untuk mengonfirmasi."
                                else
                                    "Type exactly \"$kataKonfirmasi\" to confirm."
                            } else {
                                errorMessage = null
                                sedangMemproses = true
                                onSubmit { result ->
                                    sedangMemproses = false
                                    result.onSuccess {
                                        berhasil = true
                                    }.onFailure { e ->
                                        errorMessage = e.message ?: (if (isId) "Gagal menghapus akun." else "Failed to delete account.")
                                    }
                                }
                            }
                        },
                        enabled = !sedangMemproses,
                        colors = ButtonDefaults.buttonColors(containerColor = MysticCoral),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                sedangMemproses -> if (isId) "Menghapus..." else "Deleting..."
                                isId -> "Hapus Akun Permanen"
                                else -> "Permanently Delete Account"
                            },
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                    }
                }
            }
        }
    }
}
