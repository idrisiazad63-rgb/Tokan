package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.data.LocalPreferences
import com.example.data.PreferencesStore
import com.example.data.SmartTokenRepository
import com.example.data.stringsFor
import com.example.ui.screens.SmartTokenMainShell
import com.example.ui.theme.SmartTokenTheme
import com.example.viewmodel.SmartTokenViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartTokenAppRoot()
        }
    }
}

@Composable
private fun SmartTokenAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val prefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = LocalPreferences())
    val strings = remember(prefs.language) { stringsFor(prefs.language) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val toggleLanguage: () -> Unit = {
        val next = if (prefs.language == "hi") "en" else "hi"
        scope.launch { prefsStore.setLanguage(next) }
    }
    val toggleDarkMode: () -> Unit = {
        scope.launch { prefsStore.setDarkMode(!prefs.darkMode) }
    }
    val toggleElderlyMode: () -> Unit = {
        scope.launch { prefsStore.setElderlyMode(!prefs.elderlyMode) }
    }

    SmartTokenTheme(
        darkTheme = prefs.darkMode,
        elderlyMode = prefs.elderlyMode,
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                strings = strings,
                darkMode = prefs.darkMode,
                elderlyMode = prefs.elderlyMode,
                onToggleLanguage = toggleLanguage,
                onToggleDarkMode = toggleDarkMode,
                onToggleElderlyMode = toggleElderlyMode,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: SmartTokenViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            val repo = SmartTokenRepository(db, Firebase.auth)
                            SmartTokenViewModel(
                                repository = repo,
                                currentUserId = uid,
                                currentUserEmail = user.email,
                                initialDisplayName = user.displayName ?: "SmartToken User",
                            )
                        }
                    },
                )
                SmartTokenMainShell(
                    viewModel = vm,
                    strings = strings,
                    darkMode = prefs.darkMode,
                    elderlyMode = prefs.elderlyMode,
                    onToggleLanguage = {
                        val next = if (prefs.language == "hi") "en" else "hi"
                        scope.launch { prefsStore.setLanguage(next) }
                        vm.syncPreference(language = next)
                    },
                    onToggleDarkMode = {
                        val next = !prefs.darkMode
                        scope.launch { prefsStore.setDarkMode(next) }
                        vm.syncPreference(darkMode = next)
                    },
                    onToggleElderlyMode = {
                        val next = !prefs.elderlyMode
                        scope.launch { prefsStore.setElderlyMode(next) }
                        vm.syncPreference(elderlyMode = next)
                    },
                )
            }
        }
    }
}
