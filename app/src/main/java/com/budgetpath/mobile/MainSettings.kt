package com.budgetpath.mobile

import androidx.compose.foundation.*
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
import androidx.compose.material.icons.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Help
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Red
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetpath.mobile.ui.theme.CardBorder
import com.budgetpath.mobile.ui.routine

//Main Functionality
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .padding(vertical = 15.dp)
    ) {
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
                    contentDescription = "Back",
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
        SettingsCards(
            icon = routine,
            title = "Appearance",
            onClick = {

            }
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.Outlined.AttachMoney,
            title = "Currency Format",
            onClick = {}
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.Outlined.CalendarToday,
            title = "Edit Budget Length",
            onClick = {}
        )
        Spacer(modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.Outlined.Notifications,
            title = "Notifications",
            onClick = {}
        )
        Spacer (modifier = Modifier.height(15.dp))
        SettingsCards(
            icon = Icons.AutoMirrored.Outlined.Help,
            title = "Help & Support",
            onClick = {}
        )
        Spacer(modifier = Modifier.weight(1f))
        SettingsCards(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = "Log Out",
            onClick = {}
        )
    }
}

//Settings card creator
@Composable
fun SettingsCards(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    onClick : () -> Unit
) {
    val tint = when (title) {
        "Currency Format"    -> Color(0xFF0B3D2E) // Dark Green
        "Appearance"         -> Color(0xFF020202) // Almost Black
        "Edit Budget Length" -> Color(0xFF232270) // Dark Blue
        "Notifications"      -> Color(0xFFE08A00) // Orange
        "Help & Support"     -> Color(0xFF1D495B) // Dark Cyan
        else                 -> Color(0xFFFF0000)
    }
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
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
        }
    }
}
//Preview
@Preview(showBackground = true)
@Composable
fun SettingsPreview() {
    SettingsScreen()
}