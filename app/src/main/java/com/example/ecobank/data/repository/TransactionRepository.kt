package com.example.ecobank.data.repository

import com.example.ecobank.data.model.Transaction

/**
 * Repository interface for Transactions operations.
 */
interface TransactionRepository {
    suspend fun getUserTransactions(userId: String): Result<List<Transaction>>
    suspend fun getCurrentUserTransactions(): Result<List<Transaction>>
    suspend fun getTransactionByDepositId(depositId: String): Result<Transaction?>
    suspend fun getUserBalance(): Result<Double>
    suspend fun getCurrentUserBalance(): Result<Double>
    suspend fun getAllTransactions(): Result<List<Transaction>>
    suspend fun createTransaction(transaction: Transaction): Result<Transaction>
}
