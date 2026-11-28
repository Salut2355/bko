package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.remote.CloudSyncManager
import com.example.data.repository.CapSavoirRepository
import com.example.ui.CapSavoirApp
import com.example.ui.CapSavoirTheme
import com.example.ui.CapSavoirViewModel
import com.example.ui.auth.AuthScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val deepInk = Color.parseColor("#172B46")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(deepInk),
            navigationBarStyle = SystemBarStyle.dark(deepInk)
        )

        val database = AppDatabase.getInstance(applicationContext)

        setContent {
            CapSavoirTheme {
                AppRoot(database = database)
            }
        }
    }
}

@Composable
private fun AppRoot(database: AppDatabase) {
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.currentUserFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val context = LocalContext.current
            val vm: CapSavoirViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val db = FirebaseFirestore.getInstance(
                            context.getString(R.string.firestore_database_id)
                        )
                        val sync = CloudSyncManager(db, database, user.uid, auth)
                        val repository = CapSavoirRepository(database, sync)
                        CapSavoirViewModel(
                            repository = repository,
                            cloudSync = sync,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty()
                        )
                    }
                }
            )
            CapSavoirApp(viewModel = vm)
        }
    }
}

private fun FirebaseAuth.currentUserFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}
