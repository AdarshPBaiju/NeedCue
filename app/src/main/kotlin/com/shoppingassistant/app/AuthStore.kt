package com.shoppingassistant.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

internal data class AuthAccount(
    val id: String,
    val name: String,
    val email: String,
    val passwordHash: String,
    val active: Boolean,
)

internal class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("shopping_auth", Context.MODE_PRIVATE)

    fun accounts(): List<AuthAccount> {
        val raw = prefs.getString("accounts_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AuthAccount(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            email = o.optString("email"),
                            passwordHash = o.optString("passwordHash"),
                            active = o.optBoolean("active", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun activeAccount(): AuthAccount? = accounts().firstOrNull { it.active }

    fun signUp(name: String, email: String, password: String): Result<AuthAccount> {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Enter your name"))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address"))
        }
        if (password.length < 4) return Result.failure(IllegalArgumentException("Password must be at least 4 characters"))

        val existing = accounts()
        if (existing.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("An account with this email already exists"))
        }

        val created = AuthAccount(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            email = cleanEmail,
            passwordHash = hashPassword(password),
            active = true,
        )
        val updated = existing.map { it.copy(active = false) } + created
        save(updated)
        return Result.success(created)
    }

    fun signIn(email: String, password: String): Result<AuthAccount> {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address"))
        }
        if (password.isBlank()) return Result.failure(IllegalArgumentException("Enter your password"))

        val existing = accounts()
        val match = existing.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("No saved account found for $cleanEmail"))
        if (match.passwordHash != hashPassword(password)) {
            return Result.failure(IllegalArgumentException("Incorrect password"))
        }

        val active = match.copy(active = true)
        save(existing.map { if (it.id == match.id) active else it.copy(active = false) })
        return Result.success(active)
    }

    fun switchTo(id: String): AuthAccount? {
        val list = accounts()
        val target = list.firstOrNull { it.id == id } ?: return null
        save(list.map { it.copy(active = it.id == id) })
        return target.copy(active = true)
    }

    fun updateProfile(id: String, name: String, email: String): Result<AuthAccount> {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address"))
        }
        val list = accounts()
        if (list.any { it.id != id && it.email.equals(cleanEmail, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Another account already uses this email"))
        }
        var updatedAccount: AuthAccount? = null
        val updated = list.map { acc ->
            if (acc.id == id) acc.copy(name = cleanName, email = cleanEmail).also { updatedAccount = it }
            else acc
        }
        val result = updatedAccount ?: return Result.failure(IllegalStateException("Account not found"))
        save(updated)
        return Result.success(result)
    }

    fun removeAccount(id: String) {
        val remaining = accounts().filterNot { it.id == id }
        val normalized = if (remaining.isNotEmpty() && remaining.none { it.active }) {
            remaining.mapIndexed { idx, acc -> acc.copy(active = idx == 0) }
        } else {
            remaining
        }
        save(normalized)
    }

    fun signOut() {
        save(accounts().map { it.copy(active = false) })
    }

    private fun save(accounts: List<AuthAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("name", acc.name)
                    put("email", acc.email)
                    put("passwordHash", acc.passwordHash)
                    put("active", acc.active)
                },
            )
        }
        prefs.edit().putString("accounts_json", arr.toString()).apply()
    }

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("sa_salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
