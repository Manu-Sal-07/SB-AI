package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.ClassListAdapter
import com.example.sb_ai.databinding.ActivityClassListBinding
import com.example.sb_ai.models.Class
import com.example.sb_ai.viewmodels.ClassListViewModel

class ClassListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClassListBinding
    private lateinit var classListAdapter: ClassListAdapter
    private val classList = mutableListOf<Class>()
    private val viewModel: ClassListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClassListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        observeViewModel()

        viewModel.fetchTeacherClasses()
    }

    private fun setupRecyclerView() {
        classListAdapter = ClassListAdapter(classList) { selectedClass ->
            val intent = Intent(this, ClassDetailsActivity::class.java).apply {
                putExtra("classId", selectedClass.id)
                putExtra("className", "${selectedClass.className} (${selectedClass.section})")
                putStringArrayListExtra("studentUIDs", ArrayList(selectedClass.studentUids))
            }
            startActivity(intent)
        }
        binding.classesRecyclerView.adapter = classListAdapter
        binding.classesRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun observeViewModel() {
        viewModel.classes.observe(this) { classes ->
            classList.clear()
            classList.addAll(classes)
            classListAdapter.notifyDataSetChanged()
            if (classes.isEmpty()) {
                Toast.makeText(this, "You are not assigned to any classes.", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.error.observe(this) { errorMessage ->
            Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
        }
    }
}