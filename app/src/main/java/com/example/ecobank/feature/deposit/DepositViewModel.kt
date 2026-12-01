package com.example.ecobank.feature.deposit

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.data.model.WasteDeposit
import com.example.ecobank.data.repository.AuthRepository
import com.example.ecobank.data.repository.AuthRepositoryImpl
import com.example.ecobank.data.repository.WasteRepository
import com.example.ecobank.data.repository.WasteRepositoryImpl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.roundToLong

class DepositViewModel(
    application: Application,
    private val wasteRepository: WasteRepository = WasteRepositoryImpl(),
    private val authRepository: AuthRepository = AuthRepositoryImpl(),
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(DepositUiState())
    val uiState: StateFlow<DepositUiState> = _uiState.asStateFlow()

    init {
        loadActiveCategories()
    }

    fun loadActiveCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true, errorMessage = null) }
            wasteRepository.getActiveWasteCategories()
                .onSuccess { categories ->
                    _uiState.update { state ->
                        val updatedSelected = state.selectedCategory?.let { current ->
                            categories.find { it.id == current.id }
                        }
                        state.copy(
                            categories = categories,
                            selectedCategory = updatedSelected,
                            estimatedTotal = calculateEstimatedTotal(updatedSelected, state.weightInput),
                            isLoadingCategories = false,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            errorMessage = error.message ?: "Gagal memuat kategori sampah.",
                        )
                    }
                }
        }
    }

    fun onCategorySelected(category: WasteCategory) {
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                estimatedTotal = calculateEstimatedTotal(category, state.weightInput),
                errorMessage = null,
            )
        }
    }

    fun onWeightInputChanged(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _uiState.update { state ->
            state.copy(
                weightInput = sanitized,
                estimatedTotal = calculateEstimatedTotal(state.selectedCategory, sanitized),
                errorMessage = null,
            )
        }
    }

    fun onImageSelected(uri: Uri?) {
        _uiState.update { it.copy(imageUri = uri, errorMessage = null) }
    }

    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeSuccess() {
        _uiState.update { it.copy(isSuccess = false) }
    }

    fun submitDeposit() {
        val currentState = _uiState.value
        if (currentState.isSubmitting) return

        val category = currentState.selectedCategory
        if (category == null) {
            _uiState.update { it.copy(errorMessage = "Kategori sampah wajib dipilih.") }
            return
        }

        val weight = currentState.weightInput.replace(',', '.').toDoubleOrNull()
        if (weight == null || weight <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Masukkan berat sampah yang valid (lebih dari 0 kg).") }
            return
        }

        val imageUri = currentState.imageUri
        if (imageUri == null) {
            _uiState.update { it.copy(errorMessage = "Foto bukti sampah wajib dipilih.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            try {
                val userProfile = authRepository.getCurrentUserProfile().getOrNull()
                val userId = userProfile?.id?.takeIf { it.isNotBlank() }
                if (userId == null) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = "Sesi pengguna tidak ditemukan. Silakan masuk kembali.",
                        )
                    }
                    return@launch
                }

                val imageBytes = compressImageToJpeg(imageUri)
                if (imageBytes == null || imageBytes.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = "Gagal memproses foto bukti. Silakan pilih foto lain.",
                        )
                    }
                    return@launch
                }

                val depositId = UUID.randomUUID().toString()
                val uploadResult = wasteRepository.uploadWasteImage(
                    userId = userId,
                    depositId = depositId,
                    imageBytes = imageBytes,
                )

                val uploadedImageUrl = uploadResult.getOrElse { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.message ?: "Gagal mengunggah foto bukti sampah.",
                        )
                    }
                    return@launch
                }

                val pricePerKg = category.pricePerKg
                val totalPrice = weight * pricePerKg
                val deposit = WasteDeposit(
                    id = depositId,
                    userId = userId,
                    categoryId = category.id,
                    weight = weight,
                    pricePerKg = pricePerKg,
                    totalPrice = totalPrice,
                    imageUrl = uploadedImageUrl,
                    status = DepositStatus.PENDING.value,
                    notes = currentState.notes.trim().takeIf { it.isNotEmpty() },
                )

                wasteRepository.createWasteDeposit(deposit)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                isSuccess = true,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                errorMessage = error.message ?: "Gagal menyimpan data setoran sampah.",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Terjadi kesalahan saat mengirim setoran.",
                    )
                }
            }
        }
    }

    private fun sanitizeDecimalInput(input: String): String {
        val normalized = input.replace(',', '.')
        val result = StringBuilder()
        var hasDecimalPoint = false

        for (ch in normalized) {
            when {
                ch.isDigit() -> result.append(ch)
                ch == '.' && !hasDecimalPoint -> {
                    if (result.isEmpty()) result.append('0')
                    result.append('.')
                    hasDecimalPoint = true
                }
            }
        }
        return result.toString()
    }

    private fun calculateEstimatedTotal(category: WasteCategory?, weightInput: String): Long {
        if (category == null) return 0L
        val weight = weightInput.replace(',', '.').toDoubleOrNull() ?: return 0L
        if (weight <= 0.0) return 0L
        return (weight * category.pricePerKg).roundToLong()
    }

    private suspend fun compressImageToJpeg(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return@withContext null
        }

        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxDimension = MAX_IMAGE_DIMENSION_PX,
        )

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }

        val decodedBitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext null

        val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
            runCatching {
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
        } ?: 0f

        val finalBitmap = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(
                decodedBitmap,
                0,
                0,
                decodedBitmap.width,
                decodedBitmap.height,
                matrix,
                true,
            ).also { rotated ->
                if (rotated !== decodedBitmap) {
                    decodedBitmap.recycle()
                }
            }
        } else {
            decodedBitmap
        }

        try {
            ByteArrayOutputStream().use { output ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_COMPRESSION_QUALITY, output)
                output.toByteArray()
            }
        } finally {
            finalBitmap.recycle()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        var currentWidth = width
        var currentHeight = height
        while (currentWidth > maxDimension || currentHeight > maxDimension) {
            currentWidth /= 2
            currentHeight /= 2
            sampleSize *= 2
        }
        return sampleSize
    }

    companion object {
        private const val MAX_IMAGE_DIMENSION_PX = 1600
        private const val JPEG_COMPRESSION_QUALITY = 80
    }
}
