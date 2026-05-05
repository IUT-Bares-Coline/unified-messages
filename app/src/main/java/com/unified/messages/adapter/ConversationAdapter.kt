package com.unified.messages.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.unified.messages.R
import com.unified.messages.model.Conversation
import com.unified.messages.model.MessageSource
import java.text.SimpleDateFormat
import java.util.*

class ConversationAdapter(
    private var conversations: List<Conversation>,
    private val onClick: (Conversation) -> Unit
) : RecyclerView.Adapter<ConversationAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvAvatar: TextView = view.findViewById(R.id.tvAvatar)
        val tvSource: TextView = view.findViewById(R.id.tvSource)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvPreview: TextView = view.findViewById(R.id.tvPreview)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvUnread: TextView = view.findViewById(R.id.tvUnread)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_conversation, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val conv = conversations[position]

        val initials = conv.contactName.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2).joinToString("")
        holder.tvAvatar.text = initials.ifEmpty { "?" }

        // Couleurs nature par source
        val (sourceEmoji, bgColor) = when (conv.source) {
            MessageSource.SMS ->       Pair("💬", 0xFF40916C.toInt())
            MessageSource.WHATSAPP ->  Pair("💚", 0xFF25D366.toInt())
            MessageSource.MESSENGER -> Pair("💙", 0xFF2D6E7E.toInt())
            MessageSource.INSTAGRAM -> Pair("🤎", 0xFF8B5E3C.toInt())
            MessageSource.OTHER ->     Pair("📩", 0xFF74A57F.toInt())
        }
        holder.tvSource.text = sourceEmoji
        holder.tvAvatar.setBackgroundColor(bgColor)

        holder.tvName.text = conv.contactName
        holder.tvPreview.text = conv.lastMessage
        holder.tvTime.text = formatTime(conv.lastTimestamp)

        if (conv.unreadCount > 0) {
            holder.tvUnread.visibility = View.VISIBLE
            holder.tvUnread.text = if (conv.unreadCount > 99) "99+" else conv.unreadCount.toString()
            holder.tvName.alpha = 1f
        } else {
            holder.tvUnread.visibility = View.GONE
            holder.tvName.alpha = 0.8f
        }

        holder.itemView.setOnClickListener { onClick(conv) }
    }

    override fun getItemCount() = conversations.size

    fun updateData(newList: List<Conversation>) {
        conversations = newList
        notifyDataSetChanged()
    }

    private fun formatTime(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        return when {
            diff < 60_000 -> "maintenant"
            diff < 3_600_000 -> "${diff / 60_000}min"
            diff < 86_400_000 -> SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(timestamp))
            diff < 604_800_000 -> SimpleDateFormat("EEE", Locale.FRANCE).format(Date(timestamp))
            else -> SimpleDateFormat("dd/MM", Locale.FRANCE).format(Date(timestamp))
        }
    }
}
