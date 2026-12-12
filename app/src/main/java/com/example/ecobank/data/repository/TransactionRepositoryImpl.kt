package com.example.ecobank.data.repository

import android.util.Log
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.model.Transaction
import com.example.ecobank.data.model.TransactionType
import com.example.ecobank.data.model.WasteDeposit
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException

class TransactionRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
) : TransactionRepository {

    override suspend fun getUserTransactions(userId: String): Result<List<Transaction>> = safeResult {
        require(userId.isNotBlank()) { "ID pengguna tidak valid." }

        client.postgrest["transactions"]
            .select {
                filter {
                    eq("user_id", userId)
                    eq("type", TransactionType.DEPOSIT_CREDIT.value)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<Transaction>()
    }

    override suspend fun getCurrentUserTransactions(): Result<List<Transaction>> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        client.postgrest["transactions"]
            .select {
                filter {
                    eq("user_id", currentUser.id)
                    eq("type", TransactionType.DEPOSIT_CREDIT.value)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<Transaction>()
    }

    override suspend fun getTransactionByDepositId(depositId: String): Result<Transaction?> = safeResult {
        require(depositId.isNotBlank()) { "ID setoran tidak valid." }

        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        client.postgrest["transactions"]
            .select {
                filter {
                    eq("deposit_id", depositId)
                    eq("user_id", currentUser.id)
                }
                limit(1)
            }
            .decodeSingleOrNull<Transaction>()
    }

    override suspend fun getUserBalance(): Result<Double> = getCurrentUserBalance()

    override suspend fun getCurrentUserBalance(): Result<Double> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val creditTransactions = try {
            client.postgrest["transactions"]
                .select {
                    filter {
                        eq("user_id", currentUser.id)
                        eq("type", TransactionType.DEPOSIT_CREDIT.value)
                    }
                }
                .decodeList<Transaction>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(BALANCE_LOG_TAG, "Gagal memuat transaksi saldo untuk user=${currentUser.id}", e)
            throw e
        }

        if (creditTransactions.isNotEmpty()) {
            return@safeResult creditTransactions.sumOf { it.amount }
        }

        // Fallback sinkronisasi jika tabel transactions masih kosong padahal ada setoran approved.
        val approvedDeposits = try {
            client.postgrest["waste_deposits"]
                .select {
                    filter {
                        eq("user_id", currentUser.id)
                        eq("status", DepositStatus.APPROVED.value)
                    }
                }
                .decodeList<WasteDeposit>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(BALANCE_LOG_TAG, "Gagal memuat fallback saldo dari waste_deposits untuk user=${currentUser.id}", e)
            throw e
        }

        approvedDeposits.sumOf { it.totalPrice }
    }

    override suspend fun getAllTransactions(): Result<List<Transaction>> = safeResult {
        client.postgrest["transactions"]
            .select()
            .decodeList<Transaction>()
    }

    override suspend fun createTransaction(transaction: Transaction): Result<Transaction> = safeResult {
        client.postgrest["transactions"]
            .insert(transaction) {
                select()
            }
            .decodeSingle<Transaction>()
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
            else -> "Gagal memuat data transaksi."
        }
    }

    companion object {
        private const val BALANCE_LOG_TAG = "EcoBankBalance"
    }
}
