package com.example.ecobank.feature.dashboard

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.components.DepositStatusBadge
import com.example.ecobank.ui.components.LoadingIndicator
import com.example.ecobank.ui.components.PrimaryButton
import com.example.ecobank.ui.theme.BackgroundSurface
import com.example.ecobank.ui.theme.CardSurface
import com.example.ecobank.ui.theme.EcoBankTheme
import com.example.ecobank.ui.theme.ErrorRed
import com.example.ecobank.ui.theme.OnPrimaryWhite
import com.example.ecobank.ui.theme.OutlineBorder
import com.example.ecobank.ui.theme.PrimaryGreen
import com.example.ecobank.ui.theme.SoftSlateContainer
import com.example.ecobank.ui.theme.StatusApprovedContainer
import com.example.ecobank.ui.theme.StatusApprovedContent
import com.example.ecobank.ui.theme.StatusPendingContainer
import com.example.ecobank.ui.theme.StatusPendingContent
import com.example.ecobank.ui.theme.StatusRejectedContainer
import com.example.ecobank.ui.theme.StatusRejectedContent
import com.example.ecobank.ui.theme.TextPrimary
import com.example.ecobank.ui.theme.TextSecondary

private val QUICK_VERIFICATION_TAGS = listOf(
    "Foto jelas & sesuai",
    "Berat sesuai",
    "Foto buram / tidak jelas",
    "Sampah kotor / tercampur",
    "Berat tidak sesuai",
)

