package com.unified.messages.service

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.unified.messages.model.MessageRepository

class NotificationService : NotificationListenerService() {

    // Apps dont on veut intercepter les notifications
    private val targetPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",          // WhatsApp Business
        "com.facebook.orca",         // Messenger
        "com.instagram.android",
        "com.facebook.mlite",        // Messenger Lite
        "org.telegram.messenger",
        "org.signal.messenger"       // Signal (bonus)
    )

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (pkg !in targetPackages) return

        val extras: Bundle = sbn.notification?.extras ?: return

        // Titre = nom de l'expéditeur
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: return

        // Corps = contenu du message
        val content = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: return

        // Ignorer les notifications groupées vides
        if (content.isBlank() || sender.isBlank()) return

        // Ignorer "X nouveaux messages" (résumés Android)
        if (content.matches(Regex("\\d+ (new )?messages?"))) return

        MessageRepository.addNotificationMessage(
            packageName = pkg,
            sender = sender,
            content = content,
            timestamp = sbn.postTime
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Optionnel : marquer comme lu quand la notif est effacée
    }

    companion object {
        // Permet à l'app de vérifier si le service tourne
        var isRunning = false
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isRunning = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isRunning = false
    }
}
