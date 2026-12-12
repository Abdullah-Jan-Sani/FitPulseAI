package com.fitpulse.ai.ui.screens.profile

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.fitpulse.ai.BuildConfig
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.navigation.AppRoute
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseSuccess
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ProfileScreen(
    viewModel: FitPulseViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = FitPulseColors.current
    val user by viewModel.currentUser.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val workoutLogs by viewModel.workoutLogs.collectAsState()
    val routines by viewModel.routines.collectAsState()
    val achievements by viewModel.achievements.collectAsState()

    var showEditProfile by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.18f))
                            .border(2.dp, colors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = (user?.displayName ?: "FP").split(" ").take(2)
                            .mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
                        Text(initials.ifBlank { "FP" }, style = MaterialTheme.typography.headlineMedium, color = colors.accent)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user?.displayName ?: "FitPulse Athlete", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                        Text(user?.email ?: "", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TagBadge(prefs?.experienceLevel ?: "Beginner")
                            TagBadge(user?.authProvider?.uppercase() ?: "LOCAL")
                        }
                    }
                    IconButton(onClick = { showEditProfile = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Profile", tint = colors.accent)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Age", if ((user?.age ?: 0) > 0) "${user!!.age}" else "—", modifier = Modifier.weight(1f))
                    MetricPill("Height", if ((user?.heightCm ?: 0.0) > 0) "${user!!.heightCm.toInt()} cm" else "—", modifier = Modifier.weight(1f))
                    MetricPill("Weight", if ((user?.weightKg ?: 0.0) > 0) "${user!!.weightKg.toInt()} kg" else "—", modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Training Setup", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInfoRow("Preferences", prefs?.fitnessPreferencesCsv?.ifBlank { "Not set" } ?: "Not set")
                ProfileInfoRow("Goals", prefs?.fitnessGoalsCsv?.ifBlank { "Not set" } ?: "Not set")
                ProfileInfoRow("Equipment", prefs?.equipmentCategory ?: "Not set")
                if (!prefs?.equipmentItemsCsv.isNullOrBlank()) {
                    ProfileInfoRow("Gym Machines / Gear", prefs!!.equipmentItemsCsv)
                }
                ProfileInfoRow("Availability", "${prefs?.availableDaysCsv ?: "Mon,Wed,Fri"} • ${prefs?.preferredDurationMin ?: 45} min")
            }
        }

        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Activity Summary", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Workouts", "${workoutLogs.size}", icon = Icons.Rounded.FitnessCenter, modifier = Modifier.weight(1f))
                    MetricPill("Routines", "${routines.size}", icon = Icons.Rounded.ListAlt, modifier = Modifier.weight(1f))
                    MetricPill("Badges", "${achievements.count { it.isUnlocked }}", icon = Icons.Rounded.EmojiEvents, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))
                SecondaryOutlineButton(
                    text = "Open Settings & Cloud Sync",
                    icon = Icons.Rounded.Settings,
                    onClick = { onNavigate(AppRoute.SETTINGS) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showEditProfile && user != null) {
        var name by remember { mutableStateOf(user!!.displayName) }
        var age by remember { mutableStateOf(user!!.age.takeIf { it > 0 }?.toString() ?: "") }
        var height by remember { mutableStateOf(user!!.heightCm.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
        var weight by remember { mutableStateOf(user!!.weightKg.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
        var sex by remember { mutableStateOf(user!!.biologicalSex) }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            containerColor = colors.card,
            title = { Text("Edit Profile", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = age, onValueChange = { age = it.filter { c -> c.isDigit() } }, label = { Text("Age") }, singleLine = true)
                    OutlinedTextField(value = height, onValueChange = { height = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Height (cm)") }, singleLine = true)
                    OutlinedTextField(value = weight, onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Weight (kg)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Male", "Female", "Prefer not to say").forEach { s ->
                            FilterChip(selected = sex == s, onClick = { sex = s }, label = { Text(s.take(6)) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateProfile(
                        name = name.trim().ifBlank { user!!.displayName },
                        age = age.toIntOrNull() ?: user!!.age,
                        heightCm = height.toDoubleOrNull() ?: user!!.heightCm,
                        weightKg = weight.toDoubleOrNull() ?: user!!.weightKg,
                        biologicalSex = sex
                    )
                    showEditProfile = false
                }) { Text("Save", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel", color = colors.textSecondary) } }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    val colors = FitPulseColors.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.accent)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}

@Composable
fun SettingsScreen(
    viewModel: FitPulseViewModel,
    onSignedOut: () -> Unit
) {
    val colors = FitPulseColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefs by viewModel.preferences.collectAsState()
    val notif by viewModel.notificationSettings.collectAsState()
    val currentTheme = prefs?.themeMode ?: "DARK"

    var geminiKeyInput by remember { mutableStateOf(viewModel.repository.aiService.runtimeApiKey) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Text("Appearance, notifications, privacy, cloud sync & data control", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        // Theme Selection
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Theme Appearance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DARK" to "Dark Neon", "LIGHT" to "Light", "SYSTEM" to "System").forEach { (key, label) ->
                        FilterChip(
                            selected = currentTheme == key,
                            onClick = { viewModel.updatePreferences { it.copy(themeMode = key) } },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Notification Preferences
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Notification Preferences", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow("Workout Reminders", notif?.workoutRemindersEnabled ?: true) { v ->
                    viewModel.updateNotificationSettings { it.copy(workoutRemindersEnabled = v) }
                }
                SettingToggleRow("Hydration Reminders", notif?.hydrationRemindersEnabled ?: true) { v ->
                    viewModel.updateNotificationSettings { it.copy(hydrationRemindersEnabled = v) }
                }
                SettingToggleRow("Daily Readiness Check-In", notif?.recoveryCheckInReminder ?: true) { v ->
                    viewModel.updateNotificationSettings { it.copy(recoveryCheckInReminder = v) }
                }
                SettingToggleRow("Weekly AI Report Alerts", notif?.weeklyReportNotification ?: true) { v ->
                    viewModel.updateNotificationSettings { it.copy(weeklyReportNotification = v) }
                }
            }
        }

        // Privacy & Camera Permissions
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Privacy & Camera Controls", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow("Share profile/recovery context with GymGPT", prefs?.allowAiContextSharing ?: true) { v ->
                    viewModel.updatePreferences { it.copy(allowAiContextSharing = v) }
                }
                SettingToggleRow("Allow uploading meal photos to Vision AI", prefs?.allowCloudCameraUpload ?: false) { v ->
                    viewModel.updatePreferences { it.copy(allowCloudCameraUpload = v) }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "AI Form Checker runs 100% locally via ML Kit and never uploads or records camera video.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // Firebase & Gemini Integration Status
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Firebase & Gemini AI Configuration", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagBadge(
                        text = if (viewModel.repository.firebase.isFirebaseConfigured) "Firebase Connected" else "Local-First Mode",
                        color = if (viewModel.repository.firebase.isFirebaseConfigured) FitPulseSuccess else colors.warning
                    )
                    Text("Project: ${BuildConfig.FIREBASE_PROJECT_ID}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Google OAuth Client ID configured (${BuildConfig.GOOGLE_WEB_CLIENT_ID.take(22)}...). Drop app/google-services.json from Firebase Console to activate live Cloud Firestore sync.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Optional Gemini API Key (stored locally)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                SecondaryOutlineButton(
                    text = "Save Gemini API Key",
                    onClick = { viewModel.updateGeminiApiKey(geminiKeyInput) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Data Export, Sample Data & Account Actions
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Data & Account", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryOutlineButton(
                    text = "Export My Fitness Data (JSON)",
                    icon = Icons.Rounded.Download,
                    onClick = {
                        scope.launch {
                            runCatching {
                                val json = viewModel.exportDataJson()
                                val outFile = File(context.cacheDir, "fitpulse_export.json")
                                outFile.writeText(json)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export FITPULSE AI Data"))
                            }.onFailure {
                                viewModel.postStatus("Export prepared in app cache.")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                SecondaryOutlineButton(
                    text = "Load Labeled Sample Demo Data",
                    icon = Icons.Rounded.Dataset,
                    onClick = { viewModel.loadDemoDataNow() },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                SecondaryOutlineButton(
                    text = "Change Password",
                    icon = Icons.Rounded.LockReset,
                    onClick = { showChangePassword = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                SecondaryOutlineButton(
                    text = "Log Out",
                    icon = Icons.Rounded.Logout,
                    onClick = { viewModel.logout(onSignedOut) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = { showDeleteAccount = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = colors.error)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Account & All Data", color = colors.error, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showChangePassword) {
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            containerColor = colors.card,
            title = { Text("Change Password", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("New Password (min 6 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = confirmPass, onValueChange = { confirmPass = it }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPass.length >= 6 && newPass == confirmPass,
                    onClick = {
                        viewModel.updatePassword(newPass) { msg -> viewModel.postStatus(msg) }
                        showChangePassword = false
                    }
                ) { Text("Update", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showChangePassword = false }) { Text("Cancel", color = colors.textSecondary) } }
        )
    }

    if (showDeleteAccount) {
        ConfirmDeleteDialog(
            title = "Delete Account Permanently?",
            message = "This permanently deletes your profile, workouts, nutrition diary, recovery logs, and cloud records. This action cannot be undone.",
            confirmLabel = "Delete Forever",
            onConfirm = {
                showDeleteAccount = false
                viewModel.deleteAccount(onSignedOut)
            },
            onDismiss = { showDeleteAccount = false }
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = FitPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
