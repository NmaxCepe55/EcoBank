package com.example.ecobank.data.repository

import com.example.ecobank.data.model.WasteCategory

/**
 * Repository interface for Admin Waste Category CRUD operations.
 */
interface WasteCategoryRepository {
    suspend fun getAllCategories(): Result<List<WasteCategory>>

    suspend fun createCategory(
        name: String,
        pricePerKg: Double,
        isActive: Boolean,
    ): Result<WasteCategory>

    suspend fun updateCategory(
        id: String,
        name: String,
        pricePerKg: Double,
        isActive: Boolean,
    ): Result<WasteCategory>

    suspend fun deleteCategory(id: String): Result<Unit>
}
