package com.example.peertayo_mobile.dashboard

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.local.DraftStore
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.ui.*

/** One of the tabs: loads when it's shown, reloads when it's pulled down or come back to. */
abstract class PageFragment<T>(layout: Int) : Fragment(layout) {
    protected abstract val viewModel: LoadViewModel<T>
    /** What this page shows, for "We couldn't load ...". */
    protected abstract val what: String
    protected val session by lazy { SessionManager(requireContext()) }
    protected val drafts by lazy { DraftStore(requireContext()) }
    protected val shell get() = requireActivity() as DashboardActivity

    protected abstract fun bind(view: View)
    protected abstract fun render(data: T)
    /** Hides everything but the loading lines. */
    protected abstract fun showContent(visible: Boolean)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        bind(view)
        val waiting = view.findViewById<WaitView>(R.id.waiting)
        val refresh = view.findViewById<SwipeRefreshLayout>(R.id.refresh)
        refresh.setColorSchemeColors(view.color(R.color.accent))
        refresh.setOnRefreshListener { viewModel.reload(); refresh.postDelayed({ refresh.isRefreshing = false }, 700) }
        viewModel.state.observe(viewLifecycleOwner) { state ->
            showContent(state is Load.Ready)
            when (state) {
                Load.Waiting -> waiting.loading()
                is Load.Failed -> waiting.failed(what, state.why, viewModel::reload)
                is Load.Ready -> { waiting.hide(); render(state.data) }
            }
        }
        viewModel.outcome.observe(viewLifecycleOwner) { it?.let { o -> requireActivity().toast(o.message, o.failed); viewModel.outcomeShown(); shell.refreshCounts() } }
    }

    override fun onResume() {
        super.onResume()
        viewModel.reload()
    }
}
