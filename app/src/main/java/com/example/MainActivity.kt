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
import androidx.compose.runtime.setValue
import com.example.ui.NerkhyarStoreShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.NerkhyarTheme
import com.example.ui.theme.SeasonTheme
import com.example.ui.theme.ThemePreferenceStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var selectedSeason by remember {
                mutableStateOf(ThemePreferenceStore.loadSeasonTheme(this))
            }
            NerkhyarTheme(seasonTheme = selectedSeason) {
                AppContent(
                    selectedSeason = selectedSeason,
                    onSelectSeason = { newSeason ->
                        selectedSeason = newSeason
                        ThemePreferenceStore.saveSeasonTheme(this, newSeason)
                    },
                )
            }
        }
    }
}

@Composable
fun AppContent(
    selectedSeason: SeasonTheme,
    onSelectSeason: (SeasonTheme) -> Unit,
) {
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

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            NerkhyarStoreShell(
                currentUserId = uid,
                userEmail = user.email,
                selectedSeason = selectedSeason,
                onSelectSeason = onSelectSeason,
            )
        }
    }
}
