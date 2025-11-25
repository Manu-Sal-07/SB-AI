package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.example.sb_ai.models.Subject
import java.util.Locale

class MarksAdapter(var subjects: List<Subject>) : RecyclerView.Adapter<MarksAdapter.MarkViewHolder>() {

    class MarkViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val subjectName: TextView = view.findViewById(R.id.subjectNameTextView)
        val subjectCode: TextView = view.findViewById(R.id.subjectCodeTextView)
        val overallGrade: TextView = view.findViewById(R.id.overallGradeTextView)
        val assessmentsLayout: LinearLayout = view.findViewById(R.id.assessmentsLayout)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MarkViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_subject_mark, parent, false)
        return MarkViewHolder(view)
    }

    override fun onBindViewHolder(holder: MarkViewHolder, position: Int) {
        val subject = subjects[position]
        holder.subjectName.text = subject.name
        holder.subjectCode.text = subject.code.uppercase(Locale.ROOT)
        holder.overallGrade.text = subject.overallGrade

        // Dynamically add assessment views
        holder.assessmentsLayout.removeAllViews() // Clear old views to prevent duplication
        val inflater = LayoutInflater.from(holder.itemView.context)

        subject.assessments.forEach { assessment ->
            // A simple RelativeLayout for each assessment row
            val assessmentRow = RelativeLayout(holder.itemView.context).apply {
                layoutParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.WRAP_CONTENT
                ).also { it.topMargin = 4 }
            }

            val nameTextView = TextView(holder.itemView.context).apply {
                text = assessment.name
                textSize = 16f
            }

            val scoreTextView = TextView(holder.itemView.context).apply {
                text = "${assessment.score}%"
                textSize = 16f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                layoutParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.WRAP_CONTENT,
                    RelativeLayout.LayoutParams.WRAP_CONTENT
                ).apply { addRule(RelativeLayout.ALIGN_PARENT_END) }
            }

            assessmentRow.addView(nameTextView)
            assessmentRow.addView(scoreTextView)
            holder.assessmentsLayout.addView(assessmentRow)
        }
    }

    override fun getItemCount() = subjects.size
}