package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.features.auth.AuthScreen
import com.example.services.PreferencesStore
import com.example.ui.MainAppShell
import com.example.ui.theme.SehatSaathiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = PreferencesStore(applicationContext)

        setContent {
            val darkMode by prefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)
            val storedLangCode by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = "hinglish")
            val scope = rememberCoroutineScope()

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val lang = AppLanguage.fromCode(storedLangCode)
            SehatSaathiTheme(
                darkTheme = darkMode,
                useDevanagari = lang == AppLanguage.HINDI,
            ) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        language = lang,
                        onLanguageSelected = { selected ->
                            scope.launch { prefs.setLanguage(selected.code) }
                        },
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    )
                } else {
                    key(user.uid) {
                        MainAppShell(
                            currentUserId = user.uid,
                            displayName = user.displayName,
                            fallbackLanguage = lang,
                            darkMode = darkMode,
                            prefs = prefs,
                            onLanguageFallbackChanged = { selected ->
                                scope.launch { prefs.setLanguage(selected.code) }
                            },
                        )
                    }
                }
            }
        }
    }
}
