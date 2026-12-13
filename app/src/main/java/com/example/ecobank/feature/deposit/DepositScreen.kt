package com.example.ecobank.feature.deposit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.ui.components.EcoTextField
import com.example.ecobank.ui.components.PrimaryButton
import com.example.ecobank.ui.theme.BackgroundSurface
import com.example.ecobank.ui.theme.CardSurface
import com.example.ecobank.ui.theme.ErrorContainer
import com.example.ecobank.ui.theme.OnErrorContainer
import com.example.ecobank.ui.theme.OnPrimaryWhite
import com.example.ecobank.ui.theme.OutlineBorder
import com.example.ecobank.ui.theme.PrimaryGreen
import com.example.ecobank.ui.theme.TextPrimary
import com.example.ecobank.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val SoftSlateContainer = Color(0xFFEEF2F6)

@Composable
fun DepositScreen(
    uiState: DepositUiState,
    onCategorySelected: (WasteCategory) -> Unit,
    onWeightChanged: (String) -> Unit,
    onImageSelected: (Uri?) -> Unit,
    onNotesChanged: (String) -> Unit,
    onRetryLoadCategories: () -> Unit,
    onSubmitClick: () -> Unit,
    onConsumeSuccess: () -> Unit,
    onNavigateBack: () -> Unit,
    onDepositSubmitted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            onImageSelected(uri)
        }
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            Toast.makeText(
                context,
                "Setoran sampah berhasil dikirim!",
                Toast.LENGTH_SHORT,
            ).show()
            onConsumeSuccess()
            onDepositSubmitted()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            DepositBottomBar(
                isSubmitting = uiState.isSubmitting,
                onSubmitClick = onSubmitClick,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DepositTopBar(onBackClick = onNavigateBack)

                if (!uiState.errorMessage.isNullOrBlank()) {
                    ErrorBanner(message = uiState.errorMessage)
                }

                WasteCategoryDropdown(
                    categories = uiState.categories,
                    selectedCategory = uiState.selectedCategory,
                    isLoading = uiState.isLoadingCategories,
                    enabled = !uiState.isSubmitting,
                    onCategorySelected = onCategorySelected,
                    onRetryClick = onRetryLoadCategories,
                )

                // Gunakan fontFeatureSettings = "tnum" pada input berat melalui tema lokal
                MaterialTheme(
                    colorScheme = MaterialTheme.colorScheme,
                    typography = MaterialTheme.typography.copy(
                        bodyMedium = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    ),
                ) {
                    EcoTextField(
                        value = uiState.weightInput,
                        onValueChange = onWeightChanged,
                        label = "Berat Sampah",
                        placeholder = "0.0",
                        enabled = !uiState.isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        trailingIcon = {
                            Text(
                                text = "KG",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(end = 12.dp),
                            )
                        },
                    )
                }

                EstimatedValueCard(
                    selectedCategory = uiState.selectedCategory,
                    estimatedTotal = uiState.estimatedTotal,
                )

                WastePhotoUploadSection(
                    imageUri = uiState.imageUri,
                    enabled = !uiState.isSubmitting,
                    onPickImageClick = { imagePickerLauncher.launch("image/*") },
                )

                NotesTextField(
                    value = uiState.notes,
                    onValueChange = onNotesChanged,
                    enabled = !uiState.isSubmitting,
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DepositTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali",
                tint = TextPrimary,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "Catat Setoran",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WasteCategoryDropdown(
    categories: List<WasteCategory>,
    selectedCategory: WasteCategory?,
    isLoading: Boolean,
    enabled: Boolean,
    onCategorySelected: (WasteCategory) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Kategori Sampah",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
            )

            if (!isLoading && categories.isEmpty()) {
                TextButton(
                    onClick = onRetryClick,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Muat Ulang",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryGreen,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        ExposedDropdownMenuBox(
            expanded = expanded && !isLoading && categories.isNotEmpty() && enabled,
            onExpandedChange = { shouldExpand ->
                if (!isLoading && categories.isNotEmpty() && enabled) {
                    expanded = shouldExpand
                }
            },
        ) {
            val displayValue = when {
                isLoading -> "Memuat kategori sampah..."
                selectedCategory != null -> "${selectedCategory.name} - ${formatRupiah(selectedCategory.pricePerKg.toLong())}/kg"
                else -> ""
            }

            OutlinedTextField(
                value = displayValue,
                onValueChange = {},
                readOnly = true,
                enabled = enabled && !isLoading,
                placeholder = {
                    Text(
                        text = if (categories.isEmpty()) "Belum ada kategori tersedia" else "Pilih kategori sampah",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                },
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = PrimaryGreen,
                        )
                    } else {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    disabledContainerColor = CardSurface,
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = OutlineBorder,
                    disabledBorderColor = OutlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    disabledTextColor = TextSecondary,
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .menuAnchor(
                        type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                        enabled = enabled && !isLoading && categories.isNotEmpty(),
                    )
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            )

            ExposedDropdownMenu(
                expanded = expanded && !isLoading && categories.isNotEmpty() && enabled,
                onDismissRequest = { expanded = false },
                containerColor = CardSurface,
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${category.name} - ${formatRupiah(category.pricePerKg.toLong())}/kg",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        onClick = {
                            onCategorySelected(category)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EstimatedValueCard(
    selectedCategory: WasteCategory?,
    estimatedTotal: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SoftSlateContainer,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium,
                        ),
                    ) {
                        append("Estimasi Pendapatan: ")
                    }
                    withStyle(
                        SpanStyle(
                            color = PrimaryGreen,
                            fontWeight = FontWeight.Bold,
                        ),
                    ) {
                        append(formatRupiah(estimatedTotal))
                    }
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
            )

            if (selectedCategory != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tarif ${selectedCategory.name}: ${formatRupiah(selectedCategory.pricePerKg.toLong())}/kg",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun WastePhotoUploadSection(
    imageUri: Uri?,
    enabled: Boolean,
    onPickImageClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, imageUri) {
        value = if (imageUri != null) {
            loadPreviewImageBitmap(context, imageUri)
        } else {
            null
        }
    }

    val borderColor = if (imageUri != null) PrimaryGreen else OutlineBorder

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Foto Bukti Sampah",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CardSurface)
                .drawBehind {
                    val strokeWidth = 1.5.dp.toPx()
                    val radius = 16.dp.toPx()
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f),
                        ),
                    )
                }
                .clickable(enabled = enabled, onClick = onPickImageClick),
            contentAlignment = Alignment.Center,
        ) {
            if (imageUri == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddAPhoto,
                        contentDescription = "Pilih Foto Bukti Sampah",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Pilih Foto Bukti Sampah",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!,
                        contentDescription = "Pratinjau Foto Bukti Sampah",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    CircularProgressIndicator(
                        color = PrimaryGreen,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Surface(
                    onClick = onPickImageClick,
                    enabled = enabled,
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = CircleShape,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = OnPrimaryWhite,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ganti Foto",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnPrimaryWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesTextField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Catatan (Opsional)",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = {
                Text(
                    text = "Contoh: Botol plastik sudah dipilah dan bersih",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            minLines = 3,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardSurface,
                unfocusedContainerColor = CardSurface,
                disabledContainerColor = CardSurface,
                focusedBorderColor = PrimaryGreen,
                unfocusedBorderColor = OutlineBorder,
                disabledBorderColor = OutlineBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp),
        )
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ErrorContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OnErrorContainer.copy(alpha = 0.2f)),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = OnErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = OnErrorContainer,
            )
        }
    }
}

@Composable
private fun DepositBottomBar(
    isSubmitting: Boolean,
    onSubmitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CardSurface,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                PrimaryButton(
                    text = "Kirim Setoran",
                    onClick = onSubmitClick,
                    isLoading = isSubmitting,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .heightIn(min = 48.dp),
                )
            }
        }
    }
}

private suspend fun loadPreviewImageBitmap(
    context: Context,
    uri: Uri,
): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        var sampleSize = 1
        var w = bounds.outWidth
        var h = bounds.outHeight
        while (w > 1024 || h > 1024) {
            w /= 2
            h /= 2
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: return@withContext null

        val rotation = resolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val oriented = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                .also { if (it !== bitmap) bitmap.recycle() }
        } else {
            bitmap
        }

        oriented.asImageBitmap()
    }.getOrNull()
}

private fun formatRupiah(amount: Long): String {
    val symbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
        groupingSeparator = '.'
    }
    val formatter = DecimalFormat("#,###", symbols)
    return "Rp ${formatter.format(amount)}"
}
