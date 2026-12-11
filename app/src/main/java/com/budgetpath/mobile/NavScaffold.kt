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
import androidx.compose.ui.graphics.Color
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

// pages slide in from the right
private val detailRoutes = listOf(SETTINGS, PROFILE, PROFILE_SETTINGS, SECURITY, PERSONAL_DATA)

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

    // The navController is what moves between screens
    val navController = rememberNavController()

    // Screen displayed now
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Bottom bar tabs: the name shown, and the route it opens
    val tabNames = listOf("Home", "Transactions", "Accounts", "Statistics")
    val tabRoutes = listOf(HOME, TRANSACTIONS, ACCOUNTS, STATISTICS)

    // Header button functionality
    val openSettings: () -> Unit = {
        navController.navigate(SETTINGS) { launchSingleTop = true }
    }
    val openProfile: () -> Unit = {
        navController.navigate(PROFILE) { launchSingleTop = true }
    }

    Scaffold(
        containerColor = ScreenBackground,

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
                        // highlighted when this tab's page is the one showing
                        selected = currentRoute == tabRoutes[tabNumber],
                        onClick = {
                            val route = tabRoutes[tabNumber]

                            // do nothing if you are already on this page
                            if (currentRoute != route) {
                                if (route == HOME) {
                                    // go back to Home, closing any pages on top of it
                                    navController.popBackStack(HOME, false)
                                } else {
                                    navController.navigate(route) {
                                        // closes Settings/Profile pages and other tabs first
                                        popUpTo(HOME)
                                        launchSingleTop = true
                                    }
                                }
                            }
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
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            color = ScreenBackground
        ) {
            // NavHost shows the screen that matches the current route
            NavHost(
                navController = navController,
                startDestination = HOME,

                // Opening a page: detail pages slide in, main pages fade in
                enterTransition = {
                    if (targetState.destination.route in detailRoutes) {
                        slideInHorizontally(tween(300)) { fullWidth -> fullWidth }
                    } else {
                        fadeIn(tween(200))
                    }
                },
                // The page underneath stays still while a detail page slides over it
                exitTransition = {
                    if (targetState.destination.route in detailRoutes) {
                        ExitTransition.None
                    } else {
                        fadeOut(tween(200))
                    }
                },
                // Going back: the page underneath was never moved
                popEnterTransition = {
                    if (initialState.destination.route in detailRoutes) {
                        EnterTransition.None
                    } else {
                        fadeIn(tween(200))
                    }
                },
                // Going back: detail pages slide out to the right
                popExitTransition = {
                    if (initialState.destination.route in detailRoutes) {
                        slideOutHorizontally(tween(300)) { fullWidth -> fullWidth }
                    } else {
                        fadeOut(tween(200))
                    }
                }
            ) {
                // Main Pages
                composable(HOME) {
                    MainPage(onSettings = openSettings, onProfile = openProfile) {
                        Dashboard()
                    }
                }

                composable(TRANSACTIONS) {
                    MainPage(onSettings = openSettings, onProfile = openProfile) {
                        PlaceholderScreen("Transactions")
                    }
                }

                composable(ACCOUNTS) {
                    MainPage(onSettings = openSettings, onProfile = openProfile) {
                        PlaceholderScreen("Accounts")
                    }
                }

                composable(STATISTICS) {
                    MainPage(onSettings = openSettings, onProfile = openProfile) {
                        Statistics()
                    }
                }

                // Secondary pages
                composable(SETTINGS) {
                    DetailPage {
                        SettingsScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(PROFILE) {
                    DetailPage {
                        ProfileHome(
                            name = username.ifEmpty { "[Name]" },
                            email = email.ifEmpty { "Email" },
                            onLogout = onLogout,
                            onBack = { navController.popBackStack() },
                            onProfile = { navController.navigate(PROFILE_SETTINGS) },
                            onSecurity = { navController.navigate(SECURITY) },
                            onPersonalData = { navController.navigate(PERSONAL_DATA) }
                        )
                    }
                }

                composable(PROFILE_SETTINGS) {
                    DetailPage {
                        ProfileSettings(
                            username = username,
                            email = email,
                            onUsernameChange = onUsernameChange,
                            onEmailChange = onEmailChange,
                            onBack = { navController.popBackStack() },
                            onDeleteAccount = onDeleteAccount
                        )
                    }
                }

                composable(SECURITY) {
                    DetailPage {
                        ProfileSecurity(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(PERSONAL_DATA) {
                    DetailPage {
                        PlaceholderScreen("Personal Data")
                    }
                }
            }
        }
    }
}

// The header with the settings and profile buttons
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopBar(onSettings: () -> Unit, onProfile: () -> Unit) {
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
            IconButton(onClick = onSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        // Profile button on the right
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
        MainTopBar(onSettings = onSettings, onProfile = onProfile)
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}


@Composable
private fun DetailPage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        content()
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
    Navigation(
        username = "test"
    )
}