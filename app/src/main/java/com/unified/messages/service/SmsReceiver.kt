package com.unified.messages.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.unified.messages.model.MessageRepository

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (sms in messages) {
            val sender = sms.originatingAddress ?: continue
            val body = sms.messageBody ?: continue
            val timestamp = sms.timestampMillis

            MessageRepository.addNotificationMessage(
                packageName = "sms",
                sender = sender,
                content = body,
                timestamp = timestamp
            )
        }

        // Recharger tous les SMS pour avoir l'historique complet
        MessageRepository.loadSms(context)
    }
}
