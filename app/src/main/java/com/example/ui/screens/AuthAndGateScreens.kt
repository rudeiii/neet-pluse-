package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.AuthIntent
import com.example.data.model.AuthValidation
import com.example.data.model.StudentRegistrationDraft
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconAction
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

private enum class AuthRoute {
    WELCOME,
    STUDENT_LOGIN,
    STUDENT_SIGNUP,
    ADMIN_LOGIN,
    FORGOT_PASSWORD,
    AUTH_ERROR
}

@Composable
fun AuthScreen(
    initialErrorMessage: String? = null,
    openAdminLoginDirectly: Boolean = false,
    onAdminRouteConsumed: () -> Unit = {},
    onAuthSuccess: (AuthIntent, StudentRegistrationDraft?) -> Unit,
    onClearInitialError: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var route by remember(initialErrorMessage, openAdminLoginDirectly) {
        mutableStateOf(
            when {
                !initialErrorMessage.isNullOrBlank() -> AuthRoute.AUTH_ERROR
                openAdminLoginDirectly -> AuthRoute.ADMIN_LOGIN
                else -> AuthRoute.WELCOME
            }
        )
    }
    LaunchedEffect(openAdminLoginDirectly) {
        if (openAdminLoginDirectly) {
            route = AuthRoute.ADMIN_LOGIN
            onAdminRouteConsumed()
        }
    }
    var lastRetryRoute by remember { mutableStateOf(AuthRoute.STUDENT_LOGIN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }

    // Silent session restoration only on clean app launch (never loop after an auth error bounce)
    LaunchedEffect(initialErrorMessage == null) {
        if (initialErrorMessage == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { onAuthSuccess(AuthIntent.STUDENT_LOGIN, null) },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val launchGoogleSignIn: (AuthIntent, StudentRegistrationDraft?) -> Unit = { intent, draft ->
        isLoading = true
        errorMessage = null
        lastRetryRoute = when (intent) {
            AuthIntent.STUDENT_SIGNUP -> AuthRoute.STUDENT_SIGNUP
            AuthIntent.ADMIN_LOGIN -> AuthRoute.ADMIN_LOGIN
            AuthIntent.STUDENT_LOGIN -> AuthRoute.STUDENT_LOGIN
        }
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onClearInitialError()
                onAuthSuccess(intent, draft)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
                route = AuthRoute.AUTH_ERROR
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    if (route != AuthRoute.WELCOME) {
        BackHandler {
            onClearInitialError()
            errorMessage = null
            route = AuthRoute.WELCOME
        }
    }

    when (route) {
        AuthRoute.WELCOME -> WelcomeAuthStep(
            onStudentLogin = { route = AuthRoute.STUDENT_LOGIN },
            onStudentSignup = { route = AuthRoute.STUDENT_SIGNUP },
            onForgotPassword = { route = AuthRoute.FORGOT_PASSWORD },
            onAdminLogin = { route = AuthRoute.ADMIN_LOGIN }
        )

        AuthRoute.STUDENT_LOGIN -> StudentLoginStep(
            isLoading = isLoading,
            onBack = { route = AuthRoute.WELCOME },
            onSignIn = { launchGoogleSignIn(AuthIntent.STUDENT_LOGIN, null) },
            onGoToSignup = { route = AuthRoute.STUDENT_SIGNUP },
            onForgotPassword = { route = AuthRoute.FORGOT_PASSWORD }
        )

        AuthRoute.STUDENT_SIGNUP -> StudentSignupStep(
            isLoading = isLoading,
            onBack = { route = AuthRoute.WELCOME },
            onRegister = { draft -> launchGoogleSignIn(AuthIntent.STUDENT_SIGNUP, draft) },
            onGoToLogin = { route = AuthRoute.STUDENT_LOGIN }
        )

        AuthRoute.ADMIN_LOGIN -> AdminLoginStep(
            isLoading = isLoading,
            onBack = { route = AuthRoute.WELCOME },
            onAdminSignIn = { launchGoogleSignIn(AuthIntent.ADMIN_LOGIN, null) }
        )

        AuthRoute.FORGOT_PASSWORD -> ForgotPasswordStep(
            onBack = { route = AuthRoute.WELCOME },
            onOpenGoogleRecovery = {
                runCatching {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://accounts.google.com/signin/recovery")
                    )
                    context.startActivity(intent)
                }
            }
        )

        AuthRoute.AUTH_ERROR -> AuthSessionErrorScreen(
            message = errorMessage ?: "Unable to complete sign-in. Please check your connection and try again.",
            primaryActionLabel = "Try Again",
            onPrimaryAction = {
                onClearInitialError()
                errorMessage = null
                route = lastRetryRoute
            },
            secondaryActionLabel = "Back to Welcome",
            onSecondaryAction = {
                onClearInitialError()
                errorMessage = null
                route = AuthRoute.WELCOME
            }
        )
    }
}

@Composable
private fun AuthStepShell(
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (onBack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconAction(
                        onClick = onBack,
                        modifier = Modifier.testTag("auth_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun WelcomeAuthStep(
    onStudentLogin: () -> Unit,
    onStudentSignup: () -> Unit,
    onForgotPassword: () -> Unit,
    onAdminLogin: () -> Unit
) {
    AuthStepShell {
        GlassSurface(
            level = GlassLevel.HERO,
            shape = RoundedCornerShape(24.dp),
            accentColor = ElectricCyan,
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_neet_banner_1797581954047),
                    contentDescription = "NEET study illustration",
                    contentScale = ContentScale.Crop,
                    alpha = 0.55f,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MidnightNavy.copy(alpha = 0.25f),
                                    MidnightNavy.copy(alpha = 0.90f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    var badgeTapCount by remember { mutableIntStateOf(0) }
                    GlassBadge(
                        text = "NEET STUDY SUITE",
                        accentColor = ElectricCyan,
                        modifier = Modifier.clickable(
                            interactionSource = null,
                            indication = null
                        ) {
                            badgeTapCount++
                            if (badgeTapCount >= 5) {
                                badgeTapCount = 0
                                onAdminLogin()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Precision NEET Study & Practice Platform",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        FeatureHighlightRow(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            accentColor = ElectricCyan,
            title = "Structured NCERT Syllabus",
            subtitle = "Chapter & topic progress across Physics, Chemistry & Biology — cached locally."
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = Icons.Rounded.CalendarMonth,
            accentColor = EmeraldGlow,
            title = "Editable Daily Planner & Tracker",
            subtitle = "Organize study blocks, focus sessions & streaks with deterministic logic."
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = Icons.Rounded.AutoAwesome,
            accentColor = AquaGlow,
            title = "On-Demand AI Doubt & Test Lab",
            subtitle = "Step-by-step NEET doubt solving & custom MCQ tests only when requested."
        )

        Spacer(modifier = Modifier.height(20.dp))
        GlassButton(
            onClick = onStudentLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("welcome_student_login_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.auth_welcome_login), fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        GlassSecondaryButton(
            onClick = onStudentSignup,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("welcome_signup_button")
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = ElectricCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.auth_welcome_signup))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onForgotPassword,
                modifier = Modifier.testTag("welcome_forgot_password_button")
            ) {
                Text(stringResource(R.string.auth_forgot_password), color = CoolGrey)
            }
        }
    }
}

@Composable
private fun StudentLoginStep(
    isLoading: Boolean,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onGoToSignup: () -> Unit,
    onForgotPassword: () -> Unit
) {
    AuthStepShell(onBack = onBack) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = ElectricCyan,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassBadge(text = "STUDENT ACCESS", accentColor = ElectricCyan)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Welcome Back",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Sign in with your verified Google account. Account role and approval status are checked securely by the server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolGrey,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                GlassSurface(
                    level = GlassLevel.SUBTLE,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "No passwords are stored by NeetPulse. Direct email/password sign-in requires enabling it in the Firebase Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite.copy(alpha = 0.85f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                GlassButton(
                    onClick = onSignIn,
                    enabled = !isLoading,
                    isLoading = isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (!isLoading) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isLoading) "Signing in..." else stringResource(R.string.sign_in_google))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onGoToSignup) {
                        Text("Create Account", color = ElectricCyan)
                    }
                    TextButton(onClick = onForgotPassword) {
                        Text("Forgot Password?", color = CoolGrey)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentSignupStep(
    isLoading: Boolean,
    onBack: () -> Unit,
    onRegister: (StudentRegistrationDraft) -> Unit,
    onGoToLogin: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var targetYear by remember { mutableLongStateOf(2027L) }
    var dailyGoalText by remember { mutableStateOf("360") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var goalError by remember { mutableStateOf<String?>(null) }

    AuthStepShell(onBack = onBack) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = AquaGlow,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassBadge(text = "STUDENT REGISTRATION", accentColor = AquaGlow)
                Text(
                    text = "Create Your Study Profile",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.auth_no_invite_code) + " New registrations start in PENDING status until approved by the administrator.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )

                GlassTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it.take(80)
                        nameError = null
                    },
                    label = "Full Name",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_name_input")
                )
                if (nameError != null) {
                    Text(nameError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CoralAccent)
                }

                Text(
                    text = "Target NEET Year",
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftWhite
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2026L, 2027L, 2028L, 2029L).forEach { year ->
                        GlassChip(
                            selected = targetYear == year,
                            onClick = { targetYear = year },
                            label = year.toString()
                        )
                    }
                }

                GlassTextField(
                    value = dailyGoalText,
                    onValueChange = {
                        dailyGoalText = it.filter(Char::isDigit).take(3)
                        goalError = null
                    },
                    label = "Daily Study Goal (minutes, 30–960)",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_goal_input")
                )
                if (goalError != null) {
                    Text(goalError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CoralAccent)
                }

                GlassSurface(
                    level = GlassLevel.SUBTLE,
                    accentColor = AmberGlow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Your Google account provides your verified email and secure session. Student role is always enforced by backend rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite.copy(alpha = 0.85f),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                GlassButton(
                    onClick = {
                        val nErr = AuthValidation.validateFullName(fullName)
                        val (goalVal, gErr) = AuthValidation.validateDailyGoal(dailyGoalText)
                        nameError = nErr
                        goalError = gErr
                        if (nErr == null && gErr == null && goalVal != null) {
                            onRegister(
                                StudentRegistrationDraft(
                                    fullName = AuthValidation.normalizeName(fullName),
                                    targetYear = targetYear,
                                    dailyGoalMinutes = goalVal
                                )
                            )
                        }
                    },
                    enabled = !isLoading,
                    isLoading = isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("signup_submit_button")
                ) {
                    if (!isLoading) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isLoading) "Registering..." else "Register with Google")
                }

                TextButton(
                    onClick = onGoToLogin,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Already registered? Student Login", color = ElectricCyan)
                }
            }
        }
    }
}

