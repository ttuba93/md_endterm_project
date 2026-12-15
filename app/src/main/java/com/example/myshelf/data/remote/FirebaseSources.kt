package com.example.myshelf.data.remote

import com.example.myshelf.domain.AuthState
import com.example.myshelf.domain.UserProfile
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class FirebaseNotConfiguredException :
    IllegalStateException("Firebase is not configured. Add google-services.json (see README).")

private const val TIMEOUT_MS = 20_000L

private suspend fun <T> Task<T>.awaitLimited(): T = withTimeout(TIMEOUT_MS) { await() }

private fun FirebaseUser?.toAuthState(): AuthState =
    if (this == null) AuthState.Guest
    else AuthState.SignedIn(uid, email.orEmpty(), displayName.orEmpty())

class AuthRemoteDataSource(private val auth: FirebaseAuth?) {

    fun currentState(): AuthState = auth?.currentUser.toAuthState()

    val authState: Flow<AuthState> = callbackFlow {
        if (auth == null) {
            trySend(AuthState.Guest)
            awaitClose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser.toAuthState()) }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }

    private fun requireAuth(): FirebaseAuth = auth ?: throw FirebaseNotConfiguredException()

    suspend fun signUp(email: String, password: String, displayName: String): FirebaseUser {
        val user = requireAuth().createUserWithEmailAndPassword(email, password).awaitLimited().user
            ?: error("Sign up failed")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(displayName).build()).awaitLimited()
        return user
    }

    suspend fun signIn(email: String, password: String): FirebaseUser =
        requireAuth().signInWithEmailAndPassword(email, password).awaitLimited().user
            ?: error("Sign in failed")

    suspend fun resetPassword(email: String) {
        requireAuth().sendPasswordResetEmail(email).awaitLimited()
    }

    fun signOut() {
        auth?.signOut()
    }
}

data class BookRemote(
    val id: String,
    val title: String,
    val author: String,
    val genre: String,
    val format: String,
    val status: String,
    val rating: Int,
    val quote: String,
    val finishedYear: Int?,
    val pagesTotal: Int?,
    val currentPage: Int,
    val coverId: Long?,
    val workKey: String?,
    val addedAt: Long,
    val updatedAt: Long
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title, "author" to author, "genre" to genre, "format" to format,
        "status" to status, "rating" to rating, "quote" to quote,
        "finishedYear" to finishedYear, "pagesTotal" to pagesTotal,
        "currentPage" to currentPage, "coverId" to coverId, "workKey" to workKey,
        "addedAt" to addedAt, "updatedAt" to updatedAt
    )
}

private fun DocumentSnapshot.toBookRemote(): BookRemote? {
    val title = getString("title") ?: return null
    return BookRemote(
        id = id,
        title = title,
        author = getString("author").orEmpty(),
        genre = getString("genre").orEmpty(),
        format = getString("format").orEmpty(),
        status = getString("status").orEmpty(),
        rating = getLong("rating")?.toInt() ?: 0,
        quote = getString("quote").orEmpty(),
        finishedYear = getLong("finishedYear")?.toInt(),
        pagesTotal = getLong("pagesTotal")?.toInt(),
        currentPage = getLong("currentPage")?.toInt() ?: 0,
        coverId = getLong("coverId"),
        workKey = getString("workKey"),
        addedAt = getLong("addedAt") ?: 0L,
        updatedAt = getLong("updatedAt") ?: 0L
    )
}

class CloudDataSource(private val db: FirebaseFirestore?) {

    private fun user(uid: String) =
        (db ?: throw FirebaseNotConfiguredException()).collection("users").document(uid)

    suspend fun getProfile(uid: String): UserProfile? {
        val snapshot = user(uid).get().awaitLimited()
        if (!snapshot.exists()) return null
        return UserProfile(
            uid = uid,
            displayName = snapshot.getString("displayName").orEmpty(),
            email = snapshot.getString("email").orEmpty(),
            createdAt = snapshot.getLong("createdAt") ?: 0L,
            yearlyGoal = snapshot.getLong("yearlyGoal")?.toInt() ?: 12
        )
    }

    suspend fun saveProfile(profile: UserProfile) {
        user(profile.uid).set(
            mapOf(
                "displayName" to profile.displayName,
                "email" to profile.email,
                "createdAt" to profile.createdAt,
                "yearlyGoal" to profile.yearlyGoal
            )
        ).awaitLimited()
    }

    suspend fun updateProfile(uid: String, name: String, goal: Int) {
        user(uid).set(mapOf("displayName" to name, "yearlyGoal" to goal), SetOptions.merge()).awaitLimited()
    }

    suspend fun fetchBooks(uid: String): List<BookRemote> =
        user(uid).collection("books").get().awaitLimited().documents.mapNotNull { it.toBookRemote() }

    suspend fun pushBooks(uid: String, books: List<BookRemote>) {
        books.chunked(400).forEach { chunk ->
            val batch = (db ?: throw FirebaseNotConfiguredException()).batch()
            chunk.forEach { batch.set(user(uid).collection("books").document(it.id), it.toMap()) }
            batch.commit().awaitLimited()
        }
    }

    suspend fun deleteBooks(uid: String, ids: List<String>) {
        ids.chunked(400).forEach { chunk ->
            val batch = (db ?: throw FirebaseNotConfiguredException()).batch()
            chunk.forEach { batch.delete(user(uid).collection("books").document(it)) }
            batch.commit().awaitLimited()
        }
    }
}
