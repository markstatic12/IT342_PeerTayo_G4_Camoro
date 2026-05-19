package com.example.peertayo_mobile.notification

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.model.NotificationItem
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.databinding.ActivityNotificationsBinding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

/**
 * NotificationActivity — GAP-10 fix.
 *
 * Replaced static placeholder with actual API-fetched notifications.
 * Wires to NotificationAdapter and EvaluationRepository.listNotifications().
 */
class NotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationsBinding
    private lateinit var adapter: NotificationAdapter
    private val repository = EvaluationRepository(RetrofitClient.evaluationApi)
    
    private var allNotifications: List<NotificationItem> = emptyList()
    private var isUnreadTabActive = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupTabs()
        loadNotifications()

        binding.btnBack.setOnClickListener { finish() }

        binding.btnMarkAll.setOnClickListener {
            if (isUnreadTabActive) {
                markAllAsRead()
            } else {
                clearReadNotifications()
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = NotificationAdapter { item ->
            handleNotificationClick(item)
        }
        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.rvNotifications.adapter = adapter
    }

    private fun handleNotificationClick(item: NotificationItem) {
        if (!item.isRead) {
            lifecycleScope.launch {
                try {
                    repository.markNotificationAsRead(item.id)
                } catch (e: Exception) {
                    // Ignore failure
                }
            }
        }

        val intent = android.content.Intent(this, com.example.peertayo_mobile.dashboard.DashboardActivity::class.java)
        intent.flags = android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP

        when (item.type) {
            "ROLE_UPGRADED" -> intent.putExtra("navigateTo", "home")
            else -> intent.putExtra("navigateTo", "pending")
        }
        startActivity(intent)
        finish()
    }

    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                isUnreadTabActive = tab?.position == 0
                filterAndDisplayNotifications()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun loadNotifications() {
        lifecycleScope.launch {
            val result = repository.listNotifications()
            result.onSuccess { notifications ->
                allNotifications = notifications ?: emptyList()
                filterAndDisplayNotifications()
            }.onFailure {
                allNotifications = emptyList()
                filterAndDisplayNotifications()
            }
        }
    }

    private fun filterAndDisplayNotifications() {
        val displayed = allNotifications.filter { if (isUnreadTabActive) !it.isRead else it.isRead }
        
        if (displayed.isEmpty()) {
            binding.rvNotifications.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
            binding.tvEmptyText.text = if (isUnreadTabActive) "No unread notifications" else "No read notifications"
        } else {
            binding.rvNotifications.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
            adapter.submitList(displayed)
        }

        // Update button state based on tab
        if (!isUnreadTabActive) {
            if (displayed.isNotEmpty()) {
                binding.btnMarkAll.visibility = View.VISIBLE
                binding.btnMarkAll.text = "Clear"
            } else {
                binding.btnMarkAll.visibility = View.GONE
            }
        } else {
            if (displayed.isEmpty()) {
                binding.btnMarkAll.visibility = View.GONE
            } else {
                binding.btnMarkAll.visibility = View.VISIBLE
                binding.btnMarkAll.text = "Mark all read"
            }
        }
    }

    private fun markAllAsRead() {
        lifecycleScope.launch {
            val unread = allNotifications.filter { !it.isRead }
            unread.forEach { 
                try { repository.markNotificationAsRead(it.id) } catch (e: Exception) {}
            }
            loadNotifications() // Refresh list
        }
    }

    private fun clearReadNotifications() {
        allNotifications = allNotifications.filter { !it.isRead }
        filterAndDisplayNotifications()
    }
}
