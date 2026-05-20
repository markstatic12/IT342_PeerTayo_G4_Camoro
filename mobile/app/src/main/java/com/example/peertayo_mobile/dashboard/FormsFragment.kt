package com.example.peertayo_mobile.dashboard

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.databinding.FragmentFormsBinding
import com.example.peertayo_mobile.evaluation.CreateEvaluationActivity
import com.example.peertayo_mobile.evaluation.EvaluationResultsActivity
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import android.widget.Toast
import com.example.peertayo_mobile.data.model.CreatedEvaluation

/**
 * FormsFragment — GAP-04 fix.
 *
 * Added:
 * - 4-stat strip observer (Total / Active / Needs Attention / Closed)
 * - Search bar wired to FormsViewModel.search()
 * - Filter tabs: All / Active / Needs Attention / Closed
 */
class FormsFragment : Fragment() {

    private var _binding: FragmentFormsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FormsViewModel
    private lateinit var adapter: FormsAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFormsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViewModel()
        setupRecyclerView()
        setupSearch()
        setupFilterTabs()
        setupSwipeRefresh()
        observeViewModel()

        binding.btnCreate.setOnClickListener {
            startActivity(Intent(requireContext(), CreateEvaluationActivity::class.java))
        }
    }

    private fun setupViewModel() {
        val repository = EvaluationRepository(RetrofitClient.evaluationApi)
        val factory = object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return FormsViewModel(repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[FormsViewModel::class.java]
    }

    private fun setupRecyclerView() {
        adapter = FormsAdapter(
            onEdit = { ev -> 
                val intent = Intent(requireContext(), CreateEvaluationActivity::class.java).apply {
                    putExtra("EVALUATION_ID", ev.id)
                    putExtra("EDIT_TITLE", ev.title)
                    putExtra("EDIT_DESCRIPTION", ev.description ?: "")
                    putExtra("EDIT_DEADLINE", ev.deadline ?: "")
                    putExtra("EDIT_EVALUATION_MODE", ev.evaluationMode ?: "ANONYMOUS")
                }
                startActivity(intent)
            },
            onArchive = { ev -> 
                Toast.makeText(requireContext(), "Archive feature coming soon!", Toast.LENGTH_SHORT).show()
            },
            onDelete = { ev -> showDeleteConfirmation(ev) },
            onViewResults = { ev -> 
                val intent = Intent(requireContext(), EvaluationResultsActivity::class.java)
                intent.putExtra("EVALUATION_ID", ev.id)
                startActivity(intent)
            }
        )
        binding.rvForms.layoutManager = LinearLayoutManager(requireContext())
        binding.rvForms.adapter = adapter
    }

    private fun showDeleteConfirmation(evaluation: CreatedEvaluation) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete this evaluation form?")
            .setMessage("This evaluation will be deleted. Submitted responses will be retained in evaluatees' results.")
            .setPositiveButton("Yes, Delete") { _, _ ->
                deleteEvaluation(evaluation)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteEvaluation(evaluation: CreatedEvaluation) {
        viewModel.deleteEvaluation(evaluation.id)
        Toast.makeText(requireContext(), "Evaluation deleted", Toast.LENGTH_SHORT).show()
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.search(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    /** Filter tabs: All / Active / Needs Attention / Closed */
    private fun setupFilterTabs() {
        val pills = listOf(
            binding.filterAll       to "all",
            binding.filterActive    to "active",
            binding.filterAttention to "attention",
            binding.filterClosed    to "closed"
        )
        pills.forEach { (pill, type) ->
            pill.setOnClickListener {
                pills.forEach { (v, _) ->
                    v.setTextColor(resources.getColor(R.color.text_secondary, null))
                    v.setBackgroundResource(R.drawable.bg_filter_pill)
                }
                pill.setTextColor(resources.getColor(R.color.blue_primary, null))
                pill.setBackgroundResource(R.drawable.bg_filter_pill_active)
                viewModel.filter(type)
            }
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadForms()
        }
    }

    private fun observeViewModel() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            when (state) {
                is FormsState.Loading -> {
                    if (!binding.swipeRefresh.isRefreshing) {
                        binding.rvForms.visibility = View.GONE
                        binding.progressBar.visibility = View.VISIBLE
                    }
                    binding.emptyState.visibility = View.GONE
                }
                is FormsState.Success -> {
                    binding.swipeRefresh.isRefreshing = false
                    binding.progressBar.visibility = View.GONE
                    // Update 4-stat strip
                    binding.tvStatTotal.text     = state.stats.total.toString()
                    binding.tvStatActive.text    = state.stats.active.toString()
                    binding.tvStatAttention.text = state.stats.needsAttention.toString()
                    binding.tvStatClosed.text    = state.stats.closed.toString()

                    if (state.forms.isEmpty()) {
                        binding.rvForms.visibility = View.GONE
                        binding.emptyState.visibility = View.VISIBLE
                    } else {
                        binding.rvForms.visibility = View.VISIBLE
                        binding.emptyState.visibility = View.GONE
                        adapter.submitList(state.forms)
                        binding.rvForms.scrollToPosition(0)
                    }
                }
                is FormsState.Error -> {
                    binding.swipeRefresh.isRefreshing = false
                    binding.progressBar.visibility = View.GONE
                    binding.rvForms.visibility = View.GONE
                    binding.emptyState.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadForms()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
