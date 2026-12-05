package com.example.ecobank.data.repository

import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.model.Profile
import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.data.model.WasteDeposit
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonNull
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

    override suspend fun getUserDeposits(limit: Int?): Result<List<DepositWithCategory>> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val deposits = client.postgrest["waste_deposits"]
            .select {
                filter {
                    eq("user_id", currentUser.id)
                }
                order(column = "created_at", order = Order.DESCENDING)
                if (limit != null && limit > 0) {
                    limit(limit.toLong())
                }
            }
            .decodeList<WasteDeposit>()

        if (deposits.isEmpty()) {
            return@safeResult emptyList()
        }

        val categoryMap = getAllCategories().getOrThrow().associateBy { it.id }

        deposits.map { deposit ->
            DepositWithCategory(
                deposit = deposit,
                categoryName = categoryMap[deposit.categoryId]?.name ?: DEFAULT_CATEGORY_NAME,
            )
        }
    }

    override suspend fun getDepositDetail(depositId: String): Result<DepositWithCategory> = safeResult {
        require(depositId.isNotBlank()) { "ID setoran tidak valid." }

        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val deposit = client.postgrest["waste_deposits"]
            .select {
                filter {
                    eq("id", depositId)
                    eq("user_id", currentUser.id)
                }
                limit(1)
            }
            .decodeSingleOrNull<WasteDeposit>()
            ?: throw NoSuchElementException("Data setoran tidak ditemukan.")

        val category = client.postgrest["waste_categories"]
            .select {
                filter {
                    eq("id", deposit.categoryId)
                }
                limit(1)
            }
            .decodeSingleOrNull<WasteCategory>()

        DepositWithCategory(
            deposit = deposit,
            categoryName = category?.name ?: DEFAULT_CATEGORY_NAME,
        )
    }

    override fun getWasteImageUrl(imagePathOrUrl: String): String {
        val trimmed = imagePathOrUrl.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }

        val cleanPath = trimmed
            .removePrefix("/")
            .removePrefix("$WASTE_IMAGES_BUCKET/")
        if (cleanPath.isBlank()) return ""

        return runCatching {
            client.storage.from(WASTE_IMAGES_BUCKET).publicUrl(cleanPath)
        }.getOrElse {
            val baseUrl = client.supabaseHttpUrl.removeSuffix("/")
            "$baseUrl/storage/v1/object/public/$WASTE_IMAGES_BUCKET/$cleanPath"
        }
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
        getUserDeposits(limit = null)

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
    ): Result<Unit> = verifyDeposit(depositId = depositId, newStatus = status, notes = notes)

    override suspend fun getAllDepositsForAdmin(): Result<List<AdminDepositItem>> = safeResult {
        client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi admin tidak ditemukan. Silakan masuk kembali.")

        val deposits = client.postgrest["waste_deposits"]
            .select {
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<WasteDeposit>()

        if (deposits.isEmpty()) {
            return@safeResult emptyList()
        }

        val profilesMap = runCatching {
            client.postgrest["profiles"]
                .select()
                .decodeList<Profile>()
                .associateBy { it.id }
        }.getOrDefault(emptyMap())

        val categoryMap = getAllCategories().getOrThrow().associateBy { it.id }

        deposits.map { deposit ->
            val profile = profilesMap[deposit.userId]
            val nasabahName = profile?.fullName?.takeIf { it.isNotBlank() }
                ?: profile?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: DEFAULT_NASABAH_NAME

            AdminDepositItem(
                deposit = deposit,
                nasabahName = nasabahName,
                categoryName = categoryMap[deposit.categoryId]?.name ?: DEFAULT_CATEGORY_NAME,
                resolvedImageUrl = getWasteImageUrl(deposit.imageUrl),
            )
        }
    }

    override suspend fun getDepositDetailForAdmin(depositId: String): Result<AdminDepositItem> = safeResult {
        require(depositId.isNotBlank()) { "ID setoran tidak valid." }

        client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi admin tidak ditemukan. Silakan masuk kembali.")

        val deposit = client.postgrest["waste_deposits"]
            .select {
                filter {
                    eq("id", depositId)
                }
                limit(1)
            }
            .decodeSingleOrNull<WasteDeposit>()
            ?: throw NoSuchElementException("Data setoran tidak ditemukan.")

        val profile = runCatching {
            client.postgrest["profiles"]
                .select {
                    filter {
                        eq("id", deposit.userId)
                    }
                    limit(1)
                }
                .decodeSingleOrNull<Profile>()
        }.getOrNull()

        val category = client.postgrest["waste_categories"]
            .select {
                filter {
                    eq("id", deposit.categoryId)
                }
                limit(1)
            }
            .decodeSingleOrNull<WasteCategory>()

        val nasabahName = profile?.fullName?.takeIf { it.isNotBlank() }
            ?: profile?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: DEFAULT_NASABAH_NAME

        AdminDepositItem(
            deposit = deposit,
            nasabahName = nasabahName,
            categoryName = category?.name ?: DEFAULT_CATEGORY_NAME,
            resolvedImageUrl = getWasteImageUrl(deposit.imageUrl),
        )
    }

    override suspend fun verifyDeposit(
        depositId: String,
        newStatus: String,
        notes: String?,
    ): Result<Unit> = safeResult {
        require(depositId.isNotBlank()) { "ID setoran tidak valid." }
        require(
            newStatus == DepositStatus.APPROVED.value || newStatus == DepositStatus.REJECTED.value,
        ) { "Status verifikasi tidak valid." }

        client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi admin tidak ditemukan. Silakan masuk kembali.")

        val normalizedNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
        val payload = buildJsonObject {
            put("status", newStatus)
            if (normalizedNotes != null) {
                put("notes", normalizedNotes)
            } else {
                put("notes", JsonNull)
            }
        }

        // Trigger PostgreSQL `on_deposit_approved` di Supabase otomatis mencatat transaksi kredit saat status = approved.
        client.postgrest["waste_deposits"]
            .update(payload) {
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
        private const val DEFAULT_CATEGORY_NAME = "Setoran Sampah"
        private const val DEFAULT_NASABAH_NAME = "Nasabah"
    }
}
