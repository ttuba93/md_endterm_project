@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.myshelf.data.repository

import com.example.myshelf.data.local.BookDao
import com.example.myshelf.data.local.ProfileDao
import com.example.myshelf.data.local.toDomain
import com.example.myshelf.data.local.toEntity
import com.example.myshelf.data.remote.AuthRemoteDataSource
import com.example.myshelf.data.remote.CloudDataSource
import com.example.myshelf.domain.AuthState
import com.example.myshelf.domain.UserProfile
import com.example.myshelf.util.runCatchingNetwork
import com.example.myshelf.work.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

const val DEFAULT_YEARLY_GOAL = 12

class AuthRepository(
    private val remote: AuthRemoteDataSource,
    private val cloud: CloudDataSource,
    private val profileDao: ProfileDao,
    private val bookDao: BookDao,
    private val scheduler: WorkScheduler,
    appScope: CoroutineScope
) {
    val authState: StateFlow<AuthState> =
        remote.authState.stateIn(appScope, SharingStarted.Eagerly, remote.currentState())

    val ownerId: StateFlow<String> = authState
        .map { (it as? AuthState.SignedIn)?.uid.orEmpty() }
        .stateIn(appScope, SharingStarted.Eagerly, (authState.value as? AuthState.SignedIn)?.uid.orEmpty())

    suspend fun signUp(name: String, email: String, password: String): Result<Unit> = runCatchingNetwork {
        val user = remote.signUp(email, password, name)
        val profile = UserProfile(user.uid, name, email, System.currentTimeMillis(), DEFAULT_YEARLY_GOAL)
        profileDao.upsert(profile.toEntity(System.currentTimeMillis()))
        onSignedIn(user.uid)
        runCatchingNetwork { cloud.saveProfile(profile) }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatchingNetwork {
        val user = remote.signIn(email, password)
        onSignedIn(user.uid)
    }

    suspend fun resetPassword(email: String): Result<Unit> = runCatchingNetwork {
        remote.resetPassword(email)
    }

    fun signOut() {
        remote.signOut()
    }

    private suspend fun onSignedIn(uid: String) {
        bookDao.claimGuestBooks(uid, System.currentTimeMillis())
        scheduler.syncNow()
        scheduler.schedulePeriodicSync()
    }
}

class ProfileRepository(
    private val cloud: CloudDataSource,
    private val dao: ProfileDao,
    private val auth: AuthRepository
) {
    fun observe(uid: String): Flow<UserProfile?> = dao.observe(uid).map { it?.toDomain() }

    suspend fun refresh(): Result<Unit> = runCatchingNetwork {
        val user = auth.authState.value as? AuthState.SignedIn ?: return@runCatchingNetwork
        val now = System.currentTimeMillis()
        val profile = cloud.getProfile(user.uid) ?: UserProfile(
            uid = user.uid,
            displayName = user.displayName.ifBlank { user.email.substringBefore('@') },
            email = user.email,
            createdAt = now,
            yearlyGoal = DEFAULT_YEARLY_GOAL
        ).also { cloud.saveProfile(it) }
        dao.upsert(profile.toEntity(now))
    }

    suspend fun update(name: String, goal: Int): Result<Unit> = runCatchingNetwork {
        val uid = auth.ownerId.value
        if (uid.isEmpty()) return@runCatchingNetwork
        cloud.updateProfile(uid, name, goal)
        val current = dao.get(uid)
        if (current != null) dao.upsert(current.copy(displayName = name, yearlyGoal = goal))
    }
}
