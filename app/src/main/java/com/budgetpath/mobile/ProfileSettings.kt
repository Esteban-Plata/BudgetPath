package com.budgetpath.mobile

import com.budgetpath.mobile.ui.theme.TextPrimary
import com.budgetpath.mobile.ui.theme.CardBackground
import com.budgetpath.mobile.ui.theme.ScreenBackground
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetpath.mobile.ui.theme.CardBorder

// Which field is being edited right now (null = none)
enum class ProfileField { Username, Email, Phone }

@Composable
fun ProfileSettings(
    username: String = "",
    email: String = "",
    onUsernameChange: (String) -> Unit = {},
    onEmailChange: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit = {},
    onDeleteAccount: () -> Unit = {}
) {
    var phone by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<ProfileField?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .statusBarsPadding()
            .padding(bottom = 16.dp)
    ) {
        // Header: back arrow + centered title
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
                text = "Profile",
                fontSize = 40.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileSettingsCard(
                title = "Name",
                value = username,
                placeholder = "[name]",
                onClick = { editing = ProfileField.Username }
            )
            ProfileSettingsCard(
                title = "Email",
                value = email,
                placeholder = "[email]",
                onClick = { editing = ProfileField.Email }
            )
            ProfileSettingsCard(
                title = "Phone",
                value = phone,
                placeholder = "",
                onClick = { editing = ProfileField.Phone }
            )
        }

        // Pushes the delete card to the bottom
        Spacer(modifier = Modifier.weight(1f))

        Card(
            onClick = { showDeleteDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Text(
                text = "DELETE ACCOUNT",
                color = Color(0xFFE03131),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                textDecoration = TextDecoration.Underline,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp)
            )
        }
    }

    // The pop-ups. They only show when "editing" or "showDeleteDialog" is set.
    when {
        editing == ProfileField.Username -> {
            EditFieldDialog(
                title = "Change name",
                label = "Name",
                initialValue = username,
                onConfirm = { newName ->
                    onUsernameChange(newName)
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
        editing == ProfileField.Email -> {
            ChangeEmailDialog(
                initialEmail = email,
                onConfirm = { newEmail, password ->
                    onEmailChange(newEmail, password)
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
        editing == ProfileField.Phone -> {
            EditFieldDialog(
                title = "Change phone",
                label = "Phone",
                initialValue = phone,
                keyboardType = KeyboardType.Phone,
                onConfirm = { newPhone ->
                    phone = newPhone
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
        showDeleteDialog -> {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete account?") },
                text = { Text("This can't be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    }) {
                        Text("Delete", color = Color(0xFFE03131))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun ProfileSettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    value: String = "",
    placeholder: String = "",
    onClick: () -> Unit = {}
) {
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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value.ifEmpty { placeholder },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (value.isEmpty()) Color.Gray else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileSettingsPreview() {
    ProfileSettings(username = "Test")
}