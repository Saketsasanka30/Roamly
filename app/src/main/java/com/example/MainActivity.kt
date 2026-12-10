package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiTravelRepository
import com.example.data.RoamlyRepository
import com.example.data.WeatherService
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.ui.screens.RoamlyShell
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.RoamlyTheme
import com.example.ui.viewmodel.RoamlyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Full edge-to-edge display tailored for tall thin-bezel AMOLED displays
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            RoamlyAppRoot(
                onSystemBarThemeChange = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            )
        }
    }
}

@Composable
fun RoamlyAppRoot(
    onSystemBarThemeChange: (Boolean) -> Unit = {}
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        DisposableEffect(Unit) {
            onSystemBarThemeChange(true)
            onDispose { }
        }
        RoamlyTheme(darkTheme = true) {
            WelcomeAuthScreen(
                onAuthSuccess = { /* authStateFlow updates automatically */ }
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Explorer"
        key(uid) {
            val viewModel: RoamlyViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        RoamlyViewModel(
                            repository = RoamlyRepository(db, auth),
                            aiRepository = AiTravelRepository(),
                            weatherService = WeatherService(),
                            currentUserId = uid,
                            initialDisplayName = displayName
                        )
                    }
                }
            )
            val darkTheme by viewModel.darkMode.collectAsStateWithLifecycle()
            DisposableEffect(darkTheme) {
                onSystemBarThemeChange(darkTheme)
                onDispose { }
            }
            RoamlyTheme(darkTheme = darkTheme) {
                RoamlyShell(
                    viewModel = viewModel,
                    onSignedOut = { /* authStateFlow updates automatically */ }
                )
            }
        }
    }
}
