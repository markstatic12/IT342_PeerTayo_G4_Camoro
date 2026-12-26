package com.example.peertayo_mobile.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.databinding.ActivityScreenBinding
import com.example.peertayo_mobile.guide.Guide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** For small requests that should finish even if the screen that made them closes. */
val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

/** A screen opened from one of the tabs: a blue bar with a way back, and one page that scrolls. */
abstract class ScreenActivity : AppCompatActivity() {
    protected lateinit var frame: ActivityScreenBinding
    protected val session by lazy { SessionManager(this) }

    /** Which of Tayo's guides explains this screen. Null hides "?". */
    protected open val guideId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        frame = ActivityScreenBinding.inflate(layoutInflater)
        setContentView(frame.root)
        frame.back.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        frame.guide.isVisible = guideId != null
        frame.guide.setOnClickListener { guideId?.let { Guide.explain(this, it) } }
        frame.refresh.isEnabled = false
    }

    override fun onResume() {
        super.onResume()
        Later.take()?.let { toast(it) }
    }

    protected fun content(view: View) = frame.holder.addView(view)

    /** Fills the page from [viewModel] and keeps it fresh: on return, on pull, and after anything it does. */
    protected fun <T> watch(viewModel: LoadViewModel<T>, what: String, render: (T) -> Unit) {
        frame.refresh.isEnabled = true
        frame.refresh.setColorSchemeColors(color(com.example.peertayo_mobile.R.color.accent))
        frame.refresh.setOnRefreshListener { viewModel.reload(); frame.refresh.postDelayed({ frame.refresh.isRefreshing = false }, 700) }
        viewModel.state.observe(this) { state ->
            frame.holder.isVisible = state is Load.Ready
            when (state) {
                Load.Waiting -> frame.waiting.loading(7)
                is Load.Failed -> frame.waiting.failed(what, state.why, viewModel::reload)
                is Load.Ready -> { frame.waiting.hide(); render(state.data) }
            }
        }
        viewModel.outcome.observe(this) { it?.let { o -> toast(o.message, o.failed); viewModel.outcomeShown() } }
    }
}
