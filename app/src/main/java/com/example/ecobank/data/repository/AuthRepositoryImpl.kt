package com.example.ecobank.data.repository

import com.example.ecobank.data.model.Profile
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class AuthRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<Profile> = runCatching {
        try {
            client.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        } catch (e: Exception) {
            throw Exception(mapErrorMessage(e))
        }

        val currentUser = client.auth.currentUserOrNull()
            ?: throw Exception("Gagal mendapatkan data sesi pengguna setelah login")

        // Ambil profil dari tabel `profiles`
        val profile = try {
            client.postgrest["profiles"]
                .select {
                    filter {
                        eq("id", currentUser.id)
                    }
                }
                .decodeList<Profile>()
                .firstOrNull()
        } catch (_: Exception) {
            null
        }

        profile ?: Profile(
            id = currentUser.id,
            email = currentUser.email ?: email.trim(),
            fullName = currentUser.userMetadata?.get("full_name")?.jsonPrimitive?.content ?: "",
            phone = currentUser.userMetadata?.get("phone")?.jsonPrimitive?.content,
            role = UserRole.NASABAH.value,
        )
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phone: String?,
        password: String,
    ): Result<Unit> = runCatching {
        val userMetadata = buildJsonObject {
            put("full_name", fullName.trim())
            if (!phone.isNullOrBlank()) {
                put("phone", phone.trim())
            }
        }

        val createdUser = try {
            client.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                this.data = userMetadata
            }
        } catch (e: Exception) {
            throw Exception(mapErrorMessage(e))
        }

        val userId = createdUser?.id ?: client.auth.currentUserOrNull()?.id
        if (userId != null) {
            val newProfile = Profile(
                id = userId,
                fullName = fullName.trim(),
                email = email.trim(),
                phone = phone?.takeIf { it.isNotBlank() }?.trim(),
                role = UserRole.NASABAH.value,
            )
            runCatching {
                client.postgrest["profiles"].upsert(newProfile) {
                    onConflict = "id"
                }
            }
        }
    }

    override suspend fun logout(): Result<Unit> = runCatching {
        try {
            client.auth.signOut()
        } catch (e: Exception) {
            throw Exception(mapErrorMessage(e))
        }
    }

    override suspend fun getCurrentUserProfile(): Result<Profile?> = runCatching {
        if (client.auth.currentSessionOrNull() == null) return@runCatching null
        val currentUser = client.auth.currentUserOrNull() ?: return@runCatching null

        val profile = try {
            client.postgrest["profiles"]
                .select {
                    filter {
                        eq("id", currentUser.id)
                    }
                }
                .decodeList<Profile>()
                .firstOrNull()
        } catch (_: Exception) {
            null
        }

        profile ?: Profile(
            id = currentUser.id,
            email = currentUser.email ?: "",
            fullName = currentUser.userMetadata?.get("full_name")?.jsonPrimitive?.content ?: "",
            phone = currentUser.userMetadata?.get("phone")?.jsonPrimitive?.content,
            role = UserRole.NASABAH.value,
        )
    }

    override fun getCurrentUserEmail(): String? {
        return client.auth.currentUserOrNull()?.email
    }

    private fun mapErrorMessage(e: Exception): String {
        val message = e.message ?: ""
        return when {
            message.contains("Invalid login credentials", ignoreCase = true) -> "Email atau kata sandi salah."
            message.contains("User already registered", ignoreCase = true) || message.contains("already exists", ignoreCase = true) -> "Email sudah terdaftar."
            message.contains("Password should be at least", ignoreCase = true) -> "Kata sandi minimal 6 karakter."
            message.contains("Unable to resolve host", ignoreCase = true) || message.contains("ConnectException", ignoreCase = true) -> "Gagal terhubung ke server. Periksa koneksi internet Anda."
            message.isNotBlank() -> message
            else -> "Terjadi kesalahan saat memproses autentikasi."
        }
    }
}
