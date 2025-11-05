package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPlan(
    val id: String,
    val topic: String,
    val content: String,
    val timestamp: Long
)

class SavedPlanAdapter(private val plans: MutableList<SavedPlan>, private val listener: OnItemClickListener)
    : RecyclerView.Adapter<SavedPlanAdapter.SavedPlanViewHolder>() {

    interface OnItemClickListener {
        fun onItemClick(plan: SavedPlan)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SavedPlanViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_saved_plan, parent, false)
        return SavedPlanViewHolder(view)
    }

    override fun onBindViewHolder(holder: SavedPlanViewHolder, position: Int) {
        val plan = plans[position]
        holder.bind(plan, listener)
    }

    override fun getItemCount(): Int = plans.size

    fun updatePlans(newPlans: List<SavedPlan>) {
        plans.clear()
        plans.addAll(newPlans)
        notifyDataSetChanged()
    }

    class SavedPlanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val planTopicTextView: TextView = itemView.findViewById(R.id.planTopicTextView)
        private val planTimestampTextView: TextView = itemView.findViewById(R.id.planTimestampTextView)

        fun bind(plan: SavedPlan, listener: OnItemClickListener) {
            planTopicTextView.text = plan.topic
            val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
            planTimestampTextView.text = "Saved on: ${sdf.format(Date(plan.timestamp))}"

            itemView.setOnClickListener { listener.onItemClick(plan) }
        }
    }
}