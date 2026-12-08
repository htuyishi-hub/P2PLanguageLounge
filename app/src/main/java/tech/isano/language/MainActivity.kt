package tech.isano.language

import android.app.Application
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import tech.isano.language.core.engine.auth.SupabaseAuthRepository
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import tech.isano.language.lounge.LoungeViewModel
import tech.isano.language.ui.MainScreen
import tech.isano.language.ui.lounge.LiveLoungeTab
import tech.isano.language.ui.NavTab
import tech.isano.language.ui.onboarding.OnboardingScreen
import tech.isano.language.ui.theme.P2PLanguageLoungeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            P2PLanguageLoungeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LanguageLoungeNavigation()
                }
            }
        }
    }
}

@Composable
fun LanguageLoungeNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val recoveryAccessToken = remember {
        val callbackUri = (context as? MainActivity)?.intent?.data
        val fragmentUri = Uri.parse("https://isano.invalid/?${callbackUri?.fragment.orEmpty()}")
        val recoveryType = fragmentUri.getQueryParameter("type")
        if (recoveryType == "recovery") fragmentUri.getQueryParameter("access_token")
            ?: callbackUri?.getQueryParameter("access_token") else null
    }
    val authRepository = remember { SupabaseAuthRepository(application) }
    val coroutineScope = rememberCoroutineScope()

    // One authenticated room/session coordinator is shared across all communication surfaces.
    val loungeViewModel = remember { LoungeViewModel(application) }

    var initialTab by remember { mutableStateOf(NavTab.ACADEMY) }

    NavHost(
        navController = navController,
        startDestination = "onboarding"
    ) {
        composable("onboarding") {
            OnboardingScreen(
                recoveryAccessToken = recoveryAccessToken,
                onComplete = { targetTab ->
                    initialTab = targetTab
                    navController.navigate("main") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }
        composable("main") {
            MainScreen(
                initialTab = initialTab,
                loungeViewModel = loungeViewModel,
                onNavigateToCanvas = { navController.navigate("live_rooms") },
                onNavigateToTeacherClass = { navController.navigate("live_rooms") },
                onSignOut = {
                    coroutineScope.launch {
                        runCatching { authRepository.signOut() }
                        navController.navigate("onboarding") {
                            popUpTo("main") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
        composable("live_rooms") {
            LiveLoungeTab(
                viewModel = loungeViewModel,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
