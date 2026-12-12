package com.example.ecobank.navigation

/**
 * Route definitions for EcoBank app navigation.
 */
sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Dashboard : Screen("dashboard")
    data object Deposit : Screen("deposit")
    data object DepositHistory : Screen("deposit/history")
    data object Transaction : Screen("transaction/history")
    data object TransactionDetail : Screen("transaction/detail/{depositId}") {
        fun createRoute(depositId: String) = "transaction/detail/$depositId"
    }
    data object Profile : Screen("profile")
    data object Support : Screen("support")
    data object AdminDashboard : Screen("admin/dashboard")
    data object AdminWasteCategories : Screen("admin/categories")
    data object AdminVerify : Screen("admin/verify/{depositId}") {
        fun createRoute(depositId: String) = "admin/verify/$depositId"
    }
}
