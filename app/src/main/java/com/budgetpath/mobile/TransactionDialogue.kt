package com.budgetpath.mobile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview

// Transaction categories
val categories = listOf(
    "Bills",
    "Food",
    "Gas",
    "Shopping"
)

// Get an icon based on the category
fun getIcon(category: String): ImageVector {
    return when (category) {
        "Food" -> Icons.Outlined.Restaurant
        "Gas" -> Icons.Outlined.LocalGasStation
        "Shopping" -> Icons.Outlined.ShoppingBag
        else -> Icons.Outlined.AttachMoney
    }
}

@Composable
fun NewTransactionDialog(
    onCancel: () -> Unit,
    onCreate: (Transaction) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }

    var transactionType by remember {
        mutableStateOf("Expense")
    }

    var menuOpen by remember {
        mutableStateOf(false)
    }

    AlertDialog(
        onDismissRequest = onCancel,

        title = {
            Text("New Transaction")
        },

        text = {
            Column {

                // Transaction type
                Text("Transaction Type")

                Row {
                    OutlinedButton(
                        onClick = {
                            transactionType = "Expense"
                        }
                    ) {
                        Text(
                            if (transactionType == "Expense") {
                                "✓ Expense"
                            } else {
                                "Expense"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            transactionType = "Income"

                            // income has no category, so clear it and close the menu
                            category = ""
                            menuOpen = false
                        }
                    ) {
                        Text(
                            if (transactionType == "Income") {
                                "✓ Income"
                            } else {
                                "Income"
                            }
                        )
                    }
                }

                // Transaction name
                Text("Transaction Name")

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                    },
                    placeholder = {
                        Text("Name")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Amount
                Text("Amount")

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                    },
                    placeholder = {
                        Text("\$XX.xx")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category (only for expenses)
                if (transactionType == "Expense") {
                    Text("Category")

                    OutlinedButton(
                        onClick = {
                            menuOpen = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (category.isBlank()) {
                                "Select Category"
                            } else {
                                category
                            }
                        )
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = {
                            menuOpen = false
                        }
                    ) {
                        categories.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(option)
                                },
                                onClick = {
                                    category = option
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }

                // Merchant
                Text("Merchant")

                OutlinedTextField(
                    value = merchant,
                    onValueChange = {
                        merchant = it
                    },
                    placeholder = {
                        Text("Merchant name")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },

        confirmButton = {
            Button(
                onClick = {
                    val amountNumber = amount.toDoubleOrNull()

                    if (
                        name.isNotBlank() &&
                        amountNumber != null &&
                        amountNumber > 0
                    ) {
                        // income always uses "Other"; expenses use the picked category
                        val finalCategory = if (transactionType == "Expense") {
                            category.ifBlank { "Other" }
                        } else {
                            "Other"
                        }

                        val newTransaction = Transaction(
                            name = if (merchant.isNotBlank()) {
                                merchant
                            } else {
                                name
                            },
                            date = "Today",
                            amount = amountNumber,
                            icon = getIcon(finalCategory),
                            category = finalCategory,
                            transactionType = transactionType
                        )

                        onCreate(newTransaction)
                    }
                }
            ) {
                Text("Create Transaction")
            }
        },

        dismissButton = {
            TextButton(
                onClick = onCancel
            ) {
                Text("Cancel")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun AddTransactionView() {
    NewTransactionDialog(
        onCancel = {},
        onCreate = {}
    )
}