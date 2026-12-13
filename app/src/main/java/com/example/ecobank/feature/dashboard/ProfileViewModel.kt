package com.example.ecobank.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.repository.AuthRepository
import com.example.ecobank.data.repository.AuthRepositoryImpl
import com.example.ecobank.data.repository.ProfileRepository
import com.example.ecobank.data.repository.ProfileRepositoryImpl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val profileRepository: ProfileRepository = ProfileRepositoryImpl(),
    private val authRepository: AuthRepository = AuthRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadProfile()
    }

    fun loadProfile() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val sessionEmail = authRepository.getCurrentUserEmail().orEmpty()
                profileRepository.getCurrentUserProfile()
                    .onSuccess { profile ->
                        val resolvedEmail = sessionEmail.ifBlank { profile.email }
                        _uiState.update {
                            it.copy(
                                fullNameInput = profile.fullName,
                                phoneInput = profile.phone.orEmpty(),
                                email = resolvedEmail,
                                role = profile.role,
                                isLoading = false,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                email = sessionEmail.ifBlank { it.email },
                                isLoading = false,
                                errorMessage = error.message ?: "Gagal memuat data profil.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat data profil.",
                    )
                }
            }
        }
    }

    fun onFullNameChanged(value: String) {
        _uiState.update {
            it.copy(
                fullNameInput = value,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun onPhoneChanged(value: String) {
        _uiState.update {
            it.copy(
                phoneInput = value,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun saveProfile() {
        val current = _uiState.value
        if (current.isSaving || current.isLoggingOut) return

        val trimmedName = current.fullNameInput.trim()
        if (trimmedName.isBlank()) {
            _uiState.update {
                it.copy(
                    errorMessage = "Nama lengkap tidak boleh kosong.",
                    successMessage = null,
                )
            }
            return
        }

        val trimmedPhone = current.phoneInput.trim().takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            try {
                profileRepository.updateProfile(fullName = trimmedName, phone = trimmedPhone)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                fullNameInput = trimmedName,
                                phoneInput = trimmedPhone.orEmpty(),
                                isSaving = false,
                                successMessage = "Perubahan profil berhasil disimpan.",
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = error.message ?: "Gagal menyimpan perubahan profil.",
                                successMessage = null,
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "Gagal menyimpan perubahan profil.",
                        successMessage = null,
                    )
                }
            }
        }
    }

    fun logout() {
        val current = _uiState.value
        if (current.isLoggingOut || current.isSaving) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoggingOut = true,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            try {
                authRepository.logout()
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isLoggingOut = false,
                                isLoggedOut = true,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isLoggingOut = false,
                                errorMessage = error.message ?: "Gagal keluar dari akun.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoggingOut = false,
                        errorMessage = e.message ?: "Gagal keluar dari akun.",
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                successMessage = null,
                errorMessage = null,
            )
        }
    }
}
