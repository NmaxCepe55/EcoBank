package com.example.ecobank.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ecobank.R
import com.example.ecobank.data.model.DepositStatus
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.components.AdminNavTab
import com.example.ecobank.ui.components.DepositStatusBadge
import com.example.ecobank.ui.components.EcoBankAdminBottomBar
import com.example.ecobank.ui.components.LoadingIndicator
import com.example.ecobank.ui.components.categoryIconFor
import com.example.ecobank.ui.theme.BackgroundSurface
import com.example.ecobank.ui.theme.CardSurface
import com.example.ecobank.ui.theme.EcoBankTheme
import com.example.ecobank.ui.theme.ErrorRed
import com.example.ecobank.ui.theme.OnPrimaryWhite
import com.example.ecobank.ui.theme.OutlineBorder
import com.example.ecobank.ui.theme.PrimaryGreen
import com.example.ecobank.ui.theme.SoftSlateContainer
import com.example.ecobank.ui.theme.TextPrimary
import com.example.ecobank.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    uiState: AdminUiState,
    onRefresh: () -> Unit,
    onPullToRefresh: () -> Unit,
    onFilterSelected: (DepositFilter) -> Unit,
    onNavigateToVerify: (depositId: String) -> Unit,
    onNavigateToCategories: () -> Unit = {},
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToSupport: () -> Unit = {},
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnRefresh by rememberUpdatedState(onRefresh)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val pullToRefreshState = rememberPullToRefreshState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            EcoBankAdminBottomBar(
                selectedTab = AdminNavTab.DASHBOARD,
                onNavigateToDashboard = {},
                onNavigateToCategories = onNavigateToCategories,
                onNavigateToProfile = onNavigateToProfile,
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onPullToRefresh,
            state = pullToRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    color = PrimaryGreen,
                    containerColor = CardSurface,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            when {
                uiState.isLoading -> {
                    LoadingIndicator(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp),
                    )
                }

                uiState.errorMessage != null -> {
                    AdminErrorState(
                        message = uiState.errorMessage,
                        onRetry = onRefresh,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 12.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item(key = "admin_top_bar") {
                            AdminTopBar(
                                onSupportClick = onNavigateToSupport,
                            )
                        }

                        item(key = "admin_hero_summary") {
                            AdminHeroSummaryCard(
                                pendingCount = uiState.pendingCount,
                                totalPendingWeightKg = uiState.totalPendingWeightKg,
                            )
                        }

                        item(key = "admin_filter_chips") {
                            AdminFilterChipsRow(
                                selectedFilter = uiState.selectedFilter,
                                pendingCount = uiState.pendingCount,
                                approvedCount = uiState.approvedCount,
                                rejectedCount = uiState.rejectedCount,
                                onFilterSelected = onFilterSelected,
                            )
                        }

                        if (uiState.filteredDeposits.isEmpty()) {
                            item(key = "admin_empty_state") {
                                AdminEmptyQueueCard(selectedFilter = uiState.selectedFilter)
                            }
                        } else {
                            items(
                                items = uiState.filteredDeposits,
                                key = { it.id },
                            ) { deposit ->
                                AdminDepositCard(
                                    item = deposit,
                                    onClick = { onNavigateToVerify(deposit.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTopBar(
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, OutlineBorder),
            shadowElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ecobank_logo),
                    contentDescription = "Logo EcoBank",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(26.dp)
                        .widthIn(min = 36.dp, max = 64.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Dashboard Admin",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Verifikasi Setoran Masuk",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            onClick = onSupportClick,
            color = CardSurface,
            shape = CircleShape,
            border = BorderStroke(1.dp, OutlineBorder),
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SupportAgent,
                    contentDescription = "Tiket Kendala",
                    tint = PrimaryGreen,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Kendala",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun AdminHeroSummaryCard(
    pendingCount: Int,
    totalPendingWeightKg: Double,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PrimaryGreen,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Text(
                    text = "Perlu Tindakan Cepat",
                    style = MaterialTheme.typography.labelMedium,
                    color = OnPrimaryWhite.copy(alpha = 0.85f),
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "$pendingCount Antrean",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = OnPrimaryWhite,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.14f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HourglassEmpty,
                        contentDescription = null,
                        tint = OnPrimaryWhite.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Total Berat Pending: ${FormatUtils.formatWeightKg(totalPendingWeightKg)} kg",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = OnPrimaryWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminFilterChipsRow(
    selectedFilter: DepositFilter,
    pendingCount: Int,
    approvedCount: Int,
    rejectedCount: Int,
    onFilterSelected: (DepositFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = DepositFilter.entries,
            key = { it.name },
        ) { filter ->
            val isSelected = filter == selectedFilter
            val count = when (filter) {
                DepositFilter.PENDING -> pendingCount
                DepositFilter.APPROVED -> approvedCount
                DepositFilter.REJECTED -> rejectedCount
            }

            Surface(
                onClick = { onFilterSelected(filter) },
                color = if (isSelected) PrimaryGreen else CardSurface,
                shape = CircleShape,
                border = if (isSelected) null else BorderStroke(1.dp, OutlineBorder),
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) OnPrimaryWhite else TextPrimary,
                    )

                    Surface(
                        color = if (isSelected) OnPrimaryWhite.copy(alpha = 0.2f) else SoftSlateContainer,
                        shape = CircleShape,
                        shadowElevation = 0.dp,
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isSelected) OnPrimaryWhite else TextSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDepositCard(
    item: AdminDepositUiModel,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = SoftSlateContainer,
                    shape = CircleShape,
                    shadowElevation = 0.dp,
                ) {
                    Text(
                        text = item.shortId,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }

                DepositStatusBadge(status = item.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(color = SoftSlateContainer, shape = RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIconFor(item.categoryName),
                        contentDescription = item.categoryName,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.nasabahName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "${item.categoryName} • ${FormatUtils.formatWeightKg(item.weightKg)} kg",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = item.formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = if (item.status == DepositStatus.REJECTED) {
                            "Rp 0"
                        } else {
                            FormatUtils.formatRupiah(item.totalPrice)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (item.status == DepositStatus.REJECTED) TextSecondary else PrimaryGreen,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (item.status == DepositStatus.PENDING) "Periksa" else "Detail",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = PrimaryGreen,
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminEmptyQueueCard(
    selectedFilter: DepositFilter,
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.Inbox,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Belum ada setoran ${selectedFilter.label}",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Setoran dengan status ${selectedFilter.label} akan tampil di daftar ini.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AdminErrorState(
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
            text = "Gagal Memuat Antrean",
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

@Preview(showBackground = true)
@Composable
private fun AdminDashboardScreenPreview() {
    EcoBankTheme {
        AdminDashboardScreen(
            uiState = AdminUiState(
                filteredDeposits = listOf(
                    AdminDepositUiModel(
                        id = "a1b2c3d4-0000-0000-0000-000000000001",
                        shortId = "#A1B2C3",
                        nasabahName = "Budi Santoso",
                        categoryName = "Plastik PET",
                        weightKg = 3.2,
                        pricePerKg = 3000L,
                        totalPrice = 9600L,
                        formattedDate = "14 Okt 2023",
                        status = DepositStatus.PENDING,
                        imageUrl = "",
                        notes = null,
                    ),
                ),
                pendingCount = 1,
                approvedCount = 4,
                rejectedCount = 1,
                totalPendingWeightKg = 3.2,
                isLoading = false,
            ),
            onRefresh = {},
            onPullToRefresh = {},
            onFilterSelected = {},
            onNavigateToVerify = {},
            onNavigateToProfile = {},
        )
    }
}
