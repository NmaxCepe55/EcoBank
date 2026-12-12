package com.example.ecobank.feature.support

import com.example.ecobank.data.model.SupportTicketStatus
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.ui.common.UiState

enum class SupportTicketFilter(val label: String) {
    ALL("Semua"),
    OPEN("Open"),
    RESOLVED("Resolved"),
}

data class SupportTicketUiModel(
    val id: String,
    val subject: String,
    val description: String,
    val status: SupportTicketStatus,
    val formattedDate: String,
    val reporterName: String? = null,
)

data class SupportUiState(
    val userRole: UserRole = UserRole.NASABAH,
    val ticketsState: UiState<List<SupportTicketUiModel>> = UiState.Loading,
    val selectedFilter: SupportTicketFilter = SupportTicketFilter.ALL,
    val totalCount: Int = 0,
    val openCount: Int = 0,
    val resolvedCount: Int = 0,
    val isRefreshing: Boolean = false,
    val isSubmitting: Boolean = false,
    val isResolving: Boolean = false,
    val isCreateSheetVisible: Boolean = false,
    val subjectInput: String = "",
    val descriptionInput: String = "",
    val subjectError: String? = null,
    val descriptionError: String? = null,
    val ticketToResolve: SupportTicketUiModel? = null,
    val successMessage: String? = null,
    val errorMessage: String? = null,
) {
    val isAdmin: Boolean
        get() = userRole == UserRole.ADMIN
}
