package com.example.myshelf.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myshelf.ui.AppViewModelProvider
import com.example.myshelf.ui.components.AppTextField
import com.example.myshelf.ui.components.BackTopBar
import com.example.myshelf.ui.components.InlineTextButton
import com.example.myshelf.ui.components.PasswordField
import com.example.myshelf.ui.components.YellowButton

@Composable
fun AuthScreen(
    signUp: Boolean,
    onSwitchMode: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
    vm: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showReset by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.info) {
        state.info?.let {
            snackbar.showSnackbar(it)
            vm.consumeInfo()
        }
    }

    Scaffold(
        topBar = { BackTopBar(onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (signUp) "Create account" else "Welcome back", style = MaterialTheme.typography.headlineLarge)
            Text(
                if (signUp) "Sync your shelf, track reading sessions and reach your yearly goal."
                else "Sign in to open your shelf on any device.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (signUp) AppTextField(name, { name = it }, "Name", error = state.nameError)
            AppTextField(email, { email = it }, "Email", error = state.emailError, keyboardType = KeyboardType.Email)
            PasswordField(password, { password = it }, "Password", error = state.passwordError)
            if (signUp) PasswordField(confirm, { confirm = it }, "Confirm password", error = state.confirmError)

            state.formError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            YellowButton(
                text = if (signUp) "Create account" else "Sign in",
                loading = state.loading,
                onClick = {
                    if (signUp) vm.signUp(name, email, password, confirm, onDone)
                    else vm.signIn(email, password, onDone)
                }
            )
            if (!signUp) InlineTextButton("Forgot password?", { showReset = true }, Modifier.fillMaxWidth())
            InlineTextButton(
                if (signUp) "Already have an account? Sign in" else "New here? Create an account",
                onSwitchMode,
                Modifier.fillMaxWidth()
            )
        }
    }

    if (showReset) {
        var resetEmail by rememberSaveable { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Reset password") },
            text = {
                AppTextField(resetEmail, { resetEmail = it }, "Email", error = state.emailError, keyboardType = KeyboardType.Email)
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetPassword(resetEmail)
                    showReset = false
                }) { Text("Send link") }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Cancel") } }
        )
    }
}
