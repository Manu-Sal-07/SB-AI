package com.example.sb_ai.activities // or a new 'adapters' package

import android.content.Intent    
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import java.text.SimpleDateFormat
import java.util.*

class SavedPlansAdapter(private val plans: List<StudyPlan>) : RecyclerView.Adapter<SavedPlansAdapter.PlanViewHolder>() {

    class PlanViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val topicTextView: TextView = view.findViewById(R.id.planTopicTextView)
        val timestampTextView: TextView = view.findViewById(R.id.planTimestampTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlanViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_saved_plan, parent, false)
        return PlanViewHolder(view)
    }

    override fun onBindViewHolder(holder: PlanViewHolder, position: Int) {
        val plan = plans[position]
        holder.topicTextView.text = plan.topic

        // Format the timestamp into a readable date
        val sdf = SimpleDateFormat("dd MMM, yyyy 'at' hh:mm a", Locale.getDefault())
        holder.timestampTextView.text = "Saved on: ${sdf.format(Date(plan.timestamp))}"

        // Handle item click
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, StudyPlanDisplayActivity::class.java).apply {
                putExtra("STUDY_PLAN_CONTENT", plan.content)
                putExtra("STUDY_TOPIC", plan.topic)
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = plans.size
}