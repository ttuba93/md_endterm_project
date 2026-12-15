package com.example.myshelf.util

import com.example.myshelf.data.remote.FirebaseNotConfiguredException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import retrofit2.HttpException

fun newId(): String = UUID.randomUUID().toString()

inline fun <reified T : Enum<T>> String.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default

suspend fun <T> runCatchingNetwork(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: TimeoutCancellationException) {
        Result.failure(IOException("Request timed out"))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

fun Throwable.toUserMessage(): String = when (this) {
    is FirebaseNotConfiguredException -> message ?: "Firebase is not configured."
    is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
    is FirebaseAuthUserCollisionException -> "An account with this email already exists."
    is FirebaseAuthInvalidUserException -> "No account found for this email."
    is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
    is FirebaseNetworkException, is UnknownHostException, is ConnectException,
    is SocketTimeoutException -> "No internet connection."
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> "No internet connection."
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Access denied. Please sign in again."
        else -> "Cloud error. Please try again."
    }
    is IOException -> "Network problem. Check your connection and try again."
    is HttpException ->
        if (code() == 429) "Too many requests. Please wait a minute and try again."
        else "Server error (${code()}). Please try again later."
    else -> "Something went wrong. Please try again."
}

fun calculateStreak(
    sessionTimes: List<Long>,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone)
): Int {
    val days = sessionTimes.map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.toSet()
    var cursor = if (today in days) today else today.minusDays(1)
    var streak = 0
    while (cursor in days) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

fun startOfTodayMillis(): Long =
    LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun formatDuration(totalSec: Int): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatDate(millis: Long): String =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun formatDateTime(millis: Long): String =
    DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault())
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
