package com.example.ecobank.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.data.repository.ProfileRepository
import com.example.ecobank.data.repository.ProfileRepositoryImpl
import com.example.ecobank.data.repository.TransactionRepository
import com.example.ecobank.data.repository.TransactionRepositoryImpl
import com.example.ecobank.data.repository.WasteRepository
import com.example.ecobank.data.repository.WasteRepositoryImpl
import com.example.ecobank.ui.common.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class DashboardViewModel(
    private val profileRepository: ProfileRepository = ProfileRepositoryImpl(),
    private val wasteRepository: WasteRepository = WasteRepositoryImpl(),
    private val transactionRepository: TransactionRepository = TransactionRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        refreshDashboard()
    }

    fun refreshDashboard() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                val (profileResult, balanceResult, recentDepositsResult, allDepositsResult) = coroutineScope {
                    val profileDeferred = async { profileRepository.getCurrentUserProfile() }
                    val balanceDeferred = async { transactionRepository.getCurrentUserBalance() }
                    val recentDepositsDeferred = async {
                        wasteRepository.getUserDeposits(limit = MAX_RECENT_DEPOSITS)
                    }
                    val allDepositsDeferred = async { wasteRepository.getCurrentUserDeposits() }

                    Quadruple(
                        profileDeferred.await(),
                        balanceDeferred.await(),
                        recentDepositsDeferred.await(),
                        allDepositsDeferred.await(),
                    )
                }

                val firstError = profileResult.exceptionOrNull()
                    ?: balanceResult.exceptionOrNull()
                    ?: recentDepositsResult.exceptionOrNull()
                    ?: allDepositsResult.exceptionOrNull()

                if (firstError != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = firstError.message ?: "Gagal memuat data dashboard.",
                        )
                    }
                    return@launch
                }

                val profile = profileResult.getOrThrow()
                val balance = balanceResult.getOrThrow()
                val recentDepositsWithCategory = recentDepositsResult.getOrThrow()
                val allDeposits = allDepositsResult.getOrThrow()

                val resolvedName = profile.fullName
                    .takeIf { it.isNotBlank() }
                    ?: profile.email.substringBefore("@").takeIf { it.isNotBlank() }
                    ?: "Nasabah"

                val roleLabel = when (profile.userRole) {
                    UserRole.ADMIN -> "Admin"
                    UserRole.NASABAH -> "Nasabah"
                }

                // Total berat sampah hanya dihitung dari seluruh setoran berstatus approved.
                val approvedWeightKg = allDeposits
                    .filter { it.depositStatus == DepositStatus.APPROVED }
                    .sumOf { it.weight }

                val recentDepositItems = recentDepositsWithCategory
                    .take(MAX_RECENT_DEPOSITS)
                    .map { item ->
                        val deposit = item.deposit
                        RecentDepositUiModel(
                            id = deposit.id,
                            categoryName = item.categoryName,
                            formattedDate = FormatUtils.formatSupabaseDate(deposit.createdAt),
                            weightKg = deposit.weight,
                            totalPrice = deposit.totalPrice.roundToLong(),
                            status = deposit.depositStatus,
                        )
                    }

                _uiState.update {
                    it.copy(
                        userName = resolvedName,
                        userRoleLabel = roleLabel,
                        totalBalance = balance.roundToLong(),
                        totalWeightKg = approvedWeightKg,
                        totalTransactionsCount = allDeposits.size,
                        recentDeposits = recentDepositItems,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Terjadi kesalahan saat memuat dashboard.",
                    )
                }
            }
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    companion object {
        private const val MAX_RECENT_DEPOSITS = 3
    }
}
