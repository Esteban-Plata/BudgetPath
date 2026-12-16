
package com.budgetpath.mobile

import android.webkit.CookieManager
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class AuthApi {

    private val baseUrl = "http://10.0.2.2:3002"
    private val cookieManager = CookieManager.getInstance()

    data class Settings(
        val appearance: String,
        val currency: String,
        val budgetLength: String,
        val budgetTotal: Double
    )

    data class SavedTransaction(
        val id: Int,
        val amount: Double,
        val transactionType: String,
        val category: String?,
        val description: String?,
        val date: String
    )

    data class Result(
        val status: Int,
        val username: String? = null,
        val email: String? = null,
        val settings: Settings? = null,
        val transactions: List<SavedTransaction> = emptyList(),
        val transaction: SavedTransaction? = null,
        val error: String? = null
    ) {
        val successful: Boolean
            get() = status in 200..299
    }

    // Account

    fun session(): Result {
        return sendRequest("GET", "/api/auth/me")
    }

    fun login(email: String, password: String): Result {
        return sendRequest(
            "POST",
            "/api/auth/login",
            JSONObject()
                .put("email", email)
                .put("password", password)
        )
    }

    fun register(
        email: String,
        password: String,
        confirmation: String
    ): Result {
        return sendRequest(
            "POST",
            "/api/auth/register",
            JSONObject()
                .put("email", email)
                .put("password", password)
                .put("confirmPassword", confirmation)
        )
    }

    fun logout(): Result {
        return sendRequest("POST", "/api/auth/logout")
    }

    fun changeUsername(newUsername: String): Result {
        return sendRequest(
            "PUT",
            "/api/auth/username",
            JSONObject().put("username", newUsername)
        )
    }

    fun changeEmail(newEmail: String, password: String): Result {
        return sendRequest(
            "PUT",
            "/api/auth/email",
            JSONObject()
                .put("email", newEmail)
                .put("password", password)
        )
    }

    fun deleteAccount(): Result {
        return sendRequest("DELETE", "/api/auth/account")
    }

    // Settings

    fun getSettings(): Result {
        return sendRequest("GET", "/api/settings")
    }

    fun saveSettings(
        appearance: String,
        currency: String,
        budgetLength: String,
        budgetTotal: Double
    ): Result {
        return sendRequest(
            "PUT",
            "/api/settings",
            JSONObject()
                .put("appearance", appearance)
                .put("currency", currency)
                .put("budgetLength", budgetLength)
                .put("budgetTotal", budgetTotal)
        )
    }

    // Transactions

    fun getTransactions(): Result {
        return sendRequest("GET", "/api/transactions")
    }

    fun createTransaction(
        amount: Double,
        transactionType: String,
        category: String?,
        description: String?
    ): Result {
        return sendRequest(
            "POST",
            "/api/transactions",
            JSONObject()
                .put("amount", amount)
                .put("transactionType", transactionType)
                .put("category", category)
                .put("description", description)
        )
    }

    // Send API request

    private fun sendRequest(
        method: String,
        path: String,
        data: JSONObject? = null
    ): Result {

        var connection: HttpURLConnection? = null

        try {
            connection = URL(baseUrl + path).openConnection() as HttpURLConnection

            connection.requestMethod = method
            connection.connectTimeout = 7000
            connection.readTimeout = 7000

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            // Send saved login cookie
            val savedCookie = cookieManager.getCookie(baseUrl)

            if (!savedCookie.isNullOrEmpty()) {
                connection.setRequestProperty("Cookie", savedCookie)
            }

            // Send JSON data
            if (data != null) {
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                connection.outputStream.use { output ->
                    output.write(data.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val status = connection.responseCode

            // Save any updated session cookie
            val newCookie = connection.getHeaderField("Set-Cookie")

            if (newCookie != null) {
                cookieManager.setCookie(baseUrl, newCookie)
                cookieManager.flush()
            }

            // Clear the session cookie after logout or account deletion
            if (
                status in 200..299 &&
                (path == "/api/auth/logout" || path == "/api/auth/account")
            ) {
                cookieManager.setCookie(
                    baseUrl,
                    "budgetpath_js.sid=; Max-Age=0; Path=/"
                )

                cookieManager.flush()
            }

            // Handle successful responses with no body
            if (status == 204) {
                return Result(status)
            }

            // Read server response
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = stream?.bufferedReader()?.use {
                it.readText()
            } ?: ""

            // Logout and account deletion do not need response JSON
            if (
                status in 200..299 &&
                (path == "/api/auth/logout" || path == "/api/auth/account")
            ) {
                return Result(status)
            }

            // Handle other empty responses
            if (responseText.isBlank()) {
                return if (status in 200..299) {
                    Result(status)
                } else {
                    Result(
                        status = status,
                        error = "Request failed (HTTP $status)."
                    )
                }
            }

            val json = JSONObject(responseText)

            // Handle errors
            if (status !in 200..299) {
                val message = json.optString("error")

                return Result(
                    status = status,
                    error = message.ifBlank {
                        "Request failed (HTTP $status)."
                    }
                )
            }

            return readSuccess(status, json)

        } catch (e: IOException) {

            return Result(
                status = -1,
                error = "Cannot connect to the Node.js server."
            )

        } catch (e: Exception) {

            return Result(
                status = -1,
                error = "Request failed."
            )

        } finally {
            connection?.disconnect()
        }
    }

    // Read successful responses

    private fun readSuccess(
        status: Int,
        json: JSONObject
    ): Result {

        val user = json.optJSONObject("user")

        if (user != null) {
            return Result(
                status = status,
                username = user.optString("username"),
                email = user.optString("email")
            )
        }

        val settings = json.optJSONObject("settings")

        if (settings != null) {
            return Result(
                status = status,
                settings = Settings(
                    appearance = settings.optString("appearance"),
                    currency = settings.optString("currency"),
                    budgetLength = settings.optString("budgetLength"),
                    budgetTotal = settings.optDouble("budgetTotal")
                )
            )
        }

        val list = json.optJSONArray("transactions")

        if (list != null) {
            val items = (0 until list.length()).map {
                readTransaction(list.getJSONObject(it))
            }

            return Result(
                status = status,
                transactions = items
            )
        }

        val one = json.optJSONObject("transaction")

        if (one != null) {
            return Result(
                status = status,
                transaction = readTransaction(one)
            )
        }

        return Result(
            status = status,
            error = "Unexpected server response."
        )
    }

    // Read one transaction

    private fun readTransaction(
        item: JSONObject
    ): SavedTransaction {

        return SavedTransaction(
            id = item.optInt("id"),
            amount = item.optDouble("amount"),
            transactionType = item.optString("transactionType"),
            category = optText(item, "category"),
            description = optText(item, "description"),
            date = item.optString("date")
        )
    }

    // Handle optional text values
    private fun optText(
        json: JSONObject,
        key: String
    ): String? {

        return json.optString(key).takeUnless {
            it == "null" || it.isEmpty()
        }
    }
}
