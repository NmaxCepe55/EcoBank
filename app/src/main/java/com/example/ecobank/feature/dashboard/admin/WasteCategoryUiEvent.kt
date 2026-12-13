package com.example.ecobank.feature.dashboard.admin

import com.example.ecobank.data.model.WasteCategory

sealed interface WasteCategoryUiEvent {
    data object LoadCategories : WasteCategoryUiEvent
    data object RefreshCategories : WasteCategoryUiEvent
    data object OpenCreateForm : WasteCategoryUiEvent
    data class OpenEditForm(val category: WasteCategory) : WasteCategoryUiEvent
    data object DismissForm : WasteCategoryUiEvent
    data class NameChanged(val value: String) : WasteCategoryUiEvent
    data class PriceChanged(val value: String) : WasteCategoryUiEvent
    data class ActiveToggled(val isActive: Boolean) : WasteCategoryUiEvent
    data object SubmitForm : WasteCategoryUiEvent
    data class RequestDelete(val category: WasteCategory) : WasteCategoryUiEvent
    data object DismissDeleteDialog : WasteCategoryUiEvent
    data object ConfirmDelete : WasteCategoryUiEvent
    data object ClearFeedback : WasteCategoryUiEvent
}
