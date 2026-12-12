package com.example.ecobank.feature.transaction

import com.example.ecobank.data.model.TransactionType
import com.example.ecobank.ui.common.UiState

data class TransactionItemUiModel(
    val id: String,
    val depositId: String,
    val sourceLabel: String,
    val formattedDateTime: String,
    val amountRupiah: Long,
    val formattedAmount: String,
    val badgeLabel: String,
    val type: TransactionType,
)

data class TransactionUiState(
    val transactionsState: UiState<List<TransactionItemUiModel>> = UiState.Loading,
    val totalCreditAmount: Long = 0L,
    val totalTransactionsCount: Int = 0,
    val isRefreshing: Boolean = false,
    val refreshErrorMessage: String? = null,
)
