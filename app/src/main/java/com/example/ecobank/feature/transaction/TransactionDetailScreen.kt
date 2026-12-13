package com.example.ecobank.feature.transaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.feature.deposit.DepositHistoryUiState
import com.example.ecobank.feature.deposit.DepositItemUiModel
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.components.DepositStatusBadge
import com.example.ecobank.ui.components.LoadingIndicator
import com.example.ecobank.ui.theme.BackgroundSurface
import com.example.ecobank.ui.theme.CardSurface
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

@Composable
fun TransactionDetailScreen(
    uiState: DepositHistoryUiState,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                DetailTopBar(onBackClick = onNavigateBack)

                HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

                when {
                    uiState.isLoadingDetail -> {
                        LoadingIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    uiState.selectedDepositDetail == null -> {
                        DetailErrorState(
                            message = uiState.errorMessage ?: "Data setoran tidak ditemukan.",
                            onRetry = onRetry,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    else -> {
                        val detail = uiState.selectedDepositDetail
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            DepositStatusBanner(status = detail.status)

                            WasteEvidenceImageCard(imageUrl = detail.imageUrl)

                            DepositSummaryCard(detail = detail)

                            DepositNotesCard(notes = detail.notes)

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailTopBar(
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
            text = "Detail Setoran",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
    }
}

@Composable
private fun DepositStatusBanner(
    status: DepositStatus,
    modifier: Modifier = Modifier,
) {
    val (title, subtitle, containerColor, contentColor, icon) = when (status) {
        DepositStatus.APPROVED -> StatusBannerStyle(
            title = "Setoran Disetujui",
            subtitle = "Saldo telah dikreditkan ke tabungan Anda.",
            containerColor = StatusApprovedContainer,
            contentColor = StatusApprovedContent,
            icon = Icons.Outlined.CheckCircle,
        )

        DepositStatus.PENDING -> StatusBannerStyle(
            title = "Menunggu Verifikasi",
            subtitle = "Admin sedang meninjau foto dan berat setoran.",
            containerColor = StatusPendingContainer,
            contentColor = StatusPendingContent,
            icon = Icons.Outlined.HourglassEmpty,
        )

        DepositStatus.REJECTED -> StatusBannerStyle(
            title = "Setoran Ditolak",
            subtitle = "Periksa alasan penolakan pada bagian catatan.",
            containerColor = StatusRejectedContainer,
            contentColor = StatusRejectedContent,
            icon = Icons.Outlined.Cancel,
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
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
                imageVector = icon,
                contentDescription = title,
                tint = contentColor,
                modifier = Modifier.size(28.dp),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.9f),
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            DepositStatusBadge(status = status)
        }
    }
}

@Composable
private fun WasteEvidenceImageCard(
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
                ImageFallbackPlaceholder(message = "Foto bukti tidak tersedia")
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
                        ImageFallbackPlaceholder(message = "Gagal memuat foto bukti")
                    },
                )
            }
        }
    }
}

@Composable
private fun ImageFallbackPlaceholder(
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
private fun DepositSummaryCard(
    detail: DepositItemUiModel,
    modifier: Modifier = Modifier,
) {
    val isRejected = detail.status == DepositStatus.REJECTED
    val totalValueText = if (isRejected) "Rp 0" else FormatUtils.formatRupiah(detail.totalPrice)
    val totalValueColor = if (isRejected) TextSecondary else PrimaryGreen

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
                text = "Ringkasan Setoran",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )

            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

            DetailKeyValueRow(
                label = "Kategori Sampah",
                value = detail.categoryName,
            )
            DetailKeyValueRow(
                label = "Berat Sampah",
                value = "${FormatUtils.formatWeightKg(detail.weightKg)} kg",
                isTabular = true,
            )
            DetailKeyValueRow(
                label = "Harga per kg",
                value = FormatUtils.formatRupiah(detail.pricePerKg),
                isTabular = true,
            )
            DetailKeyValueRow(
                label = "Tanggal & Waktu Setoran",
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
                    text = totalValueText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = totalValueColor,
                )
            }
        }
    }
}

@Composable
private fun DetailKeyValueRow(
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

@Composable
private fun DepositNotesCard(
    notes: String?,
    modifier: Modifier = Modifier,
) {
    val hasNotes = !notes.isNullOrBlank()
    val notesText = notes?.takeIf { it.isNotBlank() } ?: "Tidak ada catatan"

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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Catatan / Alasan Penolakan",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                text = notesText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasNotes) TextPrimary else TextSecondary,
            )
        }
    }
}

@Composable
private fun DetailErrorState(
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
            text = "Gagal Memuat Detail",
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

private data class StatusBannerStyle(
    val title: String,
    val subtitle: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
