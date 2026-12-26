package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.FirestoreLifeRepository
import com.example.preferences.AppPreferences
import com.example.preferences.UserPrefs
import com.example.ui.LifeViewModel
import com.example.ui.MyLifeAppShell
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.MyLifeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent BEFORE ViewModels, UI, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val appPrefs = AppPreferences(applicationContext)

        setContent {
            val prefs by appPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val strings = remember(prefs.languageCode) { AppStrings(isSwahili = prefs.languageCode == "sw") }
            val scope = rememberCoroutineScope()
            val context = LocalContext.current
            val credentialManager = remember(context) { CredentialManager.create(context) }

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            MyLifeTheme(themeMode = prefs.themeMode) {
                val signedInUser = currentUser
                if (signedInUser == null) {
                    AuthScreen(
                        strings = strings,
                        onToggleLanguage = {
                            scope.launch {
                                val next = if (prefs.languageCode == "sw") "en" else "sw"
                                appPrefs.setLanguage(next)
                            }
                        },
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                } else {
                    val uid = signedInUser.uid
                    val displayName = signedInUser.displayName?.takeIf { it.isNotBlank() }
                        ?: signedInUser.email?.substringBefore("@")
                        ?: "User"
                    val email = signedInUser.email

                    key(uid) {
                        val databaseId = remember(context) {
                            context.getString(R.string.firestore_database_id)
                        }
                        val db = remember(databaseId) {
                            FirebaseFirestore.getInstance(databaseId)
                        }
                        val repository = remember(db, uid) {
                            FirestoreLifeRepository(db = db, userId = uid)
                        }
                        val factory = remember(uid, repository, displayName, email, databaseId) {
                            viewModelFactory {
                                initializer {
                                    LifeViewModel(
                                        appContext = context.applicationContext,
                                        repository = repository,
                                        userDisplayName = displayName,
                                        userEmail = email,
                                        databaseId = databaseId
                                    )
                                }
                            }
                        }
                        val viewModel: LifeViewModel = viewModel(key = uid, factory = factory)

                        MyLifeAppShell(
                            viewModel = viewModel,
                            userDisplayName = displayName,
                            userEmail = email,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onComplete = { currentUser = null }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
