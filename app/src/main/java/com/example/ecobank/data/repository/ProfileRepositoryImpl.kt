package com.example.ecobank.data.repository

import com.example.ecobank.data.model.Profile
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class ProfileRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
) : ProfileRepository {

    override suspend fun getProfile(userId: String): Result<Profile> = safeResult {
        client.postgrest["profiles"]
            .select {
                filter {
                    eq("id", userId)
                }
            }
            .decodeSingle<Profile>()
    }

    override suspend fun getCurrentUserProfile(): Result<Profile> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val profile = client.postgrest["profiles"]
            .select {
                filter {
                    eq("id", currentUser.id)
                }
            }
            .decodeList<Profile>()
            .firstOrNull()

        val sessionEmail = currentUser.email.orEmpty()
        profile?.let {
            if (it.email.isBlank() && sessionEmail.isNotBlank()) it.copy(email = sessionEmail) else it
        } ?: Profile(
            id = currentUser.id,
            email = sessionEmail,
            fullName = currentUser.userMetadata?.get("full_name")?.jsonPrimitive?.content.orEmpty(),
            phone = currentUser.userMetadata?.get("phone")?.jsonPrimitive?.content,
            role = UserRole.NASABAH.value,
        )
    }

    override suspend fun updateProfile(profile: Profile): Result<Profile> = safeResult {
        client.postgrest["profiles"]
            .update(profile) {
                filter {
                    eq("id", profile.id)
                }
                select()
            }
            .decodeSingle<Profile>()
    }

    override suspend fun updateProfile(fullName: String, phone: String?): Result<Unit> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val trimmedName = fullName.trim()
        require(trimmedName.isNotEmpty()) { "Nama lengkap tidak boleh kosong." }
        val normalizedPhone = phone?.trim()?.takeIf { it.isNotEmpty() }

        val payload = buildJsonObject {
            put("full_name", trimmedName)
            if (normalizedPhone != null) {
                put("phone", normalizedPhone)
            } else {
                put("phone", JsonNull)
            }
        }

        client.postgrest["profiles"]
            .update(payload) {
                filter {
                    eq("id", currentUser.id)
                }
            }
    }

    private inline fun <T> safeResult(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(mapErrorMessage(e), e))
        }
    }

    private fun mapErrorMessage(e: Exception): String {
        val message = e.message.orEmpty()
        return when {
            message.contains("Unable to resolve host", ignoreCase = true) ||
                message.contains("ConnectException", ignoreCase = true) ||
                message.contains("SocketTimeoutException", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true) ->
                "Gagal terhubung ke server. Periksa koneksi internet Anda."
            message.isNotBlank() -> message
            else -> "Gagal memuat data profil pengguna."
        }
    }
}
