package com.example.sb_ai.utils

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R

class MarksAdapter(private var marksList: List<Mark>) :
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
        val mark = marksList[position]
        holder.subjectTextView.text = mark.subject
        holder.scoreTextView.text = mark.score.toString()
    }

    override fun getItemCount(): Int = marksList.size

    fun updateMarks(newMarks: List<Mark>) {
        marksList = newMarks
        notifyDataSetChanged()
    }
}