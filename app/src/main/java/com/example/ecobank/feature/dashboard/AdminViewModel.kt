package com.example.ecobank.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.repository.AdminDepositItem
import com.example.ecobank.data.repository.WasteRepository
import com.example.ecobank.data.repository.WasteRepositoryImpl
import com.example.ecobank.ui.common.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class AdminViewModel(
    private val wasteRepository: WasteRepository = WasteRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private var loadDepositsJob: Job? = null
    private var loadDetailJob: Job? = null
    private var hasLoadedDepositsOnce: Boolean = false

    fun loadAdminDeposits(isRefresh: Boolean = false) {
        if (!isRefresh && loadDepositsJob?.isActive == true) return

        loadDepositsJob?.cancel()
        loadDepositsJob = viewModelScope.launch {
            val isInitialLoad = !hasLoadedDepositsOnce
            _uiState.update { state ->
                when {
                    isRefresh -> state.copy(isRefreshing = true, errorMessage = null)
                    isInitialLoad -> state.copy(isLoading = true, errorMessage = null)
                    // Silent ON_RESUME refresh: pertahankan daftar lama tanpa loading fullscreen.
                    else -> state
                }
            }

            try {
                wasteRepository.getAllDepositsForAdmin()
                    .onSuccess { items ->
                        hasLoadedDepositsOnce = true
                        val uiItems = items.map { it.toUiModel() }
                        val pendingItems = uiItems.filter { it.status == DepositStatus.PENDING }
                        val approvedCount = uiItems.count { it.status == DepositStatus.APPROVED }
                        val rejectedCount = uiItems.count { it.status == DepositStatus.REJECTED }
                        val pendingWeightKg = pendingItems.sumOf { it.weightKg }

                        _uiState.update { state ->
                            state.copy(
                                allDeposits = uiItems,
                                filteredDeposits = applyFilter(uiItems, state.selectedFilter),
                                pendingCount = pendingItems.size,
                                approvedCount = approvedCount,
                                rejectedCount = rejectedCount,
                                totalPendingWeightKg = pendingWeightKg,
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = if (hasLoadedDepositsOnce) {
                                    state.errorMessage
                                } else {
                                    error.message ?: "Gagal memuat daftar setoran."
                                },
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = if (hasLoadedDepositsOnce) {
                            state.errorMessage
                        } else {
                            e.message ?: "Gagal memuat daftar setoran."
                        },
                    )
                }
            }
        }
    }

    fun onFilterSelected(filter: DepositFilter) {
        _uiState.update { state ->
            state.copy(
                selectedFilter = filter,
                filteredDeposits = applyFilter(state.allDeposits, filter),
            )
        }
    }

    fun loadDepositDetail(depositId: String) {
        if (depositId.isBlank()) {
            _uiState.update {
                it.copy(
                    isLoadingDetail = false,
                    selectedDeposit = null,
                    errorMessage = "ID setoran tidak ditemukan.",
                )
            }
            return
        }

        loadDetailJob?.cancel()
        loadDetailJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingDetail = true,
                    selectedDeposit = null,
                    verificationNotesInput = "",
                    errorMessage = null,
                    actionSuccessMessage = null,
                )
            }
            try {
                wasteRepository.getDepositDetailForAdmin(depositId)
                    .onSuccess { detail ->
                        val uiModel = detail.toUiModel()
                        _uiState.update {
                            it.copy(
                                selectedDeposit = uiModel,
                                verificationNotesInput = uiModel.notes.orEmpty(),
                                isLoadingDetail = false,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isLoadingDetail = false,
                                errorMessage = error.message ?: "Gagal memuat detail setoran.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingDetail = false,
                        errorMessage = e.message ?: "Gagal memuat detail setoran.",
                    )
                }
            }
        }
    }

    fun onNotesChanged(notes: String) {
        _uiState.update {
            it.copy(
                verificationNotesInput = notes,
                errorMessage = null,
            )
        }
    }

    fun appendQuickNote(tag: String) {
        val cleanTag = tag.trim()
        if (cleanTag.isEmpty()) return

        _uiState.update { state ->
            val current = state.verificationNotesInput.trim()
            val updated = when {
                current.isEmpty() -> cleanTag
                current.contains(cleanTag, ignoreCase = true) -> current
                else -> "$current, $cleanTag"
            }
            state.copy(
                verificationNotesInput = updated,
                errorMessage = null,
            )
        }
    }

    fun approveDeposit(depositId: String) {
        val current = _uiState.value
        if (current.isSubmittingAction) return

        val notes = current.verificationNotesInput.trim().ifBlank { null }
        submitVerification(
            depositId = depositId,
            newStatus = DepositStatus.APPROVED,
            notes = notes,
            successMessage = "Setoran berhasil disetujui.",
        )
    }

    fun rejectDeposit(depositId: String) {
        val current = _uiState.value
        if (current.isSubmittingAction) return

        val trimmedNotes = current.verificationNotesInput.trim()
        if (trimmedNotes.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Catatan alasan penolakan wajib diisi.")
            }
            return
        }

        submitVerification(
            depositId = depositId,
            newStatus = DepositStatus.REJECTED,
            notes = trimmedNotes,
            successMessage = "Setoran berhasil ditolak.",
        )
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                actionSuccessMessage = null,
            )
        }
    }

    private fun submitVerification(
        depositId: String,
        newStatus: DepositStatus,
        notes: String?,
        successMessage: String,
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingAction = true,
                    errorMessage = null,
                    actionSuccessMessage = null,
                )
            }
            try {
                wasteRepository.verifyDeposit(
                    depositId = depositId,
                    newStatus = newStatus.value,
                    notes = notes,
                )
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                selectedDeposit = state.selectedDeposit?.copy(
                                    status = newStatus,
                                    notes = notes,
                                ),
                                isSubmittingAction = false,
                                actionSuccessMessage = successMessage,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSubmittingAction = false,
                                errorMessage = error.message ?: "Gagal memperbarui status setoran.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        errorMessage = e.message ?: "Gagal memperbarui status setoran.",
                    )
                }
            }
        }
    }

    private fun applyFilter(
        deposits: List<AdminDepositUiModel>,
        filter: DepositFilter,
    ): List<AdminDepositUiModel> {
        return deposits.filter { it.status == filter.status }
    }

    private fun AdminDepositItem.toUiModel(): AdminDepositUiModel {
        val compactId = deposit.id.replace("-", "").take(6).uppercase()
        val shortId = if (compactId.isNotEmpty()) "#$compactId" else "#------"

        return AdminDepositUiModel(
            id = deposit.id,
            shortId = shortId,
            nasabahName = nasabahName,
            categoryName = categoryName,
            weightKg = deposit.weight,
            pricePerKg = deposit.pricePerKg.roundToLong(),
            totalPrice = deposit.totalPrice.roundToLong(),
            formattedDate = FormatUtils.formatSupabaseDate(deposit.createdAt),
            formattedDateTime = FormatUtils.formatSupabaseDateTime(deposit.createdAt),
            status = deposit.depositStatus,
            imageUrl = resolvedImageUrl,
            notes = deposit.notes,
        )
    }
}
