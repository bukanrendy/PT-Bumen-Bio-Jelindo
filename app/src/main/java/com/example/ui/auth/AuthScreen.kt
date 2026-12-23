package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.AppConfig
import com.example.data.AppRole
import com.example.data.SupabaseAuthRepository
import com.example.data.SupabaseSession
import com.example.data.SupabaseSignUpOutcome
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.InputFillSage
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    selectedRole: AppRole,
    onSelectRole: (AppRole) -> Unit,
    supabaseAuth: SupabaseAuthRepository,
    onGoogleAuthSuccess: (FirebaseUser, AppRole) -> Unit,
    onSupabaseAuthSuccess: (SupabaseSession) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var isSupabaseBusy by remember { mutableStateOf(false) }
    var isGoogleBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val clearFeedback = {
        errorMessage = null
        infoMessage = null
    }

    // Return to Login view when system back is pressed on Register screen
    BackHandler(enabled = isSignUpMode) {
        clearFeedback()
        isSignUpMode = false
    }

    val handleGoogleSignIn: () -> Unit = {
        clearFeedback()
        isGoogleBusy = true
        val credentialManager = CredentialManager.create(context.applicationContext)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user ->
                isGoogleBusy = false
                onGoogleAuthSuccess(user, selectedRole)
            },
            onAuthError = { msg ->
                isGoogleBusy = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isGoogleBusy = false
                errorMessage = "Login Google dibatalkan."
            }
        )
    }

    val handleSupabaseSubmit: () -> Unit = {
        clearFeedback()
        when {
            !AppConfig.isSupabaseConfigured ->
                errorMessage = "Supabase belum aktif. Tambahkan SUPABASE_URL & SUPABASE_ANON_KEY di panel Secrets AI Studio, atau masuk langsung menggunakan tombol Google di bawah."
            isSignUpMode && fullName.trim().length < 2 ->
                errorMessage = "Masukkan nama lengkap Anda."
            !email.contains("@") || !email.contains(".") ->
                errorMessage = "Masukkan alamat email yang valid."
            password.length < 6 ->
                errorMessage = "Kata sandi minimal 6 karakter."
            isSignUpMode && password != confirmPassword ->
                errorMessage = "Konfirmasi kata sandi tidak cocok."
            isSignUpMode -> {
                val registerRole = if (selectedRole == AppRole.DRIVER) AppRole.DRIVER else AppRole.CUSTOMER
                scope.launch {
                    isSupabaseBusy = true
                    val res = supabaseAuth.signUpWithEmail(email, password, fullName, registerRole)
                    isSupabaseBusy = false
                    res.onSuccess { outcome ->
                        when (outcome) {
                            is SupabaseSignUpOutcome.SignedIn -> onSupabaseAuthSuccess(outcome.session)
                            is SupabaseSignUpOutcome.ConfirmationRequired -> {
                                infoMessage = outcome.message
                                isSignUpMode = false
                                confirmPassword = ""
                            }
                        }
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Gagal mendaftar ke Supabase."
                    }
                }
            }
            else -> {
                scope.launch {
                    isSupabaseBusy = true
                    val res = supabaseAuth.signInWithEmail(email, password)
                    isSupabaseBusy = false
                    res.onSuccess { session ->
                        onSupabaseAuthSuccess(session)
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Email atau kata sandi salah."
                    }
                }
            }
        }
    }

    val handleForgotPassword: () -> Unit = {
        clearFeedback()
        if (!AppConfig.isSupabaseConfigured) {
            errorMessage = "Supabase belum aktif. Tambahkan SUPABASE_URL & SUPABASE_ANON_KEY di panel Secrets AI Studio terlebih dahulu."
        } else if (!email.contains("@")) {
            errorMessage = "Masukkan email Anda terlebih dahulu untuk reset kata sandi."
        } else {
            scope.launch {
                isSupabaseBusy = true
                val res = supabaseAuth.sendPasswordReset(email)
                isSupabaseBusy = false
                res.onSuccess {
                    infoMessage = "Tautan reset kata sandi telah dikirim ke $email."
                }.onFailure {
                    errorMessage = it.message ?: "Gagal mengirim tautan reset kata sandi."
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .imePadding()
    ) {
        AnimatedContent(
            targetState = isSignUpMode,
            transitionSpec = {
                val dir = if (targetState) 1 else -1
                (slideInHorizontally(tween(280)) { it / 4 * dir } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(240)) { -it / 4 * dir } + fadeOut(tween(200)))
            },
            label = "authModeTransition"
        ) { signUp ->
            if (!signUp) {
                LoginView(
                    selectedRole = selectedRole,
                    onSelectRole = {
                        clearFeedback()
                        onSelectRole(it)
                    },
                    email = email,
                    onEmailChange = { email = it; errorMessage = null },
                    password = password,
                    onPasswordChange = { password = it; errorMessage = null },
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                    isSupabaseBusy = isSupabaseBusy,
                    isGoogleBusy = isGoogleBusy,
                    errorMessage = errorMessage,
                    infoMessage = infoMessage,
                    onSubmit = handleSupabaseSubmit,
                    onForgotPassword = handleForgotPassword,
                    onGoogleSignIn = handleGoogleSignIn,
                    onSwitchToSignUp = {
                        clearFeedback()
                        if (selectedRole == AppRole.ADMIN) onSelectRole(AppRole.CUSTOMER)
                        isSignUpMode = true
                    }
                )
            } else {
                RegisterView(
                    selectedRole = if (selectedRole == AppRole.DRIVER) AppRole.DRIVER else AppRole.CUSTOMER,
                    onSelectRole = {
                        clearFeedback()
                        onSelectRole(it)
                    },
                    fullName = fullName,
                    onFullNameChange = { fullName = it; errorMessage = null },
                    email = email,
                    onEmailChange = { email = it; errorMessage = null },
                    password = password,
                    onPasswordChange = { password = it; errorMessage = null },
                    confirmPassword = confirmPassword,
                    onConfirmPasswordChange = { confirmPassword = it; errorMessage = null },
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                    confirmPasswordVisible = confirmPasswordVisible,
                    onToggleConfirmPasswordVisibility = { confirmPasswordVisible = !confirmPasswordVisible },
                    isSupabaseBusy = isSupabaseBusy,
                    isGoogleBusy = isGoogleBusy,
                    errorMessage = errorMessage,
                    infoMessage = infoMessage,
                    onSubmit = handleSupabaseSubmit,
                    onGoogleSignIn = handleGoogleSignIn,
                    onBackToLogin = {
                        clearFeedback()
                        isSignUpMode = false
                    }
                )
            }
        }
    }
}

@Composable
private fun LoginView(
    selectedRole: AppRole,
    onSelectRole: (AppRole) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    isSupabaseBusy: Boolean,
    isGoogleBusy: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSwitchToSignUp: () -> Unit
) {
    val allRoles = remember { listOf(AppRole.CUSTOMER, AppRole.DRIVER, AppRole.ADMIN) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Full-bleed curved green botanical hero banner
        AuthLeavesHeroHeader(height = 248.dp)

        // Centered form body with floating right leaf accent
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
        ) {
            FloatingLeafAccent(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 0.dp),
                size = 86.dp,
                rotation = -16f
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Selamat datang",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = ForestGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "masuk ke akun ${selectedRole.label.lowercase()} Anda",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SageMuted),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                // Multi-role switcher: Pelanggan / Driver / Admin
                AuthRoleSelector(
                    roles = allRoles,
                    selectedRole = selectedRole,
                    onSelectRole = onSelectRole
                )

                Spacer(Modifier.height(16.dp))

                BotanicalTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = "Masukkan Email",
                    leadingIcon = Icons.Rounded.Email,
                    keyboardType = KeyboardType.Email,
                    testTag = "supabase_email_input"
                )

                Spacer(Modifier.height(12.dp))

                BotanicalTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    placeholder = "Kata Sandi",
                    leadingIcon = Icons.Rounded.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = onTogglePasswordVisibility,
                    testTag = "supabase_password_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onForgotPassword,
                        modifier = Modifier.testTag("auth_forgot_password")
                    ) {
                        Text(
                            text = "Lupa Kata Sandi?",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = BotanicalEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                AuthFeedbackBanner(infoMessage = infoMessage, errorMessage = errorMessage)
                SupabaseConfigNotice()

                Button(
                    onClick = onSubmit,
                    enabled = !isSupabaseBusy && !isGoogleBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("supabase_submit_button"),
                    shape = RoundedCornerShape(28.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BotanicalEmerald,
                        contentColor = PureWhite
                    )
                ) {
                    if (isSupabaseBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = PureWhite,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = "Masuk · ${selectedRole.label}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            )
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                AuthDividerLabel("Atau masuk dengan")

                Spacer(Modifier.height(14.dp))

                GoogleAuthButton(
                    roleLabel = selectedRole.label,
                    isBusy = isGoogleBusy,
                    enabled = !isSupabaseBusy,
                    onClick = onGoogleSignIn
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .clickable(onClick = onSwitchToSignUp)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .testTag("auth_mode_signup"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Belum punya akun? ",
                        style = MaterialTheme.typography.bodySmall.copy(color = SageMuted)
                    )
                    Text(
                        text = "Daftar",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun RegisterView(
    selectedRole: AppRole,
    onSelectRole: (AppRole) -> Unit,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    confirmPasswordVisible: Boolean,
    onToggleConfirmPasswordVisibility: () -> Unit,
    isSupabaseBusy: Boolean,
    isGoogleBusy: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onSubmit: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val registerRoles = remember { listOf(AppRole.CUSTOMER, AppRole.DRIVER) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
        ) {
            // Top-left circular back button matching the mockup
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 16.dp),
                shape = CircleShape,
                color = InputFillSage
            ) {
                IconButton(
                    onClick = onBackToLogin,
                    modifier = Modifier.testTag("auth_back_to_login")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke halaman masuk",
                        tint = ForestGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Top-right floating leaf accent
            FloatingLeafAccent(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 26.dp),
                size = 90.dp,
                rotation = -18f
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(74.dp))

                Text(
                    text = "Daftar",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = ForestGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Buat akun baru Anda",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SageMuted),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                // Role selector for self-registration (Pelanggan / Driver)
                AuthRoleSelector(
                    roles = registerRoles,
                    selectedRole = selectedRole,
                    onSelectRole = onSelectRole
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Akun Admin ditetapkan langsung melalui panel Supabase.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = SageMuted.copy(alpha = 0.85f)
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                BotanicalTextField(
                    value = fullName,
                    onValueChange = onFullNameChange,
                    placeholder = "Nama Lengkap",
                    leadingIcon = Icons.Rounded.Person,
                    testTag = "supabase_name_input"
                )
                Spacer(Modifier.height(12.dp))

                BotanicalTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = "Email",
                    leadingIcon = Icons.Rounded.Email,
                    keyboardType = KeyboardType.Email,
                    testTag = "supabase_email_input"
                )
                Spacer(Modifier.height(12.dp))

                BotanicalTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    placeholder = "Kata Sandi",
                    leadingIcon = Icons.Rounded.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = onTogglePasswordVisibility,
                    testTag = "supabase_password_input"
                )
                Spacer(Modifier.height(12.dp))

                BotanicalTextField(
                    value = confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    placeholder = "Konfirmasi Kata Sandi",
                    leadingIcon = Icons.Rounded.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = confirmPasswordVisible,
                    onTogglePasswordVisibility = onToggleConfirmPasswordVisibility,
                    testTag = "supabase_confirm_password_input"
                )

                Spacer(Modifier.height(16.dp))

                AuthFeedbackBanner(infoMessage = infoMessage, errorMessage = errorMessage)
                SupabaseConfigNotice()

                Button(
                    onClick = onSubmit,
                    enabled = !isSupabaseBusy && !isGoogleBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("supabase_submit_button"),
                    shape = RoundedCornerShape(28.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BotanicalEmerald,
                        contentColor = PureWhite
                    )
                ) {
                    if (isSupabaseBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = PureWhite,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = "Daftar · ${selectedRole.label}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            )
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                AuthDividerLabel("Atau masuk dengan")

                Spacer(Modifier.height(14.dp))

                GoogleAuthButton(
                    roleLabel = selectedRole.label,
                    isBusy = isGoogleBusy,
                    enabled = !isSupabaseBusy,
                    onClick = onGoogleSignIn
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .clickable(onClick = onBackToLogin)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .testTag("auth_mode_login"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Sudah punya akun? ",
                        style = MaterialTheme.typography.bodySmall.copy(color = SageMuted)
                    )
                    Text(
                        text = "Masuk",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AuthDividerLabel(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color(0xFFE3EAE5)
        )
        Text(
            text = "  $label  ",
            style = MaterialTheme.typography.labelSmall.copy(color = SageMuted)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color(0xFFE3EAE5)
        )
    }
}

@Composable
private fun AuthFeedbackBanner(infoMessage: String?, errorMessage: String?) {
    AnimatedVisibility(visible = infoMessage != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            color = BioGreenLight
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = infoMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(color = ForestGreen)
                )
            }
        }
    }

    AnimatedVisibility(visible = errorMessage != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            color = StatusErrorBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, null, tint = StatusError, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(color = StatusError)
                )
            }
        }
    }
}

@Composable
private fun SupabaseConfigNotice() {
    if (!AppConfig.isSupabaseConfigured) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            color = OilGoldLight
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, null, tint = OilGoldDeep, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Tambahkan SUPABASE_URL & SUPABASE_ANON_KEY di panel Secrets AI Studio untuk mengaktifkan autentikasi Supabase.",
                    style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep)
                )
            }
        }
    }
}
