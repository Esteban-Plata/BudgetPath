
package com.budgetpath.mobile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Help
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetpath.mobile.ui.*
import com.budgetpath.mobile.ui.routine
import com.budgetpath.mobile.ui.theme.CardBackground
import com.budgetpath.mobile.ui.theme.CardBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val api = remember { AuthApi() }
    val scope = rememberCoroutineScope()

    var openDialog by remember { mutableStateOf("") }

    // Save settings
    fun saveSettings() {
        scope.launch {
            withContext(Dispatchers.IO) {
                api.saveSettings(
                    appearance = AppSettings.appearance,
                    currency = AppSettings.currency,
                    budgetLength = AppSettings.budgetLength,
                    budgetTotal = AppSettings.budgetTotal
                )
            }
        }
    }

    // Load settings
    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            api.getSettings()
        }

        if (result.successful && result.settings != null) {
            AppSettings.updateAppearance(result.settings.appearance)
            AppSettings.updateCurrency(result.settings.currency)
            AppSettings.updateBudgetLength(result.settings.budgetLength)
            AppSettings.updateBudgetTotal(result.settings.budgetTotal)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 15.dp)
    ) {

        // Top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }

            Text(
                text = "Settings",
                fontSize = 40.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Appearance
        SettingsCards(
            icon = routine,
            title = "Appearance",
            value = AppSettings.appearance,
            onClick = {
                openDialog = "appearance"
            }
        )

        Spacer(modifier = Modifier.height(15.dp))

        // Currency
        SettingsCards(
            icon = Icons.Outlined.AttachMoney,
            title = "Currency Format",
            value = AppSettings.currency,
            onClick = {
                openDialog = "currency"
            }
        )

        Spacer(modifier = Modifier.height(15.dp))

        // Budget
        SettingsCards(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = "Edit Budget",
            value = if (AppSettings.budgetTotal > 0.0) {
                AppSettings.currencySymbol +
                        String.format(
                            Locale.US,
                            "%.2f",
                            AppSettings.budgetTotal
                        )
            } else {
                "Not set"
            },
            onClick = {
                openDialog = "budget"
            }
        )

        Spacer(modifier = Modifier.height(15.dp))

        // Budget length
        SettingsCards(
            icon = Icons.Outlined.CalendarToday,
            title = "Budget Length",
            value = AppSettings.budgetLength,
            onClick = {
                openDialog = "length"
            }
        )

        Spacer(modifier = Modifier.height(15.dp))

        // Help
        SettingsCards(
            icon = Icons.AutoMirrored.Outlined.Help,
            title = "Help & Support",
            onClick = {
                openDialog = "help"
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        // Logout
        SettingsCards(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = "Log Out",
            onClick = {
                openDialog = "logout"
            }
        )
    }

    // Appearance dialog
    if (openDialog == "appearance") {
        ChoiceDialog(
            title = "Appearance",
            options = listOf("System", "Light", "Dark"),
            selected = AppSettings.appearance,
            onSelect = { choice ->
                AppSettings.updateAppearance(choice)
                saveSettings()
                openDialog = ""
            },
            onCancel = {
                openDialog = ""
            }
        )
    }

    // Currency dialog
    if (openDialog == "currency") {
        ChoiceDialog(
            title = "Currency Format",
            options = listOf(
                "USD ($)",
                "EUR (€)",
                "GBP (£)",
                "MXN ($)"
            ),
            selected = AppSettings.currency,
            onSelect = { choice ->
                AppSettings.updateCurrency(choice)
                saveSettings()
                openDialog = ""
            },
            onCancel = {
                openDialog = ""
            }
        )
    }

    // Budget length dialog
    if (openDialog == "length") {
        ChoiceDialog(
            title = "Budget Length",
            options = listOf("Weekly", "Biweekly", "Monthly"),
            selected = AppSettings.budgetLength,
            onSelect = { choice ->
                AppSettings.updateBudgetLength(choice)
                saveSettings()
                openDialog = ""
            },
            onCancel = {
                openDialog = ""
            }
        )
    }

    // Budget dialog
    if (openDialog == "budget") {
        InputDialog(
            title = "Edit Budget",
            label = "Amount",
            placeholder = "\$XX.xx",
            keyboardType = KeyboardType.Decimal,
            confirmText = "Save Budget",
            onConfirm = { text ->
                val amount = text.toDoubleOrNull()

                if (amount != null && amount > 0) {
                    AppSettings.updateBudgetTotal(amount)
                    saveSettings()
                    openDialog = ""
                }
            },
            onCancel = {
                openDialog = ""
            }
        )
    }

    // Help dialog
    if (openDialog == "help") {
        ConfirmDialog(
            title = "Help & Support",
            message = "Having trouble? Send us an email and we'll get back to you.",
            confirmText = "Email Support",
            onConfirm = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:support@budgetpath.com")
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        "BudgetPath Support"
                    )
                }

                context.startActivity(intent)
                openDialog = ""
            },
            onCancel = {
                openDialog = ""
            }
        )
    }

    // Logout dialog
    if (openDialog == "logout") {
        ConfirmDialog(
            title = "Log Out",
            message = "Are you sure you want to log out?",
            confirmText = "Log Out",
            onConfirm = {
                openDialog = ""
                onLogout()
            },
            onCancel = {
                openDialog = ""
            }
        )
    }
}

// Settings card
@Composable
fun SettingsCards(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    value: String = "",
    onClick: () -> Unit
) {
    val tint = when (title) {
        "Currency Format" -> Color(0xFF0B3D2E)
        "Appearance" -> Color(0xFF020202)
        "Edit Budget" -> Color(0xFF6A1B9A)
        "Budget Length" -> Color(0xFF232270)
        "Notifications" -> Color(0xFFE08A00)
        "Help & Support" -> Color(0xFF1D495B)
        else -> Color(0xFFFF0000)
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardBackground
        ),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 20.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(32.dp))

            Text(
                text = title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    fontSize = 16.sp
                )
            }
        }
    }
}

// Preview
@Preview(showBackground = true)
@Composable
fun SettingsPreview() {
    SettingsScreen(
        onLogout = {}
    )
}
