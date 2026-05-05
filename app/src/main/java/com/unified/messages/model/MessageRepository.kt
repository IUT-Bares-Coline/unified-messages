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

    fun loadSms(context: Context) {
        // Supprimer les anciennes conversations SMS pour éviter les doublons
        val smsKeys = conversations.keys.filter { it.startsWith("sms_") }
        smsKeys.forEach { conversations.remove(it) }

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
            uri, projection, null, null, "${Telephony.Sms.DATE} ASC"
        )
        cursor?.use {
            val idCol = it.getColumnIndex(Telephony.Sms._ID)
            val addrCol = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyCol = it.getColumnIndex(Telephony.Sms.BODY)
            val dateCol = it.getColumnIndex(Telephony.Sms.DATE)
            val readCol = it.getColumnIndex(Telephony.Sms.READ)
            val typeCol = it.getColumnIndex(Telephony.Sms.TYPE)

            while (it.moveToNext()) {
                val address = it.getString(addrCol) ?: continue
                val body = it.getString(bodyCol) ?: ""
                val date = it.getLong(dateCol)
                val read = it.getInt(readCol) == 1
                val type = it.getInt(typeCol)
                val msgId = it.getString(idCol)

                val contactName = getContactName(context, address) ?: address
                val convId = "sms_${address.replace(Regex("[^0-9+]"), "")}"

                val message = Message(
                    id = "sms_$msgId",
                    source = MessageSource.SMS,
                    sender = if (type == Telephony.Sms.MESSAGE_TYPE_SENT) "Moi" else contactName,
                    senderNumber = address,
                    content = body,
                    timestamp = date,
                    isRead = read,
                    conversationId = convId,
                    isSent = type == Telephony.Sms.MESSAGE_TYPE_SENT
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
                conv.messages.add(message)

                // Mettre à jour lastMessage avec le plus récent
                if (date >= conv.lastTimestamp) {
                    conversations[convId] = conv.copy(
                        lastMessage = body,
                        lastTimestamp = date,
                        unreadCount = if (!read && type != Telephony.Sms.MESSAGE_TYPE_SENT)
                            conv.unreadCount + 1 else conv.unreadCount
                    ).also { newConv -> newConv.messages.addAll(conv.messages) }
                }
            }
        }
        notifyChanged()
    }

    fun addNotificationMessage(packageName: String, sender: String, content: String, timestamp: Long) {
        val source = when {
            packageName == "sms" -> MessageSource.SMS
            packageName.contains("whatsapp", true) -> MessageSource.WHATSAPP
            packageName.contains("messenger", true) ||
            packageName.contains("com.facebook.orca", true) -> MessageSource.MESSENGER
            packageName.contains("instagram", true) -> MessageSource.INSTAGRAM
            else -> MessageSource.OTHER
        }

        val convId = "${packageName}_${sender.replace(" ", "_")}"
        val message = Message(
            id = UUID.randomUUID().toString(),
            source = source,
            sender = sender,
            packageName = packageName,
            content = content,
            timestamp = timestamp,
            conversationId = convId
        )

        val existing = conversations[convId]
        val isDuplicate = existing?.messages?.any { m ->
            m.content == content && Math.abs(m.timestamp - timestamp) < 3000
        } == true

        if (!isDuplicate) {
            val conv = existing ?: Conversation(
                id = convId, source = source, contactName = sender,
                packageName = packageName, lastMessage = content, lastTimestamp = timestamp
            )
            val updated = conv.copy(
                lastMessage = content,
                lastTimestamp = timestamp,
                unreadCount = conv.unreadCount + 1
            )
            conversations[convId] = updated
            updated.messages.addAll(conv.messages)
            updated.messages.add(message)
        }
        notifyChanged()
    }

    fun getConversations(): List<Conversation> =
        conversations.values.sortedByDescending { it.lastTimestamp }

    fun getConversation(id: String): Conversation? = conversations[id]

    fun markAsRead(convId: String) {
        conversations[convId]?.let {
            conversations[convId] = it.copy(unreadCount = 0)
        }
        notifyChanged()
    }

    private fun getContactName(context: Context, phoneNumber: String): String? {
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null
            )?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: Exception) { null }
    }
}
