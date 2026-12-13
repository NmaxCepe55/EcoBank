package com.example.ecobank.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.ui.components.AdminNavTab
import com.example.ecobank.ui.components.EcoBankAdminBottomBar
import com.example.ecobank.ui.components.EcoBankNasabahBottomBar
import com.example.ecobank.ui.components.EcoTextField
import com.example.ecobank.ui.components.LoadingIndicator
import com.example.ecobank.ui.components.NasabahNavTab
import com.example.ecobank.ui.components.PrimaryButton
import com.example.ecobank.ui.theme.BackgroundSurface
import com.example.ecobank.ui.theme.CardSurface
import com.example.ecobank.ui.theme.EcoBankTheme
import com.example.ecobank.ui.theme.ErrorRed
import com.example.ecobank.ui.theme.OnPrimaryWhite
import com.example.ecobank.ui.theme.OutlineBorder
import com.example.ecobank.ui.theme.PrimaryGreen
import com.example.ecobank.ui.theme.SecondaryContainer
import com.example.ecobank.ui.theme.SoftSlateContainer
import com.example.ecobank.ui.theme.TextPrimary
import com.example.ecobank.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onFullNameChanged: (String) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onSaveClick: () -> Unit,
    onLogoutConfirm: () -> Unit,
    onRetry: () -> Unit,
    onClearMessages: () -> Unit,
    onLogoutSuccess: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToDeposit: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToAdminDashboard: () -> Unit,
    onNavigateToAdminCategories: () -> Unit = {},
    onNavigateToSupport: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) {
            onLogoutSuccess()
        }
    }

    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        val message = uiState.successMessage ?: uiState.errorMessage
        if (!message.isNullOrBlank() && !uiState.isLoading) {
            snackbarHostState.showSnackbar(message)
            onClearMessages()
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = CardSurface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Konfirmasi Keluar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin keluar dari akun EcoBank?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutConfirm()
                    },
                ) {
                    Text(
                        text = "Keluar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ErrorRed,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = "Batal",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = BackgroundSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (uiState.userRole == UserRole.ADMIN) {
                EcoBankAdminBottomBar(
                    selectedTab = AdminNavTab.PROFILE,
                    onNavigateToDashboard = onNavigateToAdminDashboard,
                    onNavigateToCategories = onNavigateToAdminCategories,
                    onNavigateToProfile = {},
                )
            } else {
                EcoBankNasabahBottomBar(
                    selectedTab = NasabahNavTab.PROFILE,
                    onNavigateToDashboard = onNavigateToDashboard,
                    onNavigateToDeposit = onNavigateToDeposit,
                    onNavigateToHistory = onNavigateToTransactions,
                    onNavigateToProfile = {},
                )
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
                ProfileTopBar()

                HorizontalDivider(thickness = 1.dp, color = OutlineBorder)

                when {
                    uiState.isLoading -> {
                        LoadingIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    uiState.errorMessage != null && uiState.email.isBlank() && uiState.fullNameInput.isBlank() -> {
                        ProfileErrorState(
                            message = uiState.errorMessage,
                            onRetry = onRetry,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            ProfileIdentityCard(
                                fullName = uiState.fullNameInput,
                                role = uiState.userRole,
                            )

                            PersonalInfoCard(
                                fullName = uiState.fullNameInput,
                                phone = uiState.phoneInput,
                                email = uiState.email,
                                enabled = !uiState.isSaving && !uiState.isLoggingOut,
                                onFullNameChanged = onFullNameChanged,
                                onPhoneChanged = onPhoneChanged,
                            )

                            ProfileSupportCard(
                                isAdmin = uiState.userRole == UserRole.ADMIN,
                                onClick = onNavigateToSupport,
                            )

                            ProfileActionsSection(
                                isSaving = uiState.isSaving,
                                isLoggingOut = uiState.isLoggingOut,
                                onSaveClick = onSaveClick,
                                onLogoutClick = { showLogoutDialog = true },
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTopBar(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Profil Akun",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
    }
}

@Composable
private fun ProfileIdentityCard(
    fullName: String,
    role: UserRole,
    modifier: Modifier = Modifier,
) {
    val displayName = fullName.trim().ifBlank { "Pengguna EcoBank" }
    val initials = extractInitials(displayName)
    val roleLabel = when (role) {
        UserRole.ADMIN -> "Admin"
        UserRole.NASABAH -> "Nasabah"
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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(color = PrimaryGreen, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnPrimaryWhite,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = displayName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = SecondaryContainer,
                shape = CircleShape,
                shadowElevation = 0.dp,
            ) {
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PrimaryGreen,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PersonalInfoCard(
    fullName: String,
    phone: String,
    email: String,
    enabled: Boolean,
    onFullNameChanged: (String) -> Unit,
    onPhoneChanged: (String) -> Unit,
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
            Text(
                text = "Informasi Pribadi",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )

            EcoTextField(
                value = fullName,
                onValueChange = onFullNameChanged,
                label = "Nama Lengkap",
                placeholder = "Masukkan nama lengkap",
                enabled = enabled,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            EcoTextField(
                value = phone,
                onValueChange = onPhoneChanged,
                label = "Nomor Telepon",
                placeholder = "Contoh: 081234567890",
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done,
                ),
            )

            EcoTextField(
                value = email,
                onValueChange = {},
                label = "Email Terdaftar",
                enabled = false,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Email tidak dapat diubah",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}

@Composable
private fun ProfileSupportCard(
    isAdmin: Boolean,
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
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color = SoftSlateContainer, shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SupportAgent,
                    contentDescription = null,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAdmin) "Tiket Kendala Nasabah" else "Laporan Kendala",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isAdmin) {
                        "Lihat dan selesaikan laporan kendala masuk"
                    } else {
                        "Buat laporan baru atau cek status kendala"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Buka Support Tickets",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ProfileActionsSection(
    isSaving: Boolean,
    isLoggingOut: Boolean,
    onSaveClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PrimaryButton(
            text = "Simpan Perubahan",
            onClick = onSaveClick,
            isLoading = isSaving,
            enabled = !isLoggingOut,
            modifier = Modifier.heightIn(min = 48.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onLogoutClick,
            enabled = !isLoggingOut && !isSaving,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, OutlineBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CardSurface,
                contentColor = ErrorRed,
                disabledContainerColor = CardSurface,
                disabledContentColor = ErrorRed.copy(alpha = 0.6f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            if (isLoggingOut) {
                CircularProgressIndicator(
                    color = ErrorRed,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keluar (Logout)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = ErrorRed,
                )
            }
        }
    }
}

@Composable
private fun ProfileErrorState(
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
            text = "Gagal Memuat Profil",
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

private fun extractInitials(fullName: String): String {
    val parts = fullName.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    return when {
        parts.isEmpty() -> "EB"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    EcoBankTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                fullNameInput = "Budi Santoso",
                phoneInput = "081234567890",
                email = "budi.santoso@email.com",
                role = UserRole.NASABAH.value,
                isLoading = false,
            ),
            onFullNameChanged = {},
            onPhoneChanged = {},
            onSaveClick = {},
            onLogoutConfirm = {},
            onRetry = {},
            onClearMessages = {},
            onLogoutSuccess = {},
            onNavigateToDashboard = {},
            onNavigateToDeposit = {},
            onNavigateToTransactions = {},
            onNavigateToAdminDashboard = {},
        )
    }
}
