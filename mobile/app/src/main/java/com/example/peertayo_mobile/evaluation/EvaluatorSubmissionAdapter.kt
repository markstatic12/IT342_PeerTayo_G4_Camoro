package com.example.peertayo_mobile.evaluation

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.EvaluatorSubmission
import com.example.peertayo_mobile.databinding.ItemEvaluatorSubmissionBinding
import java.util.Locale

class EvaluatorSubmissionAdapter : ListAdapter<EvaluatorSubmission, EvaluatorSubmissionAdapter.ViewHolder>(DIFF) {

    private var expandedPosition = -1

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<EvaluatorSubmission>() {
            override fun areItemsTheSame(a: EvaluatorSubmission, b: EvaluatorSubmission) = a.evaluatorId == b.evaluatorId
            override fun areContentsTheSame(a: EvaluatorSubmission, b: EvaluatorSubmission) = a == b
        }
    }

    inner class ViewHolder(private val binding: ItemEvaluatorSubmissionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EvaluatorSubmission, position: Int) {
            val name = item.evaluatorName
            binding.tvName.text = name
            binding.tvInitials.text = getInitials(name)

            val colorHex = getAvatarColor(name)
            val bg = GradientDrawable()
            bg.shape = GradientDrawable.OVAL
            bg.setColor(Color.parseColor(colorHex))
            bg.setAlpha(34)
            bg.setStroke(3, Color.parseColor(colorHex))
            binding.avatarContainer.background = bg
            binding.tvInitials.setTextColor(Color.parseColor(colorHex))

            if (item.submitted) {
                binding.tvStatus.text = "✓ Submitted"
                binding.tvStatus.setTextColor(Color.parseColor("#22C55E")) // green_success
                binding.tvScore.text = String.format(Locale.getDefault(), "%.1f", item.overallAverage ?: 0.0)
                binding.tvScore.setTextColor(Color.parseColor(colorHex))
            } else {
                binding.tvStatus.text = "Pending"
                binding.tvStatus.setTextColor(Color.parseColor("#94A3B8")) // text_muted
                binding.tvScore.text = "—"
                binding.tvScore.setTextColor(Color.parseColor("#94A3B8"))
            }

            val isExpanded = position == expandedPosition
            binding.expandableLayout.visibility = if (isExpanded) View.VISIBLE else View.GONE

            binding.headerLayout.setOnClickListener {
                if (!item.submitted) return@setOnClickListener // Only expand submitted
                val oldExpanded = expandedPosition
                expandedPosition = if (isExpanded) -1 else position
                notifyItemChanged(oldExpanded)
                notifyItemChanged(position)
            }

            // Populate criteria if expanded
            if (isExpanded) {
                binding.criteriaContainer.removeAllViews()
                val inflater = LayoutInflater.from(binding.root.context)
                item.criteriaRatings?.forEach { rating ->
                    val row = inflater.inflate(R.layout.item_criteria_dot, binding.criteriaContainer, false)
                    val scoreVal = rating.score ?: 0.0
                    val roundedScore = Math.round(scoreVal).toInt().coerceIn(0, 5)
                    val colorHex = getScoreColor(roundedScore)
                    
                    row.findViewById<TextView>(R.id.tvCriterionName).text = rating.criteriaName ?: "Criterion"
                    val tvScore = row.findViewById<TextView>(R.id.tvCriterionScore)
                    tvScore.text = String.format(Locale.getDefault(), "%.1f", scoreVal)
                    tvScore.setTextColor(Color.parseColor(colorHex))
                    row.findViewById<TextView>(R.id.tvScoreLabel).visibility = View.GONE
                    
                    val dotsContainer = row.findViewById<LinearLayout>(R.id.dotsContainer)
                    buildDots(dotsContainer, roundedScore, colorHex)
                    
                    binding.criteriaContainer.addView(row)
                }

                if (!item.comment.isNullOrBlank()) {
                    binding.tvCommentLabel.visibility = View.VISIBLE
                    binding.tvComment.visibility = View.VISIBLE
                    binding.tvComment.text = "\"${item.comment}\""
                } else {
                    binding.tvCommentLabel.visibility = View.GONE
                    binding.tvComment.visibility = View.GONE
                }
            }
        }

        private fun getScoreColor(score: Int): String {
            return when (score) {
                1 -> "#EF4444" // red
                2 -> "#F97316" // orange
                3 -> "#EAB308" // yellow
                4 -> "#3B82F6" // blue
                5 -> "#22C55E" // green
                else -> "#94A3B8" // muted
            }
        }

        private fun buildDots(container: LinearLayout, filledCount: Int, colorHex: String) {
            val dp = container.context.resources.displayMetrics.density
            val dotSize = (10 * dp).toInt()
            val dotMargin = (4 * dp).toInt()

            for (i in 1..5) {
                val dot = View(container.context)
                if (i <= filledCount) {
                    val bg = GradientDrawable()
                    bg.shape = GradientDrawable.OVAL
                    bg.setColor(Color.parseColor(colorHex))
                    dot.background = bg
                } else {
                    dot.setBackgroundResource(R.drawable.bg_dot_empty)
                }
                val params = LinearLayout.LayoutParams(dotSize, dotSize).also { it.marginEnd = dotMargin }
                dot.layoutParams = params
                container.addView(dot)
            }
        }

        private fun getInitials(name: String): String {
            val parts = name.trim().split(" ")
            if (parts.isEmpty()) return "??"
            if (parts.size == 1) return parts[0].take(2).uppercase(Locale.getDefault())
            return "${parts[0].take(1)}${parts[1].take(1)}".uppercase(Locale.getDefault())
        }

        private fun getAvatarColor(name: String): String {
            val palette = listOf("#3b82f6", "#22c55e", "#f97316", "#a78bfa", "#eab308", "#ec4899", "#14b8a6")
            var hash = 0
            for (i in name.indices) hash = name[i].code + ((hash shl 5) - hash)
            return palette[Math.abs(hash) % palette.size]
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEvaluatorSubmissionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }
}
