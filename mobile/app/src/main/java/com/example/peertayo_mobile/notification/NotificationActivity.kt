package com.example.peertayo_mobile.notification

import android.os.Bundle
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.dashboard.DashboardActivity
import com.example.peertayo_mobile.dashboard.Tab
import com.example.peertayo_mobile.data.model.NotificationItem
import com.example.peertayo_mobile.databinding.ContentNotificationsBinding
import com.example.peertayo_mobile.databinding.ItemNotificationBinding
import com.example.peertayo_mobile.shared.timeAgo
import com.example.peertayo_mobile.ui.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

class NotificationsViewModel : LoadViewModel<List<NotificationItem>>() {
    override suspend fun fetch() = repository.listNotifications().getOrThrow()

    /** Finishes even if the screen closes, which it does when one is opened. */
    fun markRead(items: List<NotificationItem>) = appScope.launch {
        items.map { async { repository.markNotificationAsRead(it.id) } }.awaitAll()
        reload()
    }
}

/** What happened lately. Pressing one goes to where it can be dealt with. */
class NotificationActivity : ScreenActivity() {
    private lateinit var ui: ContentNotificationsBinding
    private val viewModel: NotificationsViewModel by vm()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        frame.heading.text = "Notifications"
        ui = ContentNotificationsBinding.inflate(layoutInflater).also { content(it.root) }
        watch(viewModel, "your notifications", ::render)
        viewModel.reload()
    }

    private fun render(items: List<NotificationItem>) {
        val unread = items.filter { !it.isRead }
        ui.readAll.isVisible = unread.isNotEmpty()
        ui.readAll.setOnClickListener { viewModel.markRead(unread) }
        ui.list.isVisible = items.isNotEmpty()
        ui.empty.isVisible = items.isEmpty()
        if (items.isEmpty()) ui.empty.show("Nothing yet", "New forms and results will show up here.")
        ui.list.fill(items, first = 15, step = 15) { n, parent ->
            ItemNotificationBinding.inflate(layoutInflater, parent, false).apply {
                dot.isInvisible = n.isRead
                message.text = n.message
                message.typeface = ResourcesCompat.getFont(root.context, if (n.isRead) R.font.onest else R.font.onest_semibold)
                ago.text = timeAgo(n.createdAt)
                if (!n.isRead) ago.contentDescription = "${ago.text}, unread"
                if (n != items.last()) root.foreground = Underline(root.context)
                root.setOnClickListener { open(n) }
            }.root
        }
    }

    private fun open(n: NotificationItem) {
        if (!n.isRead) viewModel.markRead(listOf(n))
        val tab = when (n.type) {
            "EVALUATION_ASSIGNED", "DEADLINE_REMINDER", "DEADLINE_EXTENDED" -> Tab.RATE
            "RESULTS_PUBLISHED" -> Tab.RESULTS
            "FORM_CREATED", "SUBMISSION_RECEIVED", "ZERO_SUBMISSIONS" -> Tab.FORMS.takeIf { session.isFacilitator() }
            else -> null
        } ?: return
        startActivity(DashboardActivity.intent(this, tab))
        finish()
    }
}
