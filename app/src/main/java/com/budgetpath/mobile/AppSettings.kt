package com.budgetpath.mobile

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object AppSettings {

    private const val DAY = 24 * 60 * 60 * 1000L

    private var preferences: android.content.SharedPreferences? = null
    private val api = AuthApi()

    var appearance by mutableStateOf("System")
        private set

    var currency by mutableStateOf("USD ($)")
        private set

    var budgetLength by mutableStateOf("Monthly")
        private set

    var budgetTotal by mutableDoubleStateOf(0.0)
        private set

    // The day the current budget period started (saved on the phone)
    private var periodStart by mutableStateOf(startOfDay(System.currentTimeMillis()))

    val currencySymbol: String
        get() {
            return when (currency) {
                "EUR (€)" -> "€"
                "GBP (£)" -> "£"
                else -> "$"
            }
        }

    // Load locally saved settings when the app starts
    fun init(context: Context) {
        val prefs = context.getSharedPreferences("BudgetPathSettings", Context.MODE_PRIVATE)
        preferences = prefs

        appearance = prefs.getString("appearance", "System") ?: "System"
        currency = prefs.getString("currency", "USD ($)") ?: "USD ($)"
        budgetLength = prefs.getString("budgetLength", "Monthly") ?: "Monthly"
        budgetTotal = prefs.getFloat("budgetTotal", 0f).toDouble()

        // First time the app runs: the period starts today
        val savedStart = prefs.getLong("periodStart", 0L)
        if (savedStart == 0L) {
            periodStart = startOfDay(System.currentTimeMillis())
            prefs.edit().putLong("periodStart", periodStart).apply()
        } else {
            periodStart = savedStart
        }
    }

    // Midnight at the start of the day that millis falls on
    private fun startOfDay(millis: Long): Long {
        val date = Calendar.getInstance()
        date.timeInMillis = millis
        date.set(Calendar.HOUR_OF_DAY, 0)
        date.set(Calendar.MINUTE, 0)
        date.set(Calendar.SECOND, 0)
        date.set(Calendar.MILLISECOND, 0)
        return date.timeInMillis
    }

    // The last day of the budget period (counted from the saved start day)
    private val periodEndDate: Calendar
        get() {
            val date = Calendar.getInstance()
            date.timeInMillis = periodStart

            when (budgetLength) {
                "Weekly" -> date.add(Calendar.DAY_OF_YEAR, 6)
                "Biweekly" -> date.add(Calendar.DAY_OF_YEAR, 13)
                else -> {
                    date.add(Calendar.MONTH, 1)
                    date.add(Calendar.DAY_OF_YEAR, -1)
                }
            }

            return date
        }

    // Number of days remaining (today counts as a day)
    val daysLeft: Int
        get() {
            val today = startOfDay(System.currentTimeMillis())
            val end = startOfDay(periodEndDate.timeInMillis)
            val days = Math.round((end - today).toDouble() / DAY).toInt() + 1
            return if (days < 0) 0 else days
        }

    // Display the period end date
    val periodEndText: String
        get() {
            val formatter = SimpleDateFormat("MMMM d, yyyy", Locale.US)
            return formatter.format(periodEndDate.time)
        }

    // Call once when the user signs in: gets their settings from the database
    fun loadFromServer() {
        Thread {
            val result = api.getSettings()
            val saved = result.settings

            if (result.successful && saved != null) {
                Handler(Looper.getMainLooper()).post {
                    if (saved.appearance.isNotBlank()) updateAppearance(saved.appearance)
                    if (saved.currency.isNotBlank()) updateCurrency(saved.currency)
                    if (saved.budgetLength.isNotBlank()) updateBudgetLength(saved.budgetLength)
                    if (!saved.budgetTotal.isNaN()) updateBudgetTotal(saved.budgetTotal)
                }
            }
        }.start()
    }

    // Sends the current settings to the database (runs in the background,
    // so it still finishes if the user leaves the screen)
    fun saveToServer() {
        val appearanceNow = appearance
        val currencyNow = currency
        val lengthNow = budgetLength
        val totalNow = budgetTotal

        Thread {
            api.saveSettings(appearanceNow, currencyNow, lengthNow, totalNow)
        }.start()
    }

    fun updateAppearance(value: String) {
        appearance = value
        preferences?.edit()?.putString("appearance", value)?.apply()
    }

    fun updateCurrency(value: String) {
        currency = value
        preferences?.edit()?.putString("currency", value)?.apply()
    }

    fun updateBudgetLength(value: String) {
        budgetLength = value
        preferences?.edit()?.putString("budgetLength", value)?.apply()
    }

    fun updateBudgetTotal(value: Double) {
        budgetTotal = value
        preferences?.edit()?.putFloat("budgetTotal", value.toFloat())?.apply()
    }
}