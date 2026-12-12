package com.example.ecobank.data.repository

import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class WasteCategoryRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
) : WasteCategoryRepository {

    override suspend fun getAllCategories(): Result<List<WasteCategory>> = safeResult {
        requireAdminSession()
        client.postgrest["waste_categories"]
            .select {
                order(column = "name", order = Order.ASCENDING)
            }
            .decodeList<WasteCategory>()
    }

    override suspend fun createCategory(
        name: String,
        pricePerKg: Double,
        isActive: Boolean,
    ): Result<WasteCategory> = safeResult {
        requireAdminSession()
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Nama kategori tidak boleh kosong." }
        require(pricePerKg > 0.0) { "Harga per kg harus lebih besar dari 0." }

        val payload = buildJsonObject {
            put("name", trimmedName)
            put("price_per_kg", pricePerKg)
            put("is_active", isActive)
        }

        client.postgrest["waste_categories"]
            .insert(payload) {
                select()
            }
            .decodeSingle<WasteCategory>()
    }

    override suspend fun updateCategory(
        id: String,
        name: String,
        pricePerKg: Double,
        isActive: Boolean,
    ): Result<WasteCategory> = safeResult {
        requireAdminSession()
        require(id.isNotBlank()) { "ID kategori tidak valid." }
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Nama kategori tidak boleh kosong." }
        require(pricePerKg > 0.0) { "Harga per kg harus lebih besar dari 0." }

        val payload = buildJsonObject {
            put("name", trimmedName)
            put("price_per_kg", pricePerKg)
            put("is_active", isActive)
        }

        client.postgrest["waste_categories"]
            .update(payload) {
                filter {
                    eq("id", id)
                }
                select()
            }
            .decodeSingle<WasteCategory>()
    }

    override suspend fun deleteCategory(id: String): Result<Unit> = safeResult {
        requireAdminSession()
        require(id.isNotBlank()) { "ID kategori tidak valid." }

        client.postgrest["waste_categories"]
            .delete {
                filter {
                    eq("id", id)
                }
            }
    }

    private fun requireAdminSession() {
        client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi admin tidak ditemukan. Silakan masuk kembali.")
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
            message.contains("foreign key", ignoreCase = true) ||
                message.contains("violates foreign key", ignoreCase = true) ||
                message.contains("23503", ignoreCase = true) ||
                message.contains("is still referenced", ignoreCase = true) ||
                message.contains("waste_deposits", ignoreCase = true) ->
                "Kategori tidak dapat dihapus karena sudah digunakan pada data setoran. Nonaktifkan kategori ini jika tidak ingin dipakai lagi."

            message.contains("duplicate key", ignoreCase = true) ||
                message.contains("unique constraint", ignoreCase = true) ||
                message.contains("23505", ignoreCase = true) ->
                "Nama kategori sudah terdaftar. Gunakan nama lain."

            message.contains("Unable to resolve host", ignoreCase = true) ||
                message.contains("ConnectException", ignoreCase = true) ||
                message.contains("SocketTimeoutException", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true) ->
                "Gagal terhubung ke server. Periksa koneksi internet Anda."

            message.isNotBlank() -> message
            else -> "Gagal memproses data kategori sampah."
        }
    }
}
