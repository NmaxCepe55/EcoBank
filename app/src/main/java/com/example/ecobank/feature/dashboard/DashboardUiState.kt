package com.example.ecobank.feature.dashboard

import com.example.ecobank.data.model.DepositStatus

data class RecentDepositUiModel(
    val id: String,
    val categoryName: String,
    val formattedDate: String,
    val weightKg: Double,
    val totalPrice: Long,
    val status: DepositStatus,
)

data class DashboardUiState(
    val userName: String = "",
    val userRoleLabel: String = "Nasabah",
    val totalBalance: Long = 0L,
    val totalWeightKg: Double = 0.0,
    val totalTransactionsCount: Int = 0,
    val recentDeposits: List<RecentDepositUiModel> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)
