package com.budgetpath.mobile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import com.example.budgetpath.R
import com.budgetpath.mobile.ui.theme.BudgetPathTheme


class MainActivity : ComponentActivity() {

    private lateinit var api: AuthApi
    private lateinit var screenTitle: TextView
    private lateinit var errorText: TextView
    private lateinit var checkingText: TextView
    private lateinit var authForm: View
    private lateinit var authSwitch: View
    private lateinit var confirmGroup: View
    private lateinit var accountContent: View
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var confirmInput: EditText
    private lateinit var submitButton: Button
    private lateinit var switchButton: Button
    private lateinit var switchPrompt: TextView
    private lateinit var signedInText: TextView
    private lateinit var logoutButton: Button
    private lateinit var dashboardView: ComposeView
    private var registerMode = false
    private var busy = false

    //Compose watches, profile screen updates when it changes
    private var currentUsername by mutableStateOf("")
    private var currentEmail by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // load the saved settings before any screen uses them
        AppSettings.init(this)

        setContentView(R.layout.activity_main)
        api = AuthApi()
        screenTitle = findViewById(R.id.screenTitle)
        errorText = findViewById(R.id.errorText)
        checkingText = findViewById(R.id.checkingText)
        authForm = findViewById(R.id.authForm)
        authSwitch = findViewById(R.id.authSwitch)
        confirmGroup = findViewById(R.id.confirmGroup)
        accountContent = findViewById(R.id.accountContent)
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        confirmInput = findViewById(R.id.confirmInput)
        submitButton = findViewById(R.id.submitButton)
        switchButton = findViewById(R.id.switchButton)
        switchPrompt = findViewById(R.id.switchPrompt)
        signedInText = findViewById(R.id.signedInText)
        logoutButton = findViewById(R.id.logoutButton)


        emailInput.hint = "Email"
        emailInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS

        // the dashboard sits on top of the login screen and is only shown when signed in
        dashboardView = ComposeView(this)
        dashboardView.visibility = View.GONE
        dashboardView.setContent {
            // Appearance setting: Light, Dark, or follow the phone
            val darkTheme = when (AppSettings.appearance) {
                "Light" -> false
                "Dark" -> true
                else -> isSystemInDarkTheme()
            }

            BudgetPathTheme(darkTheme = darkTheme) {
                // Surface paints the background (replaces the old setBackgroundColor code)
                Surface(modifier = Modifier.fillMaxSize()) {
                    //pass the username and callbacks into Navigation
                    Navigation(
                        username = currentUsername,
                        email = currentEmail,
                        onUsernameChange = { newName ->
                            changeUsername(newName)
                        },
                        onEmailChange = { newEmail, password ->
                            changeEmail(newEmail, password)
                        },
                        onDeleteAccount = {
                            deleteAccount()
                        },
                        onLogout = {
                            logout()
                        }
                    )
                }
            }
        }
        addContentView(
            dashboardView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        submitButton.setOnClickListener { submitCredentials() }
        switchButton.setOnClickListener {
            if (!busy) {
                emailInput.text.clear()
                passwordInput.text.clear()
                confirmInput.text.clear()
                showForm(!registerMode)
            }
        }
        logoutButton.setOnClickListener { logout() }
        checkNetworkPermission()
    }

