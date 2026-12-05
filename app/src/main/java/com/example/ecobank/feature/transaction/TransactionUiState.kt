package com.example.ecobank.feature.transaction

import com.example.ecobank.data.model.DepositStatus

enum class DepositFilter(val label: String) {
    ALL("Semua"),
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
}

data class DepositItemUiModel(
    val id: String,
    val categoryName: String,
    val formattedDate: String,
    val formattedDateTime: String = formattedDate,
    val weightKg: Double,
    val pricePerKg: Long,
    val totalPrice: Long,
    val status: DepositStatus,
    val imageUrl: String,
    val notes: String?,
)

data class TransactionUiState(
    val allDeposits: List<DepositItemUiModel> = emptyList(),
    val filteredDeposits: List<DepositItemUiModel> = emptyList(),
    val selectedFilter: DepositFilter = DepositFilter.ALL,
    val selectedDepositDetail: DepositItemUiModel? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingDetail: Boolean = false,
    val errorMessage: String? = null,
)
