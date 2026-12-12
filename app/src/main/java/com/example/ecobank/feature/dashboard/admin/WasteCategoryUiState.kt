package com.example.ecobank.feature.dashboard.admin

import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.ui.common.UiState

data class WasteCategoryUiState(
    val categoriesState: UiState<List<WasteCategory>> = UiState.Loading,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val isFormVisible: Boolean = false,
    val editingCategory: WasteCategory? = null,
    val nameInput: String = "",
    val priceInput: String = "",
    val isActiveInput: Boolean = true,
    val nameError: String? = null,
    val priceError: String? = null,
    val categoryToDelete: WasteCategory? = null,
    val successMessage: String? = null,
    val errorMessage: String? = null,
) {
    val isEditMode: Boolean
        get() = editingCategory != null
}
