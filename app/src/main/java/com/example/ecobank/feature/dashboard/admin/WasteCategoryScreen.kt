package com.example.ecobank.feature.dashboard.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ecobank.data.model.WasteCategory
import com.example.ecobank.ui.common.FormatUtils
import com.example.ecobank.ui.common.UiState
import com.example.ecobank.ui.components.AdminNavTab
import com.example.ecobank.ui.components.EcoBankAdminBottomBar
import com.example.ecobank.ui.components.EcoTextField
import com.example.ecobank.ui.components.LoadingIndicator
import com.example.ecobank.ui.components.PrimaryButton
import com.example.ecobank.ui.components.categoryIconFor
import com.example.ecobank.ui.theme.BackgroundSurface
import com.example.ecobank.ui.theme.CardSurface
import com.example.ecobank.ui.theme.ErrorRed
import com.example.ecobank.ui.theme.OnPrimaryWhite
import com.example.ecobank.ui.theme.OutlineBorder
import com.example.ecobank.ui.theme.PrimaryGreen
import com.example.ecobank.ui.theme.SoftSlateContainer
import com.example.ecobank.ui.theme.StatusApprovedContainer
import com.example.ecobank.ui.theme.StatusApprovedContent
import com.example.ecobank.ui.theme.TextPrimary
import com.example.ecobank.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WasteCategoryScreen(
    uiState: WasteCategoryUiState,
    onEvent: (WasteCategoryUiEvent) -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnEvent(WasteCategoryUiEvent.RefreshCategories)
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
            onEvent(WasteCategoryUiEvent.ClearFeedback)
        }
    }

    if (uiState.isFormVisible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onEvent(WasteCategoryUiEvent.DismissForm) },
            sheetState = sheetState,
            containerColor = CardSurface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            WasteCategoryFormContent(
                uiState = uiState,
                onEvent = onEvent,
            )
        }
    }

    uiState.categoryToDelete?.let { target ->
        DeleteCategoryDialog(
            categoryName = target.name,
            isMutating = uiState.isMutating,
            onDismiss = { onEvent(WasteCategoryUiEvent.DismissDeleteDialog) },
            onConfirm = { onEvent(WasteCategoryUiEvent.ConfirmDelete) },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(WasteCategoryUiEvent.OpenCreateForm) },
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
                    contentDescription = "Tambah Kategori",
                )
            }
        },
        bottomBar = {
            EcoBankAdminBottomBar(
                selectedTab = AdminNavTab.CATEGORIES,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToCategories = {},
                onNavigateToProfile = onNavigateToProfile,
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { onEvent(WasteCategoryUiEvent.RefreshCategories) },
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
            when (val categoriesState = uiState.categoriesState) {
                UiState.Idle,
                UiState.Loading -> {
                    LoadingIndicator(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp),
                    )
                }

                is UiState.Error -> {
                    WasteCategoryErrorState(
                        message = categoriesState.message,
                        onRetry = { onEvent(WasteCategoryUiEvent.LoadCategories) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp),
                    )
                }

                is UiState.Success -> {
                    val categories = categoriesState.data
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 12.dp,
                            bottom = 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item(key = "category_header") {
                            WasteCategoryHeader(totalCount = categories.size)
                        }

                        if (categories.isEmpty()) {
                            item(key = "category_empty") {
                                WasteCategoryEmptyCard(
                                    onAddClick = { onEvent(WasteCategoryUiEvent.OpenCreateForm) },
                                )
                            }
                        } else {
                            items(
                                items = categories,
                                key = { it.id },
                            ) { category ->
                                WasteCategoryCard(
                                    category = category,
                                    isMutating = uiState.isMutating,
                                    onEditClick = {
                                        onEvent(WasteCategoryUiEvent.OpenEditForm(category))
                                    },
                                    onDeleteClick = {
                                        onEvent(WasteCategoryUiEvent.RequestDelete(category))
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

@Composable
private fun WasteCategoryHeader(
    totalCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = "Kategori Sampah",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$totalCount kategori terdaftar",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = TextSecondary,
        )
    }
}

@Composable
private fun WasteCategoryCard(
    category: WasteCategory,
    isMutating: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineBorder),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color = SoftSlateContainer, shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIconFor(category.name),
                    contentDescription = category.name,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${FormatUtils.formatRupiah(category.pricePerKg.toLong())} / kg",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = PrimaryGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CategoryStatusBadge(isActive = category.isActive)
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditClick,
                    enabled = !isMutating,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit ${category.name}",
                        tint = if (isMutating) TextSecondary.copy(alpha = 0.4f) else PrimaryGreen,
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    enabled = !isMutating,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus ${category.name}",
                        tint = if (isMutating) TextSecondary.copy(alpha = 0.4f) else ErrorRed,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryStatusBadge(
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isActive) StatusApprovedContainer else SoftSlateContainer
    val contentColor = if (isActive) StatusApprovedContent else TextSecondary
    val label = if (isActive) "Aktif" else "Non-Aktif"

    Surface(
        modifier = modifier,
        color = containerColor,
        shape = CircleShape,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun WasteCategoryFormContent(
    uiState: WasteCategoryUiState,
    onEvent: (WasteCategoryUiEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = if (uiState.isEditMode) "Edit Kategori Sampah" else "Tambah Kategori Sampah",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )

        EcoTextField(
            value = uiState.nameInput,
            onValueChange = { onEvent(WasteCategoryUiEvent.NameChanged(it)) },
            label = "Nama Kategori",
            placeholder = "Contoh: Plastik PET",
            errorMessage = uiState.nameError,
            enabled = !uiState.isMutating,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )

        EcoTextField(
            value = uiState.priceInput,
            onValueChange = { onEvent(WasteCategoryUiEvent.PriceChanged(it)) },
            label = "Harga per Kg (Rp)",
            placeholder = "Contoh: 3500",
            errorMessage = uiState.priceError,
            enabled = !uiState.isMutating,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SoftSlateContainer,
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Status Aktif",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Kategori aktif dapat dipilih nasabah saat setor sampah",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = uiState.isActiveInput,
                    onCheckedChange = { onEvent(WasteCategoryUiEvent.ActiveToggled(it)) },
                    enabled = !uiState.isMutating,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnPrimaryWhite,
                        checkedTrackColor = PrimaryGreen,
                    ),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { onEvent(WasteCategoryUiEvent.DismissForm) },
                enabled = !uiState.isMutating,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, OutlineBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) {
                Text(
                    text = "Batal",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }

            PrimaryButton(
                text = if (uiState.isEditMode) "Simpan" else "Tambah",
                onClick = { onEvent(WasteCategoryUiEvent.SubmitForm) },
                isLoading = uiState.isMutating,
                enabled = !uiState.isMutating,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DeleteCategoryDialog(
    categoryName: String,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isMutating) onDismiss() },
        containerColor = CardSurface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Hapus Kategori",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
        },
        text = {
            Text(
                text = "Apakah Anda yakin ingin menghapus kategori \"$categoryName\"? Tindakan ini tidak dapat dibatalkan.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isMutating,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed,
                    contentColor = OnPrimaryWhite,
                ),
            ) {
                Text(
                    text = if (isMutating) "Menghapus..." else "Hapus",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isMutating,
            ) {
                Text(
                    text = "Batal",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }
        },
    )
}

@Composable
private fun WasteCategoryEmptyCard(
    onAddClick: () -> Unit,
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
                imageVector = Icons.Outlined.Category,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Belum ada kategori sampah",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tambahkan kategori sampah baru agar nasabah dapat melakukan setoran.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            PrimaryButton(
                text = "Tambah Kategori",
                onClick = onAddClick,
            )
        }
    }
}

@Composable
private fun WasteCategoryErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 24.dp),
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
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        PrimaryButton(
            text = "Coba Lagi",
            onClick = onRetry,
        )
    }
}
