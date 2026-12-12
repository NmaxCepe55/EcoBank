package com.example.ecobank.feature.support

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ecobank.data.model.SupportTicketStatus
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.ui.common.UiState
import com.example.ecobank.ui.components.EcoTextField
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
import com.example.ecobank.ui.theme.TextPrimary
import com.example.ecobank.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    uiState: SupportUiState,
    onEvent: (SupportUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnEvent(SupportUiEvent.RefreshTickets)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        val message = uiState.successMessage ?: uiState.errorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onEvent(SupportUiEvent.ClearFeedback)
        }
    }

    if (uiState.isCreateSheetVisible && !uiState.isAdmin) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onEvent(SupportUiEvent.DismissCreateSheet) },
            sheetState = sheetState,
            containerColor = CardSurface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            CreateSupportTicketSheetContent(
                uiState = uiState,
                onEvent = onEvent,
            )
        }
    }

    if (uiState.isAdmin) {
        uiState.ticketToResolve?.let { targetTicket ->
            ResolveTicketConfirmationDialog(
                ticketSubject = targetTicket.subject,
                isResolving = uiState.isResolving,
                onDismiss = { onEvent(SupportUiEvent.DismissResolveDialog) },
                onConfirm = { onEvent(SupportUiEvent.ConfirmResolveTicket) },
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (!uiState.isAdmin) {
                FloatingActionButton(
                    onClick = { onEvent(SupportUiEvent.OpenCreateSheet) },
                    containerColor = PrimaryGreen,
                    contentColor = OnPrimaryWhite,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Buat Laporan Kendala",
                    )
                }
            }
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
                    .widthIn(max = 560.dp),
            ) {
                SupportTopBar(
                    isAdmin = uiState.isAdmin,
                    onNavigateBack = onNavigateBack,
                )

                HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { onEvent(SupportUiEvent.RefreshTickets) },
                    state = pullToRefreshState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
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
                    when (val ticketsState = uiState.ticketsState) {
                        UiState.Idle,
                        UiState.Loading -> {
                            LoadingIndicator(modifier = Modifier.fillMaxSize())
                        }

                        is UiState.Error -> {
                            SupportErrorState(
                                message = ticketsState.message,
                                onRetry = { onEvent(SupportUiEvent.LoadTickets) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                            )
                        }

                        is UiState.Success -> {
                            val tickets = ticketsState.data
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 16.dp,
                                    bottom = if (uiState.isAdmin) 24.dp else 88.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                item(key = "support_filter_chips") {
                                    SupportFilterChipsRow(
                                        selectedFilter = uiState.selectedFilter,
                                        totalCount = uiState.totalCount,
                                        openCount = uiState.openCount,
                                        resolvedCount = uiState.resolvedCount,
                                        onFilterSelected = { filter ->
                                            onEvent(SupportUiEvent.FilterSelected(filter))
                                        },
                                    )
                                }

                                if (tickets.isEmpty()) {
                                    item(key = "support_empty_state") {
                                        SupportEmptyCard(
                                            isAdmin = uiState.isAdmin,
                                            selectedFilter = uiState.selectedFilter,
                                            onCreateClick = { onEvent(SupportUiEvent.OpenCreateSheet) },
                                        )
                                    }
                                } else {
                                    items(
                                        items = tickets,
                                        key = { it.id },
                                    ) { ticket ->
                                        SupportTicketCard(
                                            ticket = ticket,
                                            isAdmin = uiState.isAdmin,
                                            isResolving = uiState.isResolving,
                                            onResolveClick = {
                                                onEvent(SupportUiEvent.RequestResolveTicket(ticket))
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportTopBar(
    isAdmin: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Kembali",
                tint = TextPrimary,
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isAdmin) "Tiket Kendala Nasabah" else "Laporan Kendala",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isAdmin) {
                    "Pantau dan selesaikan kendala dari nasabah"
                } else {
                    "Laporkan kendala transaksi atau layanan Anda"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SupportFilterChipsRow(
    selectedFilter: SupportTicketFilter,
    totalCount: Int,
    openCount: Int,
    resolvedCount: Int,
    onFilterSelected: (SupportTicketFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = SupportTicketFilter.entries,
            key = { it.name },
        ) { filter ->
            val isSelected = filter == selectedFilter
            val count = when (filter) {
                SupportTicketFilter.ALL -> totalCount
                SupportTicketFilter.OPEN -> openCount
                SupportTicketFilter.RESOLVED -> resolvedCount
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
private fun SupportTicketCard(
    ticket: SupportTicketUiModel,
    isAdmin: Boolean,
    isResolving: Boolean,
    onResolveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember(ticket.id) { mutableStateOf(false) }

    Surface(
        onClick = { isExpanded = !isExpanded },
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
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = ticket.subject,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(12.dp))

                SupportStatusBadge(status = ticket.status)
            }

            if (isAdmin && !ticket.reporterName.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = ticket.reporterName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = ticket.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = ticket.formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isAdmin && ticket.status == SupportTicketStatus.OPEN) {
                HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

                OutlinedButton(
                    onClick = onResolveClick,
                    enabled = !isResolving,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PrimaryGreen),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardSurface,
                        contentColor = PrimaryGreen,
                        disabledContainerColor = CardSurface,
                        disabledContentColor = TextSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tandai Selesai",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportStatusBadge(
    status: SupportTicketStatus,
    modifier: Modifier = Modifier,
) {
    val (label, containerColor, contentColor) = when (status) {
        SupportTicketStatus.OPEN -> Triple("Open", StatusPendingContainer, StatusPendingContent)
        SupportTicketStatus.RESOLVED -> Triple("Resolved", StatusApprovedContainer, StatusApprovedContent)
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CreateSupportTicketSheetContent(
    uiState: SupportUiState,
    onEvent: (SupportUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Buat Laporan Kendala",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                text = "Jelaskan kendala Anda agar admin EcoBank dapat segera menindaklanjuti.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        EcoTextField(
            value = uiState.subjectInput,
            onValueChange = { onEvent(SupportUiEvent.SubjectChanged(it)) },
            label = "Subjek Kendala",
            placeholder = "Contoh: Setoran belum terverifikasi",
            errorMessage = uiState.subjectError,
            enabled = !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
        )

        SupportDescriptionTextField(
            value = uiState.descriptionInput,
            onValueChange = { onEvent(SupportUiEvent.DescriptionChanged(it)) },
            errorMessage = uiState.descriptionError,
            enabled = !uiState.isSubmitting,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                text = "Kirim Laporan",
                onClick = { onEvent(SupportUiEvent.SubmitTicket) },
                enabled = !uiState.isSubmitting,
                isLoading = uiState.isSubmitting,
            )

            TextButton(
                onClick = { onEvent(SupportUiEvent.DismissCreateSheet) },
                enabled = !uiState.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Batal",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun SupportDescriptionTextField(
    value: String,
    onValueChange: (String) -> Unit,
    errorMessage: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val isError = !errorMessage.isNullOrBlank()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Deskripsi Kendala",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            isError = isError,
            placeholder = {
                Text(
                    text = "Tuliskan detail kendala, waktu kejadian, atau ID setoran terkait",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            minLines = 4,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
            ),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardSurface,
                unfocusedContainerColor = CardSurface,
                disabledContainerColor = CardSurface,
                errorContainerColor = CardSurface,
                focusedBorderColor = PrimaryGreen,
                unfocusedBorderColor = OutlineBorder,
                disabledBorderColor = OutlineBorder,
                errorBorderColor = ErrorRed,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 112.dp),
        )
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = ErrorRed,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}

@Composable
private fun ResolveTicketConfirmationDialog(
    ticketSubject: String,
    isResolving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isResolving) onDismiss() },
        containerColor = CardSurface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Tandai Tiket Selesai?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
        },
        text = {
            Text(
                text = "Laporan \"$ticketSubject\" akan diubah statusnya menjadi Resolved.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isResolving,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryGreen,
                    contentColor = OnPrimaryWhite,
                ),
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        color = OnPrimaryWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = "Tandai Selesai",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isResolving,
            ) {
                Text(
                    text = "Batal",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        },
    )
}

@Composable
private fun SupportEmptyCard(
    isAdmin: Boolean,
    selectedFilter: SupportTicketFilter,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when {
        selectedFilter == SupportTicketFilter.OPEN -> "Tidak Ada Tiket Open"
        selectedFilter == SupportTicketFilter.RESOLVED -> "Belum Ada Tiket Resolved"
        isAdmin -> "Belum Ada Tiket Masuk"
        else -> "Belum Ada Laporan Kendala"
    }
    val subtitle = when {
        selectedFilter != SupportTicketFilter.ALL ->
            "Belum ada laporan kendala dengan status ${selectedFilter.label}."
        isAdmin ->
            "Semua laporan kendala dari nasabah akan tampil di sini."
        else ->
            "Jika Anda mengalami kendala saat setor sampah atau transaksi, silakan buat laporan baru."
    }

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
                imageVector = Icons.Outlined.SupportAgent,
                contentDescription = null,
                tint = PrimaryGreen,
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            if (!isAdmin && selectedFilter == SupportTicketFilter.ALL) {
                Spacer(modifier = Modifier.height(16.dp))
                PrimaryButton(
                    text = "Buat Laporan Baru",
                    onClick = onCreateClick,
                )
            }
        }
    }
}

@Composable
private fun SupportErrorState(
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
            text = "Gagal Memuat Laporan",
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
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = "Coba Lagi",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SupportScreenNasabahPreview() {
    EcoBankTheme {
        SupportScreen(
            uiState = SupportUiState(
                userRole = UserRole.NASABAH,
                totalCount = 2,
                openCount = 1,
                resolvedCount = 1,
                ticketsState = UiState.Success(
                    listOf(
                        SupportTicketUiModel(
                            id = "1",
                            subject = "Saldo setoran belum masuk",
                            description = "Setoran botol plastik tanggal 10 Des sudah berstatus approved namun saldo belum bertambah.",
                            status = SupportTicketStatus.OPEN,
                            formattedDate = "12 Des 2026, 14:20",
                        ),
                        SupportTicketUiModel(
                            id = "2",
                            subject = "Foto tidak tampil di riwayat",
                            description = "Kendala tampilan foto bukti setor sudah teratasi setelah refresh.",
                            status = SupportTicketStatus.RESOLVED,
                            formattedDate = "10 Des 2026, 09:15",
                        ),
                    ),
                ),
            ),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SupportScreenAdminPreview() {
    EcoBankTheme {
        SupportScreen(
            uiState = SupportUiState(
                userRole = UserRole.ADMIN,
                totalCount = 1,
                openCount = 1,
                resolvedCount = 0,
                ticketsState = UiState.Success(
                    listOf(
                        SupportTicketUiModel(
                            id = "1",
                            subject = "Berat timbangan tidak sesuai",
                            description = "Berat yang terinput 2.5 kg, seharusnya 3.0 kg sesuai nota pos bank sampah.",
                            status = SupportTicketStatus.OPEN,
                            formattedDate = "12 Des 2026, 15:00",
                            reporterName = "Budi Santoso",
                        ),
                    ),
                ),
            ),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}
