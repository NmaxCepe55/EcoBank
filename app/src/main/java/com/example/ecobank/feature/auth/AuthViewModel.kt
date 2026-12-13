package com.example.ecobank.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.repository.AuthRepository
import com.example.ecobank.data.repository.AuthRepositoryImpl
import com.example.ecobank.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSession = true) }
            authRepository.getCurrentUserProfile()
                .onSuccess { profile ->
                    if (profile != null) {
                        _uiState.update {
                            it.copy(
                                isCheckingSession = false,
                                currentUserProfile = profile,
                                userRole = profile.userRole,
                                authState = UiState.Success(profile),
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCheckingSession = false,
                                currentUserProfile = null,
                                userRole = null,
                                authState = UiState.Idle,
                            )
                        }
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isCheckingSession = false,
                            currentUserProfile = null,
                            userRole = null,
                            authState = UiState.Idle,
                        )
                    }
                }
        }
    }

    fun onFullNameChanged(fullName: String) {
        _uiState.update {
            it.copy(
                fullName = fullName,
                fullNameError = null,
                errorMessage = null,
            )
        }
    }

    fun onEmailChanged(email: String) {
        _uiState.update {
            it.copy(
                email = email,
                emailError = null,
                errorMessage = null,
            )
        }
    }

    fun onPhoneChanged(phone: String) {
        _uiState.update {
            it.copy(
                phone = phone,
                phoneError = null,
                errorMessage = null,
            )
        }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update {
            it.copy(
                password = password,
                passwordError = null,
                errorMessage = null,
            )
        }
    }

    fun onConfirmPasswordChanged(confirmPassword: String) {
        _uiState.update {
            it.copy(
                confirmPassword = confirmPassword,
                confirmPasswordError = null,
                errorMessage = null,
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun clearErrorMessages() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                successMessage = null,
                fullNameError = null,
                emailError = null,
                phoneError = null,
                passwordError = null,
                confirmPasswordError = null,
            )
        }
    }

    fun login() {
        val state = _uiState.value
        val email = state.email.trim()
        val password = state.password

        var isValid = true
        var emailErr: String? = null
        var passwordErr: String? = null

        if (email.isBlank()) {
            emailErr = "Email tidak boleh kosong"
            isValid = false
        } else if (!isValidEmail(email)) {
            emailErr = "Format email tidak valid"
            isValid = false
        }

        if (password.isBlank()) {
            passwordErr = "Kata sandi tidak boleh kosong"
            isValid = false
        } else if (password.length < 6) {
            passwordErr = "Kata sandi minimal 6 karakter"
            isValid = false
        }

        if (!isValid) {
            _uiState.update {
                it.copy(
                    emailError = emailErr,
                    passwordError = passwordErr,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    authState = UiState.Loading,
                )
            }
            authRepository.login(email, password)
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUserProfile = profile,
                            userRole = profile.userRole,
                            authState = UiState.Success(profile),
                        )
                    }
                }
                .onFailure { error ->
                    val errorMsg = error.message ?: "Login gagal. Silakan coba lagi."
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = errorMsg,
                            authState = UiState.Error(errorMsg),
                        )
                    }
                }
        }
    }

    fun register() {
        val state = _uiState.value
        val fullName = state.fullName.trim()
        val email = state.email.trim()
        val phone = state.phone.trim()
        val password = state.password
        val confirmPassword = state.confirmPassword

        var isValid = true
        var fullNameErr: String? = null
        var emailErr: String? = null
        var phoneErr: String? = null
        var passwordErr: String? = null
        var confirmPasswordErr: String? = null

        if (fullName.isBlank()) {
            fullNameErr = "Nama lengkap wajib diisi"
            isValid = false
        }

        if (email.isBlank()) {
            emailErr = "Email tidak boleh kosong"
            isValid = false
        } else if (!isValidEmail(email)) {
            emailErr = "Format email tidak valid"
            isValid = false
        }

        if (phone.isNotBlank() && !isValidPhone(phone)) {
            phoneErr = "Format nomor telepon tidak valid"
            isValid = false
        }

        if (password.isBlank()) {
            passwordErr = "Kata sandi tidak boleh kosong"
            isValid = false
        } else if (password.length < 6) {
            passwordErr = "Kata sandi minimal 6 karakter"
            isValid = false
        }

        if (confirmPassword != password) {
            confirmPasswordErr = "Konfirmasi kata sandi tidak cocok"
            isValid = false
        }

        if (!isValid) {
            _uiState.update {
                it.copy(
                    fullNameError = fullNameErr,
                    emailError = emailErr,
                    phoneError = phoneErr,
                    passwordError = passwordErr,
                    confirmPasswordError = confirmPasswordErr,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    successMessage = null,
                    authState = UiState.Loading,
                )
            }
            authRepository.register(fullName, email, phone.ifBlank { null }, password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = "Pendaftaran berhasil! Silakan login.",
                            authState = UiState.Idle,
                        )
                    }
                }
                .onFailure { error ->
                    val errorMsg = error.message ?: "Pendaftaran gagal. Silakan coba lagi."
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = errorMsg,
                            authState = UiState.Error(errorMsg),
                        )
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.logout()
            clearSessionState()
        }
    }

    fun clearSessionState() {
        _uiState.update {
            AuthUiState(
                isCheckingSession = false,
                currentUserProfile = null,
                userRole = null,
                authState = UiState.Idle,
            )
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val emailPattern = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$".toRegex()
        return emailPattern.matches(email)
    }

    private fun isValidPhone(phone: String): Boolean {
        val phonePattern = "^[+]?[0-9\\s-]{8,16}$".toRegex()
        return phonePattern.matches(phone)
    }
}
