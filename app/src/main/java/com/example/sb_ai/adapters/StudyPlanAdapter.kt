package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.example.sb_ai.databinding.ItemMicroTaskBinding
import com.example.sb_ai.models.MicroTask

class StudyPlanAdapter(
    private var tasks: MutableList<MicroTask>,
    private val onTaskClick: (MicroTask) -> Unit
) : RecyclerView.Adapter<StudyPlanAdapter.TaskViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemMicroTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        holder.bind(task)
    }

    override fun getItemCount(): Int = tasks.size

    fun updateTasks(newTasks: List<MicroTask>) {
        tasks = newTasks.toMutableList()
        notifyDataSetChanged()
    }

    inner class TaskViewHolder(private val binding: ItemMicroTaskBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(task: MicroTask) {
            binding.dayTextView.text = "Day ${task.day}"
            binding.taskTitleTextView.text = task.taskTitle
            binding.taskDescriptionTextView.text = task.description

            if (task.isCompleted) {
                binding.completionStatusImageView.setColorFilter(ContextCompat.getColor(itemView.context, R.color.primary_blue))
            } else {
                binding.completionStatusImageView.setColorFilter(ContextCompat.getColor(itemView.context, android.R.color.darker_gray))
            }

            // Enable the quiz button only for the first uncompleted task
            val firstUncompletedTaskIndex = tasks.indexOfFirst { !it.isCompleted }
            if (adapterPosition == firstUncompletedTaskIndex || task.isCompleted) {
                binding.startQuizButton.isEnabled = true
                binding.startQuizButton.text = if (task.isCompleted) "Review Quiz" else "Start Quiz"
                binding.root.alpha = 1.0f
            } else {
                binding.startQuizButton.isEnabled = false
                binding.startQuizButton.text = "Locked"
                binding.root.alpha = 0.6f
            }


            binding.startQuizButton.setOnClickListener {
                onTaskClick(task)
            }
        }
    }
}
