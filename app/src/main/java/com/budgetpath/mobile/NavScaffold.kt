
package com.budgetpath.mobile

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.budgetpath.mobile.ui.theme.*

// Routes
private const val HOME = "home"
private const val TRANSACTIONS = "transactions"
private const val ACCOUNTS = "accounts"
private const val STATISTICS = "statistics"
private const val PROFILE = "profile"
private const val SETTINGS = "settings"
private const val PROFILE_SETTINGS = "profile_settings"
private const val SECURITY = "security"

// Detail pages slide in from the right
private val detailRoutes = listOf(
    SETTINGS,
    PROFILE,
    PROFILE_SETTINGS,
    SECURITY
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navigation(
    username: String = "",
    email: String = "",
    onUsernameChange: (String) -> Unit = {},
    onEmailChange: (String, String) -> Unit = { _, _ -> },
    onDeleteAccount: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val navController = rememberNavController()

    // Keep transactions when changing tabs
    val transactions = remember {
        mutableStateListOf<Transaction>().apply {
            addAll(sampleTransactions)
        }
    }

    // Track spending
    var spent by remember {
        mutableDoubleStateOf(sampleTotal - sampleRemaining)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Bottom navigation tabs
    val tabNames = listOf(
        "Home",
        "Transactions",
        "Accounts",
        "Statistics"
    )

    val tabRoutes = listOf(
        HOME,
        TRANSACTIONS,
        ACCOUNTS,
        STATISTICS
    )

    // Open Settings
    val openSettings: () -> Unit = {
        navController.navigate(SETTINGS) {
            launchSingleTop = true
        }
    }

    // Open Profile
    val openProfile: () -> Unit = {
        navController.navigate(PROFILE) {
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = ScreenBackground,

        bottomBar = {
            NavigationBar(
                containerColor = BottomBarBackground
            ) {
                tabNames.forEachIndexed { index, name ->

                    val tabIcon = when (index) {
                        0 -> Icons.Outlined.Home
                        1 -> Icons.Outlined.AttachMoney
                        2 -> Icons.Outlined.Storage
                        else -> Icons.AutoMirrored.Outlined.TrendingUp
                    }

                    NavigationBarItem(
                        selected = currentRoute == tabRoutes[index],

                        onClick = {
                            val route = tabRoutes[index]

                            if (currentRoute != route) {
                                if (route == HOME) {
                                    navController.popBackStack(HOME, false)
                                } else {
                                    navController.navigate(route) {
                                        popUpTo(HOME)
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },

                        icon = {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = name
                            )
                        },

                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = BottomBarIndicator
                        ),

                        label = {
                            Text(name)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            color = ScreenBackground
        ) {

            NavHost(
                navController = navController,
                startDestination = HOME,

                enterTransition = {
                    if (targetState.destination.route in detailRoutes) {
                        slideInHorizontally(tween(300)) { width ->
                            width
                        }
                    } else {
                        fadeIn(tween(200))
                    }
                },

                exitTransition = {
                    if (targetState.destination.route in detailRoutes) {
                        ExitTransition.None
                    } else {
                        fadeOut(tween(200))
                    }
                },

                popEnterTransition = {
                    if (initialState.destination.route in detailRoutes) {
                        EnterTransition.None
                    } else {
                        fadeIn(tween(200))
                    }
                },

                popExitTransition = {
                    if (initialState.destination.route in detailRoutes) {
                        slideOutHorizontally(tween(300)) { width ->
                            width
                        }
                    } else {
                        fadeOut(tween(200))
                    }
                }

            ) {

                // Home
                composable(HOME) {
                    MainPage(
                        onSettings = openSettings,
                        onProfile = openProfile
                    ) {
                        Dashboard(
                            transactions = transactions,
                            spent = spent,
                            onSpentChange = { newSpent ->
                                spent = newSpent
                            }
                        )
                    }
                }

                // Transactions
                composable(TRANSACTIONS) {
                    MainPage(
                        onSettings = openSettings,
                        onProfile = openProfile
                    ) {
                        TransactionLogPage(transactions = transactions)
                    }
                }

                // Accounts
                composable(ACCOUNTS) {
                    MainPage(
                        onSettings = openSettings,
                        onProfile = openProfile
                    ) {
                        AccountsPage(userKey = email.ifBlank { username })
                    }
                }

                // Statistics
                composable(STATISTICS) {
                    MainPage(
                        onSettings = openSettings,
                        onProfile = openProfile
                    ) {
                        Statistics()
                    }
                }

                // Settings
                composable(SETTINGS) {
                    DetailPage {
                        SettingsScreen(
                            onBack = {
                                navController.popBackStack()
                            },
                            onLogout = {
                                // MainActivity handles logout
                                onLogout()
                            }
                        )
                    }
                }

                // Profile
                composable(PROFILE) {
                    DetailPage {
                        ProfileHome(
                            name = username.ifEmpty { "[Name]" },
                            email = email.ifEmpty { "Email" },
                            onLogout = onLogout,
                            onBack = {
                                navController.popBackStack()
                            },
                            onProfile = {
                                navController.navigate(PROFILE_SETTINGS)
                            },
                            onSecurity = {
                                navController.navigate(SECURITY)
                            }
                        )
                    }
                }

                // Profile settings
                composable(PROFILE_SETTINGS) {
                    DetailPage {
                        ProfileSettings(
                            username = username,
                            email = email,
                            onUsernameChange = onUsernameChange,
                            onEmailChange = onEmailChange,
                            onBack = {
                                navController.popBackStack()
                            },
                            onDeleteAccount = onDeleteAccount
                        )
                    }
                }

                // Security
                composable(SECURITY) {
                    DetailPage {
                        ProfileSecurity(
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}

// Header
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopBar(
    onSettings: () -> Unit,
    onProfile: () -> Unit
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = "BudgetPath",
                fontFamily = FontFamily.Cursive,
                fontWeight = FontWeight.Bold,
                fontSize = 35.sp
            )
        },

        navigationIcon = {
            IconButton(onClick = onSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(32.dp)
                )
            }
        },

        actions = {
            IconButton(onClick = onProfile) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    modifier = Modifier.size(32.dp)
                )
            }
        },

        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = ScreenBackground,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

// Main page layout
@Composable
private fun MainPage(
    onSettings: () -> Unit,
    onProfile: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        MainTopBar(
            onSettings = onSettings,
            onProfile = onProfile
        )

        Box(
            modifier = Modifier.weight(1f)
        ) {
            content()
        }
    }
}

// Detail page layout
@Composable
private fun DetailPage(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        content()
    }
}

// Placeholder pages
@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(title)
    }
}

// Preview
@Preview(showBackground = true)
@Composable
fun NavigationPreview() {
    Navigation(
        username = "test"
    )
}
