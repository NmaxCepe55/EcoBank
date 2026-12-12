package com.example.ecobank.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ecobank.EcoBankApp
import com.example.ecobank.feature.auth.AuthViewModel
import com.example.ecobank.feature.dashboard.AdminViewModel
import com.example.ecobank.feature.dashboard.DashboardViewModel
import com.example.ecobank.feature.dashboard.ProfileViewModel
import com.example.ecobank.feature.dashboard.admin.WasteCategoryViewModel
import com.example.ecobank.feature.deposit.DepositHistoryViewModel
import com.example.ecobank.feature.deposit.DepositViewModel
import com.example.ecobank.feature.support.SupportViewModel
import com.example.ecobank.feature.transaction.TransactionViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            AuthViewModel(
                authRepository = ecoBankApplication().container.authRepository,
            )
        }
        initializer {
            DashboardViewModel(
                profileRepository = ecoBankApplication().container.profileRepository,
                wasteRepository = ecoBankApplication().container.wasteRepository,
                transactionRepository = ecoBankApplication().container.transactionRepository,
            )
        }
        initializer {
            val app = ecoBankApplication()
            DepositViewModel(
                application = app,
                wasteRepository = app.container.wasteRepository,
                authRepository = app.container.authRepository,
            )
        }
        initializer {
            DepositHistoryViewModel(
                wasteRepository = ecoBankApplication().container.wasteRepository,
            )
        }
        initializer {
            TransactionViewModel(
                transactionRepository = ecoBankApplication().container.transactionRepository,
            )
        }
        initializer {
            ProfileViewModel(
                profileRepository = ecoBankApplication().container.profileRepository,
                authRepository = ecoBankApplication().container.authRepository,
            )
        }
        initializer {
            AdminViewModel(
                wasteRepository = ecoBankApplication().container.wasteRepository,
            )
        }
        initializer {
            WasteCategoryViewModel(
                wasteCategoryRepository = ecoBankApplication().container.wasteCategoryRepository,
            )
        }
        initializer {
            SupportViewModel(
                supportTicketRepository = ecoBankApplication().container.supportTicketRepository,
                profileRepository = ecoBankApplication().container.profileRepository,
            )
        }
    }
}

fun CreationExtras.ecoBankApplication(): EcoBankApp =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EcoBankApp)
