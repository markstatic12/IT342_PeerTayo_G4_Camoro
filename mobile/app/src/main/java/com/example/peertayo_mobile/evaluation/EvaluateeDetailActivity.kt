package com.example.peertayo_mobile.evaluation

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.databinding.ActivityEvaluateeDetailBinding
import kotlinx.coroutines.launch

class EvaluateeDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEvaluateeDetailBinding
    private val repository = EvaluationRepository(RetrofitClient.evaluationApi)
    private lateinit var adapter: EvaluatorSubmissionAdapter
    
    private var evaluationId: Long = -1
    private var evaluateeId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEvaluateeDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        evaluationId = intent.getLongExtra("EVALUATION_ID", -1)
        evaluateeId = intent.getLongExtra("EVALUATEE_ID", -1)

        if (evaluationId == -1L || evaluateeId == -1L) {
            finish()
            return
        }

        setupUI()
        loadData()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }
        adapter = EvaluatorSubmissionAdapter()
        binding.rvSubmissions.layoutManager = LinearLayoutManager(this)
        binding.rvSubmissions.adapter = adapter
    }

    private fun loadData() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            repository.getEvaluateeSubmissions(evaluationId, evaluateeId).onSuccess { res ->
                if (res != null) {
                    val name = res.evaluateeName ?: "Evaluatee"
                    binding.tvTitle.text = "Results for $name"
                    binding.tvSubtitle.text = "${res.submittedCount ?: 0} of ${res.totalCount ?: 0} submissions"
                    
                    adapter.submitList(res.evaluators ?: emptyList())
                }
            }.onFailure { e ->
                Toast.makeText(this@EvaluateeDetailActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.tvTitle.text = "Error loading details"
                binding.tvSubtitle.text = ""
            }
            binding.progressBar.visibility = View.GONE
        }
    }
}
