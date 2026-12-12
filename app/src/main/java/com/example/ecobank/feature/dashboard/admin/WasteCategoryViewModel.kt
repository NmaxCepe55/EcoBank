package com.example.ecobank.feature.dashboard.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.data.repository.WasteCategoryRepository
import com.example.ecobank.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WasteCategoryViewModel(
    private val wasteCategoryRepository: WasteCategoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WasteCategoryUiState())
    val uiState: StateFlow<WasteCategoryUiState> = _uiState.asStateFlow()

    init {
        loadCategories(isRefresh = false)
    }

    fun onEvent(event: WasteCategoryUiEvent) {
        when (event) {
            WasteCategoryUiEvent.LoadCategories -> loadCategories(isRefresh = false)
            WasteCategoryUiEvent.RefreshCategories -> loadCategories(isRefresh = true)
            WasteCategoryUiEvent.OpenCreateForm -> openCreateForm()
            is WasteCategoryUiEvent.OpenEditForm -> openEditForm(event.category)
            WasteCategoryUiEvent.DismissForm -> dismissForm()
            is WasteCategoryUiEvent.NameChanged -> onNameChanged(event.value)
            is WasteCategoryUiEvent.PriceChanged -> onPriceChanged(event.value)
            is WasteCategoryUiEvent.ActiveToggled -> onActiveToggled(event.isActive)
            WasteCategoryUiEvent.SubmitForm -> submitForm()
            is WasteCategoryUiEvent.RequestDelete -> requestDelete(event.category)
            WasteCategoryUiEvent.DismissDeleteDialog -> dismissDeleteDialog()
            WasteCategoryUiEvent.ConfirmDelete -> confirmDelete()
            WasteCategoryUiEvent.ClearFeedback -> clearFeedback()
        }
    }

    private fun loadCategories(isRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update { state ->
                if (isRefresh) {
                    state.copy(isRefreshing = true)
                } else {
                    state.copy(categoriesState = UiState.Loading)
                }
            }

            wasteCategoryRepository.getAllCategories()
                .onSuccess { categories ->
                    _uiState.update {
                        it.copy(
                            categoriesState = UiState.Success(categories),
                            isRefreshing = false,
                        )
                    }
                }
                .onFailure { error ->
                    val message = error.message ?: "Gagal memuat daftar kategori sampah."
                    _uiState.update { state ->
                        if (isRefresh && state.categoriesState is UiState.Success) {
                            state.copy(
                                isRefreshing = false,
                                errorMessage = message,
                            )
                        } else {
                            state.copy(
                                categoriesState = UiState.Error(message),
                                isRefreshing = false,
                            )
                        }
                    }
                }
        }
    }

    private fun openCreateForm() {
        if (_uiState.value.isMutating) return
        _uiState.update {
            it.copy(
                isFormVisible = true,
                editingCategory = null,
                nameInput = "",
                priceInput = "",
                isActiveInput = true,
                nameError = null,
                priceError = null,
            )
        }
    }

    private fun openEditForm(category: WasteCategory) {
        if (_uiState.value.isMutating) return
        val formattedPrice = if (category.pricePerKg % 1.0 == 0.0) {
            category.pricePerKg.toLong().toString()
        } else {
            category.pricePerKg.toString()
        }
        _uiState.update {
            it.copy(
                isFormVisible = true,
                editingCategory = category,
                nameInput = category.name,
                priceInput = formattedPrice,
                isActiveInput = category.isActive,
                nameError = null,
                priceError = null,
            )
        }
    }

    private fun dismissForm() {
        if (_uiState.value.isMutating) return
        _uiState.update {
            it.copy(
                isFormVisible = false,
                editingCategory = null,
                nameError = null,
                priceError = null,
            )
        }
    }

    private fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                nameInput = value,
                nameError = null,
            )
        }
    }

    private fun onPriceChanged(value: String) {
        val sanitized = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
        _uiState.update {
            it.copy(
                priceInput = sanitized,
                priceError = null,
            )
        }
    }

    private fun onActiveToggled(isActive: Boolean) {
        _uiState.update { it.copy(isActiveInput = isActive) }
    }

    private fun submitForm() {
        val currentState = _uiState.value
        if (currentState.isMutating) return

        val trimmedName = currentState.nameInput.trim()
        val parsedPrice = currentState.priceInput.trim().replace(',', '.').toDoubleOrNull()

        val nameError = if (trimmedName.isEmpty()) "Nama kategori wajib diisi." else null
        val priceError = when {
            currentState.priceInput.isBlank() -> "Harga per kg wajib diisi."
            parsedPrice == null -> "Format harga tidak valid."
            parsedPrice <= 0.0 -> "Harga per kg harus lebih dari 0."
            else -> null
        }

        if (nameError != null || priceError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    priceError = priceError,
                )
            }
            return
        }

        val validPrice = parsedPrice ?: return
        val editing = currentState.editingCategory

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, successMessage = null) }

            val result = if (editing == null) {
                wasteCategoryRepository.createCategory(
                    name = trimmedName,
                    pricePerKg = validPrice,
                    isActive = currentState.isActiveInput,
                )
            } else {
                wasteCategoryRepository.updateCategory(
                    id = editing.id,
                    name = trimmedName,
                    pricePerKg = validPrice,
                    isActive = currentState.isActiveInput,
                )
            }

            result
                .onSuccess {
                    val successText = if (editing == null) {
                        "Kategori \"$trimmedName\" berhasil ditambahkan."
                    } else {
                        "Kategori \"$trimmedName\" berhasil diperbarui."
                    }
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            isFormVisible = false,
                            editingCategory = null,
                            successMessage = successText,
                        )
                    }
                    loadCategories(isRefresh = true)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = error.message ?: "Gagal menyimpan kategori sampah.",
                        )
                    }
                }
        }
    }

    private fun requestDelete(category: WasteCategory) {
        if (_uiState.value.isMutating) return
        _uiState.update { it.copy(categoryToDelete = category) }
    }

    private fun dismissDeleteDialog() {
        if (_uiState.value.isMutating) return
        _uiState.update { it.copy(categoryToDelete = null) }
    }

    private fun confirmDelete() {
        val target = _uiState.value.categoryToDelete ?: return
        if (_uiState.value.isMutating) return

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null, successMessage = null) }

            wasteCategoryRepository.deleteCategory(target.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            categoryToDelete = null,
                            successMessage = "Kategori \"${target.name}\" berhasil dihapus.",
                        )
                    }
                    loadCategories(isRefresh = true)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            categoryToDelete = null,
                            errorMessage = error.message ?: "Gagal menghapus kategori sampah.",
                        )
                    }
                }
        }
    }

    private fun clearFeedback() {
        _uiState.update {
            it.copy(
                successMessage = null,
                errorMessage = null,
            )
        }
    }
}
