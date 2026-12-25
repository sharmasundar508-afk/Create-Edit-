package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import com.example.ai.configureAppCheck
import com.example.network.OnlineNetworkMonitor
import com.example.ui.EditorViewModel
import com.example.ui.RaistarEditorScreen
import com.example.ui.components.OnlineRequiredBlockerScreen
import com.example.ui.components.TechieRaiSplashOverlay
import com.example.ui.components.signOutFromCloud
import com.example.ui.theme.RaistarTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@UnstableApi
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModel, or AI calls
        configureAppCheck(this, intent)

        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            )
        }
        setContent {
            RaistarTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                val scope = rememberCoroutineScope()

                // Real-time 100% Online connectivity monitor (no offline mode, zero redundant recompositions)
                val networkMonitor = remember { OnlineNetworkMonitor(applicationContext) }
                DisposableEffect(networkMonitor) {
                    networkMonitor.start()
                    onDispose { networkMonitor.stop() }
                }
                val networkState by networkMonitor.state.collectAsStateWithLifecycle()

                // Optional Firebase Auth state — users edit & use all AI features immediately as guests;
                // Google Sign-In is strictly optional for Cloud Backup, Community Templates & QR Sync.
                val firebaseReady = remember {
                    runCatching { FirebaseApp.getApps(applicationContext).isNotEmpty() }.getOrDefault(false)
                }
                var currentUser by remember {
                    mutableStateOf(
                        if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
                    )
                }
                DisposableEffect(firebaseReady) {
                    if (!firebaseReady) {
                        onDispose { }
                    } else {
                        val listener = FirebaseAuth.AuthStateListener { auth ->
                            currentUser = auth.currentUser
                        }
                        runCatching { Firebase.auth.addAuthStateListener(listener) }
                        onDispose { runCatching { Firebase.auth.removeAuthStateListener(listener) } }
                    }
                }

                // Stable EditorViewModel prevents player/thumbnail recreation lag across auth changes
                val editorViewModel: EditorViewModel = viewModel(
                    factory = EditorViewModel.Factory(application = application)
                )
                LaunchedEffect(networkState.isOnline) {
                    editorViewModel.onNetworkStateChanged(networkState.isOnline)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    RaistarEditorScreen(
                        viewModel = editorViewModel,
                        onlineNetworkState = networkState,
                        isSignedIn = currentUser != null,
                        onSignOut = {
                            if (currentUser != null) {
                                signOutFromCloud(
                                    context = this@MainActivity,
                                    scope = scope,
                                    onSignedOut = { currentUser = null }
                                )
                            } else {
                                editorViewModel.setShowCloudSyncSheet(true, initialTab = 0)
                            }
                        }
                    )

                    TechieRaiSplashOverlay(
                        visible = showSplash,
                        onFinished = { showSplash = false }
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                com.example.media.ProPerformanceEngine.trimForMemoryPressure(aggressive = true)
            }
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                com.example.media.ProPerformanceEngine.trimForMemoryPressure(aggressive = false)
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onLowMemory() {
        super.onLowMemory()
        com.example.media.ProPerformanceEngine.trimForMemoryPressure(aggressive = true)
    }
}
