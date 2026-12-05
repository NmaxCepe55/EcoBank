package com.example.ecobank.feature.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.repository.DepositWithCategory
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

class TransactionViewModel(
    private val wasteRepository: WasteRepository = WasteRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionUiState())
    val uiState: StateFlow<TransactionUiState> = _uiState.asStateFlow()

    private var loadDepositsJob: Job? = null
    private var loadDetailJob: Job? = null

    fun loadUserDeposits() {
        loadDepositsJob?.cancel()
        loadDepositsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                wasteRepository.getUserDeposits(limit = null)
                    .onSuccess { deposits ->
                        val uiItems = deposits.map { it.toUiModel() }
                        _uiState.update { state ->
                            state.copy(
                                allDeposits = uiItems,
                                filteredDeposits = applyFilter(uiItems, state.selectedFilter),
                                isLoading = false,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = error.message ?: "Gagal memuat riwayat setoran.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat riwayat setoran.",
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
                    selectedDepositDetail = null,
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
                    selectedDepositDetail = null,
                    errorMessage = null,
                )
            }
            try {
                wasteRepository.getDepositDetail(depositId)
                    .onSuccess { detail ->
                        _uiState.update {
                            it.copy(
                                selectedDepositDetail = detail.toUiModel(),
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

    private fun applyFilter(
        deposits: List<DepositItemUiModel>,
        filter: DepositFilter,
    ): List<DepositItemUiModel> {
        return when (filter) {
            DepositFilter.ALL -> deposits
            DepositFilter.PENDING -> deposits.filter { it.status == DepositStatus.PENDING }
            DepositFilter.APPROVED -> deposits.filter { it.status == DepositStatus.APPROVED }
            DepositFilter.REJECTED -> deposits.filter { it.status == DepositStatus.REJECTED }
        }
    }

    private fun DepositWithCategory.toUiModel(): DepositItemUiModel {
        return DepositItemUiModel(
            id = deposit.id,
            categoryName = categoryName,
            formattedDate = FormatUtils.formatSupabaseDate(deposit.createdAt),
            formattedDateTime = FormatUtils.formatSupabaseDateTime(deposit.createdAt),
            weightKg = deposit.weight,
            pricePerKg = deposit.pricePerKg.roundToLong(),
            totalPrice = deposit.totalPrice.roundToLong(),
            status = deposit.depositStatus,
            imageUrl = wasteRepository.getWasteImageUrl(deposit.imageUrl),
            notes = deposit.notes,
        )
    }
}
