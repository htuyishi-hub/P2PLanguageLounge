package tech.isano.language.ui.onboarding

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tech.isano.language.core.engine.auth.SignUpOutcome
import tech.isano.language.core.engine.auth.SupabaseAuthRepository

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = SupabaseAuthRepository(application)
    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private val _noticeMessage = MutableStateFlow<String?>(null)
    val noticeMessage: StateFlow<String?> = _noticeMessage.asStateFlow()

    fun clearMessages() { _errorMessage.value = null; _noticeMessage.value = null }

    fun restoreSession(onAuthenticated: () -> Unit) {
        viewModelScope.launch {
            try { if (authRepository.restoreSession() != null) onAuthenticated() }
            catch (error: Exception) { _errorMessage.value = error.message ?: "We couldn't restore the session." }
        }
    }

    fun signIn(email: String, password: String, onAuthenticated: () -> Unit) = authenticate {
        authRepository.signIn(email, password); onAuthenticated()
    }
    fun signUp(email: String, password: String, displayName: String, onAuthenticated: () -> Unit) = authenticate {
        when (authRepository.signUp(email, password, displayName)) {
            is SignUpOutcome.SignedIn -> onAuthenticated()
            SignUpOutcome.EmailConfirmationRequired ->
                _noticeMessage.value = "Your account has been created. Check your email to confirm it, then sign in."
        }
    }
    fun requestPasswordReset(email: String) = authenticate {
        authRepository.requestPasswordReset(email)
        _noticeMessage.value = "If an account exists for this email, a password-reset link has been sent."
    }
    fun updatePassword(accessToken: String, newPassword: String) = authenticate {
        authRepository.updatePassword(accessToken, newPassword)
        _noticeMessage.value = "Your password has been updated. You can now sign in."
    }
    fun signInWithGoogle(context: Context, onAuthenticated: () -> Unit) = authenticate {
        authRepository.signInWithGoogle(context); onAuthenticated()
    }

    private fun authenticate(block: suspend () -> Unit) {
        viewModelScope.launch {
            _isAuthenticating.value = true; clearMessages()
            try { block() }
            catch (error: Exception) { _errorMessage.value = error.message ?: "Please try again." }
            finally { _isAuthenticating.value = false }
        }
    }
}
