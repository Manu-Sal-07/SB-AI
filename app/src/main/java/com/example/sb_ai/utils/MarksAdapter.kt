package com.example.sb_ai.utils

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R

import com.example.sb_ai.models.FirestoreMark

class MarksAdapter(private var marksList: List<FirestoreMark>) :
    RecyclerView.Adapter<MarksAdapter.MarkViewHolder>() {

    class MarkViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val subjectTextView: TextView = itemView.findViewById(R.id.subjectTextView)
        val scoreTextView: TextView = itemView.findViewById(R.id.scoreTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MarkViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mark, parent, false)
        return MarkViewHolder(view)
    }

    override fun onBindViewHolder(holder: MarkViewHolder, position: Int) {
        val firestoreMark = marksList[position]
        holder.subjectTextView.text = firestoreMark.subjectName
        // Calculate average score from assessments
        val totalScore = firestoreMark.assessments.sumOf { it.score }
        val averageScore = if (firestoreMark.assessments.isNotEmpty()) totalScore / firestoreMark.assessments.size else 0
        holder.scoreTextView.text = averageScore.toString()
    }

    override fun getItemCount(): Int = marksList.size

    fun updateMarks(newMarks: List<FirestoreMark>) {
        marksList = newMarks
        notifyDataSetChanged()
    }
}