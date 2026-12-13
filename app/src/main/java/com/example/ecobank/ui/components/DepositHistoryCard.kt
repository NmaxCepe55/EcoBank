package com.example.ecobank.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.theme.CardSurface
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
import java.util.Locale

@Composable
fun DepositHistoryCard(
    categoryName: String,
    formattedDate: String,
    weightKg: Double,
    totalPrice: Long,
    status: DepositStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color = SoftSlateContainer, shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIconFor(categoryName),
                    contentDescription = categoryName,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$formattedDate • ${FormatUtils.formatWeightKg(weightKg)} kg",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                val isRejected = status == DepositStatus.REJECTED
                val priceText = if (isRejected) "Rp 0" else "+${FormatUtils.formatRupiah(totalPrice)}"
                val priceColor = if (isRejected) TextSecondary else TextPrimary

                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = priceColor,
                )
                Spacer(modifier = Modifier.height(4.dp))
                DepositStatusBadge(status = status)
            }
        }
    }
}

@Composable
fun DepositStatusBadge(
    status: DepositStatus,
    modifier: Modifier = Modifier,
) {
    val (label, containerColor, contentColor) = when (status) {
        DepositStatus.APPROVED -> Triple("Approved", StatusApprovedContainer, StatusApprovedContent)
        DepositStatus.PENDING -> Triple("Pending", StatusPendingContainer, StatusPendingContent)
        DepositStatus.REJECTED -> Triple("Rejected", StatusRejectedContainer, StatusRejectedContent)
    }

    Surface(
        modifier = modifier,
        color = containerColor,
        shape = CircleShape,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

fun categoryIconFor(categoryName: String): ImageVector {
    val normalized = categoryName.lowercase(Locale.ROOT)
    return when {
        normalized.contains("kardus") || normalized.contains("kertas") || normalized.contains("karton") ->
            Icons.Outlined.Inventory2
        normalized.contains("kaleng") || normalized.contains("logam") || normalized.contains("aluminium") || normalized.contains("besi") ->
            Icons.Outlined.DeleteOutline
        else -> Icons.Outlined.Recycling
    }
}
