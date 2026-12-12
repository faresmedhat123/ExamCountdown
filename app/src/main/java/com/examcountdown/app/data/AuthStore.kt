package com.examcountdown.app.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.authPreferences by preferencesDataStore("exam_countdown_auth")

data class AuthUser(val fullName: String, val email: String, val storageKey: String)

sealed interface AuthResult {
    data class Success(val user: AuthUser, val recoveryCode: String? = null) : AuthResult
    data class Failure(val message: String) : AuthResult
}

class AuthStore(private val context: Context) {
    private val accountsKey = stringPreferencesKey("accounts_v1")
    private val sessionKey = stringPreferencesKey("session_email")

    suspend fun restoreSession(): AuthUser? {
        val preferences = context.authPreferences.data.first()
        val email = normalizeEmail(preferences[sessionKey].orEmpty())
        return readAccounts(preferences[accountsKey]).firstOrNull { it.email == email }?.user
    }

    suspend fun register(
        fullNameInput: String,
        emailInput: String,
        password: String,
        confirmation: String
    ): AuthResult {
        val fullName = fullNameInput.trim()
        val email = normalizeEmail(emailInput)
        validateName(fullName)?.let { return AuthResult.Failure(it) }
        validateEmail(email)?.let { return AuthResult.Failure(it) }
        validatePassword(password)?.let { return AuthResult.Failure(it) }
        if (password != confirmation) return AuthResult.Failure("Passwords do not match.")

        return withContext(Dispatchers.Default) {
            val salt = randomBytes(16)
            val recoveryCode = createRecoveryCode()
            val recoverySalt = randomBytes(16)
            val account = Account(
                fullName = fullName,
                email = email,
                storageKey = "",
                salt = encode(salt),
                passwordHash = encode(derive(password, salt)),
                recoverySalt = encode(recoverySalt),
                recoveryHash = encode(derive(recoveryCode, recoverySalt))
            )
            var failure: String? = null
            var saved: Account? = null
            context.authPreferences.edit { preferences ->
                val existing = readAccounts(preferences[accountsKey]).toMutableList()
                if (existing.any { it.email == email }) {
                    failure = "An account with this email already exists."
                } else {
                    val storageKey = AuthStorageRules.storageKey(email, existing.isEmpty())
                    saved = account.copy(storageKey = storageKey)
                    existing += saved!!
                    preferences[accountsKey] = writeAccounts(existing)
                }
            }
            saved?.let { AuthResult.Success(it.user, recoveryCode) } ?: AuthResult.Failure(
                failure ?: "Could not create account."
            )
        }
    }

    suspend fun signIn(emailInput: String, password: String): AuthResult {
        val email = normalizeEmail(emailInput)
        validateEmail(email)?.let { return AuthResult.Failure(it) }
        val account =
            readAccounts(context.authPreferences.data.first()[accountsKey]).firstOrNull { it.email == email }
                ?: return AuthResult.Failure("Email or password is incorrect.")
        val matches = withContext(Dispatchers.Default) {
            MessageDigest.isEqual(
                decode(account.passwordHash),
                derive(password, decode(account.salt))
            )
        }
        if (!matches) return AuthResult.Failure("Email or password is incorrect.")
        context.authPreferences.edit { it[sessionKey] = email }
        return AuthResult.Success(account.user)
    }

    suspend fun resetPassword(
        emailInput: String,
        recoveryCodeInput: String,
        newPassword: String,
        confirmation: String
    ): AuthResult {
        val email = normalizeEmail(emailInput)
        validateEmail(email)?.let { return AuthResult.Failure(it) }
        validatePassword(newPassword)?.let { return AuthResult.Failure(it) }
        if (newPassword != confirmation) return AuthResult.Failure("Passwords do not match.")
        val current =
            readAccounts(context.authPreferences.data.first()[accountsKey]).firstOrNull { it.email == email }
                ?: return AuthResult.Failure("Email or recovery code is incorrect.")
        val recoveryCode = recoveryCodeInput.trim().uppercase()
        val matches = withContext(Dispatchers.Default) {
            MessageDigest.isEqual(
                decode(current.recoveryHash),
                derive(recoveryCode, decode(current.recoverySalt))
            )
        }
        if (!matches) return AuthResult.Failure("Email or recovery code is incorrect.")
        val newSalt = randomBytes(16)
        val newHash = withContext(Dispatchers.Default) { encode(derive(newPassword, newSalt)) }
        context.authPreferences.edit { preferences ->
            val accounts = readAccounts(preferences[accountsKey]).map { account ->
                if (account.email == email) account.copy(
                    salt = encode(newSalt),
                    passwordHash = newHash
                ) else account
            }
            preferences[accountsKey] = writeAccounts(accounts)
        }
        return AuthResult.Success(current.user)
    }

    suspend fun saveSession(email: String) {
        context.authPreferences.edit { it[sessionKey] = normalizeEmail(email) }
    }

    suspend fun clearSession() {
        context.authPreferences.edit { it.remove(sessionKey) }
    }

    private data class Account(
        val fullName: String,
        val email: String,
        val storageKey: String,
        val salt: String,
        val passwordHash: String,
        val recoverySalt: String,
        val recoveryHash: String
    ) {
        val user get() = AuthUser(fullName, email, storageKey)
    }

    private fun readAccounts(raw: String?): List<Account> = runCatching {
        val rows = JSONArray(raw ?: "[]")
        (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            Account(
                row.getString("name"),
                row.getString("email"),
                row.getString("key"),
                row.getString("salt"),
                row.getString("hash"),
                row.getString("recoverySalt"),
                row.getString("recoveryHash")
            )
        }
    }.getOrDefault(emptyList())

    private fun writeAccounts(accounts: List<Account>): String = JSONArray().apply {
        accounts.forEach { account ->
            put(
                JSONObject().put("name", account.fullName).put("email", account.email)
                    .put("key", account.storageKey)
                    .put("salt", account.salt).put("hash", account.passwordHash)
                    .put("recoverySalt", account.recoverySalt)
                    .put("recoveryHash", account.recoveryHash)
            )
        }
    }.toString()

    private fun createRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val bytes = randomBytes(16)
        return bytes.map { alphabet[(it.toInt() and 0xff) % alphabet.length] }.joinToString("")
            .chunked(4).joinToString("-")
    }

    private fun randomBytes(size: Int) = ByteArray(size).also(SecureRandom()::nextBytes)
    private fun derive(secret: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(secret.toCharArray(), salt, 210_000, 256)).encoded

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)

    companion object {
        fun normalizeEmail(email: String) = email.trim().lowercase()
        fun validateName(name: String): String? =
            if (name.length !in 2..80) "Enter your full name." else null

        fun validateEmail(email: String): String? =
            if (email.length > 254 || !android.util.Patterns.EMAIL_ADDRESS.matcher(email)
                    .matches()
            ) "Enter a valid email address." else null

        fun validatePassword(password: String): String? =
            if (password.length < 8 || password.none(Char::isLetter) || password.none(Char::isDigit)) "Use at least 8 characters, including a letter and a number." else null
    }
}

object AuthStorageRules {
    fun storageKey(email: String, isFirstAccount: Boolean): String =
        if (isFirstAccount) "primary" else
            MessageDigest.getInstance("SHA-256")
                .digest(AuthStore.normalizeEmail(email).toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }.take(32)
}
