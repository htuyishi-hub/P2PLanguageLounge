package tech.isano.language.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import tech.isano.language.ui.NavTab
import tech.isano.language.ui.theme.MutedSlateGrey
import tech.isano.language.ui.theme.ObsidianNavy
import tech.isano.language.ui.theme.PureWhite
import tech.isano.language.ui.theme.WarmCoral

@Composable
fun OnboardingScreen(
    onComplete: (initialTab: NavTab) -> Unit,
    modifier: Modifier = Modifier,
    recoveryAccessToken: String? = null,
    viewModel: OnboardingViewModel = viewModel()
) {
    var isSignUp by remember { mutableStateOf(false) }
    var isForgotPassword by remember { mutableStateOf(false) }
    var recoveryCompleted by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    val isLoading by viewModel.isAuthenticating.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val notice by viewModel.noticeMessage.collectAsState()
    val isRecovery = !recoveryAccessToken.isNullOrBlank() && !recoveryCompleted

    LaunchedEffect(recoveryAccessToken) {
        if (recoveryAccessToken.isNullOrBlank()) viewModel.restoreSession { onComplete(NavTab.ACADEMY) }
    }
    LaunchedEffect(notice) {
        if (notice?.contains("password has been updated", ignoreCase = true) == true) recoveryCompleted = true
    }

    val title = when {
        isRecovery -> "Choose a new password"
        isForgotPassword -> "Reset your password"
        isSignUp -> "Create your free account"
        else -> "Welcome back"
    }
    val canSubmit = !isLoading && when {
        isRecovery -> password.length >= 8
        isForgotPassword -> email.contains("@")
        else -> email.contains("@") && password.length >= 8 && (!isSignUp || displayName.isNotBlank())
    }

    Box(
        modifier.fillMaxSize().background(ObsidianNavy).padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Language, contentDescription = "Language Lounge", tint = WarmCoral, modifier = Modifier.height(76.dp))
            Spacer(Modifier.height(18.dp))
            Text("LANGUAGE LOUNGE", color = PureWhite, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Text("Learn together. Practice with the world.", color = MutedSlateGrey, textAlign = TextAlign.Center, fontSize = 15.sp)
            Spacer(Modifier.height(34.dp))
            Text(title, color = PureWhite, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))

            if (isSignUp && !isRecovery && !isForgotPassword) {
                OutlinedTextField(displayName, { displayName = it }, Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true, enabled = !isLoading)
                Spacer(Modifier.height(12.dp))
            }
            if (!isRecovery) {
                OutlinedTextField(email, { email = it.trim() }, Modifier.fillMaxWidth(), label = { Text("Email address") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, enabled = !isLoading)
                Spacer(Modifier.height(12.dp))
            }
            if (!isForgotPassword) {
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text(if (isRecovery) "New password (at least 8 characters)" else "Password (at least 8 characters)") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, enabled = !isLoading)
            }
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp)); Text(error.orEmpty(), color = WarmCoral, textAlign = TextAlign.Center)
            }
            if (!notice.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp)); Text(notice.orEmpty(), color = MaterialTheme.colorScheme.tertiary, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    when {
                        isRecovery -> viewModel.updatePassword(recoveryAccessToken.orEmpty(), password)
                        isForgotPassword -> viewModel.requestPasswordReset(email)
                        isSignUp -> viewModel.signUp(email, password, displayName) { onComplete(NavTab.ACADEMY) }
                        else -> viewModel.signIn(email, password) { onComplete(NavTab.ACADEMY) }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = canSubmit,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmCoral, contentColor = PureWhite)
            ) {
                if (isLoading) CircularProgressIndicator(color = PureWhite, modifier = Modifier.height(22.dp))
                else Text(when {
                    isRecovery -> "UPDATE PASSWORD"
                    isForgotPassword -> "SEND RESET LINK"
                    isSignUp -> "CREATE ACCOUNT"
                    else -> "SIGN IN"
                }, fontWeight = FontWeight.Bold)
            }
            if (!isRecovery) {
                Spacer(Modifier.height(10.dp))
                if (recoveryCompleted) {
                    TextButton(onClick = { recoveryCompleted = false; isSignUp = false; isForgotPassword = false; password = ""; viewModel.clearMessages() }) {
                        Text("Back to sign in", color = PureWhite)
                    }
                } else if (!isForgotPassword && !isSignUp) {
                    TextButton(onClick = { isForgotPassword = true; viewModel.clearMessages() }, enabled = !isLoading) {
                        Text("Forgot password?", color = PureWhite)
                    }
                }
                if (!recoveryCompleted) {
                    TextButton(onClick = {
                        if (isForgotPassword) isForgotPassword = false else isSignUp = !isSignUp
                        viewModel.clearMessages()
                    }, enabled = !isLoading) {
                        Text(when {
                            isForgotPassword -> "Back to sign in"
                            isSignUp -> "Already have an account? Sign in"
                            else -> "New to Language Lounge? Create an account"
                        }, color = PureWhite)
                    }
                    if (!isForgotPassword) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.signInWithGoogle(context) { onComplete(NavTab.ACADEMY) } },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianNavy)
                        ) { Text("CONTINUE WITH GOOGLE", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
