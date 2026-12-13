package com.example.ecobank.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ecobank.data.model.UserRole
import com.example.ecobank.di.AppViewModelProvider
import com.example.ecobank.feature.auth.AuthViewModel
import com.example.ecobank.feature.auth.LoginScreen
import com.example.ecobank.feature.auth.RegisterScreen
import com.example.ecobank.feature.dashboard.AdminDashboardScreen
import com.example.ecobank.feature.dashboard.AdminVerifyScreen
import com.example.ecobank.feature.dashboard.AdminViewModel
import com.example.ecobank.feature.dashboard.DashboardScreen
import com.example.ecobank.feature.dashboard.DashboardViewModel
import com.example.ecobank.feature.dashboard.ProfileScreen
import com.example.ecobank.feature.dashboard.ProfileViewModel
import com.example.ecobank.feature.dashboard.admin.WasteCategoryScreen
import com.example.ecobank.feature.dashboard.admin.WasteCategoryViewModel
import com.example.ecobank.feature.deposit.DepositHistoryScreen
import com.example.ecobank.feature.deposit.DepositHistoryViewModel
import com.example.ecobank.feature.deposit.DepositScreen
import com.example.ecobank.feature.deposit.DepositViewModel
import com.example.ecobank.feature.support.SupportScreen
import com.example.ecobank.feature.support.SupportViewModel
import com.example.ecobank.feature.transaction.TransactionDetailScreen
import com.example.ecobank.feature.transaction.TransactionScreen
import com.example.ecobank.feature.transaction.TransactionViewModel
import com.example.ecobank.ui.components.LoadingIndicator

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Login.route,
    authViewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    if (authUiState.isCheckingSession) {
        LoadingIndicator(modifier = modifier)
        return
    }

    LaunchedEffect(authUiState.currentUserProfile) {
        val profile = authUiState.currentUserProfile
        if (profile != null) {
            val destination = if (profile.userRole == UserRole.ADMIN) {
                Screen.AdminDashboard.route
            } else {
                Screen.Dashboard.route
            }
            navController.navigate(destination) {
                popUpTo(Screen.Login.route) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        // Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                uiState = authUiState,
                onEmailChanged = authViewModel::onEmailChanged,
                onPasswordChanged = authViewModel::onPasswordChanged,
                onTogglePasswordVisibility = authViewModel::togglePasswordVisibility,
                onLoginClick = { authViewModel.login() },
                onNavigateToRegister = {
                    authViewModel.clearErrorMessages()
                    navController.navigate(Screen.Register.route)
                },
            )
        }

        // Register Screen
        composable(Screen.Register.route) {
            RegisterScreen(
                uiState = authUiState,
                onFullNameChanged = authViewModel::onFullNameChanged,
                onEmailChanged = authViewModel::onEmailChanged,
                onPhoneChanged = authViewModel::onPhoneChanged,
                onPasswordChanged = authViewModel::onPasswordChanged,
                onConfirmPasswordChanged = authViewModel::onConfirmPasswordChanged,
                onTogglePasswordVisibility = authViewModel::togglePasswordVisibility,
                onToggleConfirmPasswordVisibility = authViewModel::toggleConfirmPasswordVisibility,
                onRegisterClick = { authViewModel.register() },
                onNavigateToLogin = {
                    authViewModel.clearErrorMessages()
                    navController.navigateUp()
                },
            )
        }

        // Dashboard Nasabah
        composable(Screen.Dashboard.route) {
            val dashboardViewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val dashboardUiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
            DashboardScreen(
                uiState = dashboardUiState,
                onRefresh = dashboardViewModel::refreshDashboard,
                onPullToRefresh = dashboardViewModel::onPullToRefresh,
                onNavigateToDeposit = {
                    navController.navigate(Screen.Deposit.route)
                },
                onNavigateToTransactions = {
                    navController.navigate(Screen.DepositHistory.route)
                },
                onNavigateToTransactionHistory = {
                    navController.navigate(Screen.Transaction.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateToTransactionDetail = { depositId ->
                    navController.navigate(Screen.TransactionDetail.createRoute(depositId))
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToSupport = {
                    navController.navigate(Screen.Support.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        // Setor Sampah (Deposit)
        composable(Screen.Deposit.route) {
            val depositViewModel: DepositViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val depositUiState by depositViewModel.uiState.collectAsStateWithLifecycle()
            DepositScreen(
                uiState = depositUiState,
                onCategorySelected = depositViewModel::onCategorySelected,
                onWeightChanged = depositViewModel::onWeightInputChanged,
                onImageSelected = depositViewModel::onImageSelected,
                onNotesChanged = depositViewModel::onNotesChanged,
                onRetryLoadCategories = depositViewModel::loadActiveCategories,
                onSubmitClick = depositViewModel::submitDeposit,
                onConsumeSuccess = depositViewModel::consumeSuccess,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onDepositSubmitted = {
                    navController.popBackStack()
                },
            )
        }

        // Riwayat Setoran (Deposit History)
        composable(Screen.DepositHistory.route) {
            val depositHistoryViewModel: DepositHistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val depositHistoryUiState by depositHistoryViewModel.uiState.collectAsStateWithLifecycle()

            DepositHistoryScreen(
                uiState = depositHistoryUiState,
                onFilterSelected = depositHistoryViewModel::onFilterSelected,
                onRefresh = depositHistoryViewModel::loadUserDeposits,
                onPullToRefresh = depositHistoryViewModel::onPullToRefresh,
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToDeposit = {
                    navController.navigate(Screen.Deposit.route)
                },
                onNavigateToDetail = { depositId ->
                    navController.navigate(Screen.TransactionDetail.createRoute(depositId))
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
            )
        }

        // Riwayat Transaksi (Mutasi Saldo Masuk)
        composable(Screen.Transaction.route) {
            val transactionViewModel: TransactionViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val transactionUiState by transactionViewModel.uiState.collectAsStateWithLifecycle()

            TransactionScreen(
                uiState = transactionUiState,
                onEvent = transactionViewModel::onEvent,
                onNavigateBack = {
                    navController.navigateUp()
                },
                onTransactionClick = { depositId ->
                    navController.navigate(Screen.TransactionDetail.createRoute(depositId))
                },
            )
        }

        // Detail Setoran
        composable(
            route = Screen.TransactionDetail.route,
            arguments = listOf(navArgument("depositId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val depositId = backStackEntry.arguments?.getString("depositId") ?: ""
            val depositHistoryViewModel: DepositHistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val depositHistoryUiState by depositHistoryViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(depositId) {
                depositHistoryViewModel.loadDepositDetail(depositId)
            }

            TransactionDetailScreen(
                uiState = depositHistoryUiState,
                onRetry = { depositHistoryViewModel.loadDepositDetail(depositId) },
                onNavigateBack = {
                    navController.navigateUp()
                },
            )
        }

        // Profil User (Reusable Nasabah & Admin)
        composable(Screen.Profile.route) {
            val profileViewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()

            ProfileScreen(
                uiState = profileUiState,
                onFullNameChanged = profileViewModel::onFullNameChanged,
                onPhoneChanged = profileViewModel::onPhoneChanged,
                onSaveClick = profileViewModel::saveProfile,
                onLogoutConfirm = profileViewModel::logout,
                onRetry = profileViewModel::loadProfile,
                onClearMessages = profileViewModel::clearMessages,
                onLogoutSuccess = {
                    authViewModel.clearSessionState()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToDeposit = {
                    navController.navigate(Screen.Deposit.route)
                },
                onNavigateToTransactions = {
                    navController.navigate(Screen.DepositHistory.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateToAdminDashboard = {
                    navController.navigate(Screen.AdminDashboard.route) {
                        popUpTo(Screen.AdminDashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToAdminCategories = {
                    navController.navigate(Screen.AdminWasteCategories.route) {
                        popUpTo(Screen.AdminDashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToSupport = {
                    navController.navigate(Screen.Support.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        // Laporan Kendala (Support Tickets - Nasabah & Admin)
        composable(Screen.Support.route) {
            val currentProfile = authUiState.currentUserProfile
            if (currentProfile == null) {
                LaunchedEffect(Unit) {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                return@composable
            }

            val supportViewModel: SupportViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val supportUiState by supportViewModel.uiState.collectAsStateWithLifecycle()

            SupportScreen(
                uiState = supportUiState,
                onEvent = supportViewModel::onEvent,
                onNavigateBack = {
                    navController.navigateUp()
                },
            )
        }

        // Dashboard Admin
        composable(Screen.AdminDashboard.route) {
            val adminViewModel: AdminViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val adminUiState by adminViewModel.uiState.collectAsStateWithLifecycle()

            AdminDashboardScreen(
                uiState = adminUiState,
                onRefresh = { adminViewModel.loadAdminDeposits(isRefresh = false) },
                onPullToRefresh = { adminViewModel.loadAdminDeposits(isRefresh = true) },
                onFilterSelected = adminViewModel::onFilterSelected,
                onNavigateToVerify = { depositId ->
                    navController.navigate(Screen.AdminVerify.createRoute(depositId))
                },
                onNavigateToCategories = {
                    navController.navigate(Screen.AdminWasteCategories.route) {
                        popUpTo(Screen.AdminDashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToSupport = {
                    navController.navigate(Screen.Support.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        // Admin Manajemen Kategori Sampah (Role-Guarded: role == "admin")
        composable(Screen.AdminWasteCategories.route) {
            val currentRole = authUiState.currentUserProfile?.userRole
            if (currentRole != UserRole.ADMIN) {
                LaunchedEffect(currentRole) {
                    val fallbackRoute = if (currentRole != null) {
                        Screen.Dashboard.route
                    } else {
                        Screen.Login.route
                    }
                    navController.navigate(fallbackRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                return@composable
            }

            val wasteCategoryViewModel: WasteCategoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val wasteCategoryUiState by wasteCategoryViewModel.uiState.collectAsStateWithLifecycle()

            WasteCategoryScreen(
                uiState = wasteCategoryUiState,
                onEvent = wasteCategoryViewModel::onEvent,
                onNavigateToDashboard = {
                    navController.navigate(Screen.AdminDashboard.route) {
                        popUpTo(Screen.AdminDashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        // Admin Verifikasi Setoran
        composable(
            route = Screen.AdminVerify.route,
            arguments = listOf(navArgument("depositId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val depositId = backStackEntry.arguments?.getString("depositId") ?: ""
            val adminViewModel: AdminViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val adminUiState by adminViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(depositId) {
                adminViewModel.loadDepositDetail(depositId)
            }

            AdminVerifyScreen(
                uiState = adminUiState,
                onNotesChanged = adminViewModel::onNotesChanged,
                onAppendQuickNote = adminViewModel::appendQuickNote,
                onApproveClick = { adminViewModel.approveDeposit(depositId) },
                onRejectClick = { adminViewModel.rejectDeposit(depositId) },
                onRetry = { adminViewModel.loadDepositDetail(depositId) },
                onClearMessages = adminViewModel::clearMessages,
                onNavigateBack = {
                    navController.navigateUp()
                },
            )
        }
    }
}
