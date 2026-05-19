package com.example.peertayo_mobile.evaluation

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.EvaluateeResult
import com.example.peertayo_mobile.databinding.ItemEvaluateeResultBinding
import kotlin.math.roundToInt

class EvaluateeResultsAdapter(
    private val onViewResults: (EvaluateeResult) -> Unit
) : ListAdapter<EvaluateeResult, EvaluateeResultsAdapter.ViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<EvaluateeResult>() {
            override fun areItemsTheSame(a: EvaluateeResult, b: EvaluateeResult) = a.userId == b.userId
            override fun areContentsTheSame(a: EvaluateeResult, b: EvaluateeResult) = a == b
        }
    }

    inner class ViewHolder(private val binding: ItemEvaluateeResultBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: EvaluateeResult) {
            val name = item.name ?: "Unknown"
            binding.tvName.text = name
            binding.tvInitials.text = getInitials(name)
            
            // Generate Avatar Background
            val color = getAvatarColor(name)
            val bg = GradientDrawable()
            bg.shape = GradientDrawable.OVAL
            bg.setColor(Color.parseColor(color))
            bg.setAlpha(34) // ~22 in hex
            bg.setStroke(3, Color.parseColor(color))
            binding.avatarContainer.background = bg
            binding.tvInitials.setTextColor(Color.parseColor(color))

            val submitted = item.submittedResponses ?: 0
            val total = item.totalResponses ?: 0
            binding.tvSubtext.text = "Based on $submitted response${if(submitted != 1) "s" else ""}"

            val avg = item.overallAverage ?: 0.0
            if (avg > 0) {
                binding.tvAvgValue.text = "${((avg / 5) * 100).roundToInt()}%"
                binding.tvAvgValue.setTextColor(
                    Color.parseColor(if (avg >= 4) "#22c55e" else if (avg >= 3) "#eab308" else "#f87171")
                )
            } else {
                binding.tvAvgValue.text = "—"
                binding.tvAvgValue.setTextColor(Color.parseColor("#4a5568"))
            }

            // Score boxes
            binding.scoreBoxesContainer.removeAllViews()
            val submissions = item.submissions?.filter { it.submittedAt != null } ?: emptyList()
            
            if (submissions.isNotEmpty()) {
                submissions.forEach { s ->
                    val sAvg = s.overallAverage ?: 0.0
                    binding.scoreBoxesContainer.addView(createScoreBox(binding.root.context, sAvg))
                }
            } else {
                for (i in 0 until (if (total > 0) total else 1)) {
                    binding.scoreBoxesContainer.addView(createEmptyScoreBox(binding.root.context))
                }
            }

            binding.btnViewResults.setOnClickListener { onViewResults(item) }
            binding.root.setOnClickListener { onViewResults(item) }
        }
    }

    private fun createScoreBox(context: Context, score: Double): TextView {
        val tv = TextView(context)
        val rounded = Math.max(1, Math.min(5, Math.round(score).toInt()))
        
        // Colors match web er-score-box--{1..5}
        val (bgHex, textHex) = when (rounded) {
            5 -> "#1A22C55E" to "#22C55E" // green
            4 -> "#1A3B82F6" to "#3B82F6" // blue
            3 -> "#1AEAB308" to "#EAB308" // yellow
            2 -> "#1AF97316" to "#F97316" // orange
            else -> "#1AEF4444" to "#EF4444" // red
        }

        val bg = GradientDrawable()
        bg.shape = GradientDrawable.RECTANGLE
        bg.cornerRadius = 12f // 6dp
        bg.setColor(Color.parseColor(bgHex))

        tv.background = bg
        tv.text = if (score > 0) String.format("%.1f", score) else "—"
        tv.setTextColor(Color.parseColor(textHex))
        tv.textSize = 12f
        tv.gravity = Gravity.CENTER
        tv.setTypeface(null, Typeface.BOLD)

        val params = LinearLayout.LayoutParams(
            (28 * context.resources.displayMetrics.density).toInt(),
            (28 * context.resources.displayMetrics.density).toInt()
        )
        params.marginEnd = (5 * context.resources.displayMetrics.density).toInt()
        tv.layoutParams = params

        return tv
    }

    private fun createEmptyScoreBox(context: Context): TextView {
        val tv = TextView(context)
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.RECTANGLE
        bg.cornerRadius = 12f
        bg.setColor(Color.parseColor("#1Affffff")) // subtle white/gray

        tv.background = bg
        tv.text = "—"
        tv.setTextColor(Color.parseColor("#64748B")) // text-muted
        tv.textSize = 12f
        tv.gravity = Gravity.CENTER

        val params = LinearLayout.LayoutParams(
            (28 * context.resources.displayMetrics.density).toInt(),
            (28 * context.resources.displayMetrics.density).toInt()
        )
        params.marginEnd = (5 * context.resources.displayMetrics.density).toInt()
        tv.layoutParams = params

        return tv
    }

    private fun getInitials(name: String): String {
        val parts = name.trim().split(" ")
        if (parts.isEmpty()) return "??"
        if (parts.size == 1) return parts[0].take(2).uppercase()
        return "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
    }

    private fun getAvatarColor(name: String): String {
        val palette = listOf("#3b82f6", "#22c55e", "#f97316", "#a78bfa", "#eab308", "#ec4899", "#14b8a6")
        var hash = 0
        for (i in name.indices) hash = name[i].code + ((hash shl 5) - hash)
        return palette[Math.abs(hash) % palette.size]
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEvaluateeResultBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
