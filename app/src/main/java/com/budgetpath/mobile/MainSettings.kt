package com.budgetpath.mobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.budgetpath.mobile.ui.routine
import com.budgetpath.mobile.ui.theme.CardBackground
import com.budgetpath.mobile.ui.theme.CardBorder

// Main screen
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("budgetpath_settings", Context.MODE_PRIVATE)
    }

    // saved settings (loaded from prefs when the screen opens)
    var appearance by remember { mutableStateOf(prefs.getString("appearance", "System") ?: "System") }
    var currency by remember { mutableStateOf(prefs.getString("currency", "USD ($)") ?: "USD ($)") }
    var budgetLength by remember { mutableStateOf(prefs.getString("budget_length", "Monthly") ?: "Monthly") }
    var budgetTotal by remember { mutableStateOf(prefs.getFloat("budget_total", 0f)) }


    var openDialog by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 15.dp)
    ) {
        // Top bar: back button + title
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

        // Cards
        SettingsCards(
            icon = routine,
            title = "Appearance",
            value = appearance,
            onClick = { openDialog = "appearance" }
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.Outlined.AttachMoney,
            title = "Currency Format",
            value = currency,
            onClick = { openDialog = "currency" }
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = "Edit Budget",
            value = if (budgetTotal > 0f) "$" + budgetTotal.toString() else "Not set",
            onClick = { openDialog = "budget" }
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.Outlined.CalendarToday,
            title = "Edit Budget Length",
            value = budgetLength,
            onClick = { openDialog = "length" }
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.AutoMirrored.Outlined.Help,
            title = "Help & Support",
            onClick = { openDialog = "help" }
        )
        Spacer(modifier = Modifier.weight(1f))
        SettingsCards(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = "Log Out",
            onClick = { openDialog = "logout" }
        )
    }

    // Dialogs shown when clicking on respective card
    if (openDialog == "appearance") {
        ChoiceDialog(
            title = "Appearance",
            options = listOf("System", "Light", "Dark"),
            selected = appearance,
            onSelect = { choice ->
                appearance = choice
                prefs.edit().putString("appearance", choice).apply()
                openDialog = ""
            },
            onCancel = { openDialog = "" }
        )
    }

    if (openDialog == "currency") {
        ChoiceDialog(
            title = "Currency Format",
            options = listOf("USD ($)", "EUR (€)", "GBP (£)", "MXN ($)"),
            selected = currency,
            onSelect = { choice ->
                currency = choice
                prefs.edit().putString("currency", choice).apply()
                openDialog = ""
            },
            onCancel = { openDialog = "" }
        )
    }

    if (openDialog == "length") {
        ChoiceDialog(
            title = "Budget Length",
            options = listOf("Weekly", "Biweekly", "Monthly"),
            selected = budgetLength,
            onSelect = { choice ->
                budgetLength = choice
                prefs.edit().putString("budget_length", choice).apply()
                openDialog = ""
            },
            onCancel = { openDialog = "" }
        )
    }

    if (openDialog == "budget") {
        InputDialog(
            title = "Edit Budget",
            label = "Amount",
            placeholder = "\$XX.xx",
            keyboardType = KeyboardType.Decimal,
            confirmText = "Save Budget",
            onConfirm = { text ->
                val amountNumber = text.toDoubleOrNull()
                // only save if it's a number bigger than 0
                if (amountNumber != null && amountNumber > 0) {
                    budgetTotal = amountNumber.toFloat()
                    prefs.edit().putFloat("budget_total", amountNumber.toFloat()).apply()
                    openDialog = ""
                }
            },
            onCancel = { openDialog = "" }
        )
    }

    if (openDialog == "help") {
        ConfirmDialog(
            title = "Help & Support",
            message = "Having trouble? Send us an email and we'll get back to you.",
            confirmText = "Email Support",
            onConfirm = {
                val intent = Intent(Intent.ACTION_SENDTO)
                intent.data = Uri.parse("mailto:support@budgetpath.com") // change to your email
                intent.putExtra(Intent.EXTRA_SUBJECT, "BudgetPath Support")
                context.startActivity(intent)
                openDialog = ""
            },
            onCancel = { openDialog = "" }
        )
    }

    if (openDialog == "logout") {
        ConfirmDialog(
            title = "Log Out",
            message = "Are you sure you want to log out?",
            confirmText = "Log Out",
            onConfirm = {
                openDialog = ""
                onLogout()
            },
            onCancel = { openDialog = "" }
        )
    }
}

// Settings card creator
@Composable
fun SettingsCards(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    value: String = "",
    onClick: () -> Unit
) {
    val tint = when (title) {
        "Currency Format"    -> Color(0xFF0B3D2E) // Dark Green
        "Appearance"         -> Color(0xFF020202) // Almost Black
        "Edit Budget"        -> Color(0xFF6A1B9A) // Purple
        "Edit Budget Length" -> Color(0xFF232270) // Dark Blue
        "Notifications"      -> Color(0xFFE08A00) // Orange
        "Help & Support"     -> Color(0xFF1D495B) // Dark Cyan
        else                 -> Color(0xFFFF0000) // Red (Log Out)
    }
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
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
            if (value != "") {
                Text(text = value, fontSize = 16.sp)
            }
        }
    }
}

// Preview
@Preview(showBackground = true)
@Composable
fun SettingsPreview() {
    SettingsScreen()
}