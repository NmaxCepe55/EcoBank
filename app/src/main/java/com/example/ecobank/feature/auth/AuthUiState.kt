package com.example.ecobank.feature.auth

import com.example.ecobank.data.model.Profile
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.ui.common.UiState

data class AuthUiState(
    // Form Inputs
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",

    // Password Visibilities
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,

    // Validation Errors per field
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,

    // UI Feedback & States
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = true,
    val errorMessage: String? = null,
    val successMessage: String? = null,

    // Session & User Info
    val authState: UiState<Profile> = UiState.Idle,
    val currentUserProfile: Profile? = null,
    val userRole: UserRole? = null,
)