@Composable
fun AdminVerifyScreen(
    uiState: AdminUiState,
    onNotesChanged: (String) -> Unit,
    onAppendQuickNote: (String) -> Unit,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onRetry: () -> Unit,
    onClearMessages: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.actionSuccessMessage) {
        val message = uiState.actionSuccessMessage
        if (!message.isNullOrBlank()) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onClearMessages()
            onNavigateBack()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val error = uiState.errorMessage
        if (!error.isNullOrBlank() && uiState.selectedDeposit != null) {
            snackbarHostState.showSnackbar(error)
            onClearMessages()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                    .widthIn(max = 560.dp),
            ) {
                VerifyTopBar(
                    shortId = uiState.selectedDeposit?.shortId,
                    onBackClick = onNavigateBack,
                )

                HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

                when {
                    uiState.isLoadingDetail -> {
                        LoadingIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    uiState.selectedDeposit == null -> {
                        VerifyErrorState(
                            message = uiState.errorMessage ?: "Data setoran tidak ditemukan.",
                            onRetry = onRetry,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    else -> {
                        val detail = uiState.selectedDeposit
                        val isEditable = detail.status == DepositStatus.PENDING

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            VerifyStatusBanner(status = detail.status)

                            VerifyEvidenceImageCard(imageUrl = detail.imageUrl)

                            VerifyDetailSummaryCard(detail = detail)

                            VerifyNotesCard(
                                notesInput = uiState.verificationNotesInput,
                                isEditable = isEditable && !uiState.isSubmittingAction,
                                onNotesChanged = onNotesChanged,
                                onAppendQuickNote = onAppendQuickNote,
                            )

                            if (isEditable) {
                                VerifyActionButtons(
                                    isSubmitting = uiState.isSubmittingAction,
                                    onApproveClick = onApproveClick,
                                    onRejectClick = onRejectClick,
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifyTopBar(
    shortId: String?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
            text = "Verifikasi Setoran",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )

        if (!shortId.isNullOrBlank()) {
            Surface(
                color = SoftSlateContainer,
                shape = CircleShape,
                shadowElevation = 0.dp,
            ) {
                Text(
                    text = shortId,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun VerifyStatusBanner(
    status: DepositStatus,
    modifier: Modifier = Modifier,
) {
    val style = when (status) {
        DepositStatus.PENDING -> VerifyStatusBannerStyle(
            title = "Menunggu Verifikasi",
            subtitle = "Periksa foto bukti, berat, dan nilai sebelum menyetujui.",
            containerColor = StatusPendingContainer,
            contentColor = StatusPendingContent,
            icon = Icons.Outlined.HourglassEmpty,
        )

        DepositStatus.APPROVED -> VerifyStatusBannerStyle(
            title = "Setoran Telah Disetujui",
            subtitle = "Saldo nasabah otomatis bertambah melalui sistem.",
            containerColor = StatusApprovedContainer,
            contentColor = StatusApprovedContent,
            icon = Icons.Outlined.CheckCircle,
        )

        DepositStatus.REJECTED -> VerifyStatusBannerStyle(
            title = "Setoran Ditolak",
            subtitle = "Setoran ini tidak dikreditkan ke saldo nasabah.",
            containerColor = StatusRejectedContainer,
            contentColor = StatusRejectedContent,
            icon = Icons.Outlined.Cancel,
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = style.containerColor,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = style.title,
                tint = style.contentColor,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = style.contentColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.contentColor.copy(alpha = 0.9f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            DepositStatusBadge(status = status)
        }
    }
}

@Composable
private fun VerifyEvidenceImageCard(
    imageUrl: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(SoftSlateContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (imageUrl.isBlank()) {
                VerifyImageFallback(message = "Foto bukti tidak tersedia")
            } else {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Foto Bukti Sampah",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryGreen,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                    error = {
                        VerifyImageFallback(message = "Gagal memuat foto bukti")
                    },
                )
            }
        }
    }
}

@Composable
private fun VerifyImageFallback(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.BrokenImage,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun VerifyDetailSummaryCard(
    detail: AdminDepositUiModel,
    modifier: Modifier = Modifier,
) {
    val isRejected = detail.status == DepositStatus.REJECTED

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Rincian Setoran",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )

            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

            VerifyKeyValueRow(label = "ID Setoran", value = detail.shortId, isTabular = true)
            VerifyKeyValueRow(label = "Nama Nasabah", value = detail.nasabahName)
            VerifyKeyValueRow(label = "Kategori Sampah", value = detail.categoryName)
            VerifyKeyValueRow(
                label = "Berat Sampah",
                value = "${FormatUtils.formatWeightKg(detail.weightKg)} kg",
                isTabular = true,
            )
            VerifyKeyValueRow(
                label = "Harga per kg",
                value = FormatUtils.formatRupiah(detail.pricePerKg),
                isTabular = true,
            )
            VerifyKeyValueRow(
                label = "Tanggal & Waktu",
                value = detail.formattedDateTime,
                isTabular = true,
            )

            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Total Nilai Setoran",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                )
                Text(
                    text = if (isRejected) "Rp 0" else FormatUtils.formatRupiah(detail.totalPrice),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isRejected) TextSecondary else PrimaryGreen,
                )
            }
        }
    }
}

@Composable
private fun VerifyKeyValueRow(
    label: String,
    value: String,
    isTabular: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (isTabular) {
                MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                )
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerifyNotesCard(
    notesInput: String,
    isEditable: Boolean,
    onNotesChanged: (String) -> Unit,
    onAppendQuickNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Catatan Verifikasi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = if (isEditable) {
                        "Opsional saat menyetujui, wajib diisi saat menolak setoran."
                    } else {
                        "Catatan hasil verifikasi setoran."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            if (isEditable) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_VERIFICATION_TAGS.forEach { tag ->
                        Surface(
                            onClick = { onAppendQuickNote(tag) },
                            color = SoftSlateContainer,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, OutlineBorder),
                            shadowElevation = 0.dp,
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notesInput,
                onValueChange = onNotesChanged,
                enabled = isEditable,
                placeholder = {
                    Text(
                        text = if (isEditable) {
                            "Tulis catatan verifikasi atau alasan penolakan..."
                        } else {
                            "Tidak ada catatan"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    disabledContainerColor = SoftSlateContainer,
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = OutlineBorder,
                    disabledBorderColor = OutlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    disabledTextColor = TextPrimary,
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp),
            )
        }
    }
}

@Composable
private fun VerifyActionButtons(
    isSubmitting: Boolean,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PrimaryButton(
            text = "Setujui Setoran",
            onClick = onApproveClick,
            isLoading = isSubmitting,
            modifier = Modifier.heightIn(min = 48.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onRejectClick,
            enabled = !isSubmitting,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ErrorRed),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CardSurface,
                contentColor = ErrorRed,
                disabledContainerColor = CardSurface,
                disabledContentColor = ErrorRed.copy(alpha = 0.5f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Tolak Setoran",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = ErrorRed,
            )
        }
    }
}

@Composable
private fun VerifyErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = ErrorRed,
            modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Gagal Memuat Setoran",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryGreen,
                contentColor = OnPrimaryWhite,
            ),
        ) {
            Text(
                text = "Muat Ulang",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private data class VerifyStatusBannerStyle(
    val title: String,
    val subtitle: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector,
)

@Preview(showBackground = true)
@Composable
private fun AdminVerifyScreenPreview() {
    EcoBankTheme {
        AdminVerifyScreen(
            uiState = AdminUiState(
                selectedDeposit = AdminDepositUiModel(
                    id = "a1b2c3d4-0000-0000-0000-000000000001",
                    shortId = "#A1B2C3",
                    nasabahName = "Budi Santoso",
                    categoryName = "Plastik PET",
                    weightKg = 3.2,
                    pricePerKg = 3000L,
                    totalPrice = 9600L,
                    formattedDate = "14 Okt 2023",
                    formattedDateTime = "14 Okt 2023, 10:15",
                    status = DepositStatus.PENDING,
                    imageUrl = "",
                    notes = null,
                ),
                isLoadingDetail = false,
            ),
            onNotesChanged = {},
            onAppendQuickNote = {},
            onApproveClick = {},
            onRejectClick = {},
            onRetry = {},
            onClearMessages = {},
            onNavigateBack = {},
        )
    }
}
