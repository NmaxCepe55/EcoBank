package com.example.ecobank.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ecobank.ui.theme.CardSurface
import com.example.ecobank.ui.theme.OutlineBorder
import com.example.ecobank.ui.theme.PrimaryGreen
import com.example.ecobank.ui.theme.TextSecondary

enum class NasabahNavTab {
    DASHBOARD,
    DEPOSIT,
    HISTORY,
    PROFILE,
}

enum class AdminNavTab {
    DASHBOARD,
    CATEGORIES,
    PROFILE,
}

@Composable
fun EcoBankNasabahBottomBar(
    selectedTab: NasabahNavTab,
    onNavigateToDashboard: () -> Unit,
    onNavigateToDeposit: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = OutlineBorder)
        NavigationBar(
            containerColor = CardSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryGreen,
                selectedTextColor = PrimaryGreen,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = Color.Transparent,
            )

            NavigationBarItem(
                selected = selectedTab == NasabahNavTab.DASHBOARD,
                onClick = { if (selectedTab != NasabahNavTab.DASHBOARD) onNavigateToDashboard() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Dashboard,
                        contentDescription = "Dashboard",
                    )
                },
                label = {
                    Text(
                        text = "Dashboard",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )

            NavigationBarItem(
                selected = selectedTab == NasabahNavTab.DEPOSIT,
                onClick = { if (selectedTab != NasabahNavTab.DEPOSIT) onNavigateToDeposit() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = "Setor",
                    )
                },
                label = {
                    Text(
                        text = "Setor",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )

            NavigationBarItem(
                selected = selectedTab == NasabahNavTab.HISTORY,
                onClick = { if (selectedTab != NasabahNavTab.HISTORY) onNavigateToHistory() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Riwayat",
                    )
                },
                label = {
                    Text(
                        text = "Riwayat",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )

            NavigationBarItem(
                selected = selectedTab == NasabahNavTab.PROFILE,
                onClick = { if (selectedTab != NasabahNavTab.PROFILE) onNavigateToProfile() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Profil",
                    )
                },
                label = {
                    Text(
                        text = "Profil",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )
        }
    }
}

@Composable
fun EcoBankAdminBottomBar(
    selectedTab: AdminNavTab,
    onNavigateToDashboard: () -> Unit,
    onNavigateToCategories: () -> Unit = {},
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = OutlineBorder)
        NavigationBar(
            containerColor = CardSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryGreen,
                selectedTextColor = PrimaryGreen,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = Color.Transparent,
            )

            NavigationBarItem(
                selected = selectedTab == AdminNavTab.DASHBOARD,
                onClick = { if (selectedTab != AdminNavTab.DASHBOARD) onNavigateToDashboard() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Dashboard,
                        contentDescription = "Dashboard",
                    )
                },
                label = {
                    Text(
                        text = "Dashboard",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )

            NavigationBarItem(
                selected = selectedTab == AdminNavTab.CATEGORIES,
                onClick = { if (selectedTab != AdminNavTab.CATEGORIES) onNavigateToCategories() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = "Kategori",
                    )
                },
                label = {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )

            NavigationBarItem(
                selected = selectedTab == AdminNavTab.PROFILE,
                onClick = { if (selectedTab != AdminNavTab.PROFILE) onNavigateToProfile() },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Profil",
                    )
                },
                label = {
                    Text(
                        text = "Profil",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = itemColors,
            )
        }
    }
}
