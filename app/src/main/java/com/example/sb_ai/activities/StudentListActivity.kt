package com.example.sb_ai.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.StudentAdapter
import com.example.sb_ai.databinding.ActivityStudentListBinding // Create this layout
import com.example.sb_ai.models.Student // Assuming this data class exists
import com.google.firebase.firestore.FirebaseFirestore

class StudentListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentListBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var studentAdapter: StudentAdapter
    private val studentList = mutableListOf<Student>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        val classId = intent.getStringExtra("CLASS_ID")
        val className = intent.getStringExtra("CLASS_NAME")

        binding.titleTextView.text = className ?: "Student Roster"

        if (classId.isNullOrEmpty()) {
            Toast.makeText(this, "Error: Class not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupRecyclerView()
        fetchStudents(classId)
    }

    private fun setupRecyclerView() {
        studentAdapter = StudentAdapter(studentList) { student -> 
            // Handle student item click
        }
        binding.studentsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@StudentListActivity)
            adapter = studentAdapter
        }
    }

    private fun fetchStudents(classId: String) {
        firestore.collection("students")
            .whereEqualTo("classId", classId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Toast.makeText(this, "No students found in this class.", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                studentList.clear()
                val students = documents.map { doc ->
                    doc.toObject(Student::class.java).apply { uid = doc.id }
                }
                studentList.addAll(students)
                studentAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load students.", Toast.LENGTH_SHORT).show()
            }
    }
}