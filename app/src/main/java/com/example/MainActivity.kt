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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppRole
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.BumenRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.friendlyFirestoreMessage
import com.example.data.signOutWithCleanup
import com.example.ui.admin.AdminScreen
import com.example.ui.admin.AdminViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.EcoHeroLoadingScreen
import com.example.ui.customer.CustomerScreen
import com.example.ui.customer.CustomerViewModel
import com.example.ui.driver.DriverScreen
import com.example.ui.driver.DriverViewModel
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BumenBioTheme
import com.example.ui.theme.PureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

import com.example.data.SupabaseAuthRepository
import com.example.data.SupabaseSession
import com.example.data.ThemePreferences
import com.example.data.onGoogleSignInClicked
import com.example.ui.auth.SupabaseRoleDashboardScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.data.configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val themePrefs = remember { ThemePreferences(applicationContext) }
            val isDarkTheme by themePrefs.isDarkTheme.collectAsStateWithLifecycle(initialValue = false)
            val appScope = rememberCoroutineScope()
            val onToggleDarkTheme: (Boolean) -> Unit = { enabled ->
                appScope.launch { themePrefs.setDarkTheme(enabled) }
            }
            BumenBioTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BumenAppRoot(
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = onToggleDarkTheme
                    )
                }
            }
        }
    }
}

@Composable
private fun BumenAppRoot(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val supabaseAuth = remember(context) { SupabaseAuthRepository(context.applicationContext) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val supabaseSession by supabaseAuth.sessionFlow.collectAsStateWithLifecycle(initialValue = null)
    var selectedLoginRole by remember { mutableStateOf(AppRole.CUSTOMER) }
    var showWelcome by remember { mutableStateOf(true) }
    var autoSignInAttempted by remember { mutableStateOf(auth.currentUser != null) }

    // Defer CredentialManager IPC and Supabase refresh past first frame so SurfaceSyncGroup never times out
    LaunchedEffect(Unit) {
        delay(500L)
        if (auth.currentUser == null && !autoSignInAttempted) {
            autoSignInAttempted = true
            val refreshed = supabaseAuth.refreshIfNeeded()
            if (refreshed == null && auth.currentUser == null) {
                val cm = CredentialManager.create(context.applicationContext)
                attemptAutoSignIn(
                    context = context,
                    credentialManager = cm,
                    scope = scope,
                    onAuthSuccess = {},
                    onUnauthenticated = {}
                )
            }
        }
    }

    val user = currentUser
    val sbSession: SupabaseSession? = supabaseSession
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedRoleRouter(
                    user = user,
                    requestedRole = sbSession?.role ?: selectedLoginRole,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onSignOut = {
                        val cm = CredentialManager.create(context.applicationContext)
                        signOutWithCleanup(cm, scope) {
                            scope.launch { supabaseAuth.signOut() }
                        }
                    }
                )
            }
        }

        sbSession != null -> {
            key("sb_${sbSession.userId}") {
                SupabaseRoleDashboardScreen(
                    session = sbSession,
                    onLinkGoogleCloud = {
                        val cm = CredentialManager.create(context.applicationContext)
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = cm,
                            scope = scope,
                            onAuthSuccess = { selectedLoginRole = sbSession.role },
                            onAuthError = {},
                            onAuthCancelled = {}
                        )
                    },
                    onSignOut = {
                        scope.launch { supabaseAuth.signOut() }
                    }
                )
            }
        }

        showWelcome -> {
            com.example.ui.auth.WelcomeScreen(
                onGetStarted = { showWelcome = false }
            )
        }

        else -> {
            AuthScreen(
                selectedRole = selectedLoginRole,
                onSelectRole = { selectedLoginRole = it },
                supabaseAuth = supabaseAuth,
                onGoogleAuthSuccess = { _, role ->
                    selectedLoginRole = role
                },
                onSupabaseAuthSuccess = { session ->
                    selectedLoginRole = session.role
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedRoleRouter(
    user: FirebaseUser,
    requestedRole: AppRole,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val db = remember(context) {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }
    val repository = remember(db) { BumenRepository(db) }

    var profile by remember(user.uid) { mutableStateOf<UserProfile?>(null) }
    var initError by remember(user.uid) { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableStateOf(0) }

    val isAuthorizedAdmin = remember(user.email, user.isEmailVerified) {
        user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    LaunchedEffect(user.uid, retryTick) {
        initError = null
        val res = repository.ensureUserProfile(
            uid = user.uid,
            displayName = user.displayName.orEmpty(),
            email = user.email.orEmpty(),
            photoUrl = user.photoUrl?.toString(),
            requestedRole = requestedRole
        )
        res.onSuccess { profile = it }
            .onFailure { initError = friendlyFirestoreMessage(it, "Gagal memuat profil akun.") }
    }

    // Single shared live listener on users/{uid} (avoids duplicate listeners in role ViewModels)
    LaunchedEffect(user.uid, profile != null) {
        if (profile == null) return@LaunchedEffect
        repository.observeUserProfile(user.uid).collect { updated ->
            if (updated != null) profile = updated
        }
    }

    if (initError != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = initError.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { retryTick++ },
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
            ) {
                Text("Coba Lagi", color = PureWhite)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("Keluar", color = PureWhite)
            }
        }
        return
    }

    val activeProfile = profile
    if (activeProfile == null) {
        EcoHeroLoadingScreen(roleHint = "Menyiapkan ruang kerja ${requestedRole.label}...")
        return
    }

    when (activeProfile.appRole) {
        AppRole.CUSTOMER -> {
            val vm: CustomerViewModel = viewModel(
                key = "customer_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val appDb = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        CustomerViewModel(BumenRepository(appDb), user.uid)
                    }
                }
            )
            CustomerScreen(
                viewModel = vm,
                fallbackProfile = activeProfile,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onSignOut = onSignOut
            )
        }

        AppRole.DRIVER -> {
            val vm: DriverViewModel = viewModel(
                key = "driver_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val appDb = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        DriverViewModel(BumenRepository(appDb), user.uid)
                    }
                }
            )
            DriverScreen(
                viewModel = vm,
                fallbackProfile = activeProfile,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onSignOut = onSignOut
            )
        }

        AppRole.ADMIN -> {
            val vm: AdminViewModel = viewModel(
                key = "admin_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val appDb = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        AdminViewModel(BumenRepository(appDb), user.uid, isAuthorizedAdmin)
                    }
                }
            )
            AdminScreen(
                viewModel = vm,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onSignOut = onSignOut
            )
        }
    }
}
