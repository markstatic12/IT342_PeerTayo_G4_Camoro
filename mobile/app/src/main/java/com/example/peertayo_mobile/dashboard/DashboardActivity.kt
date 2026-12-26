package com.example.peertayo_mobile.dashboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.local.DraftStore
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.data.repository.AuthRepository
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.databinding.ActivityDashboardBinding
import com.example.peertayo_mobile.databinding.ItemNavBinding
import com.example.peertayo_mobile.databinding.ViewAccountBinding
import com.example.peertayo_mobile.guide.Guide
import com.example.peertayo_mobile.landing.LandingActivity
import com.example.peertayo_mobile.notification.NotificationActivity
import com.example.peertayo_mobile.settings.SettingsActivity
import com.example.peertayo_mobile.shared.isPast
import com.example.peertayo_mobile.ui.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class Tab(val label: String, val icon: Int, val iconOn: Int, val viewId: Int, val page: () -> Fragment) {
    HOME("Home", R.drawable.ph_house, R.drawable.ph_house_fill, R.id.navHome, ::HomeFragment),
    RATE("To rate", R.drawable.ph_user_check, R.drawable.ph_user_check_fill, R.id.navRate, ::PendingFragment),
    RESULTS("My results", R.drawable.ph_chart_bar, R.drawable.ph_chart_bar_fill, R.id.navResults, ::ResultsFragment),
    SUBMITTED("Submitted", R.drawable.ph_checks, R.drawable.ph_checks_fill, R.id.navSubmitted, ::CompletedFragment),
    FORMS("Forms", R.drawable.ph_clipboard_text, R.drawable.ph_clipboard_text_fill, R.id.navForms, ::FormsFragment)
}

/** The frame around the tabs: the bar on top, the tabs below, and the counts on both. */
class DashboardActivity : AppCompatActivity() {
    private lateinit var ui: ActivityDashboardBinding
    private val session by lazy { SessionManager(this) }
    private val repository = EvaluationRepository()
    private val navs = mutableMapOf<Tab, ItemNavBinding>()
    private var tab = Tab.HOME
    private var watching: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.logo.root.setOnClickListener { show(Tab.HOME) }
        ui.bell.setOnClickListener { open<NotificationActivity>() }
        ui.guide.setOnClickListener { Guide.explain(this, guideId()) }
        ui.account.setOnClickListener { showAccount() }
        buildTabs()
        onBackPressedDispatcher.addCallback(this) { if (tab != Tab.HOME) show(Tab.HOME) else finish() }

        tab = savedInstanceState?.getString(TAB)?.let(Tab::valueOf) ?: tab
        if (savedInstanceState == null) show(asked(intent) ?: Tab.HOME) else mark()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        asked(intent)?.let { show(it) }
    }

    private fun asked(intent: Intent) = intent.getStringExtra(TAB)?.let(Tab::valueOf)?.takeIf { it != Tab.FORMS || session.isFacilitator() }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(TAB, tab.name)
    }

    override fun onResume() {
        super.onResume()
        ui.account.name = session.getFullName()
        if (navs.containsKey(Tab.FORMS) != session.isFacilitator()) buildTabs()
        Later.take()?.let { toast(it) }
        watching = lifecycleScope.launch {
            // Roles can change on the server while the app was away
            repository.getProfile().getOrNull()?.let { user ->
                session.saveUser(user)
                ui.account.name = session.getFullName()
                if (navs.containsKey(Tab.FORMS) != session.isFacilitator()) buildTabs()
            }
            while (true) { count(); delay(60_000) }
        }
    }

    override fun onPause() {
        super.onPause()
        watching?.cancel()
    }

    private fun buildTabs() {
        ui.bottomBar.removeAllViews()
        navs.clear()
        Tab.values().filter { it != Tab.FORMS || session.isFacilitator() }.forEach { t ->
            navs[t] = ItemNavBinding.inflate(layoutInflater, ui.bottomBar, true).apply { root.id = t.viewId; label.text = t.label; root.setOnClickListener { show(t) } }
        }
        mark()
    }

    fun show(next: Tab) {
        if (next == tab && supportFragmentManager.findFragmentById(R.id.page) != null) return
        tab = next
        supportFragmentManager.beginTransaction().setCustomAnimations(R.anim.fade_in, R.anim.fade_out).replace(R.id.page, next.page(), next.name).commit()
        mark()
        refreshCounts()
    }

    private fun mark() = navs.forEach { (t, item) ->
        item.root.isSelected = t == tab; item.label.isSelected = t == tab
        item.icon.setImageResource(if (t == tab) t.iconOn else t.icon)
        item.icon.setColorFilter(color(if (t == tab) R.color.accent else R.color.ink_3))
    }

    fun refreshCounts() { lifecycleScope.launch { count() } }

    private suspend fun count() {
        repository.listPending().onSuccess { rows ->
            val left = rows.count { !isPast(it.deadline) }
            navs[Tab.RATE]?.apply { count.isVisible = left > 0; count.text = "$left"; root.contentDescription = if (left > 0) "To rate, $left left" else "To rate" }
        }
        repository.listNotifications().onSuccess { items ->
            val unread = items.count { !it.isRead }
            ui.unread.isVisible = unread > 0
            ui.unread.text = if (unread > 9) "9+" else "$unread"
            ui.bell.contentDescription = if (unread > 0) "Notifications, $unread unread" else "Notifications"
        }
    }

    private fun showAccount() {
        val who = ViewAccountBinding.inflate(layoutInflater).apply { name.text = session.getFullName(); email.text = session.getEmail() }
        showMenu(ui.account, listOfNotNull(
            if (session.isFacilitator()) null else MenuLine(R.drawable.ph_plus, "Make a form") { offerToMakeForms() },
            MenuLine(R.drawable.ph_gear, "Settings") { open<SettingsActivity>() },
            MenuLine(R.drawable.ph_sign_out, "Sign out") { signOut() }
        ), who.root)
    }

    private fun signOut() = lifecycleScope.launch {
        // Tell the server to stop accepting this sign-in, but don't keep the person waiting for it
        withTimeoutOrNull(3000) { AuthRepository(RetrofitClient.authApi).logout() }
        session.clearSession()
        DraftStore(this@DashboardActivity).clearAll()
        startActivity(Intent(this@DashboardActivity, LandingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }

    private fun guideId() = when (tab) { Tab.HOME -> "home"; Tab.RATE -> "to-rate"; Tab.RESULTS -> "my-results"; Tab.SUBMITTED -> "submitted"; Tab.FORMS -> "forms" }

    companion object {
        private const val TAB = "tab"
        fun intent(context: Context, tab: Tab): Intent = Intent(context, DashboardActivity::class.java).putExtra(TAB, tab.name)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
