package com.example.ecobank.feature.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.Transaction
import com.example.ecobank.data.model.TransactionType
import com.example.ecobank.data.repository.TransactionRepository
import com.example.ecobank.data.repository.TransactionRepositoryImpl
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.common.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class TransactionViewModel(
    private val transactionRepository: TransactionRepository = TransactionRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionUiState())
    val uiState: StateFlow<TransactionUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var hasLoadedOnce: Boolean = false

    init {
        loadTransactions(isPullToRefresh = false, isSilent = false)
    }

    fun onEvent(event: TransactionUiEvent) {
        when (event) {
            TransactionUiEvent.LoadTransactions -> loadTransactions(isPullToRefresh = false, isSilent = false)
            TransactionUiEvent.RefreshTransactions -> loadTransactions(isPullToRefresh = true, isSilent = false)
            TransactionUiEvent.SilentRefresh -> if (hasLoadedOnce) {
                loadTransactions(isPullToRefresh = false, isSilent = true)
            }
            TransactionUiEvent.ClearFeedback -> clearFeedback()
        }
    }

    private fun loadTransactions(
        isPullToRefresh: Boolean,
        isSilent: Boolean,
    ) {
        if (!isPullToRefresh && loadJob?.isActive == true) return

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { state ->
                when {
                    isPullToRefresh -> state.copy(isRefreshing = true, refreshErrorMessage = null)
                    !isSilent -> state.copy(transactionsState = UiState.Loading, refreshErrorMessage = null)
                    else -> state
                }
            }

            try {
                transactionRepository.getCurrentUserTransactions()
                    .onSuccess { transactions ->
                        hasLoadedOnce = true
                        val items = transactions
                            .filter { it.transactionType == TransactionType.DEPOSIT_CREDIT }
                            .map { it.toUiModel() }

                        _uiState.update { state ->
                            state.copy(
                                transactionsState = UiState.Success(items),
                                totalCreditAmount = items.sumOf { it.amountRupiah },
                                totalTransactionsCount = items.size,
                                isRefreshing = false,
                                refreshErrorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        handleFailure(
                            isPullToRefresh = isPullToRefresh,
                            isSilent = isSilent,
                            message = error.message ?: "Gagal memuat riwayat transaksi.",
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFailure(
                    isPullToRefresh = isPullToRefresh,
                    isSilent = isSilent,
                    message = e.message ?: "Gagal memuat riwayat transaksi.",
                )
            }
        }
    }

    private fun handleFailure(
        isPullToRefresh: Boolean,
        isSilent: Boolean,
        message: String,
    ) {
        _uiState.update { state ->
            when {
                isPullToRefresh && state.transactionsState is UiState.Success -> {
                    state.copy(
                        isRefreshing = false,
                        refreshErrorMessage = message,
                    )
                }
                isSilent && state.transactionsState is UiState.Success -> {
                    state.copy(isRefreshing = false)
                }
                else -> {
                    state.copy(
                        transactionsState = UiState.Error(message),
                        isRefreshing = false,
                    )
                }
            }
        }
    }

    private fun clearFeedback() {
        _uiState.update { it.copy(refreshErrorMessage = null) }
    }

    private fun Transaction.toUiModel(): TransactionItemUiModel {
        val roundedAmount = amount.roundToLong()
        return TransactionItemUiModel(
            id = id,
            depositId = depositId,
            sourceLabel = "Setoran Sampah",
            formattedDateTime = FormatUtils.formatSupabaseDateTime(createdAt),
            amountRupiah = roundedAmount,
            formattedAmount = "+${FormatUtils.formatRupiah(roundedAmount)}",
            badgeLabel = "Saldo Masuk",
            type = transactionType,
        )
    }
}
