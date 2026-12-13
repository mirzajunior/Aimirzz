package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.preferences.ThemePreferences
import com.example.firebase.configureAppCheck
import com.example.ui.KaryaApp
import com.example.ui.components.AuthScreen
import com.example.ui.components.SmoothSplashScreen
import com.example.ui.theme.KaryaAiTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.KaryaViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

private enum class RootStage {
    SPLASH,
    AUTH,
    APP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        if (FirebaseApp.getApps(this).isEmpty()) {
            setContent {
                KaryaAiTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.firebase_config_missing_title),
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.firebase_config_missing_message),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            return
        }

        setContent {
            val themePrefs = remember { ThemePreferences(applicationContext) }
            val themePreference by themePrefs.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.SYSTEM
            )
            val auth = remember { Firebase.auth }
            val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = auth.currentUser
            )
            val credentialManager = remember { CredentialManager.create(this) }
            val scope = rememberCoroutineScope()
            var splashComplete by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope
                )
                delay(1050L)
                splashComplete = true
            }

            KaryaAiTheme(themePreference = themePreference) {
                val user = currentUser
                val stage = when {
                    !splashComplete -> RootStage.SPLASH
                    user == null -> RootStage.AUTH
                    else -> RootStage.APP
                }

                Crossfade(
                    targetState = stage,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                    label = "root_stage_crossfade"
                ) { targetStage ->
                    when (targetStage) {
                        RootStage.SPLASH -> SmoothSplashScreen()
                        RootStage.AUTH -> AuthScreen(onAuthSuccess = {})
                        RootStage.APP -> {
                            val activeUser = user ?: return@Crossfade
                            key(activeUser.uid) {
                                val viewModel: KaryaViewModel = viewModel(key = activeUser.uid)
                                KaryaApp(
                                    viewModel = viewModel,
                                    userDisplayName = activeUser.displayName,
                                    userEmail = activeUser.email,
                                    onSignOut = {
                                        viewModel.stopGeneration()
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
