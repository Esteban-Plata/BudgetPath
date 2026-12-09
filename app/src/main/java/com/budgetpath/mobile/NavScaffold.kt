package com.budgetpath.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.budgetpath.mobile.ui.theme.*

// Each screen gets a name / "route"
private const val HOME = "home"
private const val TRANSACTIONS = "transactions"
private const val ACCOUNTS = "accounts"
private const val STATISTICS = "statistics"
private const val PROFILE = "profile"
private const val SETTINGS = "settings"
private const val PROFILE_SETTINGS = "profile_settings"
private const val SECURITY = "security"
private const val PERSONAL_DATA = "personal_data"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navigation(onLogout: () -> Unit = {}) {

    // The navController is what moves between screens
    val navController = rememberNavController()

    // Remembers which bottom tab was tapped last (0 = Home)
    var selectedTab by remember { mutableIntStateOf(0) }

    // Bottom bar tabs: the name shown, and the route it opens
    val tabNames = listOf("Home", "Transactions", "Accounts", "Statistics")
    val tabRoutes = listOf(HOME, TRANSACTIONS, ACCOUNTS, STATISTICS)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "BudgetPath",
                        fontFamily = FontFamily.Cursive,
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp
                    )
                },
                // Settings button on the left
                navigationIcon = {
                    IconButton(onClick = { navController.navigate(SETTINGS) }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                },
                // Profile button on the right
                actions = {
                    IconButton(onClick = { navController.navigate(PROFILE) }) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profile",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ScreenBackground,
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black,
                    actionIconContentColor = Color.Black
                )
            )
        },

        bottomBar = {
            NavigationBar(containerColor = BottomBarBackground) {
                tabNames.forEachIndexed { tabNumber, tabName ->

                    // Pick the icon for each tab
                    val tabIcon = if (tabNumber == 0) {
                        Icons.Outlined.Home
                    } else if (tabNumber == 1) {
                        Icons.Outlined.AttachMoney
                    } else if (tabNumber == 2) {
                        Icons.Outlined.Storage
                    } else {
                        Icons.AutoMirrored.Outlined.TrendingUp
                    }

                    NavigationBarItem(
                        selected = selectedTab == tabNumber,
                        onClick = {
                            selectedTab = tabNumber
                            navController.navigate(tabRoutes[tabNumber])
                        },
                        icon = {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = tabName
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = BottomBarIndicator
                        ),
                        label = { Text(tabName) }
                    )
                }
            }
        }

    ) { innerPadding ->

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = ScreenBackground
        ) {
            // NavHost shows the screen that matches the current route
            NavHost(
                navController = navController,
                startDestination = HOME
            ) {
                composable(HOME) {
                    Dashboard()
                }

                composable(TRANSACTIONS) {
                    PlaceholderScreen("Transactions")
                }

                composable(ACCOUNTS) {
                    PlaceholderScreen("Accounts")
                }

                composable(STATISTICS) {
                    Statistics()
                }

                composable(SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },

                    )
                }

                composable(PROFILE) {
                    ProfileHome(
                        onBack = { navController.popBackStack() },
                        onProfile = { navController.navigate(PROFILE_SETTINGS) },
                        onSecurity = { navController.navigate(SECURITY) },
                        onPersonalData = { navController.navigate(PERSONAL_DATA) }
                    )
                }

                composable(PROFILE_SETTINGS) {
                    ProfileSettings(
                        onBack = { navController.popBackStack() },
                        onDeleteAccount = { /* add a confirm dialog later */ }
                    )
                }

                composable(SECURITY) {
                    ProfileSecurity (
                        onBack = {navController.popBackStack()}
                    )
                }

                composable(PERSONAL_DATA) {
                    PlaceholderScreen("Personal Data")
                }
            }
        }
    }
}

// A simple screen that just shows a title, for screens not built yet
@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(title)
    }
}

@Preview(showBackground = true)
@Composable
fun NavigationPreview() {
    Navigation()
}