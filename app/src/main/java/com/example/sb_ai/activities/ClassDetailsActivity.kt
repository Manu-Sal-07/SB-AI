package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.StudentAdapter
import com.example.sb_ai.databinding.ActivityClassDetailsBinding
import com.example.sb_ai.models.Student
import com.example.sb_ai.viewmodels.ClassDetailsViewModel

class ClassDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClassDetailsBinding
    private lateinit var studentAdapter: StudentAdapter
    private val studentList = mutableListOf<Student>()
    private val viewModel: ClassDetailsViewModel by viewModels()

    companion object {
        private const val TAG = "ClassDetailsActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClassDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val classId = intent.getStringExtra("classId")
        val className = intent.getStringExtra("className")

        binding.classDetailsTitle.text = className ?: "Student Roster"
        setupRecyclerView()
        observeViewModel()

        if (classId != null) {
            viewModel.fetchStudentsForClass(classId)
        } else {
            Log.e(TAG, "FATAL: Class ID was not provided.")
            Toast.makeText(this, "Error: Class information is missing.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun setupRecyclerView() {
        studentAdapter = StudentAdapter(studentList) { student ->
            val intent = Intent(this, UpdateMarksActivity::class.java).apply {
                putExtra("student_uid", student.uid)
                putExtra("student_name", student.name)
            }
            startActivity(intent)
        }
        binding.studentsRecyclerView.adapter = studentAdapter
        binding.studentsRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun observeViewModel() {
        viewModel.students.observe(this) { students ->
            studentList.clear()
            studentList.addAll(students)
            studentAdapter.notifyDataSetChanged()
            if (students.isEmpty()) {
                showEmptyState("This class has no students assigned.")
            }
        }

        viewModel.error.observe(this) { errorMessage ->
            showEmptyState(errorMessage)
        }
    }

    private fun showEmptyState(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        studentList.clear()
        studentAdapter.notifyDataSetChanged()
    }
}