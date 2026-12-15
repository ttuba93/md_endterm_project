package com.example.myshelf.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.myshelf.MainActivity
import com.example.myshelf.R

class NotificationHelper(private val context: Context) {

    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Reading reminders", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Daily reminder to read" }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, "Reading progress", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Goal and streak updates" }
        )
    }

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun showReminder(streak: Int) {
        val text = if (streak > 0) "Keep your $streak-day streak alive. Read a few pages today."
        else "Start a reading session and begin your streak."
        show(ID_REMINDER, CHANNEL_REMINDERS, "Time to read", text)
    }

    fun showGoalProgress(read: Int, goal: Int) {
        val text = if (read >= goal) "Goal reached! You have read $read of $goal books this year."
        else "Book finished! $read of $goal books this year."
        show(ID_GOAL, CHANNEL_PROGRESS, "Reading goal", text)
    }

    fun showStreak(days: Int) {
        show(ID_STREAK, CHANNEL_PROGRESS, "$days-day reading streak", "You have read $days days in a row. Great job!")
    }

    private fun show(id: Int, channel: String, title: String, text: String) {
        if (!hasPermission()) return
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "reading_reminders"
        const val CHANNEL_PROGRESS = "reading_progress"
        private const val ID_REMINDER = 1
        private const val ID_GOAL = 2
        private const val ID_STREAK = 3
    }
}
