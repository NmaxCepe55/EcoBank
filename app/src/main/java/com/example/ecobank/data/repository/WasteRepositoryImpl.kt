package com.example.ecobank.data.repository

import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.data.model.WasteDeposit
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class WasteRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
) : WasteRepository {

    override suspend fun getActiveCategories(): Result<List<WasteCategory>> =
        getActiveWasteCategories()

    override suspend fun getActiveWasteCategories(): Result<List<WasteCategory>> = safeResult {
        client.postgrest["waste_categories"]
            .select {
                filter {
                    eq("is_active", true)
                }
                order(column = "name", order = Order.ASCENDING)
            }
            .decodeList<WasteCategory>()
    }

    override suspend fun getAllCategories(): Result<List<WasteCategory>> = safeResult {
        client.postgrest["waste_categories"]
            .select()
            .decodeList<WasteCategory>()
    }

    override suspend fun uploadWasteImage(
        userId: String,
        depositId: String,
        imageBytes: ByteArray,
    ): Result<String> = safeResult {
        require(imageBytes.isNotEmpty()) { "Data gambar tidak boleh kosong." }

        val accessToken = client.auth.currentAccessTokenOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val baseUrl = client.supabaseHttpUrl.removeSuffix("/")
        val objectPath = "$userId/$depositId.jpg"
        val uploadUrl = "$baseUrl/storage/v1/object/$WASTE_IMAGES_BUCKET/$objectPath"

        val response = client.httpClient.post(uploadUrl) {
            header("apikey", client.supabaseKey)
            header("Authorization", "Bearer $accessToken")
            header("x-upsert", "true")
            setBody(ByteArrayContent(bytes = imageBytes, contentType = ContentType.Image.JPEG))
        }

        if (!response.status.isSuccess()) {
            val errorBody = runCatching { response.bodyAsText() }.getOrDefault("")
            throw IllegalStateException(
                errorBody.ifBlank { "Gagal mengunggah foto bukti (${response.status.value})." }
            )
        }

        "$baseUrl/storage/v1/object/public/$WASTE_IMAGES_BUCKET/$objectPath"
    }

    override suspend fun createWasteDeposit(deposit: WasteDeposit): Result<Unit> = safeResult {
        val calculatedTotalPrice = deposit.weight * deposit.pricePerKg
        val payload = buildJsonObject {
            if (deposit.id.isNotBlank()) {
                put("id", deposit.id)
            }
            put("user_id", deposit.userId)
            put("category_id", deposit.categoryId)
            put("weight", deposit.weight)
            put("price_per_kg", deposit.pricePerKg)
            put("total_price", calculatedTotalPrice)
            put("image_url", deposit.imageUrl)
            put("status", DepositStatus.PENDING.value)
            deposit.notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        }

        client.postgrest["waste_deposits"].insert(payload)
    }

    override suspend fun createDeposit(deposit: WasteDeposit): Result<WasteDeposit> = safeResult {
        client.postgrest["waste_deposits"]
            .insert(deposit) {
                select()
            }
            .decodeSingle<WasteDeposit>()
    }

    override suspend fun getUserDeposits(userId: String): Result<List<WasteDeposit>> = safeResult {
        client.postgrest["waste_deposits"]
            .select {
                filter {
                    eq("user_id", userId)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<WasteDeposit>()
    }

    override suspend fun getCurrentUserDeposits(): Result<List<WasteDeposit>> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        client.postgrest["waste_deposits"]
            .select {
                filter {
                    eq("user_id", currentUser.id)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<WasteDeposit>()
    }

    override suspend fun getCurrentUserDepositsWithCategories(): Result<List<WasteDepositWithCategory>> =
        safeResult {
            coroutineScope {
                val depositsDeferred = async { getCurrentUserDeposits().getOrThrow() }
                val categoriesDeferred = async { getAllCategories().getOrThrow() }

                val deposits = depositsDeferred.await()
                val categoryMap = categoriesDeferred.await().associateBy { it.id }

                deposits.map { deposit ->
                    WasteDepositWithCategory(
                        deposit = deposit,
                        categoryName = categoryMap[deposit.categoryId]?.name ?: "Setoran Sampah",
                    )
                }
            }
        }

    override suspend fun getAllDeposits(): Result<List<WasteDeposit>> = safeResult {
        client.postgrest["waste_deposits"]
            .select {
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<WasteDeposit>()
    }

    override suspend fun updateDepositStatus(
        depositId: String,
        status: String,
        notes: String?,
    ): Result<Unit> = safeResult {
        client.postgrest["waste_deposits"]
            .update({
                set("status", status)
                notes?.let { set("notes", it) }
            }) {
                filter {
                    eq("id", depositId)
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
            message.contains("Bucket not found", ignoreCase = true) ->
                "Bucket penyimpanan foto belum tersedia di server."
            message.isNotBlank() -> message
            else -> "Gagal memproses data setoran sampah."
        }
    }

    companion object {
        private const val WASTE_IMAGES_BUCKET = "waste-images"
    }
}
