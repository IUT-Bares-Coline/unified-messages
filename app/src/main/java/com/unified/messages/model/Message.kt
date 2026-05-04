package com.unified.messages.model

import java.io.Serializable

enum class MessageSource {
    SMS, WHATSAPP, MESSENGER, INSTAGRAM, OTHER
}

data class Message(
    val id: String,
    val source: MessageSource,
    val sender: String,
    val senderNumber: String? = null,   // pour SMS
    val packageName: String? = null,    // pour notifications
    val content: String,
    val timestamp: Long,
    val isRead: Boolean = false,
    val conversationId: String,
    val avatar: String? = null          // initiales ou emoji
) : Serializable

data class Conversation(
    val id: String,
    val source: MessageSource,
    val contactName: String,
    val contactNumber: String? = null,
    val packageName: String? = null,
    val lastMessage: String,
    val lastTimestamp: Long,
    val unreadCount: Int = 0,
    val messages: MutableList<Message> = mutableListOf()
) : Serializable
