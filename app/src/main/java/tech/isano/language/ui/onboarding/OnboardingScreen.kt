package tech.isano.language.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    viewModel: OnboardingViewModel = viewModel()
) {
    var isSignUp by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    val isLoading by viewModel.isAuthenticating.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val notice by viewModel.noticeMessage.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.restoreSession { onComplete(NavTab.ACADEMY) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNavy)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = "Language Lounge",
                tint = WarmCoral,
                modifier = Modifier.height(76.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "LANGUAGE LOUNGE",
                color = PureWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Learn together. Practice with the world.",
                color = MutedSlateGrey,
                textAlign = TextAlign.Center,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(34.dp))
            Text(
                text = if (isSignUp) "Create your free account" else "Welcome back",
                color = PureWhite,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(18.dp))

            if (isSignUp) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your name") },
                    singleLine = true,
                    enabled = !isLoading
                )
                Spacer(Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Email address") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                enabled = !isLoading
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Password (at least 8 characters)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                enabled = !isLoading
            )

            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(error.orEmpty(), color = WarmCoral, textAlign = TextAlign.Center)
            }
            if (!notice.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(notice.orEmpty(), color = MaterialTheme.colorScheme.tertiary, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    if (isSignUp) {
                        viewModel.signUp(email, password, displayName) {
                            onComplete(NavTab.ACADEMY)
                        }
                    } else {
                        viewModel.signIn(email, password) {
                            onComplete(NavTab.ACADEMY)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isLoading && email.contains("@") && password.length >= 8 &&
                    (!isSignUp || displayName.isNotBlank()),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmCoral, contentColor = PureWhite)
            ) {
                if (isLoading) CircularProgressIndicator(color = PureWhite, modifier = Modifier.height(22.dp))
                else Text(if (isSignUp) "CREATE ACCOUNT" else "SIGN IN", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { viewModel.signInWithGoogle(context) { onComplete(NavTab.ACADEMY) } },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                enabled = !isLoading,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianNavy)
            ) {
                Text("CONTINUE WITH GOOGLE", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(14.dp))
            TextButton(
                onClick = { isSignUp = !isSignUp },
                enabled = !isLoading
            ) {
                Text(
                    if (isSignUp) "Already have an account? Sign in"
                    else "New to Language Lounge? Create an account",
                    color = PureWhite
                )
            }
        }
    }
}
