@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.myshelf.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myshelf.data.SettingsRepository
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.data.repository.ProfileRepository
import com.example.myshelf.data.repository.SyncRepository
import com.example.myshelf.data.repository.SyncStatus
import com.example.myshelf.domain.UserProfile
import com.example.myshelf.ui.LoadState
import com.example.myshelf.util.toUserMessage
import com.example.myshelf.work.WorkScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val lastSyncAt: Long = 0L,
    val pendingChanges: Int = 0,
    val syncStatus: SyncStatus = SyncStatus.Idle
)

private data class ReminderSettings(val enabled: Boolean, val hour: Int, val lastSync: Long)

class ProfileViewModel(
    private val profiles: ProfileRepository,
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
    private val sync: SyncRepository,
    private val scheduler: WorkScheduler,
    books: BookRepository
) : ViewModel() {

    private val load = MutableStateFlow<LoadState?>(null)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val settingsFlow = combine(
        settings.reminderEnabled, settings.reminderHour, settings.lastSyncAt
    ) { enabled, hour, last -> ReminderSettings(enabled, hour, last) }

    val uiState: StateFlow<ProfileUiState> = combine(
        auth.ownerId.flatMapLatest { profiles.observe(it) },
        load,
        settingsFlow,
        books.observePendingCount(),
        sync.status
    ) { profile, loadState, s, pending, status ->
        ProfileUiState(
            profile = profile,
            loading = loadState is LoadState.Loading,
            error = (loadState as? LoadState.Error)?.message,
            reminderEnabled = s.enabled,
            reminderHour = s.hour,
            lastSyncAt = s.lastSync,
            pendingChanges = pending,
            syncStatus = status
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun refresh() {
        viewModelScope.launch {
            load.value = LoadState.Loading
            load.value = profiles.refresh().exceptionOrNull()?.let { LoadState.Error(it.toUserMessage()) }
        }
    }

    fun saveProfile(name: String, goalText: String, onResult: (String?) -> Unit) {
        val goal = goalText.toIntOrNull()
        when {
            name.isBlank() -> onResult("Enter your name")
            name.trim().length > 40 -> onResult("Name is too long")
            goal == null || goal !in 1..365 -> onResult("Goal must be from 1 to 365 books")
            else -> viewModelScope.launch {
                profiles.update(name.trim(), goal).fold(
                    onSuccess = { onResult(null) },
                    onFailure = { onResult(it.toUserMessage()) }
                )
            }
        }
    }

    fun setReminder(enabled: Boolean, hour: Int) {
        viewModelScope.launch {
            settings.setReminder(enabled, hour)
            if (enabled) scheduler.scheduleReminder(hour) else scheduler.cancelReminder()
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            sync.sync().fold(
                onSuccess = { _messages.tryEmit("Your shelf is up to date.") },
                onFailure = { _messages.tryEmit(it.toUserMessage()) }
            )
        }
    }

    fun logout() {
        auth.signOut()
    }
}
