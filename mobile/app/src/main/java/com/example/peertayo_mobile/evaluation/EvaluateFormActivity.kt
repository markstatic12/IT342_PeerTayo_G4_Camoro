package com.example.peertayo_mobile.evaluation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.model.Criterion
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.databinding.ActivityEvaluateFormBinding
import com.google.android.material.button.MaterialButton

class EvaluateFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEvaluateFormBinding
    private lateinit var viewModel: EvaluateFormViewModel

    private var evalTitle: String = ""
    private var deadline: String = ""
    private var evaluationMode: String = "ANONYMOUS"

    // Queue-based session: all evaluatees in this form
    private var evaluateeIds: LongArray = LongArray(0)
    private var evaluateeNames: ArrayList<String> = ArrayList()
    private var currentIndex: Int = 0

    private val evalId get() = if (evaluateeIds.isNotEmpty()) evaluateeIds[currentIndex] else 0L
    private val evaluateeName get() = if (evaluateeNames.isNotEmpty()) evaluateeNames[currentIndex] else ""

    // Default criteria when none are provided by the API
    private val defaultCriteria = listOf(
        Criterion(1, "Communication", "Ability to communicate ideas clearly"),
        Criterion(2, "Teamwork", "Contributes effectively to team goals"),
        Criterion(3, "Leadership", "Takes initiative and guides others"),
        Criterion(4, "Problem Solving", "Identifies and resolves issues"),
        Criterion(5, "Creativity", "Brings innovative ideas and approaches"),
        Criterion(6, "Time Management", "Meets deadlines and manages time well"),
        Criterion(7, "Adaptability", "Adjusts to changing situations"),
        Criterion(8, "Work Ethic", "Shows dedication and commitment"),
        Criterion(9, "Technical Skills", "Demonstrates relevant technical ability"),
        Criterion(10, "Professionalism", "Maintains professional conduct")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEvaluateFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        RetrofitClient.init(this)

        // Extract queue-based extras (new flow) with fallback to single-evaluatee (legacy)
        evalTitle = intent.getStringExtra("EVAL_TITLE") ?: "Evaluation"
        deadline = intent.getStringExtra("DEADLINE") ?: ""
        evaluationMode = intent.getStringExtra("EVALUATION_MODE") ?: "ANONYMOUS"
        evaluateeIds = intent.getLongArrayExtra("EVALUATEE_IDS")
            ?: longArrayOf(intent.getLongExtra("EVAL_ID", 0L))
        evaluateeNames = intent.getStringArrayListExtra("EVALUATEE_NAMES")
            ?: arrayListOf(intent.getStringExtra("EVALUATEE_NAME") ?: "")
        currentIndex = intent.getIntExtra("EVALUATEE_START_INDEX", 0)

        setupViewModel()
        setupHeader()
        setupCriteria()
        setupActions()
        observeViewModel()
    }

    private fun setupViewModel() {
        val repository = EvaluationRepository(RetrofitClient.evaluationApi)
        val factory = object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return EvaluateFormViewModel(repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[EvaluateFormViewModel::class.java]
    }

    private fun setupHeader() {
        binding.tvEvalTitle.text = evalTitle
        val total = evaluateeIds.size
        binding.tvEvaluatee.text = if (total > 1) {
            "Evaluating: $evaluateeName (${currentIndex + 1} of $total)"
        } else {
            "Evaluating: $evaluateeName"
        }
        binding.tvDeadline.text = if (deadline.isNotEmpty()) "Due: $deadline" else ""
        binding.tvIdentifiedWarning.visibility =
            if (evaluationMode == "IDENTIFIED") View.VISIBLE else View.GONE
    }

    private fun setupCriteria() {
        // TODO: In a full implementation, criteria would come from the API via the pending evaluation
        // For now, use default criteria
        val criteria = defaultCriteria
        viewModel.setTotalCriteria(criteria.size)

        val inflater = LayoutInflater.from(this)
        criteria.forEach { criterion ->
            val row = inflater.inflate(R.layout.item_rating_row, binding.criteriaContainer, false)

            row.findViewById<TextView>(R.id.tvCriterionName).text = criterion.name

            val descView = row.findViewById<TextView>(R.id.tvCriterionDesc)
            if (!criterion.description.isNullOrBlank()) {
                descView.text = criterion.description
                descView.visibility = View.VISIBLE
            }

            // Setup rating buttons
            val buttons = listOf(
                row.findViewById<TextView>(R.id.btnRate1),
                row.findViewById<TextView>(R.id.btnRate2),
                row.findViewById<TextView>(R.id.btnRate3),
                row.findViewById<TextView>(R.id.btnRate4),
                row.findViewById<TextView>(R.id.btnRate5)
            )

            val ratingDrawables = listOf(
                R.drawable.bg_rating_btn_1,
                R.drawable.bg_rating_btn_2,
                R.drawable.bg_rating_btn_3,
                R.drawable.bg_rating_btn_4,
                R.drawable.bg_rating_btn_5
            )

            buttons.forEachIndexed { index, btn ->
                val score = index + 1
                btn.setOnClickListener {
                    viewModel.setRating(criterion.id, score)
                    buttons.forEach { b ->
                        b.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
                        b.setBackgroundResource(R.drawable.bg_rating_btn)
                    }
                    btn.setTextColor(ContextCompat.getColor(this, R.color.white))
                    btn.setBackgroundResource(ratingDrawables[index])
                }

                // Restore selection if already rated
                val existing = viewModel.getRating(criterion.id)
                if (existing == score) {
                    btn.setTextColor(ContextCompat.getColor(this, R.color.white))
                    btn.setBackgroundResource(ratingDrawables[index])
                }
            }

            binding.criteriaContainer.addView(row)
        }
    }

    private fun showSuccessDialog() {
        val submittedName = evaluateeName
        val hasNext = currentIndex + 1 < evaluateeIds.size
        val nextName = if (hasNext) evaluateeNames[currentIndex + 1] else ""
        val total = evaluateeIds.size

        val dialogView = layoutInflater.inflate(R.layout.dialog_eval_success, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setDimAmount(0.75f)
            val lp = attributes
            lp.width = (resources.displayMetrics.widthPixels * 0.88).toInt()
            attributes = lp
        }

        val iconWrap   = dialogView.findViewById<FrameLayout>(R.id.successIconWrap)
        val tvDoneName = dialogView.findViewById<TextView>(R.id.tvDoneName)
        val tvQuestion = dialogView.findViewById<TextView>(R.id.tvProceedQuestion)
        val btnProceed = dialogView.findViewById<MaterialButton>(R.id.btnProceed)
        val btnGoBack  = dialogView.findViewById<MaterialButton>(R.id.btnGoBack)

        tvDoneName.text = submittedName

        if (hasNext) {
            tvQuestion.text = "Proceed with $nextName?"
            btnProceed.visibility = View.VISIBLE
            btnGoBack.text = "No, go back"
        } else {
            tvQuestion.text = if (total > 1) "All $total evaluations submitted!" else "Evaluation submitted!"
            tvQuestion.setTextColor(ContextCompat.getColor(this, R.color.rating_4))
            btnProceed.visibility = View.GONE
            btnGoBack.text = "Back to Pending"
        }

        // Animate icon pop in with spring overshoot
        iconWrap.scaleX = 0f
        iconWrap.scaleY = 0f
        iconWrap.animate()
            .scaleX(1f).scaleY(1f)
            .setDuration(450)
            .setInterpolator(OvershootInterpolator(2.2f))
            .start()

        btnProceed.setOnClickListener {
            dialog.dismiss()
            currentIndex++
            resetForm()
        }
        btnGoBack.setOnClickListener {
            dialog.dismiss()
            finish()
        }

        dialog.show()
    }

    private fun resetForm() {
        viewModel.reset()
        binding.criteriaContainer.removeAllViews()
        setupCriteria()
        binding.etComment.setText("")
        binding.btnSubmit.isEnabled = false
        setupHeader()
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnSubmit.setOnClickListener {
            val comment = binding.etComment.text?.toString()
            viewModel.submit(evalId, comment)
        }
    }

    private fun observeViewModel() {
        viewModel.answeredCount.observe(this) { count ->
            val total = viewModel.totalCriteria
            binding.tvProgress.text = "$count / $total"
            binding.btnSubmit.isEnabled = viewModel.isComplete()
        }

        viewModel.submitState.observe(this) { state ->
            when (state) {
                is EvalFormState.Idle -> { /* nothing */ }
                is EvalFormState.Submitting -> {
                    binding.btnSubmit.isEnabled = false
                    binding.progressBar.visibility = View.VISIBLE
                }
                is EvalFormState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    showSuccessDialog()
                }
                is EvalFormState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmit.isEnabled = true
                    Toast.makeText(this, "Error: ${state.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
