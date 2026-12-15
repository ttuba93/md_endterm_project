package com.example.myshelf.ui.profile

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.data.repository.SyncStatus
import com.example.myshelf.domain.UserProfile
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.AppTextField
import com.example.myshelf.ui.components.OutlineActionButton
import com.example.myshelf.ui.components.ShelfCardSurface
import com.example.myshelf.ui.components.SoftButton
import com.example.myshelf.ui.components.YellowButton
import com.example.myshelf.util.formatDate
import com.example.myshelf.util.formatDateTime
import kotlinx.coroutines.launch

@Composable
fun GuestProfileScreen(onSignIn: () -> Unit, onSignUp: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Profile", style = MaterialTheme.typography.headlineMedium)
            Text("You are browsing as a guest", style = MaterialTheme.typography.titleLarge)
            Text(
                "You can explore the catalog and keep a shelf on this device. Create a free account to unlock more:",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ShelfCardSurface {
                listOf(
                    "Cloud backup and sync across devices",
                    "Reading sessions, streaks and weekly chart",
                    "Statistics and yearly reading goal",
                    "Daily reading reminders"
                ).forEach {
                    Text("•  $it", modifier = Modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            YellowButton("Create account", onSignUp)
            OutlineActionButton("Sign in", onSignIn)
        }
    }
}

@Composable
fun ProfileScreen(vm: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showLogout by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refresh() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            vm.setReminder(true, state.reminderHour)
        } else {
            scope.launch {
                snackbar.showSnackbar("Notifications are blocked. Allow them in system settings to get reminders.")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Profile", style = MaterialTheme.typography.headlineMedium)

            val profile = state.profile
            if (profile != null) {
                ProfileHeader(profile)
            } else if (state.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            state.error?.let { error ->
                ShelfCardSurface {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = vm::refresh) {
                        Text("Retry", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            if (profile != null) {
                ShelfCardSurface {
                    Text("Yearly reading goal", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${profile.yearlyGoal} books",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    SoftButton("Edit profile and goal", { showEdit = true })
                }
            }

            ShelfCardSurface {
                Text("Cloud sync", style = MaterialTheme.typography.titleMedium)
                val status = when (val s = state.syncStatus) {
                    SyncStatus.Running -> "Syncing..."
                    is SyncStatus.Failed -> s.message
                    SyncStatus.Idle ->
                        if (state.lastSyncAt == 0L) "Not synced yet" else "Last synced ${formatDateTime(state.lastSyncAt)}"
                }
                Text(
                    status,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.syncStatus is SyncStatus.Failed) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.pendingChanges > 0) {
                    Text(
                        "${state.pendingChanges} changes waiting to sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
                SoftButton("Sync now", vm::syncNow, enabled = state.syncStatus != SyncStatus.Running)
            }

            ShelfCardSurface {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Daily reading reminder", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "A notification if you have not read today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = { enabled ->
                            val needsPermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            when {
                                needsPermission -> permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else -> vm.setReminder(enabled, state.reminderHour)
                            }
                        }
                    )
                }
                if (state.reminderEnabled) {
                    TextButton(onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, _ -> vm.setReminder(true, hour) },
                            state.reminderHour, 0, true
                        ).show()
                    }) {
                        Text(
                            String.format("Remind me at %02d:00", state.reminderHour),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            OutlineActionButton("Log out", { showLogout = true })
            Box(Modifier.height(16.dp))
        }
    }

    if (showEdit && state.profile != null) {
        EditProfileDialog(
            profile = state.profile!!,
            onDismiss = { showEdit = false },
            onSave = { name, goal, onResult -> vm.saveProfile(name, goal) { error ->
                if (error == null) showEdit = false
                onResult(error)
            } }
        )
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("Log out?") },
            text = { Text("Your shelf stays safe in the cloud. You can sign in again at any time.") },
            confirmButton = {
                TextButton(onClick = {
                    showLogout = false
                    vm.logout()
                }) { Text("Log out", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showLogout = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileHeader(profile: UserProfile) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                profile.displayName.take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        Column {
            Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
            Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Member since ${formatDate(profile.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, (String?) -> Unit) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(profile.displayName) }
    var goal by rememberSaveable { mutableStateOf(profile.yearlyGoal.toString()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(name, { name = it }, "Name")
                AppTextField(
                    goal, { goal = it.filter(Char::isDigit).take(3) }, "Books per year",
                    error = error, keyboardType = KeyboardType.Number
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, goal) { error = it } }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
