package com.fitpulse.ai.ui.screens.auth

import android.util.Patterns
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel
import kotlin.math.roundToInt

@Composable
fun WelcomeAuthScreen(
    onNavigateLogin: () -> Unit,
    onNavigateSignUp: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGuestDemo: () -> Unit,
    isLoading: Boolean,
    errorText: String?
) {
    val colors = FitPulseColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FitPulseLogo(size = 112.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "FITPULSE AI",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Train Smarter. Recover Better. Stay Consistent.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.accent,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))

            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                WelcomeFeatureRow(Icons.Rounded.AutoAwesome, "AI Workout & GymGPT Coach", "Adaptive plans tailored to your equipment & readiness")
                Spacer(modifier = Modifier.height(12.dp))
                WelcomeFeatureRow(Icons.Rounded.Videocam, "On-Device AI Form Checker", "Live pose skeleton & rep analysis right on your phone")
                Spacer(modifier = Modifier.height(12.dp))
                WelcomeFeatureRow(Icons.Rounded.Restaurant, "Smart Nutrition & Recovery", "Global + Pakistani meals, hydration, BMI & fatigue tracking")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!errorText.isNullOrBlank()) {
                DisclaimerBanner(text = errorText, isWarning = true)
            }

            NeonPrimaryButton(
                text = "Create Account",
                onClick = onNavigateSignUp,
                icon = Icons.Rounded.PersonAdd,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = onGoogleSignIn,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary)
            ) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = colors.accent)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    if (isLoading) "Connecting Google..." else "Continue with Google",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            SecondaryOutlineButton(
                text = "Log In with Email",
                onClick = onNavigateLogin,
                icon = Icons.Rounded.Email,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )

            TextButton(
                onClick = onGuestDemo,
                enabled = !isLoading,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Explore Offline Guest Mode", color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val colors = FitPulseColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
fun LoginScreen(
    viewModel: FitPulseViewModel,
    onBack: () -> Unit,
    onForgotPassword: () -> Unit,
    onSignUpInstead: () -> Unit,
    onAuthenticated: (Boolean) -> Unit
) {
    val colors = FitPulseColors.current
    val context = LocalContext.current
    val isLoading by viewModel.authLoading.collectAsState()
    val errorText by viewModel.authError.collectAsState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        IconButton(onClick = { viewModel.clearAuthError(); onBack() }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
        }

        Spacer(modifier = Modifier.height(12.dp))
        FitPulseLogo(size = 64.dp)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Welcome Back", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        Text("Sign in to continue your training streak.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; localError = null },
            label = { Text("Email Address") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; localError = null },
            label = { Text("Password") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password"
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPassword) {
                Text("Forgot Password?", color = colors.accent)
            }
        }

        (localError ?: errorText)?.let {
            Spacer(modifier = Modifier.height(6.dp))
            DisclaimerBanner(text = it, isWarning = true)
        }

        Spacer(modifier = Modifier.height(18.dp))

        NeonPrimaryButton(
            text = if (isLoading) "Signing In..." else "Log In",
            enabled = !isLoading,
            onClick = {
                when {
                    !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                        localError = "Please enter a valid email address."
                    password.length < 6 ->
                        localError = "Password must be at least 6 characters."
                    else -> viewModel.login(email, password, onAuthenticated)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        SecondaryOutlineButton(
            text = "Continue with Google",
            icon = Icons.Rounded.AccountCircle,
            enabled = !isLoading,
            onClick = { viewModel.signInWithGoogle(context, onAuthenticated) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("New to FITPULSE AI?", color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onSignUpInstead) {
                Text("Sign Up", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SignUpScreen(
    viewModel: FitPulseViewModel,
    onBack: () -> Unit,
    onLoginInstead: () -> Unit,
    onSignedUp: () -> Unit,
    onGoogleDone: (Boolean) -> Unit
) {
    val colors = FitPulseColors.current
    val context = LocalContext.current
    val isLoading by viewModel.authLoading.collectAsState()
    val errorText by viewModel.authError.collectAsState()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        IconButton(onClick = { viewModel.clearAuthError(); onBack() }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
        }

        Spacer(modifier = Modifier.height(8.dp))
        FitPulseLogo(size = 60.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text("Create Your Account", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        Text("Set up your AI fitness profile in under 2 minutes.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

        Spacer(modifier = Modifier.height(22.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; localError = null },
            label = { Text("Full Name") },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; localError = null },
            label = { Text("Email Address") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; localError = null },
            label = { Text("Password (min 6 chars)") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; localError = null },
            label = { Text("Confirm Password") },
            leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        (localError ?: errorText)?.let {
            Spacer(modifier = Modifier.height(12.dp))
            DisclaimerBanner(text = it, isWarning = true)
        }

        Spacer(modifier = Modifier.height(20.dp))

        NeonPrimaryButton(
            text = if (isLoading) "Creating Account..." else "Sign Up & Continue",
            enabled = !isLoading,
            onClick = {
                when {
                    name.trim().length < 2 -> localError = "Please enter your name."
                    !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> localError = "Please enter a valid email address."
                    password.length < 6 -> localError = "Password must be at least 6 characters."
                    password != confirmPassword -> localError = "Passwords do not match."
                    else -> viewModel.signUp(name, email, password, onSignedUp)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        SecondaryOutlineButton(
            text = "Sign Up with Google",
            icon = Icons.Rounded.AccountCircle,
            enabled = !isLoading,
            onClick = { viewModel.signInWithGoogle(context, onGoogleDone) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("Already have an account?", color = colors.textSecondary)
            TextButton(onClick = onLoginInstead) { Text("Log In", color = colors.accent, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun ForgotAndResetPasswordScreen(
    viewModel: FitPulseViewModel,
    onBack: () -> Unit
) {
    val colors = FitPulseColors.current
    val isLoading by viewModel.authLoading.collectAsState()
    var email by remember { mutableStateOf("") }
    var sentMessage by remember { mutableStateOf<String?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var confirmNew by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text("Password Recovery", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        Text("Enter your account email to receive a Firebase reset link or update your password.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

        Spacer(modifier = Modifier.height(22.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMsg = null },
            label = { Text("Account Email") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))
        NeonPrimaryButton(
            text = if (isLoading) "Sending..." else "Send Reset Email",
            enabled = !isLoading,
            onClick = {
                if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                    errorMsg = "Enter a valid email address."
                } else {
                    viewModel.sendPasswordReset(email) { sentMessage = it }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (!sentMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            DisclaimerBanner(text = sentMessage!!)

            Spacer(modifier = Modifier.height(20.dp))
            Text("Set New Password (Signed-In Session)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it; errorMsg = null },
                label = { Text("New Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmNew,
                onValueChange = { confirmNew = it; errorMsg = null },
                label = { Text("Confirm New Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            SecondaryOutlineButton(
                text = "Update Password",
                onClick = {
                    when {
                        newPassword.length < 6 -> errorMsg = "Password must be at least 6 characters."
                        newPassword != confirmNew -> errorMsg = "Passwords do not match."
                        else -> viewModel.updatePassword(newPassword) { sentMessage = it }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!errorMsg.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            DisclaimerBanner(text = errorMsg!!, isWarning = true)
        }
    }
}

@Composable
fun EmailVerificationScreen(
    viewModel: FitPulseViewModel,
    onContinueToOnboarding: () -> Unit
) {
    val colors = FitPulseColors.current
    val user by viewModel.currentUser.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = colors.accent, modifier = Modifier.size(72.dp))
        Spacer(modifier = Modifier.height(18.dp))
        Text("Verify Your Email", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "We sent a verification link to ${user?.email ?: "your email"}. Verify your inbox to keep your Firebase cloud profile secure.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(26.dp))
        NeonPrimaryButton(
            text = "I've Verified — Continue",
            onClick = { viewModel.refreshEmailVerification(onContinueToOnboarding) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        SecondaryOutlineButton(
            text = "Resend Verification Email",
            onClick = { viewModel.sendEmailVerification() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onContinueToOnboarding) {
            Text("Continue to Setup Now", color = colors.textSecondary)
        }
    }
}

/**
 * 7-Step Guided Onboarding Workflow matching the full specification:
 * Step 1: Personal profile (Name, Age, DOB, Height, Optional Weight)
 * Step 2: Fitness experience (Beginner, Intermediate, Advanced)
 * Step 3: Fitness preferences
 * Step 4: Fitness goals
 * Step 5: Equipment (Commercial Gym, Local Gym with selectable machines, Dumbbells, Bands, Pull-up Bar, Bodyweight, Custom)
 * Step 6: Training availability (Days, Duration, Schedule)
 * Step 7: Personalized Dashboard Setup Summary
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    viewModel: FitPulseViewModel,
    onCompleted: () -> Unit
) {
    val colors = FitPulseColors.current
    val user by viewModel.currentUser.collectAsState()

    var step by remember { mutableIntStateOf(1) }
    val totalSteps = 7

    // Step 1
    var name by remember(user) { mutableStateOf(user?.displayName ?: "") }
    var ageStr by remember { mutableStateOf(if ((user?.age ?: 0) > 0) user!!.age.toString() else "24") }
    var biologicalSex by remember { mutableStateOf("Prefer not to say") }

    // Height with cm | ft/in unit switcher
    var heightUnit by remember { mutableStateOf("cm") }
    val initialHeightCm = if ((user?.heightCm ?: 0.0) > 0) user!!.heightCm else 175.0
    var heightCmStr by remember { mutableStateOf(initialHeightCm.roundToInt().toString()) }
    var heightFtStr by remember { mutableStateOf(((initialHeightCm / 2.54).roundToInt() / 12).toString()) }
    var heightInStr by remember { mutableStateOf(((initialHeightCm / 2.54).roundToInt() % 12).toString()) }

    // Weight with kg | lbs unit switcher
    var weightUnit by remember { mutableStateOf("kg") }
    var weightInputStr by remember {
        mutableStateOf(if ((user?.weightKg ?: 0.0) > 0) user!!.weightKg.roundToInt().toString() else "")
    }

    fun resolveHeightCm(): Double {
        return if (heightUnit == "cm") {
            heightCmStr.toDoubleOrNull() ?: 0.0
        } else {
            val ft = heightFtStr.toIntOrNull() ?: 0
            val inch = heightInStr.toIntOrNull() ?: 0
            if (ft <= 0 && inch <= 0) 0.0 else ((ft * 12) + inch) * 2.54
        }
    }

    fun resolveWeightKg(): Double {
        val raw = weightInputStr.toDoubleOrNull() ?: return 0.0
        return if (weightUnit == "kg") raw else raw * 0.45359237
    }

    // Step 2
    var experience by remember { mutableStateOf("Beginner") }

    // Step 3
    val preferenceOptions = listOf("Gym training", "Home training", "Calisthenics", "Strength training", "Cardio", "Mobility and flexibility")
    val selectedPrefs = remember { mutableStateListOf("Gym training", "Strength training") }

    // Step 4
    val goalOptions = listOf("General fitness", "Strength development", "Endurance", "Mobility", "Athletic performance", "Consistency")
    val selectedGoals = remember { mutableStateListOf("General fitness", "Consistency") }

    // Step 5
    val equipCategories = listOf("Full Commercial Gym", "Local Gym", "Dumbbells", "Resistance bands", "Pull-up bar", "Bodyweight only", "Custom equipment")
    var selectedEquipCategory by remember { mutableStateOf("Full Commercial Gym") }
    val selectedGymMachines = remember { mutableStateListOf<String>().apply { addAll(SeedData.commercialGymEquipment) } }
    var customEquipText by remember { mutableStateOf("") }

    // Step 6
    val daysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val selectedDays = remember { mutableStateListOf("Mon", "Wed", "Fri") }
    var preferredDuration by remember { mutableIntStateOf(45) }
    var trainingSchedule by remember { mutableStateOf("Evening") }

    // Step 7
    var loadDemoData by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val stepTitles = listOf("Profile", "Experience", "Style", "Goals", "Equipment", "Schedule", "Review")
    val progress by animateFloatAsState(targetValue = step / totalSteps.toFloat(), animationSpec = tween(350), label = "onboardProg")

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = colors.bgSecondary,
        labelColor = colors.textPrimary,
        selectedContainerColor = colors.accent,
        selectedLabelColor = colors.onAccent,
        selectedLeadingIconColor = colors.onAccent
    )
    @Composable
    fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = colors.border,
        selectedBorderColor = colors.accent,
        borderWidth = 1.dp,
        selectedBorderWidth = 1.5.dp
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .padding(20.dp)
    ) {
        // Progress Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Step $step of $totalSteps • ${stepTitles.getOrElse(step - 1) { "" }}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent
            )
            TagBadge(text = "${(progress * 100).toInt()}% Complete")
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = colors.accent,
            trackColor = colors.border
        )

        Spacer(modifier = Modifier.height(20.dp))

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = step, label = "onboardingStep") { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        1 -> {
                            Text("Personal Profile", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Used to personalize workouts, age-safe nutrition guidance, and body metrics.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Basic Details", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text("Full Name *") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    OutlinedTextField(
                                        value = ageStr,
                                        onValueChange = { input ->
                                            val digits = input.filter { c -> c.isDigit() }.take(3)
                                            ageStr = digits
                                        },
                                        label = { Text("Age (years) *") },
                                        leadingIcon = { Icon(Icons.Rounded.Cake, contentDescription = null) },
                                        suffix = { Text("years", color = colors.textSecondary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            }

                            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // Height with cm / ft,in toggle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Height *", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("cm", "ft / in").forEach { unit ->
                                                val isSelected = heightUnit == unit
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = {
                                                        if (heightUnit != unit) {
                                                            val cm = resolveHeightCm()
                                                            heightUnit = unit
                                                            if (cm > 0) {
                                                                if (unit == "cm") {
                                                                    heightCmStr = cm.roundToInt().toString()
                                                                } else {
                                                                    val totalIn = (cm / 2.54).roundToInt()
                                                                    heightFtStr = (totalIn / 12).toString()
                                                                    heightInStr = (totalIn % 12).toString()
                                                                }
                                                            }
                                                        }
                                                    },
                                                    label = { Text(unit, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                                    colors = chipColors,
                                                    border = chipBorder(isSelected)
                                                )
                                            }
                                        }
                                    }

                                    if (heightUnit == "cm") {
                                        OutlinedTextField(
                                            value = heightCmStr,
                                            onValueChange = { heightCmStr = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = { Text("Height in centimeters *") },
                                            suffix = { Text("cm", color = colors.textSecondary) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedTextField(
                                                value = heightFtStr,
                                                onValueChange = { heightFtStr = it.filter { c -> c.isDigit() }.take(1) },
                                                label = { Text("Feet *") },
                                                suffix = { Text("ft", color = colors.textSecondary) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            OutlinedTextField(
                                                value = heightInStr,
                                                onValueChange = { heightInStr = it.filter { c -> c.isDigit() }.take(2) },
                                                label = { Text("Inches") },
                                                suffix = { Text("in", color = colors.textSecondary) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        }
                                        val approxCm = resolveHeightCm()
                                        if (approxCm > 0) {
                                            Text(
                                                text = "≈ ${approxCm.roundToInt()} cm",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

                                    // Weight with kg / lbs toggle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Weight (Optional)", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("kg", "lbs").forEach { unit ->
                                                val isSelected = weightUnit == unit
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = {
                                                        if (weightUnit != unit) {
                                                            val kg = resolveWeightKg()
                                                            weightUnit = unit
                                                            if (kg > 0) {
                                                                val converted = if (unit == "kg") kg else kg / 0.45359237
                                                                weightInputStr = String.format("%.1f", converted).removeSuffix(".0")
                                                            }
                                                        }
                                                    },
                                                    label = { Text(unit, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                                    colors = chipColors,
                                                    border = chipBorder(isSelected)
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = weightInputStr,
                                        onValueChange = { weightInputStr = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = { Text("Current weight in $weightUnit") },
                                        placeholder = { Text(if (weightUnit == "kg") "e.g., 72" else "e.g., 158") },
                                        suffix = { Text(weightUnit, color = colors.textSecondary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    val approxKg = resolveWeightKg()
                                    if (weightUnit == "lbs" && approxKg > 0) {
                                        Text(
                                            text = "≈ ${String.format("%.1f", approxKg)} kg",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                            Text("Biological Sex (optional, for BMR equation)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Male", "Female", "Prefer not to say").forEach { opt ->
                                    val isSelected = biologicalSex == opt
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { biologicalSex = opt },
                                        label = { Text(opt, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                        colors = chipColors,
                                        border = chipBorder(isSelected)
                                    )
                                }
                            }
                        }

                        2 -> {
                            Text("Fitness Experience", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Helps calibrate exercise complexity, starting sets, and progression pace.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            listOf(
                                Triple("Beginner", "New to structured workouts or returning after a break.", Icons.Rounded.DirectionsWalk),
                                Triple("Intermediate", "Training consistently for 6+ months and comfortable with main movements.", Icons.Rounded.FitnessCenter),
                                Triple("Advanced", "Experienced athlete tracking progressive overload and recovery closely.", Icons.Rounded.Bolt)
                            ).forEach { (level, desc, icon) ->
                                FitPulseCard(
                                    highlightAccent = experience == level,
                                    onClick = { experience = level },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(level, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        RadioButton(selected = experience == level, onClick = { experience = level })
                                    }
                                }
                            }
                        }

                        3 -> {
                            Text("Fitness Preferences", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Select all training styles you enjoy.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                preferenceOptions.forEach { pref ->
                                    val selected = pref in selectedPrefs
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) selectedPrefs.remove(pref) else selectedPrefs.add(pref)
                                        },
                                        label = { Text(pref, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                        colors = chipColors,
                                        border = chipBorder(selected)
                                    )
                                }
                            }
                        }

                        4 -> {
                            Text("Fitness Goals", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Choose your primary focus areas for sustainable progress.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                goalOptions.forEach { goal ->
                                    val selected = goal in selectedGoals
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) selectedGoals.remove(goal) else selectedGoals.add(goal)
                                        },
                                        label = { Text(goal, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                        colors = chipColors,
                                        border = chipBorder(selected)
                                    )
                                }
                            }
                        }

                        5 -> {
                            Text("Available Equipment", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Supports Full Commercial Gyms, Local Gyms (pick your exact machines), and Home gear.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                equipCategories.forEach { cat ->
                                    val isSelected = selectedEquipCategory == cat
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedEquipCategory = cat
                                            selectedGymMachines.clear()
                                            when (cat) {
                                                "Full Commercial Gym" -> selectedGymMachines.addAll(SeedData.commercialGymEquipment)
                                                "Local Gym" -> selectedGymMachines.addAll(SeedData.localGymEquipment)
                                            }
                                        },
                                        label = { Text(cat, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                        colors = chipColors,
                                        border = chipBorder(isSelected)
                                    )
                                }
                            }

                            if (selectedEquipCategory == "Full Commercial Gym" || selectedEquipCategory == "Local Gym") {
                                val machineList = if (selectedEquipCategory == "Full Commercial Gym") {
                                    SeedData.commercialGymEquipment
                                } else {
                                    SeedData.localGymEquipment
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedEquipCategory == "Full Commercial Gym") {
                                            "Commercial gym machines (${selectedGymMachines.size}/${machineList.size}):"
                                        } else {
                                            "Local gym machines in Pakistan (${selectedGymMachines.size}/${machineList.size}):"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val allSelected = machineList.all { it in selectedGymMachines }
                                    TextButton(
                                        onClick = {
                                            selectedGymMachines.clear()
                                            if (!allSelected) selectedGymMachines.addAll(machineList)
                                        }
                                    ) {
                                        Text(
                                            text = if (allSelected) "Clear all" else "Select all",
                                            color = colors.accent
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    machineList.forEach { eq ->
                                        val checked = eq in selectedGymMachines
                                        FilterChip(
                                            selected = checked,
                                            onClick = { if (checked) selectedGymMachines.remove(eq) else selectedGymMachines.add(eq) },
                                            label = { Text(eq, fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium) },
                                            colors = chipColors,
                                            border = chipBorder(checked)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customEquipText,
                                onValueChange = { customEquipText = it },
                                label = { Text("Custom Equipment (comma separated, optional)") },
                                placeholder = { Text("e.g., Kettlebell 16kg, Ab wheel, Jump rope") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        6 -> {
                            Text("Training Availability", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Pick your ideal training days, duration, and preferred time.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                            Text("Available Days", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                daysOfWeek.forEach { day ->
                                    val checked = day in selectedDays
                                    FilterChip(
                                        selected = checked,
                                        onClick = { if (checked && selectedDays.size > 1) selectedDays.remove(day) else if (!checked) selectedDays.add(day) },
                                        label = { Text(day, fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium) },
                                        colors = chipColors,
                                        border = chipBorder(checked)
                                    )
                                }
                            }

                            Text("Preferred Workout Duration: $preferredDuration min", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Slider(
                                value = preferredDuration.toFloat(),
                                onValueChange = { preferredDuration = (it / 5).toInt() * 5 },
                                valueRange = 15f..90f,
                                steps = 14
                            )

                            Text("Preferred Training Schedule", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Morning", "Afternoon", "Evening", "Flexible").forEach { sched ->
                                    val isSelected = trainingSchedule == sched
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { trainingSchedule = sched },
                                        label = { Text(sched, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                        colors = chipColors,
                                        border = chipBorder(isSelected)
                                    )
                                }
                            }
                        }

                        7 -> {
                            Text("Your Personalized Hub is Ready", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            Text("Review your setup below. You can update any detail anytime in Profile & Settings.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                                val resolvedHeightCm = resolveHeightCm()
                                val heightDisplay = if (heightUnit == "cm") {
                                    "${resolvedHeightCm.roundToInt()} cm"
                                } else {
                                    "${heightFtStr.ifBlank { "0" }}'${heightInStr.ifBlank { "0" }}\" (${resolvedHeightCm.roundToInt()} cm)"
                                }
                                val resolvedWeightKg = resolveWeightKg()
                                val weightDisplay = when {
                                    resolvedWeightKg <= 0.0 -> "Not set"
                                    weightUnit == "kg" -> "${String.format("%.1f", resolvedWeightKg).removeSuffix(".0")} kg"
                                    else -> "${weightInputStr.ifBlank { "0" }} lbs (${String.format("%.1f", resolvedWeightKg)} kg)"
                                }
                                SummaryLine("Athlete", "${name.ifBlank { "FitPulse Member" }} • ${ageStr.ifBlank { "24" }} yrs")
                                SummaryLine("Body Metrics", "$heightDisplay • $weightDisplay")
                                SummaryLine("Experience", experience)
                                SummaryLine("Goals", selectedGoals.joinToString(", ").ifBlank { "General fitness" })
                                SummaryLine("Equipment", selectedEquipCategory)
                                SummaryLine("Schedule", "${selectedDays.joinToString(", ")} • $preferredDuration min ($trainingSchedule)")
                            }

                            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Preload Clearly Labeled Demo Data?", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text("Optional: adds sample [Demo] workouts, meals & recovery logs so you can preview charts immediately.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    Switch(checked = loadDemoData, onCheckedChange = { loadDemoData = it })
                                }
                            }
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        DisclaimerBanner(text = validationError!!, isWarning = true)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 1) {
                SecondaryOutlineButton(
                    text = "Back",
                    onClick = { validationError = null; step-- },
                    modifier = Modifier.weight(1f)
                )
            }
            NeonPrimaryButton(
                text = if (step < totalSteps) "Continue" else "Launch Dashboard",
                onClick = {
                    validationError = null
                    if (step == 1) {
                        val ageVal = ageStr.toIntOrNull() ?: 0
                        val heightValCm = resolveHeightCm()
                        val weightValKg = resolveWeightKg()
                        if (name.trim().length < 2) {
                            validationError = "Please enter your name."
                            return@NeonPrimaryButton
                        }
                        if (ageVal !in 10..110) {
                            validationError = "Please enter a valid age in years (10–110)."
                            return@NeonPrimaryButton
                        }
                        if (heightValCm !in 90.0..250.0) {
                            validationError = if (heightUnit == "cm") {
                                "Please enter a valid height in cm (90–250)."
                            } else {
                                "Please enter a valid height (3'0\" – 8'2\")."
                            }
                            return@NeonPrimaryButton
                        }
                        if (weightInputStr.isNotBlank() && weightValKg !in 25.0..300.0) {
                            validationError = if (weightUnit == "kg") {
                                "Please enter a valid weight in kg (25–300), or leave blank."
                            } else {
                                "Please enter a valid weight in lbs (55–660), or leave blank."
                            }
                            return@NeonPrimaryButton
                        }
                    }
                    if (step < totalSteps) {
                        step++
                    } else {
                        val equipCombined = buildList {
                            addAll(selectedGymMachines)
                            if (customEquipText.isNotBlank()) {
                                addAll(customEquipText.split(",").map { it.trim() }.filter { it.isNotBlank() })
                            }
                        }
                        viewModel.completeOnboarding(
                            name = name.trim(),
                            age = ageStr.toIntOrNull() ?: 24,
                            dob = user?.dateOfBirth ?: "",
                            biologicalSex = biologicalSex,
                            heightCm = resolveHeightCm().takeIf { it > 0 } ?: 175.0,
                            weightKg = resolveWeightKg(),
                            experience = experience,
                            preferencesList = selectedPrefs.toList(),
                            goalsList = selectedGoals.toList(),
                            equipmentCategory = selectedEquipCategory,
                            equipmentItems = equipCombined,
                            availableDays = selectedDays.toList(),
                            durationMin = preferredDuration,
                            schedule = trainingSchedule,
                            loadDemoData = loadDemoData,
                            onFinished = onCompleted
                        )
                    }
                },
                modifier = Modifier.weight(if (step > 1) 1.4f else 1f)
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    val colors = FitPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, textAlign = TextAlign.End)
    }
}
