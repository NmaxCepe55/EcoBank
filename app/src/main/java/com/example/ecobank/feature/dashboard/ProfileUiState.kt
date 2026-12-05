package com.example.ecobank.feature.dashboard

import com.example.ecobank.data.model.UserRole

data class ProfileUiState(
    val fullNameInput: String = "",
    val phoneInput: String = "",
    val email: String = "",
    val role: String = UserRole.NASABAH.value,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isLoggingOut: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val isLoggedOut: Boolean = false,
) {
    val userRole: UserRole
        get() = UserRole.fromString(role)
}
