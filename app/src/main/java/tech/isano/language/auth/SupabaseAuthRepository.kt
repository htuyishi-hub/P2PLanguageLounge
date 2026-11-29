package tech.isano.language.auth

import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.user.UserInfo

/**
 * Authentication entry points for the app. The publishable key is public by design;
 * authorization is enforced by Supabase Auth and Row Level Security, never by client secrets.
 */
class SupabaseAuthRepository(
    private val supabaseClient: io.github.jan.supabase.SupabaseClient =
        requireNotNull(SupabaseClientProvider.client) {
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        }
) {
    suspend fun createAccount(email: String, password: String) {
        require(email.isNotBlank()) { "Email is required." }
        require(password.length >= 8) { "Password must contain at least 8 characters." }
        supabaseClient.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signIn(email: String, password: String) {
        require(email.isNotBlank()) { "Email is required." }
        require(password.isNotBlank()) { "Password is required." }
        supabaseClient.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    /** Completes native Google sign-in after Credential Manager returns a Google ID token. */
    suspend fun signInWithGoogleIdToken(idToken: String, nonce: String? = null) {
        require(idToken.isNotBlank()) { "Google ID token is missing." }
        supabaseClient.auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
            if (nonce != null) this.nonce = nonce
        }
    }

    suspend fun signOut() {
        supabaseClient.auth.signOut()
    }

    fun currentUser(): UserInfo? = supabaseClient.auth.currentUserOrNull()
}
