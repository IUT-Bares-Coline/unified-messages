package com.unified.messages.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.unified.messages.R
import com.unified.messages.adapter.ConversationAdapter
import com.unified.messages.model.Conversation
import com.unified.messages.model.MessageRepository

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ConversationAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout

    private val SMS_PERMISSIONS = arrayOf(
        Manifest.permission.READ_SMS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_CONTACTS
    )
    private val PERM_REQUEST = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerConversations)
        swipeRefresh = findViewById(R.id.swipeRefresh)

        adapter = ConversationAdapter(emptyList()) { conv ->
            openConversation(conv)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))
        recyclerView.adapter = adapter

        swipeRefresh.setOnRefreshListener {
            loadData()
        }

        // FAB pour voir les instructions d'accès aux notifications
        findViewById<FloatingActionButton>(R.id.fabSettings).setOnClickListener {
            showNotificationPermissionDialog()
        }

        // Observer les changements du repository
        MessageRepository.addListener {
            runOnUiThread {
                adapter.updateData(MessageRepository.getConversations())
                swipeRefresh.isRefreshing = false
            }
        }

        checkAndRequestPermissions()
    }

    private fun checkAndRequestPermissions() {
        val missing = SMS_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), PERM_REQUEST)
        } else {
            loadData()
        }

        // Vérifier accès notifications
        if (!isNotificationListenerEnabled()) {
            showNotificationPermissionDialog()
        }
    }

    private fun loadData() {
        swipeRefresh.isRefreshing = true
        Thread {
            MessageRepository.loadSms(this)
        }.start()
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        )
        return flat?.contains(packageName) == true
    }

    private fun showNotificationPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("📬 Accès aux notifications")
            .setMessage(
                "Pour recevoir les messages WhatsApp, Messenger et Instagram ici, " +
                "vous devez autoriser l'accès aux notifications.\n\n" +
                "1. Appuyez sur 'Autoriser'\n" +
                "2. Trouvez 'Messages Unifiés'\n" +
                "3. Activez le commutateur\n\n" +
                "⚠️ Les réponses aux apps tierces (WA, Insta...) se font via un lien " +
                "qui ouvre l'app directement."
            )
            .setPositiveButton("Autoriser") { _, _ ->
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            .setNegativeButton("Plus tard", null)
            .show()
    }

    private fun openConversation(conv: Conversation) {
        MessageRepository.markAsRead(conv.id)
        val intent = Intent(this, ConversationActivity::class.java)
        intent.putExtra("conversation_id", conv.id)
        startActivity(intent)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERM_REQUEST) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            if (allGranted) {
                loadData()
            } else {
                Toast.makeText(this, "Permissions SMS requises pour lire vos messages", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        adapter.updateData(MessageRepository.getConversations())
    }

    override fun onDestroy() {
        super.onDestroy()
        MessageRepository.removeListener { }
    }
}
