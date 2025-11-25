package com.example.sb_ai.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.example.sb_ai.activities.UpdateMarksActivity
import com.example.sb_ai.models.Student

class StudentAdapter(
    private val studentList: List<Student>,
    private val onItemClicked: (Student) -> Unit // Keep the click listener
) : RecyclerView.Adapter<StudentAdapter.StudentViewHolder>() {

    // Update the ViewHolder to include the new studentIcon TextView
    class StudentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val studentNameTextView: TextView = view.findViewById(R.id.studentNameTextView)
        val studentEmailTextView: TextView = view.findViewById(R.id.studentEmailTextView)
        val studentIcon: TextView = view.findViewById(R.id.studentIcon) // Add this
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
        // Inflate the new item_student.xml layout
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_student, parent, false)
        return StudentViewHolder(view)
    }

    override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
        val student = studentList[position]
        holder.studentNameTextView.text = student.name
        holder.studentEmailTextView.text = student.email

        // Set the initial in the circular icon
        if (student.name.isNotEmpty()) {
            holder.studentIcon.text = student.name.first().toString().uppercase()
        }

        // Set the click listener on the whole item
        holder.itemView.setOnClickListener {
            onItemClicked(student)
        }
    }

    override fun getItemCount() = studentList.size
}