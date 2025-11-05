package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.example.sb_ai.models.Assessment
import com.example.sb_ai.models.Subject

class MarksAdapter(var subjects: List<Subject>) : RecyclerView.Adapter<MarksAdapter.MarkViewHolder>() {

    class MarkViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val subjectName: TextView = view.findViewById(R.id.subjectNameTextView)
        val subjectCode: TextView = view.findViewById(R.id.subjectCodeTextView)
        val overallGrade: TextView = view.findViewById(R.id.overallGradeTextView)
        val assessmentsLayout: LinearLayout = view.findViewById(R.id.assessmentsLayout)
        val rankTextView: TextView = view.findViewById(R.id.rankTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MarkViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_subject_mark, parent, false)
        return MarkViewHolder(view)
    }

    override fun onBindViewHolder(holder: MarkViewHolder, position: Int) {
        val subject = subjects[position]
        holder.subjectName.text = subject.name
        holder.subjectCode.text = subject.code
        holder.overallGrade.text = subject.overallGrade
        holder.rankTextView.text = subject.rank

        // Dynamically add assessment views
        holder.assessmentsLayout.removeAllViews() // Clear previous views

        subject.assessments.forEach { assessment ->
            // Create a RelativeLayout to hold the assessment name and score
            val assessmentView = RelativeLayout(holder.itemView.context).apply {
                // Set layout params for the RelativeLayout itself within its parent (the LinearLayout)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    // Optional: add some vertical margin between assessment items
                    topMargin = 8
                }
            }

            // --- THIS IS THE FIX ---
            // Create and configure the assessment name TextView
            val nameTextView = TextView(holder.itemView.context).apply {
                id = View.generateViewId() // Important for RelativeLayout rules
                text = assessment.name
                textSize = 16f
                // Define its size within the RelativeLayout
                layoutParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.WRAP_CONTENT,
                    RelativeLayout.LayoutParams.WRAP_CONTENT // MUST supply height
                ).apply {
                    addRule(RelativeLayout.ALIGN_PARENT_START) // Align to the left
                }
            }

            // Create and configure the assessment score TextView
            val scoreTextView = TextView(holder.itemView.context).apply {
                id = View.generateViewId()
                text = "${assessment.score}%"
                textSize = 16f
                // Define its size within the RelativeLayout
                layoutParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.WRAP_CONTENT,
                    RelativeLayout.LayoutParams.WRAP_CONTENT // MUST supply height
                ).apply {
                    addRule(RelativeLayout.ALIGN_PARENT_END) // Align to the right
                }
            }

            // Add the configured TextViews to the RelativeLayout
            assessmentView.addView(nameTextView)
            assessmentView.addView(scoreTextView)

            // Add the complete RelativeLayout to the main assessments layout
            holder.assessmentsLayout.addView(assessmentView)
        }
    }

    override fun getItemCount() = subjects.size
}