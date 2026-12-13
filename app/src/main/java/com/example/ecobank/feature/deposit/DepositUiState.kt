package com.example.ecobank.feature.deposit

import android.net.Uri
import com.example.ecobank.data.model.WasteCategory

data class DepositUiState(
    val categories: List<WasteCategory> = emptyList(),
    val selectedCategory: WasteCategory? = null,
    val weightInput: String = "",
    val estimatedTotal: Long = 0L,
    val imageUri: Uri? = null,
    val notes: String = "",
    val isLoadingCategories: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
)
