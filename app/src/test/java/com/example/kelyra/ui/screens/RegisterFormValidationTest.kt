package com.example.kelyra.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-04 — pemilik proyek melapor bug nyata: "di ruang pendaftaran
 * akun, seharusnya pengisian password ada 2x." Form pendaftaran sebelumnya
 * genuinely tidak punya kolom konfirmasi kata sandi sama sekali -- ditambahkan
 * di [LoginScreen.kt] bersama [registerFormValidPure] (logika murni yang
 * mengunci tombol Daftar). Tes ini mengunci aturannya secara nyata.
 */
class RegisterFormValidationTest {

    @Test
    fun `mode login (bukan daftar) selalu valid, kolom konfirmasi tidak relevan`() {
        assertTrue(registerFormValidPure(isRegister = false, allAgreed = false, password = "", confirmPassword = "beda"))
    }

    @Test
    fun `daftar dengan kata sandi cocok, cukup panjang, dan syarat disetujui -- valid`() {
        assertTrue(registerFormValidPure(isRegister = true, allAgreed = true, password = "rahasia123", confirmPassword = "rahasia123"))
    }

    @Test
    fun `daftar dengan kata sandi TIDAK cocok -- tombol wajib terkunci`() {
        assertFalse(registerFormValidPure(isRegister = true, allAgreed = true, password = "rahasia123", confirmPassword = "rahasia124"))
    }

    @Test
    fun `daftar tanpa menyetujui syarat -- tombol wajib terkunci walau kata sandi cocok`() {
        assertFalse(registerFormValidPure(isRegister = true, allAgreed = false, password = "rahasia123", confirmPassword = "rahasia123"))
    }

    @Test
    fun `daftar dengan kata sandi kurang dari 4 karakter -- tombol wajib terkunci`() {
        // Ambang ini WAJIB sama persis dengan KelyraRepository.register():
        // "if (pass.length < 4) return Result.failure(...)" -- lihat doc comment
        // registerFormValidPure().
        assertFalse(registerFormValidPure(isRegister = true, allAgreed = true, password = "abc", confirmPassword = "abc"))
    }

    @Test
    fun `daftar dengan kata sandi TEPAT 4 karakter -- valid (ambang inklusif, sama seperti server)`() {
        assertTrue(registerFormValidPure(isRegister = true, allAgreed = true, password = "abcd", confirmPassword = "abcd"))
    }

    @Test
    fun `kolom konfirmasi masih kosong -- tombol wajib terkunci, bukan dianggap cocok`() {
        assertFalse(registerFormValidPure(isRegister = true, allAgreed = true, password = "rahasia123", confirmPassword = ""))
    }
}
