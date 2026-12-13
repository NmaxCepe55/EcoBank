package com.example.ecobank.feature.support

sealed interface SupportUiEvent {
    data object LoadTickets : SupportUiEvent
    data object RefreshTickets : SupportUiEvent
    data class FilterSelected(val filter: SupportTicketFilter) : SupportUiEvent
    data object OpenCreateSheet : SupportUiEvent
    data object DismissCreateSheet : SupportUiEvent
    data class SubjectChanged(val value: String) : SupportUiEvent
    data class DescriptionChanged(val value: String) : SupportUiEvent
    data object SubmitTicket : SupportUiEvent
    data class RequestResolveTicket(val ticket: SupportTicketUiModel) : SupportUiEvent
    data object DismissResolveDialog : SupportUiEvent
    data object ConfirmResolveTicket : SupportUiEvent
    data object ClearFeedback : SupportUiEvent
}
