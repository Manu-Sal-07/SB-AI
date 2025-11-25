package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.example.sb_ai.models.Class

class ClassAdapter(private val classes: List<Class>, private val onItemClick: (Class) -> Unit) : RecyclerView.Adapter<ClassAdapter.ClassViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClassViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_class, parent, false)
        return ClassViewHolder(view)
    }

    override fun onBindViewHolder(holder: ClassViewHolder, position: Int) {
        val classItem = classes[position]
        // Construct the display name here using existing properties
        holder.classNameTextView.text = "${classItem.className} (${classItem.section})"
        holder.itemView.setOnClickListener { onItemClick(classItem) }
    }

    override fun getItemCount(): Int {
        return classes.size
    }

    class ClassViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val classNameTextView: TextView = itemView.findViewById(R.id.classNameTextView)
    }
}