package tech.isano.language.core.engine.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import tech.isano.language.core.engine.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SupabaseSession(
    val userId: String,
    val email: String?,
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long
)

sealed class SignUpOutcome {
    data class SignedIn(val session: SupabaseSession) : SignUpOutcome()
    data object EmailConfirmationRequired : SignUpOutcome()
}

/**
 * Supabase Auth REST client for Android.
 *
 * The app only ships the public publishable key. User sessions are encrypted with an
 * Android Keystore AES key before being persisted in app-private SharedPreferences.
 */
class SupabaseAuthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val credentialManager = CredentialManager.create(appContext)
    private val sessionStore = EncryptedSessionStore(appContext)
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    suspend fun signUp(email: String, password: String, displayName: String): SignUpOutcome =
        withContext(Dispatchers.IO) {
            requireConfiguration()
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("data", JSONObject().put("display_name", displayName.trim()))
            val response = request("POST", "/auth/v1/signup", payload)
            val accessToken = response.optString("access_token")
            val refreshToken = response.optString("refresh_token")
            if (accessToken.isBlank() || refreshToken.isBlank()) {
                SignUpOutcome.EmailConfirmationRequired
            } else {
                val session = parseSession(response)
                sessionStore.save(session)
                ensureProfile(session, displayName)
                SignUpOutcome.SignedIn(session)
            }
        }

    suspend fun signIn(email: String, password: String): SupabaseSession =
        withContext(Dispatchers.IO) {
            requireConfiguration()
            val response = request(
                "POST",
                "/auth/v1/token?grant_type=password",
                JSONObject().put("email", email.trim()).put("password", password)
            )
            val session = parseSession(response)
            sessionStore.save(session)
            ensureProfile(session, null)
            session
        }

    suspend fun requestPasswordReset(email: String) = withContext(Dispatchers.IO) {
        requireConfiguration()
        require(email.contains("@")) { "Enter a valid email address." }
        request(
            "POST",
            "/auth/v1/recover?redirect_to=isano%3A%2F%2Fauth%2Fcallback",
            JSONObject().put("email", email.trim())
        )
    }

    suspend fun updatePassword(recoveryAccessToken: String, newPassword: String) =
        withContext(Dispatchers.IO) {
            requireConfiguration()
            require(recoveryAccessToken.isNotBlank()) { "This password-reset link is invalid or expired." }
            require(newPassword.length >= 8) { "Use at least 8 characters for your new password." }
            request(
                "PUT",
                "/auth/v1/user",
                JSONObject().put("password", newPassword),
                recoveryAccessToken
            )
        }

    suspend fun signInWithGoogle(context: Context): SupabaseSession {
        requireConfiguration()
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        require(clientId.isNotBlank() && !clientId.contains("YOUR_")) {
            "Google sign-in is not configured yet. Add GOOGLE_WEB_CLIENT_ID to local.properties and enable Google in Supabase Auth."
        }

        // Credential Manager launches system UI, so obtain the credential on the caller's
        // main coroutine context before moving the network exchange to Dispatchers.IO.
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(clientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        val credentialRequest = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = credentialManager.getCredential(
            request = credentialRequest,
            context = context
        )
        val credential = result.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Google did not return a valid sign-in credential.")
        }
        val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken

        return withContext(Dispatchers.IO) {
            val response = request(
                "POST",
                "/auth/v1/token?grant_type=id_token",
                JSONObject().put("provider", "google").put("id_token", googleToken)
            )
            val session = parseSession(response)
            sessionStore.save(session)
            ensureProfile(session, null)
            session
        }
    }

    suspend fun restoreSession(): SupabaseSession? = withContext(Dispatchers.IO) {
        requireConfiguration()
        val stored = sessionStore.load() ?: return@withContext null
        if (stored.expiresAt > System.currentTimeMillis() / 1000L + 60L) return@withContext stored
        try {
            val response = request(
                "POST",
                "/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", stored.refreshToken)
            )
            val refreshed = parseSession(response, stored)
            sessionStore.save(refreshed)
            refreshed
        } catch (_: Exception) {
            sessionStore.clear()
            null
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val session = sessionStore.load()
        try {
            if (session != null) {
                request("POST", "/auth/v1/logout", JSONObject(), session.accessToken)
            }
        } finally {
            sessionStore.clear()
        }
    }

    private fun ensureProfile(session: SupabaseSession, displayName: String?) {
        val profile = JSONObject().put("id", session.userId)
        if (!displayName.isNullOrBlank()) profile.put("display_name", displayName.trim())
        request(
            "POST",
            "/rest/v1/profiles?on_conflict=id",
            profile,
            session.accessToken,
            "resolution=merge-duplicates,return=minimal"
        )
    }

    private fun parseSession(json: JSONObject, previous: SupabaseSession? = null): SupabaseSession {
        val user = json.optJSONObject("user")
        val userId = user?.optString("id")?.takeIf { it.isNotBlank() } ?: previous?.userId
            ?: throw IllegalStateException("Supabase did not return a user ID.")
        val accessToken = json.optString("access_token").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Supabase did not return an access token.")
        val refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() }
            ?: previous?.refreshToken
            ?: throw IllegalStateException("Supabase did not return a refresh token.")
        val expiresIn = json.optLong("expires_in", 3600L)
        val expiresAt = json.optLong("expires_at", System.currentTimeMillis() / 1000L + expiresIn)
        return SupabaseSession(
            userId = userId,
            email = user?.optString("email")?.takeIf { it.isNotBlank() } ?: previous?.email,
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAt = expiresAt
        )
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject,
        accessToken: String? = null,
        prefer: String? = null
    ): JSONObject {
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", publishableKey)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer ${accessToken ?: publishableKey}")
            if (prefer != null) setRequestProperty("Prefer", prefer)
            doOutput = true
        }
        return try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val response = if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
            if (status !in 200..299) {
                val message = response.optString("msg")
                    .ifBlank { response.optString("message") }
                    .ifBlank { response.optString("error_description") }
                    .ifBlank { response.optString("error") }
                    .ifBlank { "Request failed with HTTP $status." }
                throw IllegalStateException(message)
            }
            response
        } finally {
            connection.disconnect()
        }
    }

    private fun requireConfiguration() {
        require(baseUrl.startsWith("https://") && publishableKey.isNotBlank()) {
            "Supabase configuration is missing. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY in local.properties."
        }
    }
}

private class EncryptedSessionStore(context: Context) {
    private val preferences = context.getSharedPreferences("isano_auth_session", Context.MODE_PRIVATE)

    fun save(session: SupabaseSession) {
        val json = JSONObject()
            .put("user_id", session.userId)
            .put("email", session.email)
            .put("access_token", session.accessToken)
            .put("refresh_token", session.refreshToken)
            .put("expires_at", session.expiresAt)
            .toString()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        check(preferences.edit().putString(SESSION_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) { "Unable to persist the encrypted sign-in session." }
    }

    fun load(): SupabaseSession? {
        val encoded = preferences.getString(SESSION_KEY, null) ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH) return null
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val ciphertext = combined.copyOfRange(IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            val json = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
            SupabaseSession(
                userId = json.getString("user_id"),
                email = json.optString("email").takeIf { it.isNotBlank() },
                accessToken = json.getString("access_token"),
                refreshToken = json.getString("refresh_token"),
                expiresAt = json.getLong("expires_at")
            )
        } catch (_: Exception) {
            clear()
            null
        }
    }

    fun clear() {
        preferences.edit().remove(SESSION_KEY).commit()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "isano_supabase_session_key_v1"
        const val SESSION_KEY = "encrypted_session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_LENGTH_BITS = 128
    }
}
