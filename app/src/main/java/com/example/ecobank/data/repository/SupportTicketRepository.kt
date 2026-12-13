package com.example.ecobank.data.repository

import com.example.ecobank.data.model.SupportTicket

/**
 * Combined support ticket record for Admin view with reporter display name from profiles.
 */
data class AdminSupportTicketItem(
    val ticket: SupportTicket,
    val reporterName: String,
    val reporterEmail: String = "",
)

/**
 * Repository interface for Support Tickets (Laporan Kendala) CRUD operations.
 */
interface SupportTicketRepository {
    suspend fun getCurrentUserTickets(): Result<List<SupportTicket>>

    suspend fun getAllTicketsForAdmin(): Result<List<AdminSupportTicketItem>>

    suspend fun createTicket(
        subject: String,
        description: String,
    ): Result<SupportTicket>

    suspend fun resolveTicket(ticketId: String): Result<SupportTicket>
}