    private fun checkNetworkPermission() {
        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK)
            != PackageManager.PERMISSION_GRANTED) {

            showForm(false)

            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_LOCAL_NETWORK),
                100
            )
        } else {
            checkSession()
        }
    }

    private fun checkSession() {
        authForm.visibility = View.GONE
        authSwitch.visibility = View.GONE
        accountContent.visibility = View.GONE
        dashboardView.visibility = View.GONE
        checkingText.visibility = View.VISIBLE

        Thread {
            val result = api.session()

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    if (result.successful && result.username != null) {
                        showAccount(result.username, result.email ?: "")
                    } else {
                        showForm(false)
                        if (result.status != 401 && result.error != null) {
                            showError(result.error)
                        }
                    }
                }
            }
        }.start()
    }

    private fun showForm(register: Boolean) {
        currentUsername = ""                 // Clears on sign-out
        currentEmail = ""
        registerMode = register

        checkingText.visibility = View.GONE
        accountContent.visibility = View.GONE
        dashboardView.visibility = View.GONE
        authForm.visibility = View.VISIBLE
        authSwitch.visibility = View.VISIBLE
        errorText.visibility = View.GONE

        if (register) {
            screenTitle.text = "Register"
            confirmGroup.visibility = View.VISIBLE
            submitButton.text = "Register"
            switchPrompt.text = "Existing user?"
            switchButton.text = "Login"
        } else {
            screenTitle.text = "Login"
            confirmGroup.visibility = View.GONE
            submitButton.text = "Login"
            switchPrompt.text = "New user?"
            switchButton.text = "Register"
        }
    }

    private fun submitCredentials() {
        if (busy) return

        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        val confirmation = confirmInput.text.toString()

        if (email.isEmpty() || password.isEmpty() ||
            (registerMode && confirmation.isEmpty())) {
            showError("All fields are required.")
            return
        }

        if (email.length > 254 || password.length > 100) {
            showError("Email or password is too long.")
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Enter a valid email address.")
            return
        }

        if (registerMode && password != confirmation) {
            showError("The passwords do not match.")
            return
        }

        val isRegistering = registerMode
        setBusy(true)
        errorText.visibility = View.GONE

        Thread {
            val result = if (isRegistering) {
                api.register(email, password, confirmation)
            } else {
                api.login(email, password)
            }

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    setBusy(false)
                    if (result.successful && result.username != null) {
                        emailInput.text.clear()
                        passwordInput.text.clear()
                        confirmInput.text.clear()
                        hideKeyboard()
                        showAccount(result.username, result.email ?: "")
                    } else {
                        showError(result.error ?: "Authentication failed.")
                    }
                }
            }
        }.start()
    }

    // signed in: hide the login screen and show the dashboard
    private fun showAccount(name: String, email: String) {
        AppSettings.loadFromServer()   // load this user's saved settings once
        currentUsername = name               //Hands name to screens
        currentEmail = email
        screenTitle.text = "Account"
        checkingText.visibility = View.GONE
        authForm.visibility = View.GONE
        authSwitch.visibility = View.GONE
        accountContent.visibility = View.VISIBLE
        errorText.visibility = View.GONE
        signedInText.text = "Signed in as $name."
        dashboardView.visibility = View.VISIBLE
    }

    // Change Username
    private fun changeUsername(newName: String) {
        if (busy) return
        setBusy(true)

        Thread {
            val result = api.changeUsername(newName)

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    setBusy(false)
                    if (result.successful && result.username != null) {
                        currentUsername = result.username
                        signedInText.text = "Signed in as ${result.username}."
                    } else {
                        Toast.makeText(
                            this,
                            result.error ?: "Could not change username.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.start()
    }

    // Change email (the server checks the password again)
    private fun changeEmail(newEmail: String, password: String) {
        if (busy) return

        if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            Toast.makeText(this, "Enter a valid email address.", Toast.LENGTH_SHORT).show()
            return
        }

        setBusy(true)

        Thread {
            val result = api.changeEmail(newEmail, password)

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    setBusy(false)
                    if (result.successful && result.email != null) {
                        currentEmail = result.email
                    } else {
                        Toast.makeText(
                            this,
                            result.error ?: "Could not change email.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.start()
    }

    private fun deleteAccount() {
        if (busy) return
        setBusy(true)

        Thread {
            val result = api.deleteAccount()

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    setBusy(false)
                    if (result.successful) {
                        showForm(false)
                    } else {
                        Toast.makeText(
                            this,
                            result.error ?: "Could not delete account.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.start()
    }

    private fun logout() {
        if (busy) return
        setBusy(true)
        errorText.visibility = View.GONE

        Thread {
            val result = api.logout()

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    setBusy(false)
                    if (result.successful) {
                        showForm(false)
                    } else {
                        showError(result.error ?: "Logout failed.")
                    }
                }
            }
        }.start()
    }

    private fun showError(message: String) {
        errorText.text = message
        errorText.visibility = View.VISIBLE
    }

    private fun setBusy(value: Boolean) {
        busy = value
        submitButton.isEnabled = !value
        switchButton.isEnabled = !value
        logoutButton.isEnabled = !value

        if (value) {
            submitButton.text = "Please wait..."
            logoutButton.text = "Please wait..."
        } else {
            submitButton.text = if (registerMode) "Register" else "Login"
            logoutButton.text = "Logout"
        }
    }

    private fun hideKeyboard() {
        val keyboard = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        keyboard.hideSoftInputFromWindow(passwordInput.windowToken, 0)
        passwordInput.clearFocus()
    }
}