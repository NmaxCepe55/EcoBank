package com.example.ecobank.feature.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.SupportTicketStatus
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.data.repository.ProfileRepository
import com.example.ecobank.data.repository.ProfileRepositoryImpl
import com.example.ecobank.data.repository.SupportTicketRepository
import com.example.ecobank.data.repository.SupportTicketRepositoryImpl
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.common.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SupportViewModel(
    private val supportTicketRepository: SupportTicketRepository = SupportTicketRepositoryImpl(),
    private val profileRepository: ProfileRepository = ProfileRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupportUiState())
    val uiState: StateFlow<SupportUiState> = _uiState.asStateFlow()

    private var cachedTickets: List<SupportTicketUiModel> = emptyList()
    private var loadJob: Job? = null
    private var hasLoadedOnce: Boolean = false

    init {
        loadTickets(isRefresh = false)
    }

    fun onEvent(event: SupportUiEvent) {
        when (event) {
            SupportUiEvent.LoadTickets -> loadTickets(isRefresh = false)
            SupportUiEvent.RefreshTickets -> loadTickets(isRefresh = true)
            is SupportUiEvent.FilterSelected -> onFilterSelected(event.filter)
            SupportUiEvent.OpenCreateSheet -> openCreateSheet()
            SupportUiEvent.DismissCreateSheet -> dismissCreateSheet()
            is SupportUiEvent.SubjectChanged -> onSubjectChanged(event.value)
            is SupportUiEvent.DescriptionChanged -> onDescriptionChanged(event.value)
            SupportUiEvent.SubmitTicket -> submitTicket()
            is SupportUiEvent.RequestResolveTicket -> requestResolveTicket(event.ticket)
            SupportUiEvent.DismissResolveDialog -> dismissResolveDialog()
            SupportUiEvent.ConfirmResolveTicket -> confirmResolveTicket()
            SupportUiEvent.ClearFeedback -> clearFeedback()
        }
    }

    private fun loadTickets(isRefresh: Boolean) {
        if (!isRefresh && loadJob?.isActive == true) return

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val isInitialLoad = !hasLoadedOnce
            _uiState.update { state ->
                when {
                    isRefresh -> state.copy(isRefreshing = true)
                    isInitialLoad -> state.copy(ticketsState = UiState.Loading)
                    else -> state
                }
            }

            try {
                val profileResult = profileRepository.getCurrentUserProfile()
                val profileError = profileResult.exceptionOrNull()
                if (profileError != null) {
                    handleLoadFailure(
                        isRefresh = isRefresh,
                        message = profileError.message ?: "Gagal memverifikasi akun pengguna.",
                    )
                    return@launch
                }

                val role = profileResult.getOrThrow().userRole
                val ticketsResult: Result<List<SupportTicketUiModel>> = if (role == UserRole.ADMIN) {
                    supportTicketRepository.getAllTicketsForAdmin().map { items ->
                        items.map { item ->
                            SupportTicketUiModel(
                                id = item.ticket.id,
                                subject = item.ticket.subject,
                                description = item.ticket.description,
                                status = item.ticket.ticketStatus,
                                formattedDate = FormatUtils.formatSupabaseDateTime(item.ticket.createdAt),
                                reporterName = item.reporterName,
                            )
                        }
                    }
                } else {
                    supportTicketRepository.getCurrentUserTickets().map { tickets ->
                        tickets.map { ticket ->
                            SupportTicketUiModel(
                                id = ticket.id,
                                subject = ticket.subject,
                                description = ticket.description,
                                status = ticket.ticketStatus,
                                formattedDate = FormatUtils.formatSupabaseDateTime(ticket.createdAt),
                                reporterName = null,
                            )
                        }
                    }
                }

                ticketsResult
                    .onSuccess { mappedTickets ->
                        hasLoadedOnce = true
                        cachedTickets = mappedTickets
                        val openCount = mappedTickets.count { it.status == SupportTicketStatus.OPEN }
                        val resolvedCount = mappedTickets.count { it.status == SupportTicketStatus.RESOLVED }

                        _uiState.update { state ->
                            val filtered = applyFilter(mappedTickets, state.selectedFilter)
                            state.copy(
                                userRole = role,
                                ticketsState = UiState.Success(filtered),
                                totalCount = mappedTickets.size,
                                openCount = openCount,
                                resolvedCount = resolvedCount,
                                isRefreshing = false,
                            )
                        }
                    }
                    .onFailure { error ->
                        handleLoadFailure(
                            isRefresh = isRefresh,
                            role = role,
                            message = error.message ?: "Gagal memuat daftar laporan kendala.",
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleLoadFailure(
                    isRefresh = isRefresh,
                    message = e.message ?: "Gagal memuat daftar laporan kendala.",
                )
            }
        }
    }

    private fun handleLoadFailure(
        isRefresh: Boolean,
        message: String,
        role: UserRole? = null,
    ) {
        _uiState.update { state ->
            val resolvedRole = role ?: state.userRole
            if (isRefresh && state.ticketsState is UiState.Success) {
                state.copy(
                    userRole = resolvedRole,
                    isRefreshing = false,
                    errorMessage = message,
                )
            } else {
                state.copy(
                    userRole = resolvedRole,
                    ticketsState = UiState.Error(message),
                    isRefreshing = false,
                )
            }
        }
    }

    private fun onFilterSelected(filter: SupportTicketFilter) {
        _uiState.update { state ->
            val updatedTicketsState = if (state.ticketsState is UiState.Success) {
                UiState.Success(applyFilter(cachedTickets, filter))
            } else {
                state.ticketsState
            }
            state.copy(
                selectedFilter = filter,
                ticketsState = updatedTicketsState,
            )
        }
    }

    private fun openCreateSheet() {
        val state = _uiState.value
        if (state.isAdmin || state.isSubmitting) return

        _uiState.update {
            it.copy(
                isCreateSheetVisible = true,
                subjectInput = "",
                descriptionInput = "",
                subjectError = null,
                descriptionError = null,
            )
        }
    }

    private fun dismissCreateSheet() {
        if (_uiState.value.isSubmitting) return
        _uiState.update {
            it.copy(
                isCreateSheetVisible = false,
                subjectError = null,
                descriptionError = null,
            )
        }
    }

    private fun onSubjectChanged(value: String) {
        _uiState.update {
            it.copy(
                subjectInput = value,
                subjectError = null,
            )
        }
    }

    private fun onDescriptionChanged(value: String) {
        _uiState.update {
            it.copy(
                descriptionInput = value,
                descriptionError = null,
            )
        }
    }

    private fun submitTicket() {
        val currentState = _uiState.value
        if (currentState.isAdmin || currentState.isSubmitting) return

        val trimmedSubject = currentState.subjectInput.trim()
        val trimmedDescription = currentState.descriptionInput.trim()

        val subjectError = if (trimmedSubject.isEmpty()) "Subjek laporan wajib diisi." else null
        val descriptionError = if (trimmedDescription.isEmpty()) "Deskripsi kendala wajib diisi." else null

        if (subjectError != null || descriptionError != null) {
            _uiState.update {
                it.copy(
                    subjectError = subjectError,
                    descriptionError = descriptionError,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    successMessage = null,
                )
            }

            supportTicketRepository.createTicket(
                subject = trimmedSubject,
                description = trimmedDescription,
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isCreateSheetVisible = false,
                            subjectInput = "",
                            descriptionInput = "",
                            subjectError = null,
                            descriptionError = null,
                            successMessage = "Laporan kendala berhasil dikirim.",
                        )
                    }
                    loadTickets(isRefresh = true)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.message ?: "Gagal mengirim laporan kendala.",
                        )
                    }
                }
        }
    }

    private fun requestResolveTicket(ticket: SupportTicketUiModel) {
        val state = _uiState.value
        if (!state.isAdmin || state.isResolving || ticket.status != SupportTicketStatus.OPEN) return

        _uiState.update { it.copy(ticketToResolve = ticket) }
    }

    private fun dismissResolveDialog() {
        if (_uiState.value.isResolving) return
        _uiState.update { it.copy(ticketToResolve = null) }
    }

    private fun confirmResolveTicket() {
        val state = _uiState.value
        val target = state.ticketToResolve ?: return
        if (!state.isAdmin || state.isResolving || target.status != SupportTicketStatus.OPEN) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolving = true,
                    errorMessage = null,
                    successMessage = null,
                )
            }

            supportTicketRepository.resolveTicket(target.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isResolving = false,
                            ticketToResolve = null,
                            successMessage = "Tiket \"${target.subject}\" berhasil ditandai selesai.",
                        )
                    }
                    loadTickets(isRefresh = true)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isResolving = false,
                            ticketToResolve = null,
                            errorMessage = error.message ?: "Gagal memperbarui status tiket.",
                        )
                    }
                }
        }
    }

    private fun clearFeedback() {
        _uiState.update {
            it.copy(
                successMessage = null,
                errorMessage = null,
            )
        }
    }

    private fun applyFilter(
        tickets: List<SupportTicketUiModel>,
        filter: SupportTicketFilter,
    ): List<SupportTicketUiModel> {
        return when (filter) {
            SupportTicketFilter.ALL -> tickets
            SupportTicketFilter.OPEN -> tickets.filter { it.status == SupportTicketStatus.OPEN }
            SupportTicketFilter.RESOLVED -> tickets.filter { it.status == SupportTicketStatus.RESOLVED }
        }
    }
}
