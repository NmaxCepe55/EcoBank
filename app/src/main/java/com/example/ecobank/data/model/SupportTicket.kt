package com.example.ecobank.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupportTicket(
    @SerialName("id")
    val id: String = "",
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("subject")
    val subject: String = "",
    @SerialName("description")
    val description: String = "",
    @SerialName("status")
    val status: String = SupportTicketStatus.OPEN.value,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val ticketStatus: SupportTicketStatus
        get() = SupportTicketStatus.fromString(status)
}
