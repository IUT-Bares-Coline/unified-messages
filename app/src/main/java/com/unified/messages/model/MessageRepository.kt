package com.unified.messages.model

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import java.util.UUID

object MessageRepository {

    private val conversations = mutableMapOf<String, Conversation>()
    private val listeners = mutableListOf<() -> Unit>()

    fun addListener(l: () -> Unit) { listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }
    private fun notifyChanged() { listeners.forEach { it() } }

    // ──────────────────────────────────────────
    // SMS
    // ──────────────────────────────────────────
    fun loadSms(context: Context) {
        val uri = Telephony.Sms.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.READ,
            Telephony.Sms.TYPE
        )
        val cursor: Cursor? = context.contentResolver.query(
            uri, projection, null, null, "${Telephony.Sms.DATE} DESC"
        )
        cursor?.use {
            val idCol = it.getColumnIndex(Telephony.Sms._ID)
            val addrCol = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyCol = it.getColumnIndex(Telephony.Sms.BODY)
            val dateCol = it.getColumnIndex(Telephony.Sms.DATE)
            val readCol = it.getColumnIndex(Telephony.Sms.READ)

            while (it.moveToNext()) {
                val address = it.getString(addrCol) ?: continue
                val body = it.getString(bodyCol) ?: ""
                val date = it.getLong(dateCol)
                val read = it.getInt(readCol) == 1
                val msgId = it.getString(idCol)

                val contactName = getContactName(context, address) ?: address
                val convId = "sms_$address"

                val message = Message(
                    id = "sms_$msgId",
                    source = MessageSource.SMS,
                    sender = contactName,
                    senderNumber = address,
                    content = body,
                    timestamp = date,
                    isRead = read,
                    conversationId = convId
                )

                val conv = conversations.getOrPut(convId) {
                    Conversation(
                        id = convId,
                        source = MessageSource.SMS,
                        contactName = contactName,
                        contactNumber = address,
                        lastMessage = body,
                        lastTimestamp = date
                    )
                }
                if (!conv.messages.any { m -> m.id == message.id }) {
                    conv.messages.add(message)
                }
            }
        }
        // Trier les messages de chaque conversation
        conversations.values.forEach { conv ->
            conv.messages.sortBy { it.timestamp }
        }
        notifyChanged()
    }

    // ──────────────────────────────────────────
    // Notification reçue (WhatsApp, Messenger, Instagram, etc.)
    // ──────────────────────────────────────────
    fun addNotificationMessage(
        packageName: String,
        sender: String,
        content: String,
        timestamp: Long
    ) {
        val source = when {
            packageName.contains("whatsapp", true) -> MessageSource.WHATSAPP
            packageName.contains("messenger", true) ||
            packageName.contains("com.facebook.orca", true) -> MessageSource.MESSENGER
            packageName.contains("instagram", true) -> MessageSource.INSTAGRAM
            else -> MessageSource.OTHER
        }

        val convId = "${packageName}_$sender"
        val message = Message(
            id = UUID.randomUUID().toString(),
            source = source,
            sender = sender,
            packageName = packageName,
            content = content,
            timestamp = timestamp,
            conversationId = convId
        )

        val conv = conversations.getOrPut(convId) {
            Conversation(
                id = convId,
                source = source,
                contactName = sender,
                packageName = packageName,
                lastMessage = content,
                lastTimestamp = timestamp
            )
        }
        // Éviter les doublons sur contenu+timestamp proches
        val isDuplicate = conv.messages.any { m ->
            m.content == content && Math.abs(m.timestamp - timestamp) < 2000
        }
        if (!isDuplicate) {
            conv.messages.add(message)
            // Mettre à jour lastMessage
            val updated = conv.copy(
                lastMessage = content,
                lastTimestamp = timestamp,
                unreadCount = conv.unreadCount + 1
            )
            conversations[convId] = updated.also { it.messages.addAll(conv.messages) }
        }
        notifyChanged()
    }

    // ──────────────────────────────────────────
    // Accès données
    // ──────────────────────────────────────────
    fun getConversations(): List<Conversation> =
        conversations.values.sortedByDescending { it.lastTimestamp }

    fun getConversation(id: String): Conversation? = conversations[id]

    fun markAsRead(convId: String) {
        conversations[convId]?.let {
            conversations[convId] = it.copy(unreadCount = 0)
        }
        notifyChanged()
    }

    // ──────────────────────────────────────────
    // Utilitaire contacts
    // ──────────────────────────────────────────
    private fun getContactName(context: Context, phoneNumber: String): String? {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
            null, null, null
        )
        return cursor?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }
}
