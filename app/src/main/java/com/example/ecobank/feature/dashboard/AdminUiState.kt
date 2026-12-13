package com.example.ecobank.feature.dashboard

import com.example.ecobank.data.model.DepositStatus

enum class DepositFilter(val label: String, val status: DepositStatus) {
    PENDING("Pending", DepositStatus.PENDING),
    APPROVED("Approved", DepositStatus.APPROVED),
    REJECTED("Rejected", DepositStatus.REJECTED),
}

data class AdminDepositUiModel(
    val id: String,
    val shortId: String,
    val nasabahName: String,
    val categoryName: String,
    val weightKg: Double,
    val pricePerKg: Long,
    val totalPrice: Long,
    val formattedDate: String,
    val formattedDateTime: String = formattedDate,
    val status: DepositStatus,
    val imageUrl: String,
    val notes: String?,
)

data class AdminUiState(
    val allDeposits: List<AdminDepositUiModel> = emptyList(),
    val filteredDeposits: List<AdminDepositUiModel> = emptyList(),
    val selectedFilter: DepositFilter = DepositFilter.PENDING,
    val pendingCount: Int = 0,
    val approvedCount: Int = 0,
    val rejectedCount: Int = 0,
    val totalPendingWeightKg: Double = 0.0,
    val selectedDeposit: AdminDepositUiModel? = null,
    val verificationNotesInput: String = "",
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingDetail: Boolean = false,
    val isSubmittingAction: Boolean = false,
    val errorMessage: String? = null,
    val actionSuccessMessage: String? = null,
)
