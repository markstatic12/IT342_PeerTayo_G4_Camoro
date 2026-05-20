package com.example.peertayo_mobile.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.peertayo_mobile.data.model.CompletedForm
import com.example.peertayo_mobile.databinding.ItemCompletedCardBinding

class CompletedAdapter(
    private val onArchiveClick: (CompletedForm) -> Unit,
    private val onDeleteClick: (CompletedForm) -> Unit
) : ListAdapter<CompletedForm, CompletedAdapter.ViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CompletedForm>() {
            override fun areItemsTheSame(a: CompletedForm, b: CompletedForm) = a.id == b.id
            override fun areContentsTheSame(a: CompletedForm, b: CompletedForm) = a == b
        }
    }

    inner class ViewHolder(private val binding: ItemCompletedCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CompletedForm) {
            binding.tvTitle.text = item.title
            binding.tvEvaluatee.text = item.evaluateeName
            binding.tvDate.text = item.submittedAt ?: ""
            binding.tvInitial.text = item.evaluateeName.firstOrNull()?.uppercase() ?: "?"

            // Context Menu (GAP-03)
            binding.btnMenu.setOnClickListener { view ->
                val popup = android.widget.PopupMenu(view.context, view)
                popup.menu.add(if (item.archived) "Unarchive" else "Archive")
                popup.menu.add("Delete")
                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.title) {
                        "Archive", "Unarchive" -> {
                            onArchiveClick(item)
                            true
                        }
                        "Delete" -> {
                            onDeleteClick(item)
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCompletedCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
