package com.unified.messages.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.unified.messages.model.MessageRepository

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        // Recharger tout l'historique SMS pour inclure le nouveau
        Thread { MessageRepository.loadSms(context) }.start()
    }
}
