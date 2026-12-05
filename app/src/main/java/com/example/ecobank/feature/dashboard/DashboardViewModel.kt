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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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
                val (profileResult, balanceResult, depositsResult) = coroutineScope {
                    val profileDeferred = async { profileRepository.getCurrentUserProfile() }
                    val balanceDeferred = async { transactionRepository.getCurrentUserBalance() }
                    val depositsDeferred = async { wasteRepository.getCurrentUserDepositsWithCategories() }

                    Triple(
                        profileDeferred.await(),
                        balanceDeferred.await(),
                        depositsDeferred.await(),
                    )
                }

                val firstError = profileResult.exceptionOrNull()
                    ?: balanceResult.exceptionOrNull()
                    ?: depositsResult.exceptionOrNull()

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
                val depositsWithCategory = depositsResult.getOrThrow()

                val resolvedName = profile.fullName
                    .takeIf { it.isNotBlank() }
                    ?: profile.email.substringBefore("@").takeIf { it.isNotBlank() }
                    ?: "Nasabah"

                val roleLabel = when (profile.userRole) {
                    UserRole.ADMIN -> "Admin"
                    UserRole.NASABAH -> "Nasabah"
                }

                // Total berat sampah hanya dihitung dari setoran berstatus approved.
                val approvedWeightKg = depositsWithCategory
                    .filter { it.deposit.depositStatus == DepositStatus.APPROVED }
                    .sumOf { it.deposit.weight }

                val recentDepositItems = depositsWithCategory
                    .take(MAX_RECENT_DEPOSITS)
                    .map { item ->
                        val deposit = item.deposit
                        RecentDepositUiModel(
                            id = deposit.id,
                            categoryName = item.categoryName,
                            formattedDate = formatSupabaseDate(deposit.createdAt),
                            weightKg = deposit.weight,
                            totalPrice = deposit.totalPrice.toLong(),
                            status = deposit.depositStatus,
                        )
                    }

                _uiState.update {
                    it.copy(
                        userName = resolvedName,
                        userRoleLabel = roleLabel,
                        totalBalance = balance.toLong(),
                        totalWeightKg = approvedWeightKg,
                        totalTransactionsCount = depositsWithCategory.size,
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

    private fun formatSupabaseDate(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return "-"

        val parsedDate = parseIsoTimestamp(rawDate.trim())
        if (parsedDate != null) {
            val calendar = Calendar.getInstance(TimeZone.getDefault()).apply {
                time = parsedDate
            }
            val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val month = INDONESIAN_MONTHS.getOrElse(calendar.get(Calendar.MONTH)) { "" }
            val year = calendar.get(Calendar.YEAR)
            return "$day $month $year"
        }

        // Fallback untuk format tanggal sederhana yyyy-MM-dd
        val datePrefix = rawDate.trim().take(10)
        val parts = datePrefix.split("-")
        if (parts.size == 3) {
            val year = parts[0]
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            val day = parts[2].padStart(2, '0')
            val month = INDONESIAN_MONTHS.getOrElse(monthIdx) { parts[1] }
            return "$day $month $year"
        }

        return rawDate
    }

    private fun parseIsoTimestamp(value: String): Date? {
        // Normalisasi pemisah spasi ke 'T', hapus fractional seconds, dan ubah offset ke format RFC 822 (+0000) agar kompatibel dengan API 24+.
        var normalized = value.replace(" ", "T")
        normalized = normalized.replace(Regex("\\.\\d+"), "")
        if (normalized.endsWith("Z", ignoreCase = true)) {
            normalized = normalized.dropLast(1) + "+0000"
        } else {
            normalized = normalized.replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
            normalized = normalized.replace(Regex("([+-]\\d{2})$"), "$100")
        }

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    if (!pattern.endsWith("Z")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                return sdf.parse(normalized)
            } catch (_: Exception) {
                // Coba pola berikutnya
            }
        }
        return null
    }

    companion object {
        private const val MAX_RECENT_DEPOSITS = 5
        private val INDONESIAN_MONTHS = listOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
        )
    }
}
