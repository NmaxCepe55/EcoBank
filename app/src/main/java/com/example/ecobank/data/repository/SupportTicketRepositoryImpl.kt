package com.example.ecobank.data.repository

import com.example.ecobank.data.model.Profile
import com.example.ecobank.data.model.SupportTicket
import com.example.ecobank.data.model.SupportTicketStatus
import com.example.ecobank.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupportTicketRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
) : SupportTicketRepository {

    override suspend fun getCurrentUserTickets(): Result<List<SupportTicket>> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        client.postgrest["support_tickets"]
            .select {
                filter {
                    eq("user_id", currentUser.id)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<SupportTicket>()
    }

    override suspend fun getAllTicketsForAdmin(): Result<List<AdminSupportTicketItem>> = safeResult {
        client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi admin tidak ditemukan. Silakan masuk kembali.")

        val tickets = client.postgrest["support_tickets"]
            .select {
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<SupportTicket>()

        if (tickets.isEmpty()) {
            return@safeResult emptyList()
        }

        val profilesMap = runCatching {
            client.postgrest["profiles"]
                .select()
                .decodeList<Profile>()
                .associateBy { it.id }
        }.getOrDefault(emptyMap())

        tickets.map { ticket ->
            val profile = profilesMap[ticket.userId]
            val reporterName = profile?.fullName?.takeIf { it.isNotBlank() }
                ?: profile?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: DEFAULT_REPORTER_NAME

            AdminSupportTicketItem(
                ticket = ticket,
                reporterName = reporterName,
                reporterEmail = profile?.email.orEmpty(),
            )
        }
    }

    override suspend fun createTicket(
        subject: String,
        description: String,
    ): Result<SupportTicket> = safeResult {
        val currentUser = client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi pengguna tidak ditemukan. Silakan masuk kembali.")

        val trimmedSubject = subject.trim()
        val trimmedDescription = description.trim()
        require(trimmedSubject.isNotEmpty()) { "Subjek laporan tidak boleh kosong." }
        require(trimmedDescription.isNotEmpty()) { "Deskripsi kendala tidak boleh kosong." }

        // Status tidak dikirim agar database otomatis mengisi default "open".
        val payload = buildJsonObject {
            put("user_id", currentUser.id)
            put("subject", trimmedSubject)
            put("description", trimmedDescription)
        }

        client.postgrest["support_tickets"]
            .insert(payload) {
                select()
            }
            .decodeSingle<SupportTicket>()
    }

    override suspend fun resolveTicket(ticketId: String): Result<SupportTicket> = safeResult {
        client.auth.currentUserOrNull()
            ?: throw IllegalStateException("Sesi admin tidak ditemukan. Silakan masuk kembali.")

        require(ticketId.isNotBlank()) { "ID tiket tidak valid." }

        val payload = buildJsonObject {
            put("status", SupportTicketStatus.RESOLVED.value)
        }

        client.postgrest["support_tickets"]
            .update(payload) {
                filter {
                    eq("id", ticketId)
                }
                select()
            }
            .decodeSingle<SupportTicket>()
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
            message.contains("row-level security", ignoreCase = true) ||
                message.contains("permission denied", ignoreCase = true) ||
                message.contains("42501", ignoreCase = true) ->
                "Anda tidak memiliki izin untuk melakukan aksi ini."

            message.contains("Unable to resolve host", ignoreCase = true) ||
                message.contains("ConnectException", ignoreCase = true) ||
                message.contains("SocketTimeoutException", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true) ->
                "Gagal terhubung ke server. Periksa koneksi internet Anda."

            message.isNotBlank() -> message
            else -> "Gagal memproses data laporan kendala."
        }
    }

    companion object {
        private const val DEFAULT_REPORTER_NAME = "Nasabah EcoBank"
    }
}
