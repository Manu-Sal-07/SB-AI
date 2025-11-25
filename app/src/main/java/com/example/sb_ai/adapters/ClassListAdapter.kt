package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.example.sb_ai.models.Class

// FIX 1: Add a second parameter to the constructor for the click listener lambda
class ClassListAdapter(
    private val classList: List<Class>,
    private val onItemClicked: (Class) -> Unit
) : RecyclerView.Adapter<ClassListAdapter.ClassViewHolder>() {

    class ClassViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // Assuming your item layout has a TextView with this ID
        val classNameTextView: TextView = view.findViewById(R.id.classNameTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClassViewHolder {
        // Ensure you have a layout file named 'item_class_section.xml'
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_class_section, parent, false)
        return ClassViewHolder(view)
    }

    override fun onBindViewHolder(holder: ClassViewHolder, position: Int) {
        val selectedClass = classList[position]

        // FIX 2: Set the text correctly using the properties from the now-correct data class
        holder.classNameTextView.text = "${selectedClass.className} (${selectedClass.section})"

        // FIX 3: Use the onItemClicked lambda for the click listener
        holder.itemView.setOnClickListener {
            onItemClicked(selectedClass)
        }
    }

    override fun getItemCount() = classList.size
}