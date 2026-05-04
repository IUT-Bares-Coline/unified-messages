package com.unified.messages.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.unified.messages.R
import com.unified.messages.model.Message
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter(
    private var messages: List<Message>
) : RecyclerView.Adapter<MessageAdapter.ViewHolder>() {

    companion object {
        private const val VIEW_RECEIVED = 0
        private const val VIEW_SENT = 1
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvContent: TextView? = view.findViewById(R.id.tvMessageContent)
        val tvTime: TextView? = view.findViewById(R.id.tvMessageTime)
    }

    override fun getItemViewType(position: Int): Int {
        // Heuristique : les messages "envoyés" viennent du type SMS TYPE_SENT
        // Pour les notifications, on ne peut pas savoir → tout est reçu
        return VIEW_RECEIVED
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val layoutId = if (viewType == VIEW_SENT)
            R.layout.item_message_sent
        else
            R.layout.item_message_received

        val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val msg = messages[position]
        holder.tvContent?.text = msg.content
        holder.tvTime?.text = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(msg.timestamp))
    }

    override fun getItemCount() = messages.size

    fun updateData(newList: List<Message>) {
        messages = newList
        notifyDataSetChanged()
    }
}
