package com.unified.messages.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.unified.messages.model.MessageRepository
import com.unified.messages.ui.MainActivity

class NotificationService : NotificationListenerService() {

    companion object {
        var isRunning = false
        const val CHANNEL_ID = "unified_messages_channel"
        const val NOTIF_ID_BASE = 9000
    }

    private val targetPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.facebook.orca",
        "com.instagram.android",
        "com.facebook.mlite",
        "org.telegram.messenger",
        "org.signal.messenger"
    )

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (pkg !in targetPackages) return

        // Ignorer nos propres notifications
        if (pkg == packageName) return

        val extras: Bundle = sbn.notification?.extras ?: return

        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: return

        val content = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: return

        if (content.isBlank() || sender.isBlank()) return
        if (content.matches(Regex("\\d+ (new )?messages?"))) return

        // Sauvegarder dans le repository
        MessageRepository.addNotificationMessage(
            packageName = pkg,
            sender = sender,
            content = content,
            timestamp = sbn.postTime
        )

        // Envoyer une notification push dans notre app
        sendOwnNotification(pkg, sender, content)
    }

    private fun sendOwnNotification(sourcePkg: String, sender: String, content: String) {
        val sourceEmoji = when {
            sourcePkg.contains("whatsapp") -> "💚"
            sourcePkg.contains("orca") || sourcePkg.contains("messenger") -> "💙"
            sourcePkg.contains("instagram") -> "🤎"
            sourcePkg.contains("telegram") -> "✈️"
            sourcePkg.contains("signal") -> "🔒"
            else -> "💬"
        }

        // Intent pour ouvrir l'app au tap
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("$sourceEmoji $sender")
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setColor(0xFF2D6A4F.toInt())
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_BASE + sender.hashCode(), notif)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Messages Unifiés",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications des nouveaux messages"
                enableVibration(true)
                enableLights(true)
                lightColor = 0xFF2D6A4F.toInt()
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isRunning = true
        createNotificationChannel()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isRunning = false
    }
}
