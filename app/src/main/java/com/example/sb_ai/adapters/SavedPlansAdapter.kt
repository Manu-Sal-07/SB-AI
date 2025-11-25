package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.databinding.ItemSavedPlanBinding
import com.example.sb_ai.models.StudyPlan

class SavedPlansAdapter(
    private val plans: List<StudyPlan>,
    private val onClick: (StudyPlan) -> Unit
) : RecyclerView.Adapter<SavedPlansAdapter.PlanViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlanViewHolder {
        val binding = ItemSavedPlanBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PlanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PlanViewHolder, position: Int) {
        val plan = plans[position]
        holder.bind(plan)
    }

    override fun getItemCount(): Int = plans.size

    inner class PlanViewHolder(private val binding: ItemSavedPlanBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(plan: StudyPlan) {
            binding.planTopicTextView.text = plan.topic
            binding.planProgressBar.progress = plan.progress
            binding.planProgressTextView.text = "${plan.progress}%"

            itemView.setOnClickListener {
                onClick(plan)
            }
        }
    }
}
