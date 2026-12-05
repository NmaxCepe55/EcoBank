package com.example.ecobank.data.repository

import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.data.model.WasteDeposit

/**
 * Combined deposit record with its resolved category display name.
 */
data class DepositWithCategory(
    val deposit: WasteDeposit,
    val categoryName: String,
)

typealias WasteDepositWithCategory = DepositWithCategory

/**
 * Repository interface for Waste Categories & Waste Deposits operations.
 */
interface WasteRepository {
    suspend fun getActiveCategories(): Result<List<WasteCategory>>
    suspend fun getActiveWasteCategories(): Result<List<WasteCategory>>
    suspend fun getAllCategories(): Result<List<WasteCategory>>
    suspend fun uploadWasteImage(userId: String, depositId: String, imageBytes: ByteArray): Result<String>
    suspend fun createWasteDeposit(deposit: WasteDeposit): Result<Unit>
    suspend fun createDeposit(deposit: WasteDeposit): Result<WasteDeposit>
    suspend fun getUserDeposits(userId: String): Result<List<WasteDeposit>>
    suspend fun getUserDeposits(limit: Int? = null): Result<List<DepositWithCategory>>
    suspend fun getDepositDetail(depositId: String): Result<DepositWithCategory>
    fun getWasteImageUrl(imagePathOrUrl: String): String
    suspend fun getCurrentUserDeposits(): Result<List<WasteDeposit>>
    suspend fun getCurrentUserDepositsWithCategories(): Result<List<WasteDepositWithCategory>>
    suspend fun getAllDeposits(): Result<List<WasteDeposit>>
    suspend fun updateDepositStatus(depositId: String, status: String, notes: String?): Result<Unit>
}
