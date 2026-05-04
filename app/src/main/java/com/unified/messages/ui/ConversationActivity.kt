package com.unified.messages.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.unified.messages.R
import com.unified.messages.adapter.MessageAdapter
import com.unified.messages.model.Conversation
import com.unified.messages.model.MessageRepository
import com.unified.messages.model.MessageSource
import com.unified.messages.service.SmsSender

class ConversationActivity : AppCompatActivity() {

    private lateinit var recyclerMessages: RecyclerView
    private lateinit var etReply: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var tvTitle: TextView
    private lateinit var tvSourceBadge: TextView
    private lateinit var btnOpenApp: Button

    private var conversationId: String = ""
    private lateinit var adapter: MessageAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_conversation)

        conversationId = intent.getStringExtra("conversation_id") ?: run {
            finish()
            return
        }

        recyclerMessages = findViewById(R.id.recyclerMessages)
        etReply = findViewById(R.id.etReply)
        btnSend = findViewById(R.id.btnSend)
        tvTitle = findViewById(R.id.tvTitle)
        tvSourceBadge = findViewById(R.id.tvSourceBadge)
        btnOpenApp = findViewById(R.id.btnOpenApp)

        adapter = MessageAdapter(emptyList())
        recyclerMessages.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        recyclerMessages.adapter = adapter

        loadConversation()

        btnSend.setOnClickListener { sendReply() }

        // Observer les nouveaux messages
        MessageRepository.addListener {
            runOnUiThread { loadConversation() }
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun loadConversation() {
        val conv = MessageRepository.getConversation(conversationId) ?: return

        tvTitle.text = conv.contactName
        adapter.updateData(conv.messages)
        recyclerMessages.scrollToPosition(conv.messages.size - 1)

        // Badge source
        val (emoji, label) = when (conv.source) {
            MessageSource.SMS -> "💬" to "SMS"
            MessageSource.WHATSAPP -> "" to "WhatsApp"
            MessageSource.MESSENGER -> "" to "Messenger"
            MessageSource.INSTAGRAM -> "" to "Instagram"
            MessageSource.OTHER -> "📩" to "Message"
        }
        tvSourceBadge.text = "$emoji $label"

        // Configurer le bouton et la zone de réponse
        when (conv.source) {
            MessageSource.SMS -> {
                etReply.isEnabled = true
                etReply.hint = "Répondre par SMS..."
                btnSend.isEnabled = true
                btnOpenApp.text = "Ouvrir dans l'app SMS"
                btnOpenApp.setOnClickListener { openSmsApp(conv) }
            }
            MessageSource.WHATSAPP -> {
                etReply.isEnabled = true
                etReply.hint = "Taper puis ouvrir WhatsApp..."
                btnSend.isEnabled = true
                btnOpenApp.text = "Ouvrir WhatsApp"
                btnOpenApp.setOnClickListener { openWhatsApp(conv) }
            }
            MessageSource.MESSENGER -> {
                etReply.isEnabled = false
                etReply.hint = "Réponse via Messenger uniquement"
                btnSend.isEnabled = false
                btnOpenApp.text = "Ouvrir Messenger"
                btnOpenApp.setOnClickListener { openApp("com.facebook.orca") }
            }
            MessageSource.INSTAGRAM -> {
                etReply.isEnabled = false
                etReply.hint = "Réponse via Instagram uniquement"
                btnSend.isEnabled = false
                btnOpenApp.text = "Ouvrir Instagram"
                btnOpenApp.setOnClickListener { openApp("com.instagram.android") }
            }
            else -> {
                etReply.isEnabled = false
                btnSend.isEnabled = false
                btnOpenApp.text = "Ouvrir l'app"
                conv.packageName?.let { pkg ->
                    btnOpenApp.setOnClickListener { openApp(pkg) }
                }
            }
        }
    }

    private fun sendReply() {
        val text = etReply.text.toString().trim()
        if (text.isEmpty()) return

        val conv = MessageRepository.getConversation(conversationId) ?: return

        when (conv.source) {
            MessageSource.SMS -> {
                val number = conv.contactNumber ?: return
                val success = SmsSender.send(this, number, text)
                if (success) {
                    etReply.text.clear()
                    Toast.makeText(this, "SMS envoyé ✓", Toast.LENGTH_SHORT).show()
                    // Recharger pour voir le message envoyé
                    Thread { MessageRepository.loadSms(this) }.start()
                } else {
                    Toast.makeText(this, "Échec de l'envoi SMS", Toast.LENGTH_SHORT).show()
                }
            }
            MessageSource.WHATSAPP -> {
                // Pré-remplir WhatsApp avec le texte
                openWhatsAppWithText(conv, text)
                etReply.text.clear()
            }
            else -> {}
        }
    }

    // ──────── Deep links ────────

    private fun openSmsApp(conv: Conversation) {
        val number = conv.contactNumber ?: return
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number"))
        startActivity(intent)
    }

    private fun openWhatsApp(conv: Conversation) {
        // Essayer d'abord le deep link avec numéro
        val number = conv.contactNumber?.replace(Regex("[^0-9+]"), "")
        if (number != null) {
            openWhatsAppWithText(conv, "")
        } else {
            openApp("com.whatsapp")
        }
    }

    private fun openWhatsAppWithText(conv: Conversation, text: String) {
        val number = conv.contactNumber?.replace(Regex("[^0-9]"), "")
        try {
            if (number != null) {
                val intent = Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/$number${if (text.isNotEmpty()) "?text=${Uri.encode(text)}" else ""}"))
                startActivity(intent)
            } else {
                openApp("com.whatsapp")
            }
        } catch (e: Exception) {
            openApp("com.whatsapp")
        }
    }

    private fun openApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            startActivity(intent)
        } else {
            // App non installée → Play Store
            startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName")))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        MessageRepository.removeListener { }
    }
}