@Composable
private fun AdminLoginStep(
    isLoading: Boolean,
    onBack: () -> Unit,
    onAdminSignIn: () -> Unit
) {
    AuthStepShell(onBack = onBack) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = AmberGlow,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(AmberGlow.copy(alpha = 0.2f))
                        .border(1.dp, AmberGlow.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                GlassBadge(text = "SINGLE AUTHORIZED ADMIN", accentColor = AmberGlow)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Administrator Console Login",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Public administrator registration and role elevation are disabled. Only the single server-verified administrator account can sign in here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolGrey,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                GlassButton(
                    onClick = onAdminSignIn,
                    enabled = !isLoading,
                    isLoading = isLoading,
                    accentColor = AmberGlow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_sign_in_button")
                ) {
                    if (!isLoading) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isLoading) "Verifying..." else "Verify Admin with Google")
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordStep(
    onBack: () -> Unit,
    onOpenGoogleRecovery: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }

    AuthStepShell(onBack = onBack) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = ElectricCyan,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassBadge(text = "ACCOUNT RECOVERY", accentColor = ElectricCyan)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LockReset,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_recovery_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Enter your email to receive recovery instructions without exposing account registration status.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolGrey
                )
                GlassTextField(
                    value = email,
                    onValueChange = {
                        email = it.take(200)
                        emailError = null
                        submitted = false
                    },
                    label = "Email Address",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_email_input")
                )
                if (emailError != null) {
                    Text(emailError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CoralAccent)
                }

                if (submitted) {
                    GlassSurface(
                        level = GlassLevel.HIGHLIGHTED,
                        accentColor = EmeraldGlow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.auth_recovery_privacy_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                GlassButton(
                    onClick = {
                        val err = AuthValidation.validateEmail(email)
                        emailError = err
                        if (err == null) {
                            submitted = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("recovery_submit_button")
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Recovery Guidance")
                }

                GlassSecondaryButton(
                    onClick = onOpenGoogleRecovery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_google_recovery_button")
                ) {
                    Text("Open Google Account Recovery")
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String
) {
    GlassCard(
        level = GlassLevel.SECONDARY,
        accentColor = accentColor,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.22f))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
        }
    }
}
