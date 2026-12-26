package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.data.firebase.AzahRepository
import com.example.data.local.PreferencesStore
import com.example.ui.AzahAppScaffold
import com.example.ui.theme.AzahAdminTheme
import com.example.viewmodel.AzahViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AzahRoot()
        }
    }
}

@Composable
fun AzahRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val prefs = remember(context) { PreferencesStore(context.applicationContext) }
    val darkModePref by prefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
    val isDark = darkModePref ?: isSystemInDarkTheme()

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    AzahAdminTheme(darkTheme = isDark) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = {})
        } else {
            val uid = user.uid
            key(uid) {
                val vm: AzahViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            AzahViewModel(
                                repository = AzahRepository(db),
                                prefs = PreferencesStore(app),
                                currentUserId = uid,
                                userDisplayName = user.displayName ?: "Administrador AZAH",
                                userEmail = user.email ?: ""
                            )
                        }
                    }
                )
                AzahAppScaffold(
                    viewModel = vm,
                    userEmail = user.email ?: "",
                    isDarkMode = isDark,
                    onSignOutComplete = {}
                )
            }
        }
    }
}
