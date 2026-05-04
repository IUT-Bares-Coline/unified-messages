package com.unified.messages.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import android.os.Build

object SmsSender {

    fun send(context: Context, phoneNumber: String, message: String): Boolean {
        return try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val sentIntent = PendingIntent.getBroadcast(
                context, 0,
                Intent("SMS_SENT"),
                PendingIntent.FLAG_IMMUTABLE
            )
            val deliveredIntent = PendingIntent.getBroadcast(
                context, 0,
                Intent("SMS_DELIVERED"),
                PendingIntent.FLAG_IMMUTABLE
            )

            // Découper si message trop long
            val parts = smsManager.divideMessage(message)
            if (parts.size == 1) {
                smsManager.sendTextMessage(phoneNumber, null, message, sentIntent, deliveredIntent)
            } else {
                val sentList = ArrayList<PendingIntent>(parts.map { sentIntent })
                val delivList = ArrayList<PendingIntent>(parts.map { deliveredIntent })
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, sentList, delivList)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
